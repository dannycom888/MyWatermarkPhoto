# Build Report — 我的水印照 / My Watermark Photo 1.0.5

Date: 2026-12-20 (America/New_York)

## Artifact

- File: `MyWatermarkPhoto-1.0.5.apk`
- Size: 3,982,693 bytes
- SHA-256: `10e79f688867966b98aac1961ba4c2d19c02c8f69d69e4db562f59e75f5074fa`
- Package: `com.dannycom888.mywatermarkphoto`
- versionCode 6 / versionName 1.0.5 / minSdk 26 / targetSdk 36 / compileSdk 36

## Change from 1.0.4 (found in a proactive audit after 1.0.4 shipped)

- **Long remarks now wrap instead of running off the right edge.** The remark
  line was placed as a single unwrapped line at the enlarged remark size
  (0.064 of image width). A remark longer than roughly 14 CJK glyphs or
  ~24 Latin characters (e.g. "GOFO 12月20日出货三箱 已交司机签收") overflowed
  the right margin and its tail was silently clipped in the burned-in photo —
  an archival-accuracy risk for warehouse records. `WatermarkLayout` now
  wraps the remark to the right margin with the same `wrapText` used for the
  address; short remarks (GOFO/UPS/USPS) render exactly as before. The yellow
  bar extends with the wrapped lines and the block stays bottom-anchored.
- Two new unit tests pin the behavior (spaced remark wraps within the right
  margin and stays last; long CJK remark wraps by character).
- **Opaque input fields + preview above the panel** (user report 2026-12-20
  21:06 EST, screenshot): the remark input was translucent white (alpha 60)
  and the live watermark preview rendered full-screen behind the bottom
  panel, so watermark text showed through the input and the typed remark
  was unreadable. Address and remark fields (camera and review screens)
  now use a solid dark background (`Color.rgb(42,42,42)`, white text,
  lighter hint); the bottom panel background deepened to alpha 225; the
  watermark overlay view now takes a bottom margin equal to the panel
  height (layout-change listener), so the preview watermark sits fully
  above the panel. Mock preview approved by the user before building
  (`ui-opaque-preview.jpg`, rendered on his screenshot at phone size).

## Carried over from 1.0.3/1.0.4 (re-verified in code 2026-12-20)

- Stale cached GPS (>2 min) ignored (`Geo.isFreshFix` / `MAX_CACHED_FIX_AGE_MS`).
- EXIF GPS and saved-place anchoring use the shutter-time fix (`captureFix`).
- Location text cannot be saved blank (camera/review editors and Settings
  fixed-location validation).
- 1.0.4 fonts (+40%, remark +50% over body) and About WeChat ID + QR unchanged.

## Build & tests

- `gradle test assembleRelease` — BUILD SUCCESSFUL
- 34 unit tests, all passing (32 previous + 2 new remark-wrap tests). First
  run failed the 2 new tests because the test remarks were too short to wrap
  under the fake measurer (0.5×size per char); test strings lengthened, code
  unchanged, rerun green.

## Independent verification (post-build, from the APK itself)

- `aapt2 dump badging`: versionCode 6 / 1.0.5, minSdk 26 / targetSdk 36
- Permissions: CAMERA, ACCESS_FINE/COARSE_LOCATION, WRITE_EXTERNAL_STORAGE
  (maxSdk 28); no INTERNET
- `apksigner verify`: signer SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`
- Preview rendered on the user's own 00:40 photo (same layout fractions):
  1.0.4 clips the long remark's tail at the right edge; candidate wraps it
  fully inside. Saved at `~/workspace/proactivity/watermark-105/remark-wrap-compare.jpg`.

## Not yet verified on device

User to confirm after publishing: typed remark readable in the opaque input,
watermark preview fully above the panel, long remark wraps fully inside the
photo, short remark unchanged, warehouse test shot (fixed location, blank
remark on relaunch, About WeChat copy + QR).
