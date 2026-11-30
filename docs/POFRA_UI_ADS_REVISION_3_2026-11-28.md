# POFRA UI / Ads Revision 3 — 2026-11-28

> Placement note: the banner position described below was superseded by `FINAL_UI_FOLDER_REVISION_2026-11-28.md`. The current position is between Open / Play and Select File / List.

This revision is based on `POFRA_Media_Player_UI_Revision_2_2026-11-28(1).zip`.

## Changes

1. **Android TV age-screen focus navigation**
   - Keeps NumberPicker UP/DOWN behavior for changing day, month, and year.
   - DPAD RIGHT moves day → month → year → Continue.
   - DPAD LEFT moves back through the date columns; LEFT from day returns to the keyboard/manual-mode control.
   - DPAD CENTER / ENTER on a date column moves focus to Continue; press OK again to activate it.
   - Manual fields also have a D-pad path to Continue.
   - Existing Continue click handler, date validation, and local age-category persistence are retained.

2. **Volume slider**
   - Slightly extends the inline volume SeekBar (mobile 62dp → 76dp; TV 88dp → 104dp).
   - Mute, playback, seek, and fullscreen listeners are not changed.

3. **Additional mobile banner placement**
   - Adds a separate banner slot directly below the external playback controls and above the Media / IPTV heading.
   - Uses the supplied production ad unit ID `ca-app-pub-5325225325156932/9428302335` when `USE_TEST_ADS` is false.
   - `USE_TEST_ADS` remains `true`, so the Google demo banner unit is used during QA.
   - The pre-existing home banner and menu native ad placements remain in place.
   - The new placement remains hidden on Android TV, consistent with the existing TV no-mobile-ads behavior.
   - The new AdView is included in Activity resume, pause, and destroy lifecycle handling.
   - The slot remains `GONE` unless the ad successfully loads.

## Validation

- Both modified activity layout XML files parse successfully.
- Source-level checks confirm the new placement is between `externalPlayerControls` and `mediaSectionTitle`, the supplied production ad unit ID is present, test ads remain enabled, and the new banner has lifecycle handling.
- A Gradle compile was attempted with `bash gradlew :app:compileDebugKotlin --offline`, but the wrapper still attempted to download Gradle 9.6.0 and failed because `services.gradle.org` could not be resolved (`UnknownHostException`).
- No successful APK/AAB build or physical-device test is claimed. Android TV D-pad behavior and real AdMob rendering must still be verified on devices.
