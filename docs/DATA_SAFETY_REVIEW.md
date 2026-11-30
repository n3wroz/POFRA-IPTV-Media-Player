> **Revision notice — 28 November 2026:** This worksheet was originally prepared for GMA Next-Gen 1.7.0 and is now historical for advertising SDK details. The app has moved to Google Mobile Ads SDK (Legacy) 25.5.0, added local age-category storage, and introduced age-based ad treatment. Use the new `DATA_SAFETY_REVIEW_2026-11-28.md` for the current SDK basis; complete the final Play Console declaration from the Release AAB.

# POFRA IPTV Media Player — Google Play Data safety evidence worksheet

**Status:** Internal evidence worksheet; not a completed Play Console declaration. Do not copy the suggested categories into Play Console without checking the final Release AAB, merged manifest, resolved dependency graph, current SDK disclosures, and actual AdMob configuration.

**Reviewed project:** POFRA IPTV Media Player  
**Application ID:** `com.pofra.media`  
**Review date:** 27 November 2026  
**Declared advertising/privacy SDKs:** Google Mobile Ads GMA Next-Gen Maven artifact `1.7.0`; Google UMP `4.0.0`; Google Cast Sender `play-services-cast-framework:22.3.0`  
**Ad test configuration in source:** `USE_TEST_ADS = true`; Google demo banner/native ad unit IDs are selected.

## 1. Evidence from the supplied source

| Area | Evidence in source | Interpretation / release action |
|---|---|---|
| User accounts | No account registration, sign-in, or account-based sync feature found in the reviewed `MainActivity.kt`. | No app account deletion flow is implemented. Recheck before release if features change. |
| Developer backend | No app-owned playlist upload, account, or synchronization endpoint found in the reviewed source. | Do not claim the app sends no data to anyone: stream providers and Google SDKs receive network/data signals as described below. |
| Local app data | Saved playlist sources, favorites, playback history, and preferences are stored in app-private SharedPreferences. | These values remain on device; user-supplied URLs may contain credentials/tokens. They are not encrypted by a separately implemented app-level encryption layer. |
| Backup | Source manifest sets `android:allowBackup="false"`. | Confirm final merged Release manifest and device behavior. |
| Network | Source manifest declares `INTERNET`, `ACCESS_NETWORK_STATE`, and `ACCESS_WIFI_STATE`; `android:usesCleartextTraffic="true"` is set. | HTTP streams and local POFRA Connect receiver traffic are not encrypted. Prefer HTTPS for internet media. |
| Local files | Files are selected through Android's system file picker. | Source manifest does not directly request broad storage or location permission. Check merged manifest. |
| Camera / QR scan | ZXing scanner is used on camera-equipped Android devices to scan another POFRA device’s QR code. | Camera access is used for QR scanning; the QR content is processed locally and is not uploaded as an image by POFRA. Verify runtime permission and merged manifest. |
| External media URLs | User-provided playlist/stream URLs are requested from their destination servers. | Destination servers and network providers may receive IP address, request time, URL/path/query and technical connection details. Credentials embedded in URLs may be sent to that endpoint. |
| Advertising | GMA Next-Gen `1.7.0` is declared; mobile banner and native placements exist. | The source currently selects Google's test ad unit IDs. Verify the exact final dependency graph and the data disclosure for the exact resolved SDK version. |
| Consent | UMP `4.0.0` requests consent information on Android phone/tablet app launch. No age-choice screen or age-based UMP/GMA suppression exists in the reviewed source. Android TV skips this mobile path. | Configure and test actual AdMob Privacy & Messaging messages in each intended region. UMP integration alone is not proof of compliance. |
| Privacy choices | Source checks `privacyOptionsRequirementStatus` and provides a menu entry point when required. | Verify that the entry point is visible and operable in required geographies on physical devices. |
| Android TV | `gatherConsentAndInitializeAds()` and `initializeAds()` return early on TV. | The reviewed source skips mobile ads and UMP initialization on TV. Confirm on TV hardware/emulator. |

## 2. POFRA Connect and Google Cast data flows added in this revision

The source now includes a local POFRA Connect sender/receiver path for Android phones, tablets, and Android TV, plus Google Cast Sender integration. This section is source-based and must be checked against the final merged manifest and runtime behavior before completing Play Console Data safety.

