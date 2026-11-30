> **Historical audit — superseded by the 28 November 2026 age-screen / Families ads revision.** This file records an earlier source state. For current behavior, use `AGE_SCREEN_AND_FAMILIES_ADS_REVISION_2026-11-28.md`, `POFRA_ADMOB_AND_LANGUAGES_NOTES.md`, and `DATA_SAFETY_REVIEW_2026-11-28.md`.

# POFRA IPTV Media Player — final source revision
Revision date: 28 November 2026

## Changes made
- Added a localized “open web page” action to the existing in-app Privacy Policy and User Agreement dialogs. The existing in-app legal text remains available.
- Connected the action to the language-specific public legal pages:
  - Turkish: /privacy-policy-tr.html and /terms-of-use-tr.html
  - English: /en/privacy-policy.html and /en/terms-of-use.html
  - Spanish: /privacy-policy-es.html and /terms-of-use-es.html
  - Arabic: /privacy-policy-ar.html and /terms-of-use-ar.html
- Updated the POFRA product page URL from the obsolete /pofra-iptv-media-player/ route to the canonical /pofra-media-player/ route wherever it appeared in project text/source files.
- Updated the Gradle root project display name to POFRA IPTV Media Player.
- Preserved applicationId, versionCode, versionName, SDK configuration, dependencies, permissions, media playback, playlist, favorites, history, QR, Cast, and POFRA Connect implementation.
- Kept USE_TEST_ADS = true and Google demo ad unit IDs for QA. This package does not enable production ads.

## Release verification status
This is a revised Android source ZIP, not a signed release build.
- ZIP integrity and source-level assertions were checked during packaging.
- Android Gradle Sync/build, unit and instrumentation tests, signed Release APK/AAB generation, and final physical-device tests have NOT been performed by this packaging operation.
- The supplied project currently has versionCode 1 and versionName 1.0.0. If an earlier version has already been uploaded to Play Console, increment versionCode before uploading an update.
- No keystore or signing passwords are included. Keep signing credentials private and outside GitHub/shared ZIPs.

## Google Play tasks still outstanding
1. Open this project in Android Studio and complete Gradle Sync.
2. Build the Release variant and resolve any environment/build errors.
3. Inspect the final merged Release manifest and SDK data collection.
4. Complete Data safety, target audience, content rating, ads, app access, and privacy disclosures using the final AAB and actual SDK configuration.
5. Verify AdMob app/ad-unit configuration and UMP consent/privacy options for the intended launch countries. Keep test IDs until the production setup is ready.
6. Configure secure signing and create the signed AAB.
7. Install and test the exact Release build on physical Android mobile and Android TV devices.
8. Keep the store listing accurate: POFRA Connect is local-network HTTP (not encrypted), and Cast uses the Google Default Media Receiver rather than a custom Cast Connect receiver.

Do not treat this source ZIP as a Play-approved or already signed release.
