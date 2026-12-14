'use strict';

const { app } = require('electron');
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');

const PROXY_MODES = ['direct', 'http', 'https', 'socks5', 'socks4'];

function filePath() {
  return path.join(app.getPath('userData'), 'profiles.json');
}

function readAll() {
  try {
    const data = JSON.parse(fs.readFileSync(filePath(), 'utf8'));
    return Array.isArray(data.profiles) ? data.profiles.map(normalize) : [];
  } catch {
    return [];
  }
}

function writeAll(list) {
  const target = filePath();
  fs.mkdirSync(path.dirname(target), { recursive: true });
  fs.writeFileSync(target, JSON.stringify({ profiles: list }, null, 2), 'utf8');
}

function cleanUrl(value) {
  const raw = String(value || '').trim();
  if (!raw) return 'https://example.com';
  return /^[a-z]+:\/\//i.test(raw) ? raw : 'https://' + raw;
}

function normalize(profile) {
  const p = profile || {};
  const proxy = p.proxy || {};
  const port = Number(proxy.port);
  return {
    id: p.id || crypto.randomUUID(),
    name: String(p.name || 'Profile').trim().slice(0, 40) || 'Profile',
    color: /^#[0-9a-f]{6}$/i.test(String(p.color || '')) ? p.color : '#4f8ef7',
    startUrl: cleanUrl(p.startUrl),
    proxy: {
      mode: PROXY_MODES.includes(proxy.mode) ? proxy.mode : 'direct',
      host: String(proxy.host || '').trim(),
      port: Number.isInteger(port) && port > 0 && port < 65536 ? port : 0,
      username: String(proxy.username || '').trim(),
      password: String(proxy.password || '')
    }
  };
}

function list() {
  return readAll();
}

function get(id) {
  return readAll().find((p) => p.id === id) || null;
}

function save(profile) {
  const clean = normalize(profile);
  const all = readAll();
  const index = all.findIndex((p) => p.id === clean.id);
  if (index >= 0) all[index] = clean;
  else all.push(clean);
  writeAll(all);
  return clean;
}

function remove(id) {
  const all = readAll().filter((p) => p.id !== id);
  writeAll(all);
  return true;
}

module.exports = { list, get, save, remove, normalize, PROXY_MODES };
