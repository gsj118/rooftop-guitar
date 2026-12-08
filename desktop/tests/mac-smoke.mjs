import assert from 'node:assert/strict';
import { spawn } from 'node:child_process';
import { mkdtemp } from 'node:fs/promises';
import { createServer } from 'node:net';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { once } from 'node:events';
import { setTimeout as delay } from 'node:timers/promises';

const bundle = process.argv[2];
assert(bundle, 'Pass the macOS .app bundle path.');
const profile = await mkdtemp(join(tmpdir(), 'rooftop-guitar-mac-test-'));
const portProbe = createServer().listen(0, '127.0.0.1');
await once(portProbe, 'listening');
const { port } = portProbe.address();
await new Promise((resolve) => portProbe.close(resolve));

const app = spawn(join(bundle, 'Contents/MacOS/Electron'), [
  '--remote-debugging-address=127.0.0.1',
  `--remote-debugging-port=${port}`,
  '--enable-logging=stderr',
], {
  env: { ...process.env, ROOFTOP_GUITAR_PROFILE: profile },
  stdio: 'inherit',
});
let exit = null;
app.on('exit', (code, signal) => { exit = { code, signal }; });

async function waitFor(check, label, limit = 15000) {
  const deadline = Date.now() + limit;
  let lastError;
  while (Date.now() < deadline) {
    assert.equal(exit, null, `Electron quit while waiting for ${label}.`);
    try {
      const found = await check();
      if (found) return found;
    } catch (error) {
      lastError = error;
    }
    await delay(125);
  }
  throw new Error(`Timed out waiting for ${label}.`, { cause: lastError });
}

async function target(page) {
  return waitFor(async () => {
    const reply = await fetch(`http://127.0.0.1:${port}/json/list`, {
      signal: AbortSignal.timeout(1800),
    });
    const pages = await reply.json();
    return pages.find(({ url }) => url.endsWith(`/src/${page}.html`));
  }, page, 30000);
}

async function evaluate(page, expression) {
  const receiver = await target(page);
  const socket = new WebSocket(receiver.webSocketDebuggerUrl);
  const timeout = setTimeout(() => socket.close(), 7000);
  try {
    const result = await new Promise((resolve, reject) => {
      socket.addEventListener('open', () => socket.send(JSON.stringify({
        id: 1, method: 'Runtime.evaluate', params: {
          expression, awaitPromise: true, returnByValue: true, userGesture: true,
        },
      })), { once: true });
      socket.addEventListener('message', (event) => {
        const message = JSON.parse(event.data);
        if (message.id !== 1) return;
        if (message.error || message.result?.exceptionDetails) {
          reject(new Error(JSON.stringify(message.error ?? message.result.exceptionDetails)));
        } else {
          resolve(message.result.result.value);
        }
      });
      socket.addEventListener('error', () => reject(new Error(`DevTools connection failed for ${page}.`)), { once: true });
      socket.addEventListener('close', () => reject(new Error(`DevTools connection closed for ${page}.`)), { once: true });
    });
    return result;
  } finally {
    clearTimeout(timeout);
    socket.close();
  }
}

const read = (page) => evaluate(page, 'window.rooftop?.getState()');
const click = (page, selector) => evaluate(page, `(() => {
  const button = document.querySelector(${JSON.stringify(selector)});
  if (!button || button.disabled) return false;
  button.click();
  return true;
})()`);

try {
  const initial = await waitFor(async () => {
    const state = await read('normal');
    return state?.playback?.duration > 50 && state;
  }, 'a ready normal window and track');
  assert.equal(initial.window.mode, 'normal');
  assert(await click('normal', '#play-button'), 'The normal play control must be available.');
  const started = await waitFor(async () => {
    const state = await read('normal');
    return state?.playback?.playing && state.playback.position > .2 && state;
  }, 'music playback in the normal window');
  assert(await click('normal', '[data-command="showMini"]'), 'The mini mode control must be available.');
  const mini = await waitFor(async () => {
    const state = await read('mini');
    return state?.window?.mode === 'mini' && state.playback.position > started.playback.position && state;
  }, 'continued playback in the mini window');
  assert.equal(mini.playback.trackId, started.playback.trackId);
  assert.equal(mini.playback.playing, true);
  assert(await click('mini', '#toggle'), 'The mini pause control must be available.');
  await waitFor(async () => {
    const state = await read('mini');
    return state && !state.playback.playing && !state.playback.pending;
  }, 'pause from the mini window');
  assert(await click('mini', '#open'), 'The restore control must be available.');
  await waitFor(async () => {
    const state = await read('normal');
    return state?.window?.mode === 'normal' && !state.playback.playing;
  }, 'return to the normal window');
  console.log('Verified packaged macOS app: normal launch, FLAC playback, transition to mini, pause, and return.');
} finally {
  app.kill();
}
