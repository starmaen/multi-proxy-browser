# Multi Proxy Browser

A browser with many independent profiles, for Windows and for Android.

- Every profile opens in its own window.
- Every profile has its own cookies, cache and storage.
- Every profile has its own proxy and its own connections.
- No login. No account. No Telegram bot. Nothing to register.

![windows](https://img.shields.io/badge/platform-Windows%2010%2F11-blue)
![android](https://img.shields.io/badge/platform-Android%209%2B-green)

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

## The Android app

The phone needs a different program. It is in the `android/` folder.

- Every profile opens in its own window.
- Every profile runs in its own process, with its own cookies and its own storage.
- Every profile has its own proxy, on that process only.
- No login. No account. No Telegram bot.

Android gives one process one proxy. So the app has 8 windows (slots). You can make up to 8 profiles. Each profile keeps its slot, so its cookies stay with it.

Install it:

1. Open the **Actions** tab and choose **Build Android app**.
2. Click **Run workflow** and wait for the green mark.
3. Open the run and download `multi-proxy-browser-android`.
4. Unzip the file and copy the `.apk` to the phone.
5. On the phone, open the file and allow the install.

Limits of the Android app:

- `SOCKS5` works. `SOCKS4` is not supported on Android; the app sends it as `SOCKS5`.
- Proxy user name and password are sent when the proxy asks for them. If the proxy refuses, use a proxy that checks your IP address instead.
- Android can stop the app when it is in the background. A window keeps its connection only while the phone keeps the app alive.
- The app uses the WebView engine of the phone. It is not Chrome and it does not load Chrome extensions.

## Files

| Path | Purpose |
|---|---|
| `android/` | The Android app (Java, Gradle) |
| `.github/workflows/android.yml` | Build the APK on GitHub |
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
