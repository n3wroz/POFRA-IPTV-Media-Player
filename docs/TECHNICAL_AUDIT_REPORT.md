> **Historical audit — superseded by the 28 November 2026 age-screen / Families ads revision.** This file records an earlier source state. For current behavior, use `AGE_SCREEN_AND_FAMILIES_ADS_REVISION_2026-11-28.md`, `POFRA_ADMOB_AND_LANGUAGES_NOTES.md`, and `DATA_SAFETY_REVIEW_2026-11-28.md`.

# POFRA IPTV Media Player — source revision and verification report

**Review date:** 26 November 2026  
**Application ID:** `com.pofra.media`  
**Revision basis:** user-supplied `POFRA_Media_Player_Play_Prepublication_Audit_Email_Updated.zip`

## Changes made in this revision

- Reworked the main-menu rows: icons now occupy a consistent 24 dp icon column, labels use a separate flexible text column, and row heights/padding are consistent. The menu dialog width and existing actions were retained.
- Added a connection control above the language selector in both phone/tablet and Android TV layouts.
- Added Google Cast Sender SDK `22.3.0` using Google's Default Media Receiver ID `CC1AD845`. The current playing internet URL is submitted to a selected compatible Cast receiver when a Cast session starts.
- Added POFRA Connect QR/PIN sender/receiver support for Android phones, tablets, and Android TV. Any supported device can open a temporary local HTTP listener, show its device-specific QR code and six-digit PIN, and accept a media URL/title. The received URL is opened in that device’s existing Media3 player.
- Added a QR scanning flow to camera-equipped Android devices. Scanning another POFRA device’s receiver QR sends the current internet stream URL (or the entered URL) and title to that receiver.
- Removed the Website item from the hamburger menu while retaining website details in About/Contact.
- Added URL scheme inference for M3U/M3U8 playlist links: missing schemes default to HTTPS, with HTTP retry only when the user omitted a scheme and the HTTPS playlist request fails. Xtream-style `get.php` playlist URLs are also recognized.
- Made seek direction explicit in the player control handlers (rewind −10 seconds, forward +10 seconds) and localized their accessibility descriptions.
- Added a small browser form served by the TV receiver so a laptop/desktop browser on the same local network can submit an internet media URL and title.
- Added local-network and Cast disclosure text to the in-app Privacy Policy and User Agreement in Turkish, English, Spanish, and Arabic, and to all eight public HTML legal pages.
- Replaced the previous MIT license with a custom POFRA Source-Available License — All Rights Reserved. The limited grant allows source inspection and private, non-commercial evaluation of an unmodified copy; modification, derivative works, redistribution, republishing, integration into another product, and commercial use require prior written permission.
- Updated README, GitHub publishing guide, third-party notices, Data safety worksheet, Android TV guide, release checklist, and update notes.

## Connection feature scope and limitations

### Google Cast

The Android app is configured as a Google Cast Sender using Google's Default Media Receiver (`CC1AD845`). It can send a supported internet media URL to compatible Cast receivers. This does **not** make the POFRA Android TV app a registered custom Cast Connect receiver. A POFRA-specific Cast Connect receiver requires a receiver application registration/ID in the Google Cast Developer Console and implementation of the Android TV receiver integration. That step remains open.

### POFRA Connect

POFRA Connect is the POFRA app-to-app/local-browser path. Any Android phone, tablet, or Android TV device can be the receiver. The user chooses receiver mode to display a device-specific QR/PIN, or sender mode to scan another device’s QR and send its current internet media URL. A laptop/desktop can open the QR URL and submit a media URL in the browser form. The receiver fetches the stream directly from the supplied source and uses its existing Media3 player.

- QR payload includes a local IP address, temporary port, and six-digit PIN.
- The receiver accepts requests for up to 10 minutes and stops when the activity is destroyed.
- Five invalid PIN attempts stop the receiver.
- Only HTTP/HTTPS media URLs are accepted; local `content://` files are not transferred.
- It transfers a media URL/title, not the media file and not the full device screen.
- It is not Miracast, AirPlay, or general screen mirroring. Laptop browser use is a URL-submit page, not desktop capture.
- Both devices must be reachable on the same trusted local network. Client isolation, guest Wi-Fi, VPN, firewall rules, URL authorization, source referer restrictions, and codec/format compatibility can prevent playback.
- Local receiver traffic is HTTP and is not encrypted. The six-digit PIN is a basic local pairing gate, not end-to-end encryption.

## Existing behavior preservation

The existing `MainActivity` and Media3 player remain the playback engine. Existing SharedPreferences key `root_player_data`, application ID, app version, playlist parser, favorites, history, saved playlists, player controls, and ad/UMP source configuration were not intentionally redesigned. Menu click actions were preserved while their visual row layout changed.

## Static checks performed

