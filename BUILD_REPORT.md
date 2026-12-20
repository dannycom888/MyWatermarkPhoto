# Build Report — 我的水印照 / My Watermark Photo 1.0.0

Date: 2026-12-19 (America/New_York)

## Artifact

- File: `MyWatermarkPhoto-1.0.0.apk`
- Size: 3,680,871 bytes
- SHA-256: `44efb210d9907d1adda67709ec1a94a7e067dbe97d4ed063dbb4cd8a32786349`
- Package: `com.dannycom888.mywatermarkphoto`
- versionCode 1 / versionName 1.0.0 / minSdk 26 / targetSdk 36 / compileSdk 36

## Build

- Gradle 9.6.0, AGP 9.4.0, Kotlin 2.2.20, Java 17 toolchain
- CameraX 1.4.2, core-ktx 1.16.0, activity-ktx 1.10.1, exifinterface 1.4.0
- Command: `gradle test assembleRelease` — BUILD SUCCESSFUL
- Release signed with the shared personal keystore (v1+v2 signing)

## Tests

26 unit tests, all passing (0 failures, 0 errors):

- `GeoTest` (12): haversine, nearest saved place within/outside 200 m, upsert insert/update, coordinate formatting
- `LayoutTest` (9): word/CJK wrapping, bottom-left anchoring, line order (time → date → address → remark), blank remark/address omission, font scaling
- `DateTimeFmtTest` (5): HH:mm, `2026.12.19 星期六` / `2026.12.19 Sat`, file name, EXIF datetime

## Independent verification (post-build, from the APK itself)

- `aapt2 dump badging`: package/version/minSdk/targetSdk as above
- `aapt2 dump permissions`: CAMERA, ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, WRITE_EXTERNAL_STORAGE (maxSdkVersion 28, legacy save path only), plus AndroidX's internal DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION. **No INTERNET, no RECORD_AUDIO** — fully offline as specified.
- `apksigner verify --print-certs`: signer certificate SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc` — matches the shared keystore used by the user's other apps.

## Spec decisions (user-confirmed 2026-12-19)

- Bottom-LEFT watermark: large time, yellow side bar, date + weekday, full address (wrapped), remark last line; bold white text with black outline.
- Remark: entered in real time (capture screen live field, or after capture on the review screen); blank on every app launch — no input, no remark line; stays during consecutive shots in one session; clears when the app is closed and reopened. GOFO/UPS/USPS quick tags (add/remove) + free text.
- Address: GPS + saved places (typed/edited address anchored to GPS position, auto-filled within ~200 m; coordinates shown when no match); editable, edited text wins; "refresh location" re-matches.
- No unwatermarked original kept; saves to `DCIM/My Watermark Photo`, JPEG quality 95, EXIF capture time + GPS when available.
- Standalone app only — background auto-watermarking of system-camera photos was offered and declined by the user.
- 中/EN toggle (gold when selected).

## Not yet verified on device

Built and unit-tested only; not yet run on the user's Note10+. Pending on-device checks: camera preview/capture, watermark visual match against the approved sample, GPS fix + saved-place auto-fill at the warehouse, save location in gallery, remark blank-on-launch behavior.
