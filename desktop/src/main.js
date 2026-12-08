const { app, BrowserWindow, ipcMain, Menu, screen } = require('electron');
const { once } = require('node:events');
const fs = require('node:fs');
const path = require('node:path');
const progression = require('./progression');
const { Playback } = require('./playback');
const { miniShape, miniSize: MINI } = require('./mini-shape');

const isMac = process.platform === 'darwin';
if (process.platform === 'win32') {
  // DirectComposition can obscure the desktop behind the mini window on Windows.
  app.commandLine.appendSwitch('disable-direct-composition');
  app.setAppUserModelId('studio.rooftop.guitar.desktop');
}

const TITLE = '옥상 기타방';
const GAME_ACTIONS = new Set([
  'tap', 'upgrade', 'warmUp', 'recruit', 'upgradeFan', 'unlock', 'equip', 'advanceStory', 'claimEncore', 'claimLargeNote',
]);
const profile = process.env.ROOFTOP_GUITAR_PROFILE;
app.setPath('userData', profile && path.isAbsolute(profile) ? profile : path.join(app.getPath('appData'), 'RooftopGuitarDesktop'));
app.setName(TITLE);

const savePath = path.join(app.getPath('userData'), 'studio.json');
const windows = {};
let mediaWindow;
let mediaReady = false;
let mode;
let alwaysOnTop;
let miniPosition;
let progress;
let playback;
let quitting = false;
let lastSave;
let saveError = '';
let saveTimer;
let switching = 0;
let drag;

function readSave() {
  try {
    return JSON.parse(fs.readFileSync(savePath, 'utf8')) ?? {};
  } catch (error) {
    if (error.code !== 'ENOENT') {
      console.error(error);
      try {
        fs.copyFileSync(savePath, `${savePath}.backup-${Date.now()}`);
      } catch (backupError) {
        console.error(backupError);
        saveError = 'PC 저장을 읽지 못했어요. 저장 파일을 확인해 주세요.';
      }
    }
    return {};
  }
}

function save() {
  if (saveTimer) clearTimeout(saveTimer);
  saveTimer = null;
  const data = JSON.stringify({ version: 1, progress, playback: playback.saved(), window: { mode, alwaysOnTop, miniPosition } });
  if (data === lastSave) return;
  try {
    fs.writeFileSync(`${savePath}.tmp`, data, { encoding: 'utf8', flush: true });
    fs.renameSync(`${savePath}.tmp`, savePath);
    lastSave = data;
    saveError = '';
  } catch (error) {
    console.error(error);
    saveError = 'PC에 저장하지 못했어요. 저장 공간과 폴더 권한을 확인해 주세요.';
  }
}

function snapshot() {
  return {
    progress: progression.view(progress), playback: playback.view(),
    window: { mode, alwaysOnTop }, saveError,
  };
}

function publish(saveNow = false) {
  if (quitting) return;
  if (saveNow) save();
  else saveTimer ??= setTimeout(() => { save(); }, 2000);
  const state = snapshot();
  for (const window of Object.values(windows)) {
    if (!window.isDestroyed() && window.isVisible()) window.webContents.send('ui:update', state);
  }
  refreshMiniShape(state);
}

function refreshMiniShape(state) {
  const window = windows.mini;
  // macOS keeps the transparent mini window interactive within its rectangular bounds.
  if (!window || isMac) return;
  const { appearance } = state.progress;
  const status = Boolean(state.playback.error || state.saveError);
  const key = JSON.stringify([appearance, state.playback.trackId === 'stars', status]);
  if (window.shapeKey === key) return;
  window.setShape(miniShape(appearance, state.playback.trackId, status));
  window.shapeKey = key;
}

function miniBounds() {
  const placed = Number.isInteger(miniPosition?.x) && Number.isInteger(miniPosition?.y);
  const work = (placed ? screen.getDisplayMatching({ ...miniPosition, ...MINI }) : screen.getPrimaryDisplay()).workArea;
  const limitX = Math.max(work.x, work.x + work.width - MINI.width);
  const limitY = Math.max(work.y, work.y + work.height - MINI.height);
  const x = placed ? Math.min(limitX, Math.max(work.x, miniPosition.x)) : Math.max(work.x, limitX - 20);
  const y = placed ? Math.min(limitY, Math.max(work.y, miniPosition.y)) : Math.max(work.y, limitY - 16);
  return { x, y, ...MINI };
}

function localWindow(options, preload) {
  const window = new BrowserWindow({
    show: false, title: TITLE, autoHideMenuBar: true, ...options,
    webPreferences: {
      preload: path.join(__dirname, preload), contextIsolation: true, sandbox: true,
      backgroundThrottling: false, navigateOnDragDrop: false,
    },
  });
  window.webContents.setWindowOpenHandler(() => ({ action: 'deny' }));
  window.webContents.on('will-navigate', (event) => event.preventDefault());
  return window;
}

function createWindow(kind) {
  const mini = kind === 'mini';
  const icon = isMac ? {} : { icon: path.join(__dirname, '../assets/widget/app-icon.ico') };
  const window = localWindow(mini ? {
    ...miniBounds(), useContentSize: true, frame: false, transparent: true, backgroundColor: '#00000000', resizable: false,
    maximizable: false, fullscreenable: false, hasShadow: false, thickFrame: false, roundedCorners: false,
    title: `${TITLE} · 미니`, ...icon,
  } : {
    width: 1140, height: 800, minWidth: 720, minHeight: 580,
    backgroundColor: '#201c23', ...icon,
  }, 'preload.js');
  if (mini) {
    window.on('moved', () => {
      if (quitting || drag) return;
      const [x, y] = window.getPosition();
      miniPosition = { x, y };
      publish(true);
    });
  }
  window.on('close', (event) => {
    if (quitting) return;
    event.preventDefault();
    app.quit();
  });
  window.ready = Promise.all([
    once(window, 'ready-to-show'),
    window.loadFile(path.join(__dirname, `${kind}.html`)),
  ]);
  return window;
}

