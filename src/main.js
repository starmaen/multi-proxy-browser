'use strict';

const { app, BrowserWindow, ipcMain, session } = require('electron');
const path = require('node:path');
const profiles = require('./profiles');

const sessionsByProfile = new Map();
const windowsByProfile = new Map();
let managerWindow = null;

function partitionOf(id) {
  return 'persist:profile-' + id;
}

function proxyConfig(profile) {
  const proxy = profile.proxy || {};
  if (!proxy.mode || proxy.mode === 'direct' || !proxy.host || !proxy.port) {
    return { mode: 'direct' };
  }
  return {
    mode: 'fixed_servers',
    proxyRules: proxy.mode + '://' + proxy.host + ':' + proxy.port
  };
}

function sessionFor(profile) {
  let ses = sessionsByProfile.get(profile.id);
  if (!ses) {
    ses = session.fromPartition(partitionOf(profile.id), { cache: true });
    sessionsByProfile.set(profile.id, ses);
  }
  return ses;
}

async function prepareSession(profile) {
  const ses = sessionFor(profile);
  await ses.setProxy(proxyConfig(profile));
  try {
    await ses.closeAllConnections();
  } catch {
    // Older Electron builds do not have this call.
  }
  return ses;
}

function createManager() {
  if (managerWindow && !managerWindow.isDestroyed()) {
    managerWindow.show();
    managerWindow.focus();
    return;
  }
  managerWindow = new BrowserWindow({
    width: 960,
    height: 720,
    minWidth: 720,
    minHeight: 560,
    title: 'Multi Proxy Browser',
    backgroundColor: '#0e1320',
    autoHideMenuBar: true,
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false
    }
  });
  managerWindow.loadFile(path.join(__dirname, 'ui', 'manager.html'));
  managerWindow.on('closed', () => {
    managerWindow = null;
  });
}

async function openProfile(id) {
  const profile = profiles.get(id);
  if (!profile) return { ok: false, error: 'Profile not found.' };

  const existing = windowsByProfile.get(id);
  if (existing && !existing.isDestroyed()) {
    existing.show();
    existing.focus();
    return { ok: true, reused: true };
  }

  await prepareSession(profile);

  const win = new BrowserWindow({
    width: 1240,
    height: 820,
    minWidth: 640,
    minHeight: 420,
    title: 'Multi Proxy Browser - ' + profile.name,
    backgroundColor: '#0e1320',
    autoHideMenuBar: true,
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      webviewTag: true,
      partition: partitionOf(id)
    }
  });

  win.loadFile(path.join(__dirname, 'ui', 'browser.html'), { query: { pid: id } });
  windowsByProfile.set(id, win);
  win.on('closed', () => {
    windowsByProfile.delete(id);
  });
  return { ok: true };
}

ipcMain.handle('profiles:list', () => profiles.list());
ipcMain.handle('profiles:get', (_event, id) => profiles.get(id));

ipcMain.handle('profiles:save', async (_event, data) => {
  const saved = profiles.save(data);
  const win = windowsByProfile.get(saved.id);
  if (win && !win.isDestroyed()) await prepareSession(saved);
  return saved;
});

ipcMain.handle('profiles:delete', (_event, id) => {
  const win = windowsByProfile.get(id);
  if (win && !win.isDestroyed()) win.close();
  windowsByProfile.delete(id);
  const ses = sessionsByProfile.get(id);
  sessionsByProfile.delete(id);
  if (ses) {
    try {
      ses.clearStorageData();
    } catch {
      // Ignore clear errors on close.
    }
  }
  return profiles.remove(id);
});

ipcMain.handle('profiles:open', (_event, id) => openProfile(id));

// Proxy login: send the stored user name and password for this profile only.
app.on('login', (event, webContents, details, authInfo, callback) => {
  const ses = webContents && webContents.session;
  for (const [id, profileSession] of sessionsByProfile.entries()) {
    if (profileSession !== ses) continue;
    const profile = profiles.get(id);
    if (profile && profile.proxy.username) {
      event.preventDefault();
      callback(profile.proxy.username, profile.proxy.password);
      return;
    }
  }
});

// Keep pop-ups inside the same window, so the profile proxy always applies.
app.on('web-contents-created', (_event, contents) => {
  if (contents.getType() !== 'webview') return;
  contents.setWindowOpenHandler(({ url }) => {
    contents.loadURL(url);
    return { action: 'deny' };
  });
});

app.whenReady().then(() => {
  createManager();
  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) createManager();
  });
});

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') app.quit();
});
