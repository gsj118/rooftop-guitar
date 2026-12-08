let current;

function report(entry, event, error) {
  if (entry !== current) return;
  const { audio, token } = entry;
  window.media.update({
    token, event, error,
    position: audio.currentTime,
    sampledAt: performance.timeOrigin + performance.now(),
    duration: Number.isFinite(audio.duration) ? audio.duration : 0,
    playing: !audio.paused && !audio.ended && audio.readyState >= HTMLMediaElement.HAVE_FUTURE_DATA,
  });
}

function setPlaying(entry, playing) {
  entry.wantsPlayback = playing;
  if (playing) {
    entry.audio.play().catch((error) => {
      if (error.name !== 'AbortError' && entry.wantsPlayback) report(entry, 'error', error.name);
    });
  } else {
    entry.audio.pause();
    report(entry, 'pause');
  }
}

function load(command) {
  const previous = current;
  const audio = document.createElement('audio');
  const entry = { audio, token: command.token, initialPosition: command.position, wantsPlayback: command.playing };
  current = entry;
  if (previous) {
    previous.audio.pause();
    previous.audio.removeAttribute('src');
    previous.audio.load();
  }
  audio.preload = 'auto';
  audio.volume = command.volume;
  audio.addEventListener('loadedmetadata', () => {
    audio.currentTime = Math.min(entry.initialPosition, Math.max(0, audio.duration - 0.05));
    report(entry, 'loadedmetadata');
    if (entry.wantsPlayback) setPlaying(entry, true);
  }, { once: true });
  for (const event of ['timeupdate', 'playing', 'pause', 'waiting', 'seeked', 'ended']) {
    audio.addEventListener(event, () => report(entry, event));
  }
  audio.addEventListener('error', () => report(entry, 'error', audio.error?.code));
  audio.src = `../assets/${command.file}`;
  audio.load();
}

window.media.onCommand((command) => {
  if (command.type === 'load') {
    load(command);
    return;
  }
  if (current?.token !== command.token) return;
  const { audio } = current;
  if (command.type === 'playing') {
    if (audio.readyState >= HTMLMediaElement.HAVE_METADATA) setPlaying(current, command.playing);
    else current.wantsPlayback = command.playing;
  } else if (command.type === 'seek') {
    if (audio.readyState >= HTMLMediaElement.HAVE_METADATA) audio.currentTime = command.position;
    else current.initialPosition = command.position;
  } else if (command.type === 'volume') {
    audio.volume = command.volume;
  }
});
