'use strict';

const params = new URLSearchParams(location.search);
const profileId = params.get('pid');

const urlInput = document.getElementById('url');
const badge = document.getElementById('badge');
const host = document.getElementById('host');

let view = null;

function withScheme(value) {
  const raw = String(value || '').trim();
  if (!raw) return '';
  if (/^[a-z][a-z0-9+.-]*:\/\//i.test(raw)) return raw;
  if (/^about:|^file:/i.test(raw)) return raw;
  if (/^[\w-]+(\.[\w-]+)+/.test(raw)) return 'https://' + raw;
  return 'https://www.google.com/search?q=' + encodeURIComponent(raw);
}

function proxyText(profile) {
  const proxy = profile.proxy || {};
  if (!proxy.mode || proxy.mode === 'direct' || !proxy.host) return 'direct';
  return proxy.mode + '://' + proxy.host + ':' + proxy.port;
}

async function start() {
  const profile = await window.mpb.get(profileId);
  if (!profile) {
    host.textContent = 'Profile not found.';
    return;
  }

  document.title = 'Multi Proxy Browser - ' + profile.name;
  badge.textContent = profile.name + ' | ' + proxyText(profile);
  badge.style.borderColor = profile.color;
  badge.style.color = profile.color;

  view = document.createElement('webview');
  view.setAttribute('partition', 'persist:profile-' + profile.id);
  view.setAttribute('allowpopups', '');
  view.setAttribute('src', profile.startUrl);
  host.append(view);

  view.addEventListener('did-navigate', (event) => {
    urlInput.value = event.url;
  });
  view.addEventListener('did-navigate-in-page', (event) => {
    if (event.isMainFrame) urlInput.value = event.url;
  });

  document.getElementById('back').onclick = () => view.canGoBack() && view.goBack();
  document.getElementById('forward').onclick = () => view.canGoForward() && view.goForward();
  document.getElementById('reload').onclick = () => view.reload();
  document.getElementById('go').onclick = () => view.loadURL(withScheme(urlInput.value));
  document.getElementById('ip').onclick = () => view.loadURL('https://api.ipify.org/?format=json');

  urlInput.addEventListener('keydown', (event) => {
    if (event.key === 'Enter') view.loadURL(withScheme(urlInput.value));
  });
}

start();
