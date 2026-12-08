'use strict';

const desktop = window.rooftop;
const page = document.querySelector('#page');
const main = document.querySelector('#main');
const notice = document.querySelector('#notice');
const fanDialog = document.querySelector('#fan-dialog');
const seek = document.querySelector('#seek');
const volume = document.querySelector('#volume');
const playButton = document.querySelector('#play-button');
const nextButton = document.querySelector('#next-button');
const modeButton = document.querySelector('#mode-button');
const number = new Intl.NumberFormat('ko-KR');
const modes = [
  { id: 'all', label: '전체 반복' },
  { id: 'one', label: '한 곡 반복' },
  { id: 'shuffle', label: '셔플' },
];
const slots = [
  { id: 'venue', label: '장소' },
  { id: 'outfit', label: '의상' },
  { id: 'guitar', label: '기타' },
  { id: 'light', label: '조명' },
  { id: 'furniture', label: '소품' },
  { id: 'mate', label: '친구' },
];
const venues = {
  practice_room: { title: '해원의 방', art: 'practice-room' },
  rooftop_venue: { title: '옥상 온실', art: 'rooftop-greenhouse' },
  basement_studio: { title: '지하 녹음실', art: 'basement-studio' },
  festival_stage: { title: '학교 축제 무대', art: 'festival-stage' },
};
const portraits = {
  story_yeonwoo: '합주 중인 연우와 해원',
  story_taegyeong: '녹음실에서 만난 태경',
  haeon_rooftop: '옥상 온실에서 기타를 치는 해원',
};

let state;
let view = 'stage';
let storyIndex = null;
let decorSlot = slots[0].id;
let previewId = null;
let renderKey;
let lastPose;
let lastError;
let toastTimer;
let seeking = false;
let settingVolume = false;

function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, (character) => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
  })[character]);
}

function count(value) {
  return number.format(value ?? 0);
}

function seconds(value) {
  const elapsed = Math.max(0, Math.floor(value || 0));
  return `${Math.floor(elapsed / 60)}:${String(elapsed % 60).padStart(2, '0')}`;
}

function asset(path) {
  return `../assets/${path}`;
}

function art(path) {
  const name = String(path);
  return asset(`${name.includes('/') ? '' : 'art/'}${name}${name.includes('.') ? '' : '.png'}`);
}

function paragraphs(text) {
  return String(text ?? '').split(/\n\s*\n/).map((part) => `<p>${escapeHtml(part)}</p>`).join('');
}

function button(label, name, {
  id, index, mode, disabled = false, styling = '', pressed,
} = {}) {
  return `<button type="button" class="button ${styling}" data-command="${name}"${id === undefined ? '' : ` data-id="${escapeHtml(id)}"`}${index === undefined ? '' : ` data-index="${index}"`}${mode === undefined ? '' : ` data-mode="${escapeHtml(mode)}"`}${pressed === undefined ? '' : ` aria-pressed="${pressed}"`}${disabled ? ' disabled' : ''}>${escapeHtml(label)}</button>`;
}

function heading(title, description = '', status = '') {
  return `<header class="page-head">
    <div><h2>${escapeHtml(title)}</h2>${description ? `<p>${escapeHtml(description)}</p>` : ''}</div>
    ${status ? `<span class="page-status">${escapeHtml(status)}</span>` : ''}
  </header>`;
}

function currentStory(story) {
  return story.pages[Math.min(story.step, story.pages.length - 1)];
}

function currentVenue(appearance, playback, storyStep, preview = false) {
  if (!preview && storyStep === 5 && playback.trackId === 'room-for-words') {
    return venues.festival_stage;
  }
  return venues[appearance.venue] ?? venues.practice_room;
}

