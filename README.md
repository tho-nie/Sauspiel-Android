# Sauspiel

An unofficial Android WebView wrapper for <https://www.sauspiel.de/schafkopf/spielen>.
The installed app loads Sauspiel's live website and requires internet access.
The launcher icon uses the [site favicon](https://www.sauspiel.de/images/redesign/sauspiel/favicon.ico).
Its only Android permission is `INTERNET`.

## Install

[**Download Sauspiel.apk for Android 8.0 or newer**](https://github.com/thomas-niederreiner/Sauspiel-Android/releases/latest/download/Sauspiel.apk)

Open the downloaded APK in Files, allow installation from that source if prompted,
and tap **Install** or **Update**. You can
disable that permission afterward. Keep Android System WebView up to date.

Version 1.2 updates the previous wrapper in place. In landscape, the page uses
the full display width around the camera cutout on Android 9 and newer. The
physical camera opening can cover part of the page. Portrait keeps its safe
spacing. Swipe from the top or bottom edge to temporarily show Android's
status and navigation bars.

Sign in on the Sauspiel page with your player name and password. The WebView
uses its own cookies, separate from your browser. The site's stay-signed-in
option controls persistent sign-in. External links open in other apps, and
third-party cookies are disabled, so Facebook sign-in may not work.

## Build on Linux

Install a JDK (17 or newer), `zip`, `openssl`, Android SDK Platform 35 and
Android SDK Build-Tools 35.0.0. Point `ANDROID_HOME` to the SDK, then run:

```sh
./build.sh
```

The script compiles, aligns, signs and verifies `dist/Sauspiel.apk`. The first
build creates a personal signing key and password under
`${XDG_DATA_HOME:-$HOME/.local/share}/schafkopf-wrapper/`. Keep that directory
private and back it up securely. Updates require the same key and a higher
`versionCode` in `AndroidManifest.xml`.
