# Build Report — 我的水印照 / My Watermark Photo 1.0.4

Date: 2026-12-20 (America/New_York)

## Artifact

- File: `MyWatermarkPhoto-1.0.4.apk`
- Size: 3,982,693 bytes
- SHA-256: `7252626a6da3be4aaf61199f74d36258be15218f09287ca18e23ed7393f5f1dc`
- Package: `com.dannycom888.mywatermarkphoto`
- versionCode 5 / versionName 1.0.4 / minSdk 26 / targetSdk 36 / compileSdk 36

## Changes from 1.0.3 (all user-directed, sizes picked from rendered previews on his own photo)

- **All watermark fonts enlarged ~40%**: time 0.066→0.092 of image width, body 0.0305→0.043; yellow bar 0.0042→0.0058; address wrap width 0.58→0.68 so the warehouse address breaks into two balanced lines instead of orphaning the ZIP.
- **Remark line enlarged further**: new `REMARK_SIZE_FRAC = 0.064` (~50% over body). Layout now carries per-line font sizes; the bar spans to the remark's bottom.
- **WeChat info in About** (same pattern as his other apps): "微信：danny441882（点按复制）" tap-to-copy with toast, plus his WeChat QR code image (`res/drawable-nodpi/wechat_qr.png`, the same verified 880×880 crop used in My Notepad) with scan hint. Bilingual.

## Build & tests

- `gradle test assembleRelease` — BUILD SUCCESSFUL
- 32 unit tests, all passing

## Independent verification (post-build, from the APK itself)

- `aapt2 dump badging`: versionCode 5 / 1.0.4
- Permissions: no INTERNET; same set as before
- `apksigner verify`: signer SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`
- QR drawable present in APK (294,478-byte PNG resource)

## Not yet verified on device

User to confirm: larger fonts on a fresh photo, remark prominence, About WeChat line copy + QR display.