function roomArt(appearance, playback, storyStep, preview = false) {
  const venue = currentVenue(appearance, playback, storyStep, preview);
  const light = appearance.light === 'moonlight' || playback.trackId === 'stars' ? 'night' : 'day';
  const outfit = appearance.outfit === 'moss_cardigan' ? 'moss' : 'default';
  const guitar = appearance.guitar === 'walnut_acoustic' ? 'walnut' : 'default';
  const performer = asset(`widget/performer-${outfit}-${guitar}-`);
  const layer = (name) => `<img class="room-layer" src="${asset(`widget/${name}.png`)}" alt="" draggable="false">`;
  return `<div class="room-art" aria-hidden="true">
    ${layer(`${venue.art}-${light}`)}
    <img class="room-layer" src="${performer}rest.png" alt="" data-performer="${performer}" draggable="false">
    ${appearance.furniture === 'potted_fern' ? layer('decor-fern') : ''}
    ${appearance.mate === 'local_cat' ? layer('decor-cat') : ''}
  </div>`;
}

function largeNoteAvailable(progress, playback) {
  const elapsed = playback.position - 6;
  return playback.playing && Date.now() >= progress.largeNoteReadyAt && elapsed >= 0 && elapsed % 24 < 8;
}

function stageView(progress, playback) {
  const story = currentStory(progress.story);
  const finished = progress.story.step >= progress.story.pages.length;
  const venue = currentVenue(progress.appearance, playback, progress.story.step);
  const showLargeNote = largeNoteAvailable(progress, playback);
  const showEncore = progress.encoreCount > 0;
  return `${heading(venue.title)}
    <div class="stage-layout">
      <section class="panel stage-panel" aria-label="공연">
        <button class="stage-picture" type="button" data-command="tap" aria-label="기타 치기, 음표 ${count(progress.notesPerTap)}개 모으기">
          ${roomArt(progress.appearance, playback, progress.story.step)}
        </button>
        <div class="stage-tools">
          <span class="stage-key">방을 누를 때마다 <strong>+${count(progress.notesPerTap)} 음표</strong></span>
          ${showEncore || showLargeNote ? `<div class="stage-action-group">
            ${showLargeNote ? button('큰 음표 받기', 'claimLargeNote') : ''}
            ${showEncore ? button(`앵콜 받기 · ${count(progress.encoreCount)}`, 'claimEncore') : ''}
          </div>` : ''}
        </div>
      </section>
      <section class="panel panel-pad stage-journal" aria-label="현재 연습장 장면">
        <div>
          <p class="journal-chapter">${escapeHtml(story.chapter)}</p>
          <h3>${escapeHtml(story.title)}</h3>
        </div>
        <div class="goal-summary">
          <strong>${finished ? '모든 장면 완료' : '다음에 할 일'}</strong>
          <p>${escapeHtml(finished ? '지난 장면과 녹음을 연습장에서 다시 볼 수 있어요.' : story.requirementMet ? (story.canAdvance ? story.action : '연습장의 녹음을 끝까지 들으세요.') : story.requirementLabel)}</p>
        </div>
        ${button('연습장 열기', 'openStory', { styling: 'primary' })}
      </section>
    </div>`;
}

function requirementAction(story, progress) {
  const gate = story.requirement;
  const track = progress.tracks.find((item) => item.id === gate.id);
  switch (gate.type) {
    case 'tap':
      return button('공연으로 가기', 'openView', { id: 'stage', styling: 'primary' });
    case 'upgrade':
    case 'warmUp':
      return button('성장 열기', 'openView', { id: 'growth', styling: 'primary' });
    case 'performance':
      if (!track) return '';
      return button(story.index === 5 ? '축제곡 연주하기' : `〈${track.title}〉 처음부터 연주`, 'storyPerformance', {
        id: track.id, disabled: !track.unlocked && !track.canUnlock, styling: 'primary',
      });
    case 'visitRooftop':
      return button('옥상 온실로 가기', 'equip', { id: 'rooftop_venue', styling: 'primary' });
    case 'unlock':
      return track ? button(`〈${track.title}〉 열기`, 'unlock', { id: track.id, disabled: !track.canUnlock, styling: 'primary' }) : '';
    default:
      return '';
  }
}

