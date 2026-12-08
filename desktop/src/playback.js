const MODES = ['one', 'all', 'shuffle'];

function clamp(value, min, max, fallback) {
  return Number.isFinite(value) ? Math.min(max, Math.max(min, value)) : fallback;
}

class Playback {
  constructor(saved, { available, story, apply, send, update }) {
    Object.assign(this, { available, story, apply, send, update });
    this.track = available().find((track) => track.id === saved?.trackId) ?? available()[0];
    this.position = clamp(saved?.position, 0, Number.MAX_SAFE_INTEGER, 0);
    this.eligible = this.position === 0 || saved?.eligible === true;
    this.duration = 0;
    this.playing = false;
    this.wantsPlayback = false;
    this.mode = MODES.includes(saved?.mode) ? saved.mode : 'all';
    this.volume = clamp(saved?.volume, 0, 1, 1);
    this.cue = null;
    this.cuePosition = 0;
    this.cueSampledAt = 0;
    this.cueDuration = 0;
    this.token = 0;
    this.error = '';
    this.shuffleKey = '';
  }

  saved() {
    return { trackId: this.track.id, position: this.position, eligible: this.eligible, mode: this.mode, volume: this.volume };
  }

  view() {
    return {
      trackId: this.track.id, title: this.track.title, position: this.position, duration: this.duration,
      playing: this.playing && !this.cue, pending: this.wantsPlayback && !this.playing && !this.cue,
      mode: this.mode, volume: this.volume, canNext: this.available().length > 1,
      cueId: this.cue?.id ?? null, cueTitle: this.cue?.title ?? null,
      cuePlaying: Boolean(this.cue && this.playing), cuePending: Boolean(this.cue && this.wantsPlayback && !this.playing),
      cuePosition: this.cuePosition, cueDuration: Math.min(this.cueDuration, this.cue?.endSeconds ?? Infinity),
      cueSampledAt: this.cueSampledAt,
      error: this.error,
    };
  }

  load() {
    this.playing = false;
    this.error = '';
    this.token += 1;
    this.send({
      type: 'load', token: this.token, file: (this.cue ?? this.track).file,
      position: this.cue ? this.cuePosition : this.position, playing: this.wantsPlayback, volume: this.volume,
    });
  }

  exitCue() {
    if (!this.cue) return false;
    this.cue = null;
    this.cuePosition = this.cueDuration = 0;
    this.cueSampledAt = 0;
    this.wantsPlayback = this.resumeAfterCue;
    return true;
  }

  select(track, playing) {
    this.exitCue();
    this.track = track;
    this.position = this.duration = 0;
    this.eligible = true;
    this.wantsPlayback = playing;
    this.load();
  }

  next() {
    const available = this.available();
    let order = available.map(({ id }) => id);
    if (this.mode === 'shuffle') {
      const key = order.join(',');
      if (key !== this.shuffleKey) {
        this.shuffleOrder = [...order];
        for (let index = this.shuffleOrder.length - 1; index > 0; index -= 1) {
          const partner = Math.floor(Math.random() * (index + 1));
          [this.shuffleOrder[index], this.shuffleOrder[partner]] = [this.shuffleOrder[partner], this.shuffleOrder[index]];
        }
        this.shuffleKey = key;
      }
      order = this.shuffleOrder;
    }
    const nextId = order[(order.indexOf(this.track.id) + 1) % order.length];
    return available.find((track) => track.id === nextId);
  }

  command(action) {
    switch (action.type) {
      case 'toggle': {
        const wasCue = this.exitCue();
        this.wantsPlayback = wasCue || !this.wantsPlayback;
        if (wasCue || this.error) this.load();
        else this.send({ type: 'playing', token: this.token, playing: this.wantsPlayback });
        break;
      }
      case 'toggleCue':
        if (!this.cue) return { ok: false };
        this.wantsPlayback = !this.wantsPlayback;
        this.send({ type: 'playing', token: this.token, playing: this.wantsPlayback });
        break;
      case 'next':
        if (this.available().length < 2) return { ok: false, message: '곡을 한 곡 더 열면 다음 곡을 고를 수 있어요.' };
        this.select(this.next(), this.cue ? this.resumeAfterCue : this.wantsPlayback);
        break;
      case 'select':
      case 'playTrack': {
        const track = this.available().find(({ id }) => id === action.id);
        if (!track) return { ok: false, message: '아직 열리지 않은 곡이에요.' };
        if (action.type === 'select' && track.id === this.track.id && !this.cue) break;
        this.select(track, action.type === 'playTrack' || (this.cue ? this.resumeAfterCue : this.wantsPlayback));
        break;
      }
      case 'seek': {
        if (!this.duration || !Number.isFinite(action.position)) return { ok: false };
        const reload = this.exitCue();
        this.position = clamp(action.position, 0, Math.max(0, this.duration - 0.05), 0);
        this.eligible = this.position === 0;
        if (reload) this.load();
        else this.send({ type: 'seek', token: this.token, position: this.position });
        break;
      }
      case 'volume':
        this.volume = clamp(action.volume, 0, 1, this.volume);
        this.send({ type: 'volume', token: this.token, volume: this.volume });
        break;
      case 'playbackMode':
        if (!MODES.includes(action.mode)) return { ok: false };
        this.mode = action.mode;
        break;
      case 'playCue': {
        const pages = this.story().pages;
        const canRead = (page) => page?.available && page.requirementMet;
        const page = Number.isInteger(action.index) ? pages[action.index] : pages.find((page) => canRead(page) && page.cues.some((cue) => cue.id === action.id));
        const cue = canRead(page) && page.cues.find(({ id }) => id === action.id);
        if (!cue) return { ok: false, message: '연습장에서 녹음의 조건을 먼저 확인해 주세요.' };
        if (!this.cue) this.resumeAfterCue = this.wantsPlayback;
        this.cue = { ...cue, pageIndex: pages.indexOf(page) };
        this.cuePosition = this.cueDuration = 0;
        this.cueSampledAt = 0;
        this.wantsPlayback = true;
        this.load();
        break;
      }
      case 'stopCue':
        if (this.exitCue()) this.load();
        break;
      default:
        return null;
    }
    return { ok: true };
  }

  onMedia(data) {
    if (data.token !== this.token) return;
    this.playing = data.playing && this.wantsPlayback;
    if (data.event === 'error') {
      this.error = '음원을 재생하지 못했어요. 재생 버튼을 눌러 다시 시도해 주세요.';
      if (this.cue) {
        this.exitCue();
        this.load();
        this.error = '연습장 녹음을 재생하지 못했어요.';
      } else {
        this.wantsPlayback = false;
      }
      this.update(true);
      return;
    }
    if (this.cue) {
      this.cuePosition = data.position;
      this.cueSampledAt = data.sampledAt;
      this.cueDuration = data.duration;
      const cutoff = this.cue.endSeconds;
      if (data.event === 'ended' || (cutoff && data.position >= cutoff)) {
        this.apply({ type: 'cueCompleted', id: this.cue.id, index: this.cue.pageIndex });
        this.exitCue();
        this.load();
        this.update(true);
        return;
      }
    } else {
      this.position = data.position;
      this.duration = data.duration;
      if (this.playing && this.eligible) this.apply({ type: 'trackPosition', id: this.track.id, position: this.position });
      if (data.event === 'ended') {
        if (this.eligible) this.apply({ type: 'completeTrack', id: this.track.id });
        this.select(this.mode === 'one' ? this.track : this.next(), this.wantsPlayback);
        this.update(true);
        return;
      }
    }
    this.update(data.event === 'pause' || data.event === 'seeked');
  }
}

module.exports = { Playback };
