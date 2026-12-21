# Build Report — 我的水印照 / My Watermark Photo 1.0.6 (candidate, NOT published)

Date: 2026-12-20 (America/New_York)

## Artifact

- File: `app-release.apk` (to be released as `MyWatermarkPhoto-1.0.6.apk`)
- Size: 3,982,706 bytes
- SHA-256: `dad974f6cd606d53116f10d046abe05bef1607e81eab8b8c958cd377741cb25f`
- Package: `com.dannycom888.mywatermarkphoto`
- versionCode 7 / versionName 1.0.6 / minSdk 26 / targetSdk 36 / compileSdk 36

## Change from 1.0.5 (found in a proactive audit after 1.0.5 shipped)

Both issues affect AUTO location mode only; FIXED mode (the warehouse
setup) is unaffected.

- **Address frozen at shutter time.** 1.0.3 froze the EXIF GPS at shutter
  time (`captureFix`), but the address *text* stayed live: in AUTO mode,
  GPS updates arriving while the review screen was open re-resolved the
  address, so the burned-in address could silently differ from the
  shutter-time position (e.g. indoor drift past the 200 m match radius
  flipping the warehouse address to raw coords). `captureAddress` now
  snapshots the address at shutter time; the review screen displays,
  edits and burns that snapshot. Only the user's own review-screen edit
  changes it (and still updates the remembered address for later shots).
- **Coords text can no longer pose as an address.** Saving a photo whose
  address line showed auto coords stored that coords string as
  `lastAddress`; on the next launch, before GPS locked, the stale coords
  were shown as the current address — the same wrong-place risk the
  stale-fix guard removed, re-entering through the fallback. New
  `Geo.isCoordsLike` pattern check: coords-like text is never saved as a
  place or last address, and a coords-like last address resolves to "no
  address yet" instead of being displayed.
- Two new unit tests pin the coords-like detection and the stale-coords
  fallback.

## Build & tests

- `gradle test assembleRelease` — BUILD SUCCESSFUL (Kotlin daemon fell
  back to in-process compile; exit 0)
- 36 unit tests, all passing (DateTimeFmtTest 5, GeoTest 20, LayoutTest 11)

## Independent verification (post-build, from the APK itself)

- `aapt2 dump badging`: versionCode 7 / 1.0.6, minSdk 26 / targetSdk 36
- Permissions: CAMERA, ACCESS_FINE/COARSE_LOCATION, WRITE_EXTERNAL_STORAGE
  (maxSdk 28); no INTERNET
- `apksigner verify`: signer SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`

## Not yet verified on device

Publish only on the user's approval. After publishing: AUTO-mode test —
shoot at the warehouse, linger on the review screen while walking, the
address line must not move; saved photo's address matches the review
screen; relaunch indoors shows no stale coords before GPS locks; FIXED
mode unchanged. Release-notes draft + checklist:
`~/workspace/proactivity/watermark-106/release-notes-1.0.6-draft.md`.