function cueRows(story, playback) {
  if (!story.cues.length) return '';
  const playingCue = story.cues.find((cue) => cue.id === playback.cueId);
  return `<section>
    <h3>녹음 듣기</h3>
    <ul class="cue-list">${story.cues.map((cue) => {
      const active = cue.id === playingCue?.id;
      return `<li class="cue-row ${active ? 'active' : ''}">
        <div><strong>${escapeHtml(cue.title)}</strong><small>${active ? (playback.cuePlaying || playback.cuePending ? '감상 중' : '일시정지') : cue.heard ? '감상 완료' : '미감상'}</small></div>
        ${button(active ? '정지' : cue.heard ? '다시 듣기' : '듣기', active ? 'stopCue' : 'playCue', { id: cue.id, index: story.index })}
      </li>`;
    }).join('')}</ul>
  </section>
  ${playingCue?.video ? `<video class="cue-video" data-path="${escapeHtml(asset(playingCue.video))}" muted playsinline aria-label="마지막 테이크에 맞춘 연주 영상"></video>` : ''}`;
}

function endingReplies(story, progress) {
  if (story.index !== progress.story.pages.length - 1 || !progress.story.endingReplies?.length) return '';
  return `<section class="ending-replies">
    <h3>공개 연습 게시판</h3>
    <ul>${progress.story.endingReplies.map((reply) => `<li><strong>${escapeHtml(reply.name ?? reply.title)}</strong> ${escapeHtml(reply.text ?? reply.ending ?? reply)}</li>`).join('')}</ul>
  </section>`;
}

function storyView(progress, playback) {
  const selected = storyIndex === null ? currentStory(progress.story) : progress.story.pages[storyIndex];
  const illustrationName = selected.illustration ? selected.illustration.split('/').at(-1).split('.')[0] : '';
  const showsReading = selected.available && selected.requirementMet;
  const illustrates = showsReading && illustrationName;
  const chapterList = progress.story.pages.map((story) => `<li>
    <button type="button" data-command="readStory" data-index="${story.index}"${story.index === selected.index ? ' aria-current="page"' : ''}${story.available ? '' : ' disabled'}>
      <span class="chapter-mark" aria-hidden="true">${story.complete ? '✓' : story.available ? '•' : '—'}</span>${escapeHtml(story.title)}
    </button>
  </li>`).join('');

  const unlock = progress.tracks.find((track) => track.id === selected.unlocks);
  const completeAction = selected.complete && unlock?.canUnlock
    ? button(`〈${unlock.title}〉 열기`, 'unlock', { id: unlock.id, styling: 'primary' })
    : '';
  return `${heading('연습장', selected.chapter)}
    <div class="story-layout">
      <article class="panel panel-pad story-sheet">
        <h3>${escapeHtml(selected.title)}</h3>
        ${illustrates ? `<img class="story-illustration" src="${escapeHtml(art(selected.illustration))}" alt="${escapeHtml(portraits[illustrationName] ?? '')}">` : ''}
        ${showsReading ? `
          <div class="story-prose">${paragraphs(selected.text)}</div>
          ${cueRows(selected, playback)}
          ${endingReplies(selected, progress)}
          <div class="action-row">
            ${selected.complete ? completeAction : button(selected.action, 'advanceStory', { index: selected.index, disabled: !selected.canAdvance, styling: 'primary' })}
            ${!selected.complete && !selected.canAdvance ? '<p>아직 끝까지 듣지 않은 녹음이 있어요.</p>' : ''}
          </div>` : `
          ${selected.available && selected.beforePerformance ? `<div class="story-prose">${paragraphs(selected.beforePerformance)}</div>` : ''}
          <div class="story-locked"><strong>장면을 여는 조건</strong><p>${escapeHtml(selected.requirementLabel)}</p></div>
          <div class="action-row">${selected.available ? requirementAction(selected, progress) : ''}</div>`}
      </article>
      <aside class="panel story-nav" aria-label="연습장 장면 목록"><h3>장면 목록</h3><ol>${chapterList}</ol></aside>
    </div>`;
}

