# Build Report — 我的水印照 / My Watermark Photo 1.0.1

Date: 2026-12-20 (America/New_York)

## Artifact

- File: `MyWatermarkPhoto-1.0.1.apk`
- Size: 3,691,829 bytes
- SHA-256: `e6ba1a2a7151b31e4a7026d0cdca656e7c1624e568b527a522c3df7054e356cc`
- Package: `com.dannycom888.mywatermarkphoto`
- versionCode 2 / versionName 1.0.1 / minSdk 26 / targetSdk 36 / compileSdk 36

## Changes from 1.0.0

- **New icon (user-picked "B")**: white background, camera with rainbow grid "M" above it (MyPictures-style M), watermark bar+lines drawn inside the camera body bottom-left. All glyph elements verified inside the adaptive-icon safe zone: max glyph radius 413.4 px on the 1024 master (circle limit 512), and circle/squircle/rounded-square mask simulations show no cropping. The shipped APK's icon resources were extracted and eyeballed post-build.
- **Settings**: top-right Settings dialog with location mode — Auto (GPS matched to saved places) or Fixed location (always the text set in Settings, e.g. the warehouse address, unaffected by GPS); saved-places management (use/delete) moved into Settings. Time/date/location never clear; only the remark resets on relaunch.
- Address resolution extracted to a pure function (`resolveAddressText`) with unit tests.

## Build & tests

- `gradle test assembleRelease` — BUILD SUCCESSFUL
- 31 unit tests, all passing (GeoTest 17 incl. 5 new resolver tests, LayoutTest 9, DateTimeFmtTest 5)

## Independent verification (post-build, from the APK itself)

- `aapt2 dump badging`: package/version as above; label 我的水印照
- `aapt2 dump permissions`: CAMERA, ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, WRITE_EXTERNAL_STORAGE (maxSdk 28), AndroidX DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION. No INTERNET, no RECORD_AUDIO.
- `apksigner verify --print-certs`: signer SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc` (shared keystore)
- Icon resources extracted from the APK (legacy 192px + adaptive foreground 432px) and visually checked: M above camera, watermark inside camera body, nothing cropped.

## Not yet verified on device

On-device acceptance on the user's Note10+ still pending: install over 1.0.0, icon appearance on launcher, Settings fixed-location flow at the warehouse, camera/watermark/save checks.
