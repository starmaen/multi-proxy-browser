'use strict';

const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('mpb', {
  list: () => ipcRenderer.invoke('profiles:list'),
  get: (id) => ipcRenderer.invoke('profiles:get', id),
  save: (profile) => ipcRenderer.invoke('profiles:save', profile),
  remove: (id) => ipcRenderer.invoke('profiles:delete', id),
  open: (id) => ipcRenderer.invoke('profiles:open', id)
});
