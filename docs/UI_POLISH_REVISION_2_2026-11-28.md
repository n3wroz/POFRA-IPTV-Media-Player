# POFRA UI Revision 2 — 2026-11-28

- Moved the volume mute icon and working volume SeekBar into a compact inline cluster at the left of the playback controls on mobile and Android TV.
- Removed the separate volume panel beneath the control row. Rewind, play, pause, forward, and fullscreen controls now share the same centered row with equal layout weights. Existing view IDs and Kotlin listeners are retained.
- Replaced the two large age-mode buttons with a full-width Scroll to select header and a compact keyboard icon button. The keyboard button toggles the existing manual date fields; the manual-mode text button is removed.
- Added an explicit, high-contrast Continue button inside the age panel, with the same existing date validation and age-category persistence logic.
- Existing playback action listeners, seek behavior, mute/restore behavior, and age calculation logic are preserved.

Validation in this revision is limited to source inspection and XML parsing. A successful Gradle build and device tests are not claimed.
