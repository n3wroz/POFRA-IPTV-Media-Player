# Google Play release checklist — POFRA IPTV Media Player

This is an engineering and publisher checklist, not a guarantee of Play approval or legal compliance.

## Project and build
- [ ] Open the extracted `POFRA_IPTV_Media_Player` root (the folder containing `settings.gradle.kts`).
- [ ] Android Studio uses a supported JDK (17 or newer); the project no longer forces a Java 25 Gradle daemon.
- [ ] Android SDK Platform 37 is installed.
- [ ] Gradle Sync succeeds with network access and the wrapper distribution resolves.
- [ ] `Build > Make Project` succeeds for Debug and Release.
- [ ] Verify `applicationId=com.pofra.media`, `minSdk=24`, `compileSdk=37`, `targetSdk=36`, `versionName=1.0.0`, and `versionCode=1` for this first upload.
- [ ] Increment `versionCode` for every later Play upload.
- [ ] Confirm the current Play target-API requirement before submission. Current policy: API 36+ for new mobile apps and mobile updates; Android TV has a separate API 34+ minimum.

## Mobile playback
- [ ] Install and test on at least one physical Android 7+ device and one current Android device.
- [ ] Test local file picker access, HTTP/HTTPS streams, M3U/M3U8 parsing, malformed URLs, network loss, orientation, background/foreground, and app restart.
- [ ] Test playback controls, favorites, saved playlists, history, and settings.
- [ ] Confirm the existing `root_player_data` SharedPreferences key remains stable across updates so user settings are not reset.

## Android TV
- [ ] Verify the app is visible from the Android TV / Google TV launcher using `LEANBACK_LAUNCHER`.
- [ ] Test on an Android TV emulator and at least one physical Google TV / Android TV device.
- [ ] Verify every screen, dialog, menu, list row, text field, and player control using D-pad / Back / Select only.
- [ ] Confirm the exact DOB is not persisted or transmitted on TV; only the derived age category is stored locally.
- [ ] Confirm the TV layout is selected and phone/tablet layouts remain unchanged on phones.
- [ ] Verify the first-launch age screen on TV with D-pad only; test blank selectors, day/month/year navigation, validation, and persisted category.
- [ ] Confirm the TV banner and localized banner resources render correctly.
- [ ] Confirm the product-page menu item opens the intended page on TV.
- [ ] Confirm mobile AdMob/UMP placements are not initialized on TV.
- [ ] Review Android TV quality requirements and Play Console TV distribution eligibility.

## Google Cast and POFRA Connect
- [ ] Complete Gradle Sync and build with Cast Framework 22.3.0 and ZXing Android Embedded 4.3.0.
- [ ] Test Google Cast Sender on a physical Chromecast / Cast-enabled receiver with supported HLS and progressive media URLs.
- [ ] Test POFRA Connect in both directions: phone/tablet → Android TV and Android TV → phone/tablet; verify QR refresh, 10-minute expiry, and PIN lockout.
- [ ] Test the browser URL-submit page from a laptop/desktop on the same trusted LAN.
- [ ] Verify PIN expiry, invalid-PIN lockout, app shutdown, and local file URI rejection.
- [ ] Confirm POFRA Connect is described as media-link transfer, not full-screen mirroring or encrypted transport.
- [ ] Decide whether to register and implement a custom POFRA Cast Connect receiver; the current sender uses Google's Default Media Receiver and does not launch the POFRA TV app as a custom receiver.

## Website and policy hosting
- [x] Render reports `Verified` and `Certificate Issued` for `n3wroz.com.tr` and `www.n3wroz.com.tr`; the www hostname redirects to the root domain. The official homepage and primary product page were opened successfully during the 26 November 2026 review.
- [ ] Recheck the primary official and product pages on a physical mobile and Android TV browser before publication.
- [ ] Optional backup domain: `https://n3wroz.online/` and `https://n3wroz.online/pofra-media-player/`.
- [ ] Copy all eight public legal HTML files to the website project and deploy them; see `docs/POLICY_PUBLICATION_GUIDE.md`.
- [ ] Verify every deployed Privacy Policy language URL and the English User Agreement URL opens publicly over HTTPS without sign-in or geofencing.
- [ ] Add the exact deployed Privacy Policy URL to Play Console; do not enter a proposed or unverified URL.
- [ ] Compare the hosted HTML, in-app policy/agreement in all four languages, final Release AAB, and actual data flows.
- [ ] Confirm the required publisher/data-controller disclosure and any legally required postal/contact details; the individual developer name supplied is Harun Evik, and N3WROZ Interactive is an independent personal developer brand, not a separate company.

