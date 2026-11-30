# Final UI placement and project-folder revision — 2026-11-28

## Banner placement
- The additional mobile banner slot is positioned between the **Open / Play** button and **Select File / List** button.
- The player controls are followed immediately by the **Media / IPTV** section again; the additional banner is no longer between the player controls and that section.
- The existing home banner and menu native ad placements remain unchanged.
- Android TV continues to skip mobile AdMob/UMP initialization and does not request this banner.
- The new slot remains hidden until an ad successfully loads.

## Project folder
- The extracted Android Studio project root folder is `POFRA_IPTV_Media_Player`.
- Only the ZIP's top-level project folder name and documentation references were changed.
- The app display name, `applicationId`, namespace, Kotlin package paths, launcher assets, and product identity settings were not changed.

## Preserved configuration
- `USE_TEST_ADS = true` remains enabled.
- The supplied production banner unit ID remains configured for a deliberate publisher-controlled switch after QA.
- Existing home banner, menu native ad, age-screen, UMP, playback, playlist, Cast, POFRA Connect, and volume behavior were not intentionally changed in this folder/placement-only revision.

## Validation
- Both phone and Android TV activity layout XML files parse.
- Source checks confirm the banner is after `playButton` and before `selectMediaButton`.
- The project root and README/GitHub setup instructions use `POFRA_IPTV_Media_Player`.
- `applicationId`, namespace, and `app_name` values remain unchanged.
- A Gradle compile was attempted, but Gradle 9.6.0 could not be downloaded because `services.gradle.org` failed DNS resolution (`UnknownHostException`). No successful APK/AAB build or device test is claimed.

