# POFRA IPTV Media Player — Android TV guide

## Implementation included in this source project

POFRA IPTV Media Player uses the same application ID (`com.pofra.media`) and `MainActivity` for phones, tablets, and Android TV. Android TV is not a separate package in this project.

The supplied source contains the following TV-oriented implementation:

- `LEANBACK_LAUNCHER` category on the main launcher activity
- `android.software.leanback` declared as optional
- Touchscreen and fake-touch hardware declared as optional
- `res/layout-television/activity_main.xml` for television UI configuration
- TV banner assets in `drawable-nodpi` and localized density-qualified drawable folders
- D-pad focus styling resources
- Larger TV layout spacing and controls
- Landscape orientation when Leanback is detected
- Mobile AdMob and UMP initialization skipped on TV

These points describe the source configuration. They do not replace testing on supported TV hardware.

## POFRA Connect receiver and Google Cast

- On the TV, open the connection control above the language selector, choose **POFRA Connect**, then select **Show QR code on this device (Receiver)**.
- Confirm the TV shows a QR code and six-digit PIN.
- On a phone/tablet with POFRA installed, open the connection control, choose POFRA Connect → Scan QR code and connect (Sender), scan the TV QR code, and confirm the current HTTP/HTTPS media URL is sent to the TV player. The TV can also be the sender and a phone/tablet can be the receiver.
- On a laptop/desktop connected to the same trusted LAN, scan/open the QR URL in a browser and submit an HTTP/HTTPS media URL and optional title.
- Confirm the TV opens the received media in the existing Media3 player.
- Confirm invalid PINs are rejected, five invalid attempts stop the receiver, the PIN expires after the allowed window, and closing the app stops the receiver.
- Confirm local `content://` files are rejected and no media file is uploaded.
- Test client-isolated guest Wi-Fi, VPN, router firewall, IPv4 availability, and a source URL requiring cookies/referer/authentication. These can prevent transfer or playback.
- Test Google Cast separately with a physical Chromecast / Cast-enabled TV. The sender currently uses Google's Default Media Receiver, not a registered POFRA Cast Connect receiver.
- Do not describe POFRA Connect as full-screen mirroring or as encrypted. It transfers media URLs over local HTTP.

## Manual Android TV test plan

Complete this checklist before release:

- [ ] Install and launch on an Android TV emulator.
- [ ] Install and launch on at least one physical Android TV or Google TV device.
- [ ] Confirm POFRA appears in the TV launcher and the banner is displayed correctly.
- [ ] Navigate the home screen using only D-pad Up / Down / Left / Right, Select, and Back.
- [ ] Verify focus is always visible and never becomes trapped or disappears.
- [ ] Open and close the main menu using the remote.
- [ ] Navigate all menu items and settings dialogs using the remote.
- [ ] Verify text entry and the Android on-screen keyboard for playlist URLs.
- [ ] Add a valid user-provided M3U / M3U8 source both with and without `https://`; confirm the list can be navigated.
- [ ] Test an HTTP-only IPTV playlist entered without a scheme; confirm HTTPS is tried first and the HTTP fallback works when appropriate.
- [ ] Test local file selection where the TV device exposes a compatible file picker.
- [ ] Test playback start, pause, 10-second rewind, 10-second forward, mute, full screen, and exit; verify rewind decreases position and forward increases it on seekable media.
- [ ] Test favorites: the star toggles between outline and filled yellow, persists after restart, and the Favorites panel updates.
- [ ] Confirm the channel list and Favorites list each show up to five rows and scroll through additional entries.
- [ ] Confirm D-pad navigation scrolls the main page to Favorites and does not trap focus.
- [ ] Confirm Fit/Zoom/Fill appears only in fullscreen, responds to remote input, and auto-hides after inactivity.
- [ ] Test saved playlists, playback history, and language selection.
- [ ] Verify Arabic right-to-left layout and the other supported languages.
- [ ] Verify mobile ad placements and UMP consent UI do not appear on TV.
- [ ] Verify website and support links open correctly on the TV device.
- [ ] Test Back navigation from every screen and dialog.
- [ ] Test after process recreation / app restart.

## Play distribution notes

The shared project currently sets `targetSdk = 36`. Google Play's current target API policy requires API 36 or higher for new mobile apps and mobile app updates; Android TV has a separate API 34 minimum. Keep the shared target at the mobile requirement unless the project is deliberately split into separate app variants and independently tested.

Google Play TV distribution eligibility, TV screenshots, banner artwork, app category, content declarations, and device compatibility must be reviewed in Play Console. A `LEANBACK_LAUNCHER` category alone does not guarantee TV approval or listing eligibility.

## Known verification limitation

The supplied ZIP can be statically inspected, but Android Gradle compilation and real-device TV remote testing were not performed in this review environment. Do not mark the checklist complete until those tests have actually passed.
