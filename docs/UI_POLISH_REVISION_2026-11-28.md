# POFRA UI Polish Revision — 2026-11-28

## Scope
This revision is limited to the age-verification Continue action and the compact volume control on mobile and Android TV. Playback/player behavior and the existing volume-to-player listener are preserved.

## Changes
- Styled the age-verification dialog's Continue action as a clearly visible rounded accent button, with theme-aware foreground contrast, larger touch target, and a focus highlight/scale cue on Android TV.
- Replaced the localized text label beside the volume slider with a speaker icon and a localized accessibility content description.
- Changed the volume slider from a full-width row to a compact centered control with a fixed-width seek bar: 148dp on mobile and 200dp on Android TV.
- Kept the existing `SeekBar.OnSeekBarChangeListener`, player volume assignment, mute state, last-volume restore, and mute button behavior unchanged.
- Kept the slider touch-operable on mobile and focusable for D-pad operation on Android TV.
- The compact volume control uses the existing player-control surface and high-contrast slider/icon colors.

## Validation
- Parsed the mobile layout XML, television layout XML, and new vector drawable successfully.
- Checked that both layouts use an ImageView for the volume icon and the Kotlin localization path assigns its accessibility description.
- Gradle build was attempted with `:app:assembleDebug --offline --no-daemon`, but the wrapper attempted to download Gradle 9.6.0 and failed because `services.gradle.org` could not be resolved (`UnknownHostException`). No APK/AAB build or physical-device test is claimed.

## Manual checks still required
- Mobile: Continue button visibility in light/dark themes; volume slider drag and mute/unmute.
- Android TV: Continue button D-pad focus/activation; volume slider left/right D-pad adjustment and mute/unmute.

> Superseded: The separate volume slider panel described above was removed in `UI_POLISH_REVISION_2_2026-11-28.md`. The current design places the compact slider inline with the playback controls.
