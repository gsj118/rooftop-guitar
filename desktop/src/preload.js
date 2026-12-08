const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('rooftop', {
  getState: () => ipcRenderer.invoke('ui:state'),
  action: (action) => ipcRenderer.invoke('ui:action', action),
  drag: (phase, point) => ipcRenderer.send('ui:drag-mini', phase, point),
  onState(callback) {
    const listener = (_event, state) => callback(state);
    ipcRenderer.on('ui:update', listener);
    return () => ipcRenderer.removeListener('ui:update', listener);
  },
});