async function showWindow(kind) {
  const request = ++switching;
  const window = windows[kind] ??= createWindow(kind);
  await window.ready;
  if (request !== switching || quitting) return;
  mode = kind;
  if (kind === 'mini') {
    refreshMiniShape(snapshot());
    window.setAlwaysOnTop(alwaysOnTop, 'pop-up-menu');
  }
  window.show();
  if (kind === 'mini') {
    windows.normal?.hide();
  } else if (windows.mini) {
    windows.mini.destroy();
    delete windows.mini;
  }
  publish(true);
}

function fromUi(event) {
  return Object.values(windows).some((window) => window.webContents === event.sender);
}

function wireHandlers() {
  ipcMain.handle('ui:state', (event) => (fromUi(event) ? snapshot() : null));
  ipcMain.handle('ui:action', async (event, action) => {
    if (!fromUi(event) || !action || typeof action.type !== 'string') return { ok: false };
    if (action.type === 'showMini' || action.type === 'showNormal') {
      await showWindow(action.type === 'showMini' ? 'mini' : 'normal');
      return { ok: true };
    }
    if (action.type === 'alwaysOnTop') {
      const enabled = typeof action.enabled === 'boolean' ? action.enabled : !alwaysOnTop;
      if (enabled === alwaysOnTop) return { ok: true };
      alwaysOnTop = enabled;
      windows.mini?.setAlwaysOnTop(alwaysOnTop, 'pop-up-menu');
      publish(true);
      return { ok: true };
    }
    if (action.type === 'quit') {
      setImmediate(() => app.quit());
      return { ok: true };
    }
    const result = GAME_ACTIONS.has(action.type) ? progression.apply(progress, action) : playback.command(action);
    if (!result) return { ok: false };
    publish(true);
    return result;
  });
  ipcMain.on('media:update', (event, data) => {
    if (event.sender === mediaWindow.webContents) playback.onMedia(data);
  });
  ipcMain.on('ui:drag-mini', (event, phase, point) => {
    const window = windows.mini;
    if (!window || event.sender !== window.webContents || mode !== 'mini') return;
    if (phase === 'start' && Number.isInteger(point?.x) && Number.isInteger(point?.y)) {
      const [x, y] = window.getPosition();
      drag = { offsetX: point.x - x, offsetY: point.y - y };
      return;
    }
    if (!drag) return;
    if (phase === 'move') {
      const cursor = screen.getCursorScreenPoint();
      window.setPosition(cursor.x - drag.offsetX, cursor.y - drag.offsetY);
    } else if (phase === 'end') {
      drag = null;
      const [x, y] = window.getPosition();
      miniPosition = { x, y };
      const bounds = miniBounds();
      window.setPosition(bounds.x, bounds.y);
      miniPosition = { x: bounds.x, y: bounds.y };
      publish(true);
    }
  });
}

async function launch() {
  fs.mkdirSync(app.getPath('userData'), { recursive: true });
  Menu.setApplicationMenu(isMac ? Menu.buildFromTemplate([
    { role: 'appMenu' }, { role: 'windowMenu' },
  ]) : null);
  const saved = readSave();
  mode = process.argv.includes('--mini') || saved.window?.mode === 'mini' ? 'mini' : 'normal';
  alwaysOnTop = saved.window?.alwaysOnTop !== false;
  miniPosition = saved.window?.miniPosition;
  progress = progression.createProgress(saved.progress);
  progression.apply(progress, { type: 'tick' });
  playback = new Playback(saved.playback, {
    available: () => progression.view(progress).tracks.filter((track) => track.unlocked),
    story: () => progression.view(progress).story,
    apply: (action) => progression.apply(progress, action),
    send: (action) => { if (mediaReady) mediaWindow.webContents.send('media:command', action); },
    update: publish,
  });
  wireHandlers();
  mediaWindow = localWindow({ skipTaskbar: true, focusable: false }, 'media-preload.js');
  await mediaWindow.loadFile(path.join(__dirname, 'media.html'));
  mediaReady = true;
  playback.load();
  await showWindow(mode);
  setInterval(() => {
    const before = JSON.stringify(progress);
    progression.apply(progress, { type: 'tick' });
    if (before !== JSON.stringify(progress)) publish();
  }, 1000).unref();
  screen.on('display-metrics-changed', () => windows.mini?.setBounds(miniBounds()));
  screen.on('display-removed', () => windows.mini?.setBounds(miniBounds()));
}

if (!app.requestSingleInstanceLock()) {
  app.quit();
} else {
  app.on('second-instance', (_event, args) => {
    if (playback) void showWindow(args.includes('--mini') ? 'mini' : mode);
  });
  app.on('activate', () => {
    if (isMac && playback) void showWindow(mode);
  });
  app.on('before-quit', () => {
    quitting = true;
    if (playback) save();
  });
  app.whenReady().then(launch).catch((error) => {
    console.error(error);
    app.quit();
  });
}
