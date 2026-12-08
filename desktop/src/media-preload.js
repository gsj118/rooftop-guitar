const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('media', {
  update: (data) => ipcRenderer.send('media:update', data),
  onCommand: (callback) => ipcRenderer.on('media:command', (_event, command) => callback(command)),
});