function tracksView(progress, playback) {
  const open = progress.tracks.filter((track) => track.unlocked).length;
  return `${heading('곡 목록', '', `${open} / ${progress.tracks.length}곡 열림`)}
    <ol class="track-list">${progress.tracks.map((track, index) => {
      const active = playback.trackId === track.id;
      const status = track.unlocked
        ? (active ? '현재 곡' : `완주 ${count(track.completions)}회`)
        : (track.canUnlock ? '해금 가능' : `연습장 〈${track.unlockLabel}〉 완료`);
      return `<li class="track-row ${active ? 'active' : ''}">
        <div class="track-meta"><span class="track-index" aria-hidden="true">${String(index + 1).padStart(2, '0')}</span>
        <div><strong>${escapeHtml(track.title)}</strong><small>${escapeHtml(status)}</small></div></div>
        ${track.unlocked
          ? button(active ? '선택됨' : '선곡', 'select', { id: track.id, disabled: active })
          : button(track.canUnlock ? '곡 열기' : '잠김', 'unlock', { id: track.id, disabled: !track.canUnlock, styling: track.canUnlock ? 'primary' : '' })}
      </li>`;
    }).join('')}</ol>`;
}

function growthView(progress) {
  const now = Date.now();
  const active = progress.warmUp.activeUntil > now;
  const readyIn = Math.ceil(Math.max(0, progress.warmUp.readyAt - now) / 1000);
  const activeFor = Math.ceil(Math.max(0, progress.warmUp.activeUntil - now) / 1000);
  const warmUpMessage = [
    ['기타 연습 Lv.2에서 열려요.', !progress.warmUp.unlocked],
    [`손을 푸는 중 · ${activeFor}초 남음`, active],
    [`다시 쓰기까지 ${readyIn}초`, readyIn > 0],
  ].find((option) => option[1])?.[0] ?? '12초 동안 매초 기타를 한 번 친 만큼 음표를 모아요.';
  return `${heading('성장')}
    <div class="tiles">${progress.growth.map((growth) => `<section class="panel panel-pad tile">
      <h3>${escapeHtml(growth.title)}<span class="tile-level">Lv. ${count(growth.level)}</span></h3>
      <p>${growth.id === 'guitar' ? `탭당 음표 ${count(progress.notesPerTap)}개 · 강화당 +1` : `녹음 장비 수입 5초마다 ${count(growth.level * 2)} 음표 · 강화당 +2`}</p>
      <div class="action-row">${button(`강화 · ${count(growth.cost)} 음표`, 'upgrade', { id: growth.id, disabled: !growth.canUpgrade, styling: 'primary' })}</div>
    </section>`).join('')}</div>
    <section class="panel panel-pad tile compact-panel">
      <h3>손 풀기</h3>
      <p>${warmUpMessage}</p>
      <div class="action-row">${button(active ? '사용 중' : '손 풀기 시작', 'warmUp', { disabled: !progress.warmUp.unlocked || active || readyIn > 0 })}
        <p>사용 ${count(progress.warmUp.uses)}회</p>
      </div>
    </section>`;
}

function fansView(progress) {
  return `${heading('팬')}
    <div class="tiles">${progress.fans.map((fan) => `<section class="panel panel-pad tile">
      <div class="fan-card-top">${fan.portrait ? `<img class="fan-portrait" src="${escapeHtml(art(fan.portrait))}" alt="">` : ''}
        <div><h3>${escapeHtml(fan.title)}</h3><span class="tile-level">${fan.level ? `Lv. ${count(fan.level)}` : `팬 ${count(fan.required)}명 필요`}</span></div>
      </div>
      <p>${escapeHtml(fan.description)}</p>
      ${fan.level ? `<div class="tile-info">5초마다 +${count(fan.income)} 음표</div>` : ''}
      <div class="action-row">${fan.level ? `
        ${button(`응원 강화 · ${count(fan.cost)} 음표`, 'upgradeFan', { id: fan.id, disabled: !fan.canUpgrade, styling: 'primary' })}
        ${button('첫 인사', 'readFan', { id: fan.id })}` : button('영입', 'recruit', { id: fan.id, disabled: !fan.canRecruit, styling: 'primary' })}
      </div>
    </section>`).join('')}</div>`;
}

