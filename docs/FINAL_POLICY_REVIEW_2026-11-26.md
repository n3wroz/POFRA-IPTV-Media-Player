> **Historical audit — superseded by the 28 November 2026 age-screen / Families ads revision.** This file records an earlier source state. For current behavior, use `AGE_SCREEN_AND_FAMILIES_ADS_REVISION_2026-11-28.md`, `POFRA_ADMOB_AND_LANGUAGES_NOTES.md`, and `DATA_SAFETY_REVIEW_2026-11-28.md`.

# POFRA IPTV Media Player — final policy/documentation review

**Review date:** 26 November 2026  
**Basis:** Static review of the supplied project ZIP and its source files.  
**Status:** Documentation review only. This is not legal advice, a completed Google Play Data safety declaration, a successful Android build, or Play approval.

## 1. Source facts confirmed

- Application ID: `com.pofra.media`; one package supports Android phones/tablets and Android TV.
- The reviewed source contains no user registration, sign-in, developer-operated account service, or cloud playlist synchronization.
- Favorites, playback history, saved playlist sources, language, and other app preferences are stored in app-private `SharedPreferences`.
- The source manifest sets `android:allowBackup="false"`.
- Users can manage favorites and saved playlists in the app, clear playback history, and clear temporary cache files. Clearing the cache does not delete favorites or saved playlists.
- Media files are selected through Android's system file picker. The source manifest does not request broad storage or location permission.
- The source manifest declares `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, and optional `CAMERA`. Camera access is used when the user starts the QR scanner.
- `android:usesCleartextTraffic="true"` is enabled to support user-provided HTTP media sources and POFRA Connect's local HTTP receiver. HTTP traffic is not encrypted.
- POFRA Connect sends a user-selected media URL, title, and temporary PIN over the local network to a user-selected receiver. The receiver fetches the media directly from the source URL. The feature does not upload the media file to a POFRA cloud server or mirror the full screen.
- Google Cast Sender is declared as `com.google.android.gms:play-services-cast-framework:22.3.0` in `app/build.gradle.kts`. The Default Media Receiver ID is `CC1AD845`.
- Google Mobile Ads Next-Gen `1.7.0` and Google UMP `4.0.0` are declared. `USE_TEST_ADS = true` selects Google's demo banner and native ad unit IDs in this source.
- Mobile ads and UMP initialization are skipped on Android TV.
- The mobile source requests updated UMP consent information at launch, displays a required consent form, gates ad initialization on `canRequestAds()`, and exposes privacy options when UMP says an entry point is required.
- The app sets `setCoarseLocationCollectionEnabled(false)`. The source manifest does not declare `ACCESS_COARSE_LOCATION`; nevertheless, the final merged Release manifest and SDK behavior must be checked.

## 2. What this means for Google Play Data safety

Local-only values such as favorites, history, and saved playlist entries are not automatically “collected” merely because they are stored on the device. Google Play's definition of collection includes user data transmitted off the device by the app or by an SDK, even when the data is sent to a third party rather than to the developer.

The Data safety form must therefore account for third-party SDK behavior. Google's current GMA Next-Gen disclosure lists categories including IP-derived approximate location, app interactions, diagnostics, and device/account identifiers for advertising, analytics/measurement, and fraud prevention. The exact disclosure must be reconciled with the SDK artifact/version actually packaged in the Release AAB. The current public Cast disclosure also states that it applies to the latest SDK versions; the project is pinned to Cast Framework `22.3.0`, so do not claim a version-specific match without checking the applicable SDK evidence.

The user-initiated media URL transfer in POFRA Connect, the URL request to the chosen media provider, and Google Cast flows must be considered separately. Do not answer “the app collects no data” solely because POFRA has no account or developer backend.

## 3. Advertising and consent checks

- Keep `USE_TEST_ADS = true` during development and device testing.
- Before production, confirm the AdMob app record and production ad units, configure Privacy & Messaging for the intended countries, and test the actual UMP flow in relevant regions.
- UMP integration in source code is not proof that the publisher's AdMob messages are configured or that regional consent requirements have been met.
- The Google UMP guidance requires consent information to be refreshed at launch, required forms to be shown, privacy options to be accessible when required, and ad requests to be gated by `canRequestAds()`. The reviewed source contains these corresponding calls.
- Decide and declare the app's actual target audience in Play Console. If children are in the target audience, advertising and data-handling requirements need a separate review.

## 4. Website and legal-document corrections in this revision

- Corrected the visible POFRA product-page text in all eight website-ready Privacy Policy and User Agreement HTML files to `https://n3wroz.com.tr/pofra-media-player/`. The links already pointed to the new destination; the displayed text was stale.
- Updated the four User Agreement “last updated” dates to 26 November 2026.
- Corrected the Cast Framework version in the third-party notices and AdMob/language notes to match the direct Gradle declaration `22.3.0`.
- Updated the README feature description to say that favorite channels and saved playlists can be opened directly or removed from their dialogs.
- No Kotlin source, Android manifest, Gradle dependency, playback function, storage key, or UI behavior was changed in this documentation-only revision.

## 5. Required before completing Data safety / Play submission

1. Build the final Release variant and inspect its merged manifest, including permissions contributed by transitive SDKs.
2. Save the resolved Release dependency report and verify the exact GMA, UMP, Cast, and ZXing artifacts included in the AAB.
3. Confirm the current SDK disclosures for the exact packaged versions; do not rely on a latest-version page as proof of older-version behavior.
4. Verify AdMob Privacy & Messaging messages and the privacy-options entry point in relevant test regions.
5. Confirm target audience, content rating, ads declaration, app access, and other Play Console App content answers.
6. Deploy the eight HTML pages to the website. Their presence in this ZIP does not publish them. Verify every public URL over HTTPS without login or geographic restriction.
7. Enter the exact deployed Privacy Policy URL in Play Console and ensure the in-app policy, hosted policy, and Data safety answers agree.
8. Confirm the publisher identity and any legally required contact/postal details. Do not invent missing details.
9. Obtain jurisdiction-specific legal review where appropriate.

## 6. Official references

- Google Play User Data and Data safety: https://support.google.com/googleplay/android-developer/answer/10144311
- Google Play Data safety form guidance: https://support.google.com/googleplay/android-developer/answer/10787469
- GMA Next-Gen data disclosure: https://developers.google.com/ad-manager/mobile-ads-sdk/android/next-gen/privacy/play-data-disclosure
- GMA Next-Gen UMP setup: https://developers.google.com/ad-manager/mobile-ads-sdk/android/next-gen/privacy
- GMA Next-Gen release notes: https://developers.google.com/ad-manager/mobile-ads-sdk/android/next-gen/rel-notes
- Cast Sender Data safety disclosure: https://developers.google.com/cast/docs/android_sender/data_disclosure
- Google Play app review preparation: https://support.google.com/googleplay/android-developer/answer/9859455

**Important:** This document is an engineering evidence summary, not a substitute for the final Release AAB review, Play Console declaration, or legal advice.


## Superseded implementation note — 27 November 2026

This 26 November review predates the global compliance revision. Its statement that no Kotlin source changed applies only to that earlier documentation-only revision. The current 28 November source review found no age-choice or age-based ad-routing implementation in `MainActivity.kt`. The mobile app refreshes UMP consent information on launch and initializes GMA only when `canRequestAds()` is true. Any earlier claims of a neutral age-choice implementation are incorrect and superseded.