- Input ZIP archive integrity passed (`unzip -t`).
- Source tree and current project files were inspected.
- Both main layouts were updated with the same `connectButton` and language control IDs.
- All XML resources are parsed after editing.
- Legal HTML files are parsed and checked for expected Connect/Cast disclosures in all four languages.
- Main menu actions and icon rows were reviewed statically.
- Build dependencies, manifest permissions, Cast OptionsProvider metadata, and receiver code were reviewed statically.

## Build and device-test status

**Android build is not verified.** Running `./gradlew assembleDebug --offline` attempted to download Gradle 9.6.0 and failed with `UnknownHostException: services.gradle.org`. The environment therefore could not run Gradle or resolve dependencies. No successful Gradle Sync, Debug APK, Release APK, or AAB is claimed.

Not performed:
- Cast sender testing on a physical Chromecast / Cast-enabled TV
- POFRA Connect QR scan and URL transfer between two physical devices
- Laptop browser submission test
- Android TV playback and D-pad remote testing
- Network security testing on shared/guest Wi-Fi
- Real-device regression tests for existing playlist/player features
- Release manifest/dependency graph/SBOM review
- Play Console upload or approval
- Hosted legal-page deployment/URL verification
- Formal legal opinion

## Release blockers / publisher actions

1. Open in Android Studio, complete Gradle Sync, and fix any compile or dependency issues.
2. Test Google Cast sender against supported receivers. Confirm the receiver supports the stream format, authentication, and source headers.
3. Test POFRA Connect on Android TV, phone/tablet, and a laptop browser on the same trusted LAN. Verify QR/PIN, expiry, five-failure lockout, receiver shutdown, and URL handling.
4. Decide whether to register a custom POFRA Cast Connect receiver. The current Cast sender uses Google's Default Media Receiver, not a POFRA-branded TV receiver.
5. Review the local HTTP/PIN security model. Do not market it as encrypted or internet-accessible remote casting.
6. Review final merged manifest and resolved dependency graph; complete Google Play Data safety from actual release evidence.
7. Deploy the eight legal HTML files and verify exact public HTTPS URLs. Reconcile them with in-app texts and Play Console.
8. Obtain qualified legal review for target countries, data controller identity, consumer rights, copyright, and the custom source-available license.
9. Confirm rights to all logos, artwork, and other bundled assets.
10. Build, sign, and test a Release AAB. Do not submit until the above checks are complete.


## 2026-11-25 — Player icon and logo visual pass

- Replaced platform-default media glyphs with custom vector resources for rewind, play, pause, forward, volume, muted volume, and fullscreen.
- Updated phone/tablet layout, Android TV layout, and the custom Media3 controller layout.
- Preserved the existing player-control view IDs and MainActivity playback/mute/fullscreen handlers. The only Kotlin change maps the mute state to the new visual drawable resources.
- Standardized the phone/tablet player row to 48dp square control targets. Android TV retains larger 64dp remote-friendly controls.
- Replaced the in-app POFRA mark and adaptive launcher foreground artwork with the updated brand artwork.
- Static verification: all resource XML files parse successfully; the three player layout files reference the custom icon family.
- Build verification: `./gradlew assembleDebug --no-daemon --stacktrace` could not start because the wrapper distribution download failed with `UnknownHostException: services.gradle.org`. No successful APK/AAB build or runtime test is claimed.
- General review note: existing Cast/POFRA Connect functionality, legal text, SDK declarations, manifest, and playback architecture were not modified in this visual-only pass. Their previously documented device/security/Play Console verification items remain open.


## 2026-11-26 — P0 security and privacy revision

- POFRA Connect receiver now binds to the selected private LAN IPv4 address instead of listening on all interfaces.
- POFRA Connect now limits active client handlers to four, caps request headers at 8 KiB and JSON bodies at 16 KiB, and rejects incomplete/oversized/unsupported requests.
- GET and POST invalid-PIN attempts now share the five-attempt lockout; malformed JSON requests count as failed attempts.
- Selected Logcat paths no longer include credential-bearing playlist/logo/media URLs or full network exception details.
- GMA Next-Gen initialization now explicitly disables optional Android coarse-location collection with `RequestConfiguration.Builder().setCoarseLocationCollectionEnabled(false)`. POFRA still does not request location permission; IP-derived processing may still occur.
- Updated all four in-app and hosted privacy-policy languages to describe the location opt-out and current Cast Sender SDK telemetry disclosure.
- The existing Cast dependency remains pinned to `22.3.0` in this security-only pass. Google release notes show `22.3.1` as a patch and `23.0.0` as the newer Android Sender release; changing Cast versions is deferred until a controlled Gradle build and regression test.
- Static validation after these edits is recorded in `P0_COMPLETION_REPORT.md`. Gradle build, QR/camera permission flow, LAN security behavior, and physical-device tests remain unverified.
