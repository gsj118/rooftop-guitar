const api = window.rooftop;
const background = document.querySelector('#background');
const performer = document.querySelector('#performer');
const fern = document.querySelector('#fern');
const cat = document.querySelector('#cat');
const title = document.querySelector('#track-title');
const toggle = document.querySelector('#toggle');
const next = document.querySelector('#next');
const pin = document.querySelector('#pin');
const time = document.querySelector('#time');
const status = document.querySelector('#status');
const poses = ['rest', 'down', 'bottom', 'down', 'rest', 'up', 'top', 'up'];
const reduced = window.matchMedia('(prefers-reduced-motion: reduce)');
let snapshot;
let animationStart = 0;
let assetPrefix = '';

function showImage(img, asset) {
  if (img.dataset.asset === asset) return;
  img.dataset.asset = asset;
  img.src = `../assets/widget/${asset}.png`;
}

function renderPose() {
  if (!snapshot) return;
  const moving = snapshot.playback.playing && !reduced.matches;
  const pose = moving ? poses[Math.floor((performance.now() - animationStart) / 105) % poses.length] : 'rest';
  showImage(performer, `${assetPrefix}-${pose}`);
}

function render(state) {
  if (!state) return;
  const { playback, progress, window: settings } = state;
  if (playback.playing && !snapshot?.playback.playing) animationStart = performance.now();
  snapshot = state;
  const { appearance } = progress;
  const room = { rooftop_venue: 'rooftop-greenhouse', basement_studio: 'basement-studio' }[appearance.venue] ?? 'practice-room';
  const light = appearance.light === 'moonlight' || playback.trackId === 'stars' ? 'night' : 'day';
  showImage(background, `${room}-${light}`);
  const outfit = appearance.outfit === 'moss_cardigan' ? 'moss' : 'default';
  const guitar = appearance.guitar === 'walnut_acoustic' ? 'walnut' : 'default';
  assetPrefix = `performer-${outfit}-${guitar}`;
  fern.hidden = appearance.furniture !== 'potted_fern';
  cat.hidden = appearance.mate !== 'local_cat';
  const playing = playback.cueId ? playback.cuePlaying || playback.cuePending : playback.playing || playback.pending;
  const toggleLabel = playing ? '일시정지' : '재생';
  toggle.setAttribute('aria-label', toggleLabel);
  toggle.title = toggleLabel;
  toggle.firstElementChild.className = playing ? 'pause' : 'play';
  next.disabled = !playback.canNext;
  next.title = playback.canNext ? '다음 곡' : '곡을 한 곡 더 열면 다음 곡을 고를 수 있어요.';
  pin.setAttribute('aria-pressed', String(settings.alwaysOnTop));
  const currentTitle = playback.cueTitle ?? playback.title;
  title.textContent = currentTitle;
  title.title = currentTitle;
  const position = playback.cueId ? playback.cuePosition : playback.position;
  const duration = playback.cueId ? playback.cueDuration : playback.duration;
  time.value = duration ? position / duration : 0;
  status.textContent = playback.error || state.saveError || '';
  status.hidden = !status.textContent;
  renderPose();
}

toggle.addEventListener('click', () => api.action({ type: snapshot?.playback.cueId ? 'toggleCue' : 'toggle' }));
for (const [id, type] of Object.entries({ next: 'next', pin: 'alwaysOnTop', open: 'showNormal' })) {
  document.querySelector(`#${id}`).addEventListener('click', () => api.action({ type }));
}

const room = document.querySelector('.room');
room.addEventListener('pointerdown', (event) => {
  if (event.button !== 0) return;
  room.setPointerCapture(event.pointerId);
  api.drag('start', { x: Math.round(event.screenX), y: Math.round(event.screenY) });
});
room.addEventListener('pointermove', (event) => {
  if (room.hasPointerCapture(event.pointerId)) api.drag('move');
});
room.addEventListener('lostpointercapture', () => api.drag('end'));

setInterval(renderPose, 50);
api.onState(render);
api.getState().then(render);