function decorView(progress, playback) {
  const items = progress.decor.filter((item) => item.slot === decorSlot);
  const preview = items.find((item) => item.id === previewId);
  const appearance = preview ? { ...progress.appearance, [preview.slot]: preview.id } : progress.appearance;
  const activeSlot = slots.find((slot) => slot.id === decorSlot);
  return `${heading('공간 꾸미기')}
    <div class="decor-layout">
      <section class="panel decor-preview" aria-label="공연 공간 미리보기">
        <div class="decor-picture">${roomArt(appearance, playback, progress.story.step, true)}</div>
        <div class="stage-tools"><strong>${escapeHtml(preview?.title ?? currentVenue(appearance, playback, progress.story.step, true).title)}</strong>
          ${preview ? button('미리보기 닫기', 'clearPreview', { styling: 'quiet' }) : '<span class="muted">공연에 적용된 모습</span>'}
        </div>
      </section>
      <section class="decor-options" aria-label="꾸미기 목록">
        <div class="decor-tabs" aria-label="꾸미기 종류">${slots.map((slot) => button(slot.label, 'decorSlot', {
          id: slot.id, pressed: slot === activeSlot, styling: slot === activeSlot ? 'active' : '',
        })).join('')}</div>
        <div class="decor-items">${items.map((item) => {
          const requirements = [
            item.fansRequired ? `팬 ${count(item.fansRequired)}명` : '',
            item.storyHint ?? '',
          ].filter(Boolean).join(' · ');
          const purchase = item.cost ? `구매 후 적용 · ${count(item.cost)} 음표` : '적용';
          return `<article class="panel panel-pad tile">
            <h3>${escapeHtml(item.title)}${item.equipped ? '<span class="tile-level">적용 중</span>' : ''}</h3>
            <p>${escapeHtml(item.description)}</p>
            ${!item.owned && requirements ? `<div class="tile-info">${escapeHtml(requirements)}</div>` : ''}
            <div class="action-row">
              ${button('미리보기', 'previewDecor', { id: item.id, pressed: preview?.id === item.id })}
              ${button(item.equipped ? '적용 중' : item.owned ? '적용' : purchase, 'equip', {
                id: item.id, disabled: item.equipped || !item.canEquip, styling: 'primary',
              })}
            </div>
          </article>`;
        }).join('')}</div>
      </section>
    </div>`;
}

function setView(nextView) {
  if (nextView === view) return;
  view = nextView;
  storyIndex = null;
  previewId = null;
  renderKey = null;
  main.scrollTop = 0;
  for (const control of document.querySelectorAll('[data-view]')) {
    if (control.dataset.view === view) control.setAttribute('aria-current', 'page');
    else control.removeAttribute('aria-current');
  }
  render();
}

function syncVideo(video, playback) {
  if (!video) return;
  if (!playback.cuePlaying) {
    video.pause();
    video.playbackRate = 1;
    return;
  }
  if (!video.src) {
    video.addEventListener('error', () => { video.hidden = true; }, { once: true });
    video.addEventListener('loadedmetadata', () => {
      if (video.isConnected) syncVideo(video, state.playback);
    }, { once: true });
    video.src = video.dataset.path;
  }
  if (video.readyState < HTMLMediaElement.HAVE_METADATA || video.seeking) return;

  // Extrapolate the FLAC clock between the audio renderer's timeupdate events.
  const now = performance.timeOrigin + performance.now();
  const elapsed = Math.min(0.5, Math.max(0, (now - playback.cueSampledAt) / 1000));
  const target = Math.min(video.duration, playback.cuePosition + elapsed);
  const drift = target - video.currentTime;
  if (video.paused || Math.abs(drift) > 0.12) {
    video.playbackRate = 1;
    video.currentTime = target;
  } else {
    // Correct smaller differences gradually to avoid interrupting the shot.
    video.playbackRate = 1 + Math.max(-0.08, Math.min(0.08, drift / 0.75));
  }
  if (video.paused) video.play().catch(() => {});
}