- **POFRA Connect receiver:** when a user selects receiver mode on an Android phone, tablet, or Android TV device, the app opens a temporary local HTTP server and displays a device-specific QR code containing that device’s local IP address, temporary port, and six-digit PIN. The PIN is valid for up to 10 minutes and can be refreshed; five invalid PIN attempts close the receiver. The server accepts a media URL and title, then asks the existing Media3 player on the receiving device to open that URL. It does not upload or store the media file itself.
- **Sender/browser data:** a sender device or browser on the same local network sends the media URL, title, and PIN to the selected receiver. The receiver sees the sender's local network address as part of the socket connection. The QR URL exposes local IP/port/PIN to whoever can see the code. This local HTTP traffic is not encrypted.
- **Google Cast:** the app includes Google Play services Cast Sender SDK `22.3.0` and Google's Default Media Receiver ID `CC1AD845`. Google's current Cast Sender disclosure describes anonymous generic discovery/session events, mobile-device information, and Cast app metadata sent to Google's log collection service for aggregate SDK improvement; Google says this telemetry is encrypted in transit and not used to model individual user behavior. The disclosure page applies to latest SDK versions, while this project pins `22.3.0`; the current release notes show Sender `23.0.0` and patch `22.3.1`. Keep the current version for this P0 security-only revision, but verify exact dependency/transitive artifacts and the matching disclosure before the final AAB. Separately, a user-selected receiver receives the media URL/title and playback commands.
- **No full-screen capture:** POFRA Connect sends a media URL and title. It does not capture or transmit the full phone/tablet/laptop screen, and does not transfer local `content://` files.
- **No developer-operated cloud relay:** the implementation is local-network based; it does not send the URL through a POFRA-operated cloud server. The TV requests the media directly from the supplied source URL.

Data safety review must account for these data flows, local network permissions, Google Cast SDK data practices, the actual resolved dependency tree, and the final release behavior. POFRA Connect transmits a user-selected URL/title/PIN over the local network using plain HTTP; it is not end-to-end encrypted. The user-initiated-action exception in Google's policy is an exception to the 'sharing' definition, not a blanket exemption from the separate 'collection' definition. Do not automatically exclude this flow from collection analysis: decide whether the payload qualifies as user data and whether it is processed ephemerally. On the receiver, the URL is also added to playback history, so it is not purely ephemeral there.

## 3. GMA Next-Gen disclosure items to evaluate

Google's current public GMA Next-Gen Data safety page describes automatic collection and sharing for advertising, analytics/measurement, and fraud prevention and currently labels the external SDK version as `20.4.0`. The project's Gradle coordinate is `ads-mobile-sdk:1.7.0`; these are different version-numbering schemes (the SDK API exposes an external version through `MobileAds.getVersion()`). The release notes confirm artifact `1.7.0` was released on 18 November 2026. Record the runtime `MobileAds.getVersion()` value from the final Release build and archive it with the resolved dependency report before treating the current disclosure as version-matched.

Categories described by Google's current page include:

- **Approximate location:** IP address may be used to estimate general location. POFRA does not request Android location permission and now explicitly configures `setCoarseLocationCollectionEnabled(false)` to disable the GMA SDK's optional Android coarse-location read. This does not claim to disable IP-derived approximate location in Google's ad-service processing.
- **User product interactions:** app launches, taps, video views, and related interactions.
- **Diagnostics:** app/SDK performance and diagnostic information.
- **Device or other IDs:** advertising ID, app set ID, and other applicable identifiers.

Google states that GMA Next-Gen data is encrypted in transit using TLS. This statement applies to the SDK's described data flows; it does not make user-provided HTTP media streams encrypted.

Official references:
- https://developers.google.com/ad-manager/mobile-ads-sdk/android/next-gen/privacy/play-data-disclosure
- https://developers.google.com/ad-manager/mobile-ads-sdk/android/next-gen/privacy
- https://support.google.com/googleplay/android-developer/answer/10144311
- https://support.google.com/googleplay/android-developer/answer/10787469

## 4. Candidate Data safety mapping — verify before submission

| Candidate category | Source / recipient | Likely purpose to evaluate | Status |
|---|---|---|---|
| Approximate location (IP-derived) | GMA Next-Gen SDK; Google | Advertising, analytics/measurement, fraud prevention | Confirm exact SDK version and Play form definitions |
| App interactions | GMA Next-Gen SDK; Google | Advertising, analytics/measurement, fraud prevention | Confirm exact SDK version and Play form definitions |
| Diagnostics | GMA Next-Gen SDK; Google | Diagnostics, analytics/measurement, fraud prevention | Confirm exact SDK version and Play form definitions |
| Device/account identifiers | GMA Next-Gen SDK; Google | Advertising, analytics/measurement, fraud prevention | Confirm exact SDK version and Play form definitions |
| Playlist URLs and credentials | Stored locally; transmitted to user-selected destination when opened | Media playback requested by the user | Determine whether any final SDK/service changes this flow; explain clearly in policy |
| Favorites, history, language preferences | App-private local storage | App features and personalization within the app | Not sent to a developer-operated backend in reviewed source; verify final code |

This table is a preparation aid, not a declaration. The Play Console's definitions for collection, sharing, ephemeral processing, optional/required collection, and purposes must be applied to the final build.

