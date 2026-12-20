# Build Report — 我的水印照 / My Watermark Photo 1.0.3

Date: 2026-12-20 (America/New_York)

## Artifact

- File: `MyWatermarkPhoto-1.0.3.apk`
- Size: 3,687,392 bytes
- SHA-256: `796fb7b1906864c1126617665bbff4e2b39f4a69f1f282944ca9dd4c0a96ed12`
- Package: `com.dannycom888.mywatermarkphoto`
- versionCode 4 / versionName 1.0.3 / minSdk 26 / targetSdk 36 / compileSdk 36

## Fixes from on-device report (user screenshots, 2026-12-20)

1. **Settings location radios could not be selected** (both appeared checked). Root cause: the RadioButtons were created without IDs; RadioGroup tracks the checked button by ID, so with NO_ID on both, exclusivity broke. Fixed: generated IDs, `radioGroup.check(...)` for initial state, state changes via `OnCheckedChangeListener`.
2. **Icon bottom cropped on the launcher.** Root cause: the adaptive-icon foreground glyph exceeded the true safe zone. The launcher shows only the center 72dp of the 108dp canvas (a 1.5x zoom) and the guaranteed-safe circle is 66dp across (radius 132 on the 432px canvas); the old foreground's glyph radius measured ~168. Earlier mask simulations wrongly applied masks to the full canvas. Fixed: foreground glyph scaled to max radius 123.6 (measured on the shipped APK's extracted foreground), simulations redone with the correct 288px viewport + masks. Trade-off: the icon renders somewhat smaller on the launcher, in exchange for never cropping.
3. **About section added** at the bottom of Settings (user request): app name + version (read from PackageManager), purpose line, offline note, save folder. Bilingual.

## Archival-accuracy fixes (same build, from a proactive code audit)

4. **Stale cached GPS fix no longer drives the address line or EXIF.** The app previously seeded the address from the system's last-known location regardless of age: opening it at the warehouse with a last-known fix from home could burn the wrong place into the first photos before live GPS locked on. Cached fixes older than 2 minutes are now ignored (`Geo.isFreshFix`, unit-tested); until a live fix arrives the address falls back to the last address and EXIF GPS is omitted rather than wrong.
5. **EXIF GPS and saved-place anchoring use the shutter-time fix**, frozen with the capture date, instead of whatever fix was current when Save was tapped.
6. **Location text cannot be cleared.** Saving a blank address (camera screen, review screen, or Settings fixed-location text) is rejected with a toast and the old text stays; Settings validates before closing and switching to Fixed pre-fills the current address. Saved-place delete in Settings now removes the row immediately.
7. Dead auto-watermark code removed (the mode the user declined); `DateTimeFmtTest` pins its JVM zone to America/New_York so the suite passes on hosts in any timezone.

## Build & tests

- `gradle test assembleRelease` — BUILD SUCCESSFUL
- 32 unit tests, all passing

## Independent verification (post-build, from the APK itself)

- `aapt2 dump badging`: versionCode 4 / 1.0.3
- Permissions: no INTERNET; same set as before
- `apksigner verify`: signer SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`
- Adaptive foreground extracted from APK: max glyph radius 123.6 px (safe limit 132); correct-viewport squircle simulation shows the full glyph with margin

## Not yet verified on device

User to confirm on Note10+: radios switch, launcher icon uncropped, About visible in Settings.