function updateTransport(progress, playback) {
  const currentPage = storyIndex === null ? currentStory(progress.story) : progress.story.pages[storyIndex];
  const findCue = (cue) => cue.id === playback.cueId;
  const playingCue = playback.cueId ? (currentPage.cues.find(findCue) ?? progress.story.pages.flatMap((story) => story.cues).find(findCue)) : null;
  const position = playingCue ? playback.cuePosition : playback.position;
  const duration = playingCue ? Math.min(playingCue.endSeconds ?? Infinity, playback.cueDuration) : playback.duration;
  const playing = playingCue ? playback.cuePlaying : playback.playing;
  const playLabel = playingCue ? '녹음 정지' : playing ? '일시정지' : '재생';
  const modeIndex = Math.max(0, modes.findIndex((mode) => mode.id === playback.mode));
  document.querySelector('#playback-label').textContent = playingCue ? '연습장 녹음' : '공연곡';
  document.querySelector('#playing-title').textContent = playback.cueTitle ?? playingCue?.title ?? playback.title;
  document.querySelector('#position').textContent = seconds(position);
  document.querySelector('#duration').textContent = seconds(duration);
  playButton.setAttribute('aria-label', playLabel);
  playButton.title = playLabel;
  playButton.dataset.command = playingCue ? 'stopCue' : 'toggle';
  playButton.firstElementChild.textContent = playingCue ? '■' : playing ? 'Ⅱ' : '▶';
  nextButton.disabled = Boolean(playingCue) || !playback.canNext;
  modeButton.textContent = modes[modeIndex].label;
  modeButton.dataset.mode = modes[(modeIndex + 1) % modes.length].id;
  modeButton.disabled = Boolean(playingCue);
  seek.disabled = Boolean(playingCue) || !duration;
  if (!seeking) {
    seek.max = duration || 0;
    seek.value = position || 0;
  }
  if (!settingVolume) volume.value = playback.volume;
  syncVideo(page.querySelector('.cue-video'), playback);
}

function viewSignature(progress, playback) {
  const playingCue = playback.cueId;
  const storyStage = progress.story.step;
  switch (view) {
    case 'stage':
      return [storyStage, progress.notesPerTap, progress.encoreCount, largeNoteAvailable(progress, playback), progress.appearance, currentStory(progress.story), playback.trackId];
    case 'story':
      return [storyIndex, progress.story, progress.tracks, playingCue, playback.cuePlaying || playback.cuePending];
    case 'tracks':
      return [progress.tracks, playback.trackId];
    case 'growth':
      return [progress.notes, progress.notesPerTap, progress.growth, progress.warmUp, Math.ceil(Math.max(0, progress.warmUp.readyAt - Date.now()) / 1000), Math.ceil(Math.max(0, progress.warmUp.activeUntil - Date.now()) / 1000)];
    case 'fans':
      return [progress.notes, progress.fanCount, progress.fans];
    case 'decor':
      return [decorSlot, previewId, progress.appearance, progress.decor, playback.trackId];
    default:
      return [];
  }
}

function render() {
  if (!state?.progress || !state?.playback) return;
  const { progress, playback } = state;
  const error = playback.error || state.saveError;
  if (error && error !== lastError) notify(error);
  lastError = error;
  document.querySelector('#notes').textContent = count(progress.notes);
  document.querySelector('#fans').textContent = count(progress.fanCount);
  document.querySelector('#income').textContent = `5초마다 +${count(progress.notesPerInterval)} 음표`;
  const key = JSON.stringify(viewSignature(progress, playback));
  if (key !== renderKey) {
    renderKey = key;
    const focus = document.activeElement?.dataset;
    const focusKey = page.contains(document.activeElement) ? [focus.command, focus.id, focus.index].join('|') : null;
    const video = page.querySelector('.cue-video');
    const renderers = { stage: stageView, story: storyView, tracks: tracksView, growth: growthView, fans: fansView, decor: decorView };
    page.innerHTML = renderers[view](progress, playback);
    const nextVideo = page.querySelector('.cue-video');
    if (video && nextVideo && video.dataset.path === nextVideo.dataset.path) nextVideo.replaceWith(video);
    const findFocus = (control) => [control.dataset.command, control.dataset.id, control.dataset.index].join('|') === focusKey;
    if (focusKey) Array.from(page.querySelectorAll('[data-command]:not(:disabled)')).find(findFocus)?.focus({ preventScroll: true });
    lastPose = null;
  }
  updateTransport(progress, playback);
}