## 5. Answers that cannot be finalized from this source ZIP alone

1. Runtime `MobileAds.getVersion()` value and exact resolved GMA/UMP/Cast artifacts plus all transitive dependencies in the final Release variant.
2. Exact Play Data Safety answers for collection, sharing, purposes, optionality, ephemeral processing, and deletion. In particular, review the POFRA Connect sender-to-receiver URL/title transfer against Google's separate collection and sharing definitions.
3. The final merged Release manifest and SDK-contributed permissions/components.
4. Whether the final set of data categories is encrypted in transit. GMA and Cast SDK disclosures describe encrypted SDK telemetry; POFRA Connect and user-selected HTTP media sources are not encrypted.
5. AdMob account configuration, regional Privacy & Messaging messages, consent test results, and production/test ad-unit choice.
6. Target audience, child-directed status, distribution countries, and the actual legal publisher/data-controller identity.
7. Any website analytics, hosting logs, support tools, or third-party services that operate outside this Android project.

## 6. Required release evidence

Archive the following before submitting the Play Console form:

- Final Release AAB and SHA-256 hash.
- Merged Release manifest.
- Resolved Release dependency report / SBOM and SDK inventory.
- Current, version-matched Google GMA/UMP data disclosure references and review date.
- Consent and privacy-options test notes/screenshots for intended test geographies.
- Confirmation of whether test or production ad units are used.
- Final hosted privacy-policy URL and exact published HTML copy.
- Confirmation that in-app policy, hosted policy, Play Data safety, and AdMob configuration agree.

## 7. Do not make these assumptions

- `INTERNET` permission alone does not describe all SDK data handling.
- `allowBackup=false` does not mean no data is processed by Google or media providers.
- Local playlist storage does not mean the app's developer receives the URL; the destination stream server receives a request when the user opens it.
- A URL can contain credentials or access tokens; if so, those may be sent to the URL's destination.
- Google TLS encryption for SDK traffic does not encrypt user-provided HTTP streams.
- UMP integration alone does not prove that AdMob messages are configured correctly or that legal consent requirements are met.
- A source manifest is not the merged Release manifest.
- This worksheet is not a completed Play Console declaration, legal opinion, or guarantee of Play approval.


## 8. P0 source revision — 26 November 2026

- Added an explicit GMA Next-Gen `RequestConfiguration` setting that disables optional Android coarse-location collection (`setCoarseLocationCollectionEnabled(false)`). POFRA still does not request location permission. This does not disable IP-derived approximate location or other GMA processing described by Google.
- Updated the in-app and hosted Privacy Policy text in English, Turkish, Spanish, and Arabic to explain the GMA coarse-location setting and Google's current Cast Sender telemetry disclosure.
- Hardened POFRA Connect receiver binding to the selected private LAN IPv4 address instead of all network interfaces.
- Added a four-client concurrency limit for the temporary receiver.
- Applied the five-invalid-PIN lockout to receiver-page GET attempts as well as POST PIN submissions; malformed JSON requests also count as failed attempts.
- Reduced the accepted request-header limit to 8 KiB and request-body limit to 16 KiB; oversized, incomplete, and unsupported transfer-encoding requests are rejected.
- Removed credential-bearing playlist/logo/media URL and exception details from selected network-related Logcat error paths.
- Static code changes are not a substitute for Gradle compilation or device testing. The Connect HTTP transport remains unencrypted by design and is disclosed as such.
- The final Data Safety form is **not yet ready to submit** until the Release AAB, merged manifest, resolved dependency graph, AdMob regional messages, and final treatment of POFRA Connect's user-initiated transfer have been verified.


## 9. Advertising age-choice data and routing — superseded historical note

The historical statements in this section are incorrect for the source ZIP reviewed on 28 November 2026. No age-choice screen, age preference, or age-based ad routing is implemented in `MainActivity.kt`. Do not use this section as a description of the current app.

- `under18` (including users who prefer not to state their age): all app features remain available; UMP and GMA are not initialized and no mobile ad requests are made.
- `adult`: the existing UMP consent flow is started; GMA initialization remains gated by `ConsentInformation.canRequestAds()`.
- Android TV continues to skip mobile ads and UMP.

No age-choice data is collected by the reviewed source.

The GMA Next-Gen artifact `com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk:1.7.0` is not present by that Maven coordinate in the current Google Play Families Self-Certified Ads SDK list reviewed on 27 November 2026. The current policy permits a mixed-audience app to use a non-certified SDK only for users who are not children; ads shown to children or users of unknown age must come exclusively from self-certified SDK versions. The current source does not implement this suppression. Re-check the live Families SDK list before every release because certification can change.

Official current list: https://support.google.com/googleplay/android-developer/answer/12955712
Families mixed-audience requirements: https://support.google.com/googleplay/android-developer/answer/9893335
