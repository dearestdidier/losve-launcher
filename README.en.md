<div align="center">

<img src="logo.png" width="112" alt="losve-tab icon">

# losve-tab

**A tablet home screen for the elderly: big, crisp, obvious and simple — without giving up beauty.**

A tablet launcher based on [Aerial](https://github.com/pengchujin/aerial-tv), in both orientations. No ads, no recommendation feed, no remote control — just the apps your family uses every day, a wallpaper, and a quiet aerial screensaver.

[中文](README.md) · **English**

![Platform Android tablet](https://img.shields.io/badge/Platform-Android%20tablet-3ddc84?style=flat-square)
![Both](https://img.shields.io/badge/Orientation-both-2b6cb0?style=flat-square)
![License MIT](https://img.shields.io/badge/License-MIT-555555?style=flat-square)

</div>

## Why this exists

When an older family member uses a tablet, the usual fix is to go into Settings and crank up both the font size and the icon size. It usually backfires:

- App names get cut off — "WeC…", "Setti…" — and nobody can tell which icon is which;
- Bigger and bigger icons with broken spacing mean only a few apps fit on a screen, so you keep swiping pages;
- Forced scaling throws the layout off, leaving ugly gaps and a heavy, cluttered look;
- Recommendations, ads and badges from the stock launcher mix in, so opening one simple app takes several taps.

**losve-tab started from one goal: give the elderly at home a home screen that is bigger, clearer, obvious at a glance, genuinely simple, and still pleasant to look at.** It is not a TV launcher squeezed onto a tablet, and not a brute-force system font scale. The layout itself was redone: tiles large enough to read, full app names, the everyday apps up front, and soft colours with clear contrast. Pick up the tablet and the right app is already in view — no learning curve, no asking someone for help.

## How it works on a tablet

| Action | Result |
|:---:|:---|
| **Tap** an app icon | Opens the app straight away |
| **Long-press** an app icon | Menu: uninstall, rename, add to folder, move |
| Pick **Move** | Enters arrange mode: two large **Done / Cancel** buttons appear at the top and every tile can be dragged |
| Drag in arrange mode, or tap **Done / Cancel** | Dragging only edits a draft, nothing is written; **Done** commits once, **Cancel** or Back discards the whole edit |
| Tap a folder | Opens directly, sharing the same arrange mode and Done / Cancel bar |
| Tap **Personalize** at the top right | Wallpaper, screensaver, layout, weather, performance |
| **Arrange** in Control Center or on the right of Personalize | Opens the in-app native arrange screen — no browser, no URL |

Landscape and portrait, touch targets of 48dp or more, and no focus rings or zoom animations — every interaction is built for a finger, with no remote control required.

In portrait a window at the top shows the wallpaper scaled to fill, cropping its sides slightly and meeting the glass panel's rounded top without a seam; a glass panel below holds three big tiles a row, turned page by page inside the panel. The direction is chosen under Personalize > Screen Direction: auto, landscape or portrait.

## What is kept

- **Aerial screensaver**: Apple TV aerial films, plus your own photos, a clock and local videos.
- **Video wallpaper & wallpaper downloads**: Bing daily image, built-in wallpapers, and photos and videos picked from the tablet in the arrange page.
- **Clock & weather**: on-screen clock and weather, with the city typed into the native arrange page.
- **Native arranging**: an in-app Compose screen for renaming, icons (local files / icon library / borrowed), sorting, folders, hiding, photo and video management, the weather city and diagnostics.
- **Names always visible**: there is no focus state on a touchscreen, so every tile shows its name (up to two lines) without needing a remote to focus it first.
- **Performance switches** (all under Personalize → Performance):
  - Cap video at 1080P / 30fps / SDR (HDR off);
  - Automatically lower the bitrate when playback stutters;
  - Glass blur at High / Low / Off;
  - Reduce animations to cut overdraw.

Tuned for tablets, including Mali-G57-class GPUs: a single glass layer, 1080P SDR video and reduced animation by default.

## What changed from the original

- Turned off the global TV focus navigation: focus rings, focus scaling and D-pad routing are gone, replaced by pure touch tap / long-press.
- Long-press opens the menu; **Move** enters a transactional arrange mode: dragging edits an in-memory draft, **Done** writes the order in one go, **Cancel** or Back rolls the whole edit back. Folders share the same state machine, so an interrupted gesture can no longer leave a half-rearranged Home behind.
- Back is handled in order — overlay, then discard the arrange draft, then scroll to the top. It no longer starts the screensaver by default, and the top row no longer swallows it.
- Fixed cold-start crashes (a corrupt preferences JSON, unregistered receivers throwing on exit) and an asynchronous `apply()` write that could lose the last layout change.
- Removed HDMI inputs, CEC, boot-to-source and other TV-only UI, plus the home guard and ADB keep-alive; D-pad / MENU / SETTINGS key routing is off on tablets.
- Removed the software updater and the QR code; **the arrange page is now fully native and the local web page is gone**: `assets/web/index.html`, the local HTTP server on port 8790, its token and the NanoHTTPD dependency were removed. Photos and videos now come from the system file picker.
- Grouped the performance switches under Personalize; completed the Chinese, English, Russian, Ukrainian and Kazakh translations.

## Install

Copy `losve-tab-v1.0.0-release.apk` to the tablet and tap to install, or run on a computer:

```bash
adb install -r losve-tab-v1.0.0-release.apk
```

If Android asks about "unknown sources", allow that install source in Settings. To make it the default launcher, press Home after installing, pick losve-tab in the chooser and set it as default.

> This release is signed with the Android Debug certificate, which is convenient for sideloading and debugging. For an official release, prepare your own keystore and re-sign the APK.

## Credits

This launcher stands entirely on the shoulders of the original author.

- Thanks to **pengchujin** for open-sourcing [Aerial (aerial-tv)](https://github.com/pengchujin/aerial-tv): a clean, restrained Android TV launcher with real attention to detail. Most of this project — the architecture, aerial screensaver, wallpapers, clock and weather, and web arranging — comes from that work.
- Thanks to everyone who contributed to Aerial, reported device quirks in the issues, and drew the 16:9 tile artwork.
- losve-tab only adapts it for older family members using a tablet. The upstream license and attribution are preserved here.

## License

This project keeps the upstream [Aerial](https://github.com/pengchujin/aerial-tv) MIT License — see [LICENSE](LICENSE).
