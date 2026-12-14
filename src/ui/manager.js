'use strict';

const el = (id) => document.getElementById(id);
const listNode = el('list');
const emptyNode = el('empty');
const modal = el('modal');
const form = el('form');
const errorNode = el('error');

function proxyLabel(profile) {
  const proxy = profile.proxy || {};
  if (!proxy.mode || proxy.mode === 'direct' || !proxy.host) return 'Direct connection';
  return proxy.mode.toUpperCase() + ' ' + proxy.host + ':' + proxy.port;
}

function openForm(profile) {
  el('formTitle').textContent = profile ? 'Edit profile' : 'New profile';
  el('id').value = profile ? profile.id : '';
  el('name').value = profile ? profile.name : 'Profile ' + ((listNode.children.length || 0) + 1);
  el('color').value = profile ? profile.color : '#4f8ef7';
  el('startUrl').value = profile ? profile.startUrl : 'https://example.com';
  const proxy = (profile && profile.proxy) || {};
  el('mode').value = proxy.mode || 'direct';
  el('host').value = proxy.host || '';
  el('port').value = proxy.port || '';
  el('username').value = proxy.username || '';
  el('password').value = proxy.password || '';
  errorNode.hidden = true;
  modal.hidden = false;
  el('name').focus();
  el('name').select();
}

function closeForm() {
  modal.hidden = true;
}

async function render() {
  const profiles = await window.mpb.list();
  listNode.textContent = '';
  emptyNode.hidden = profiles.length > 0;

  for (const profile of profiles) {
    const card = document.createElement('article');
    card.className = 'profile';

    const head = document.createElement('div');
    head.className = 'head';
    const dot = document.createElement('span');
    dot.className = 'dot';
    dot.style.background = profile.color;
    const title = document.createElement('h3');
    title.textContent = profile.name;
    head.append(dot, title);

    const meta = document.createElement('div');
    meta.className = 'meta';
    meta.textContent = proxyLabel(profile);

    const buttons = document.createElement('div');
    buttons.className = 'buttons';

    const openBtn = document.createElement('button');
    openBtn.className = 'primary';
    openBtn.textContent = 'Open';
    openBtn.onclick = () => window.mpb.open(profile.id);

    const editBtn = document.createElement('button');
    editBtn.textContent = 'Edit';
    editBtn.onclick = () => openForm(profile);

    const delBtn = document.createElement('button');
    delBtn.className = 'danger';
    delBtn.textContent = 'Delete';
    delBtn.onclick = async () => {
      await window.mpb.remove(profile.id);
      render();
    };

    buttons.append(openBtn, editBtn, delBtn);
    card.append(head, meta, buttons);
    listNode.append(card);
  }
}

form.addEventListener('submit', async (event) => {
  event.preventDefault();
  const mode = el('mode').value;
  const host = el('host').value.trim();
  const port = Number(el('port').value);

  if (mode !== 'direct') {
    if (!host) {
      errorNode.textContent = 'Add the proxy host.';
      errorNode.hidden = false;
      return;
    }
    if (!Number.isInteger(port) || port < 1 || port > 65535) {
      errorNode.textContent = 'Add a proxy port between 1 and 65535.';
      errorNode.hidden = false;
      return;
    }
  }

  await window.mpb.save({
    id: el('id').value || undefined,
    name: el('name').value,
    color: el('color').value,
    startUrl: el('startUrl').value,
    proxy: {
      mode,
      host,
      port,
      username: el('username').value,
      password: el('password').value
    }
  });

  closeForm();
  render();
});

el('newProfile').onclick = () => openForm(null);
el('cancel').onclick = closeForm;
modal.addEventListener('click', (event) => {
  if (event.target === modal) closeForm();
});

render();