## Age screening / AdMob / UMP
- [ ] Test first-run age screen on mobile and TV in TR/EN/ES/AR, including Arabic RTL, leap days, invalid dates, future dates, and the 17/18 boundary.
- [ ] Confirm the screen has no prefilled age and the date is not saved, logged, backed up, or transmitted; only `age_group` is stored.
- [ ] Verify under-18 ad requests use `AgeRestrictedTreatment.CHILD` and max ad rating `G` before any ad load.
- [ ] Verify 18+ ad requests use `AgeRestrictedTreatment.UNSPECIFIED` and max ad rating `T`; no MA ads are requested.
- [ ] Verify UMP under-age-of-consent tagging for under-18 users and obtain jurisdiction-specific legal review of that choice.
- [ ] Confirm Google Play's Families self-certified SDK list still includes the exact AdMob Legacy Maven artifact/version before each release.
- [ ] Confirm the AdMob app record and app ID correspond to `com.pofra.media`.
- [ ] Keep `USE_TEST_ADS=true` for development and QA; test only with Google's demo ad unit IDs and never click ads.
- [ ] Configure the required AdMob Privacy & messaging messages for intended distribution regions.
- [ ] Test UMP consent and the privacy-options entry point in relevant test geographies.
- [ ] Verify no ad request occurs before `canRequestAds()` allows it.
- [ ] Confirm only the intended mobile placements are active: home banner and menu native.
- [ ] Before production, deliberately change `USE_TEST_ADS` to `false`, build a new AAB, and test through Google's approved procedures.
- [ ] Check AdMob app review / serving status in AdMob Console; Play testing does not automatically approve AdMob serving.

## Permissions, privacy, and Data safety
- [ ] Inspect the merged Release manifest, including SDK-contributed permissions; confirm the Release artifact is not debuggable.
- [ ] Review `docs/DATA_SAFETY_REVIEW_2026-11-28.md` against the exact resolved Release dependency graph and the Google Mobile Ads SDK Legacy 25.5.0 disclosure.
- [ ] Complete Play Console Data safety from evidence; do not copy assumptions from the source manifest alone.
- [ ] Declare that the app contains ads.
- [ ] Confirm the local playlist URL handling and that URLs may contain credentials; backup is disabled in the source.
- [ ] Confirm HTTP streams remain intentionally supported. `usesCleartextTraffic=true` is retained; HTTP is unencrypted and HTTPS should be preferred.
- [ ] Confirm target audience, content rating, app access, and other App content declarations accurately.
- [ ] CRITICAL: POFRA plays user-supplied IPTV/media URLs and does not curate or filter streams. Resolve whether all content accessible to child target audiences can be made child-appropriate before selecting child age groups or claiming Families compliance. A neutral age screen and certified ads SDK do not solve content suitability.
- [ ] Obtain legal review for the countries where the app will be distributed.

## Signing and security
- [ ] Create the upload key locally with the intended certificate subject; follow `docs/RELEASE_SIGNING_GUIDE.md`.
- [ ] Keep the keystore outside the repository and ZIP exports; keep passwords in a password manager.
- [ ] Configure root `key.properties` locally; confirm it is ignored by Git.
- [ ] Build and verify a signed Release AAB. If `key.properties` is absent, Gradle Release signing is intentionally not configured.
- [ ] Enable Play App Signing and follow the current Play Console flow.
- [ ] Scan the repository and complete Git history for secrets before making it public.

## Content, IP, and source-available licensing
- [ ] Confirm rights to all logos, icons, screenshots, fonts, and bundled artwork.
- [ ] Confirm the app does not provide unauthorized channels, films, series, subscriptions, or streams.
- [ ] Review the four-language User Agreement; a disclaimer does not excuse infringement.
- [ ] Review `LICENSE`, `LICENSE_SCOPE.md`, and `THIRD_PARTY_NOTICES.md`; generate a full license report for resolved release dependencies.
- [ ] Confirm the custom POFRA Source-Available License — All Rights Reserved is consistent with the intended permission to view and privately evaluate an unmodified copy. It is not an open-source license.
- [ ] Confirm third-party dependencies and assets retain their own licenses and notices.

## Current verification status

The source includes a first-launch neutral DOB age screen and age-based ad treatment. These source changes have not been verified by a successful Android build or physical-device test. The source includes a Cast Sender SDK integration and a local POFRA Connect QR/PIN receiver, but neither has been verified by a successful build or physical-device test. The custom POFRA Cast Connect receiver is not registered or implemented. POFRA Connect does not mirror the full screen; it transfers internet media URLs.

The publisher reports that hands-on functional testing has been completed on Android mobile and Android TV devices, with broader device coverage planned during Google Play closed testing. This report does not independently verify those tests. Android Gradle compilation of the current policy revision, signed AAB generation, final Release manifest/dependency review, hosted website verification, Play Console declarations, and legal review remain outstanding. Do not represent the project as Play-approved.