function notify(message) {
  if (!message) return;
  clearTimeout(toastTimer);
  notice.textContent = message;
  notice.hidden = false;
  toastTimer = setTimeout(() => { notice.hidden = true; }, 3100);
}

function showFan(id) {
  const fan = state?.progress.fans.find((entry) => entry.id === id);
  if (!fan?.level) return;
  fanDialog.innerHTML = `${fan.image ? `<img src="${escapeHtml(art(fan.image))}" alt="${escapeHtml(fan.title)}">` : ''}
    <div class="panel-pad">
      <h2 id="fan-dialog-title">${escapeHtml(fan.title)}의 첫 인사</h2>
      <div class="story-prose">${paragraphs(fan.meeting)}</div>
      <div class="action-row">${button('닫기', 'closeFan', { styling: 'primary' })}</div>
    </div>`;
  if (!fanDialog.open) fanDialog.showModal();
}

async function send(action) {
  try {
    const result = await desktop.action(action);
    if (result?.message) notify(result.message);
    if (!result?.ok) return false;
    if (action.type === 'recruit') {
      state = await desktop.getState();
      render();
      showFan(action.id);
    }
    if (action.type === 'equip' && previewId === action.id) {
      previewId = null;
      render();
    }
    return true;
  } catch {
    notify('요청을 처리하지 못했어요. 다시 시도해 주세요.');
    return false;
  }
}

document.addEventListener('click', async (event) => {
  const control = event.target.closest('button');
  if (!control || control.disabled) return;
  const { view: nextView, command: type, id, index, mode } = control.dataset;
  if (nextView) {
    setView(nextView);
    return;
  }
  if (!type) return;
  switch (type) {
    case 'openStory':
      setView('story');
      return;
    case 'openView':
      setView(id);
      return;
    case 'readStory':
      storyIndex = Number(index);
      main.scrollTop = 0;
      render();
      return;
    case 'storyPerformance': {
      const track = state.progress.tracks.find((item) => item.id === id);
      if (!track?.unlocked && !await send({ type: 'unlock', id })) return;
      if (await send({ type: 'playTrack', id })) setView('stage');
      return;
    }
    case 'decorSlot':
      decorSlot = id;
      previewId = null;
      render();
      return;
    case 'previewDecor':
      previewId = previewId === id ? null : id;
      render();
      return;
    case 'clearPreview':
      previewId = null;
      render();
      return;
    case 'readFan':
      showFan(id);
      return;
    case 'closeFan':
      fanDialog.close();
      return;
    case 'advanceStory':
      storyIndex = null;
      if (await send({ type, index: Number(index) })) main.scrollTop = 0;
      return;
    default:
      await send({
        type, ...(id === undefined ? {} : { id }), ...(mode === undefined ? {} : { mode }),
        ...(index === undefined ? {} : { index: Number(index) }),
      });
  }
});

seek.addEventListener('input', () => {
  seeking = true;
  document.querySelector('#position').textContent = seconds(Number(seek.value));
});
seek.addEventListener('change', async () => {
  await send({ type: 'seek', position: Number(seek.value) });
  seeking = false;
});
volume.addEventListener('input', () => { settingVolume = true; });
volume.addEventListener('change', async () => {
  await send({ type: 'volume', volume: Number(volume.value) });
  settingVolume = false;
});

const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');
const strums = ['down', 'bottom', 'up', 'top'];
function showPose() {
  const moving = state?.playback.playing && !state.playback.cueId && !reducedMotion.matches;
  const pose = moving ? strums[Math.floor(performance.now() / 145) % strums.length] : 'rest';
  if (pose === lastPose) return;
  lastPose = pose;
  for (const image of page.querySelectorAll('[data-performer]')) {
    image.src = `${image.dataset.performer}${pose}.png`;
  }
}

if (desktop) {
  desktop.onState((snapshot) => {
    state = snapshot;
    render();
    showPose();
  });
  desktop.getState().then((snapshot) => {
    if (!state) state = snapshot;
    render();
  }).catch(() => notify('공연 정보를 불러오지 못했어요.'));
  setInterval(showPose, 100);
  setInterval(() => {
    if (view === 'growth' || view === 'stage') render();
  }, 1000);
}
