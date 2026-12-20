# Build Report — 我的水印照 / My Watermark Photo 1.0.2

Date: 2026-12-20 (America/New_York)

## Artifact

- File: `MyWatermarkPhoto-1.0.2.apk`
- Size: 3,692,644 bytes
- SHA-256: `63f6dbe8b27b3b095c6d2f608e948ea1d0451fc056f7eed0ad3696d22b87205e`
- Package: `com.dannycom888.mywatermarkphoto`
- versionCode 3 / versionName 1.0.2 / minSdk 26 / targetSdk 36 / compileSdk 36

## Changes from 1.0.1

- **Bolder camera border in the icon** (user: 「加粗相机边框」, then 「再粗一点」, picked the bolder of two previews): camera outline 44 px on the 1024 master (was ~14 in 1.0.1), lens ring and flash dot outlines thickened to match. Rainbow M and in-camera watermark unchanged. Safe-zone check unchanged: max glyph radius 413.4 px (circle limit 512); mask simulations clean; shipped icon resource extracted from the APK and eyeballed.
- No code changes besides the version bump and icon resources.

## Build & tests

- `gradle test assembleRelease` — BUILD SUCCESSFUL
- 31 unit tests, all passing

## Independent verification (post-build, from the APK itself)

- `aapt2 dump badging`: versionCode 3 / 1.0.2
- Permissions: no INTERNET (count 0); same set as 1.0.1
- `apksigner verify`: signer SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`
- Legacy 192px icon extracted from APK: bold-border icon confirmed

## Not yet verified on device

On-device acceptance on the user's Note10+ still pending (icon on launcher, Settings fixed-location flow, camera/watermark/save).
