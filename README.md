# Multi Proxy Browser

A browser for Windows with many independent profiles.

- Every profile opens in its own window.
- Every profile has its own cookies, cache and storage.
- Every profile has its own proxy and its own connections.
- No login. No account. No Telegram bot. Nothing to register.

## How it works

Each profile uses a separate Electron session (`persist:profile-<id>`). The proxy is set on that session only. So profile A and profile B never share cookies, and they can use different proxies at the same time.

Supported proxy types: `direct`, `http`, `https`, `socks5`, `socks4`. Proxy user name and password are supported.

## Use it

1. Open the manager window.
2. Click **New profile**.
3. Type a name, a start page, and the proxy host and port.
4. Click **Save**, then **Open**.

A new browser window opens. Click **My IP** to see the address that this window uses.

Profiles are saved in `%APPDATA%/Multi Proxy Browser/profiles.json`.

## Run from the code

```bash
npm install
npm start
```

## Build the Windows installer

On Windows:

```bash
npm install
npm run dist
```

The installer is written to `dist/`.

On Linux or macOS, use GitHub Actions instead: open the **Actions** tab, choose **Build Windows app**, click **Run workflow**, then download `multi-proxy-browser-windows` from the run.

## Files

| Path | Purpose |
|---|---|
| `src/main.js` | App start, one session and one proxy per profile |
| `src/profiles.js` | Save and load profiles |
| `src/preload.js` | Safe bridge between the windows and the app |
| `src/ui/manager.html` | Profile list and profile form |
| `src/ui/browser.html` | Browser window: toolbar and page view |
| `.github/workflows/build.yml` | Build the Windows installer on GitHub |

## Limits

- Proxy settings apply to the whole profile session. A page cannot switch the proxy.
- The app uses the Chromium engine that comes with Electron. It is not Chrome and it does not load Chrome extensions.
- The app does not include a proxy service. You supply the proxy servers.

## License

MIT
