> **Historical audit — superseded by the 28 November 2026 age-screen / Families ads revision.** This file records an earlier source state. For current behavior, use `AGE_SCREEN_AND_FAMILIES_ADS_REVISION_2026-11-28.md`, `POFRA_ADMOB_AND_LANGUAGES_NOTES.md`, and `DATA_SAFETY_REVIEW_2026-11-28.md`.

# POFRA — final pre-release audit (27 November 2026)

**Project root:** `POFRA_IPTV_Media_Player/`  
**Application ID:** `com.pofra.media`  
**Version in source:** `1.0.0` / `versionCode 1`  
**Target SDK:** 36  
**Review basis:** static inspection of the latest project ZIP and documentation.  
**Status:** final source/documentation review completed; **not yet release-ready** until the P0 items below are closed.

## 1. Historical revision claims (not all verified)

- The Android Studio project root folder is `POFRA_IPTV_Media_Player`; application ID, namespace, package paths, and in-app product name are unchanged.
- Updated README extraction/open-project instructions.
- **Superseded / incorrect:** this historical audit claimed a mobile first-launch advertising age-choice screen existed. The 28 November review found no such UI, preference, or ad routing in `MainActivity.kt`.
- Expanded the Privacy Policy in Turkish, English, Spanish and Arabic, both hosted HTML and in-app text, with age/ad routing, rights requests, data-controller identity, third-party roles and international processing.
- Added a global jurisdiction matrix and this final audit.
- No playback, playlist, favorites, history, Cast, POFRA Connect, QR, or cache functionality was intentionally changed.
- No dependency or manifest permission was added or removed.

## 2. P0 — must close before public release

1. **Compile and build the Release variant.** This ZIP has not been compiled by this revision process. Run Gradle Sync, Make Project, tests if available, and build a signed Release AAB. Static inspection is not a successful build.
2. **Resolve mixed-audience ad compliance.** The current source has no age screen; the mobile GMA Next-Gen integration is not listed in the current Families Self-Certified Ads SDK list. Do not serve its ads to children or users of unknown age until a compliant neutral age-screen/routing solution or certified SDK integration is implemented.
3. **Target-audience suitability.** The publisher intends 13–15, 16–17 and 18+. POFRA is a general-purpose player for user-supplied media, which may contain content unsuitable for minors. Document why the app, onboarding, store listing, default experience and safeguards are genuinely appropriate for each selected age group. If that cannot be substantiated, revise the Play Console target-audience declaration before submission.
4. **EU representative assessment.** Determine whether GDPR Article 3(2) applies and whether Article 27's exception applies. If a representative is required, appoint an EU representative in writing and publish verified contact details before enabling EU/EEA distribution.
5. **UK representative assessment.** Separately determine whether UK GDPR Article 3(2) and Article 27 apply. If required, appoint a UK representative in writing and publish verified details before UK distribution.
6. **UK Children's Code.** If the service is likely to be accessed by children, complete a child-focused DPIA/risk assessment. No age-choice screen is present in the reviewed source, and an ad-routing measure would not by itself complete a Children's Code assessment.
7. **Global legal review.** Review the country matrix for every country enabled in Play Console. The matrix covers EU/EEA, UK, US, Brazil, Canada and Australia at a high level; it is not exhaustive.
8. **Data Safety.** Obtain the final Release AAB, merged Release manifest and resolved dependency/SBOM report. Complete Play Console Data safety from actual app and SDK flows, including GMA, UMP, Cast, user-selected URLs and POFRA Connect. The worksheet is not the form.
9. **AdMob configuration.** Verify the real AdMob account, app ID, production ad units, regional Privacy & Messaging messages, UMP privacy-options entry point and test results. `USE_TEST_ADS = true` remains enabled; keep it for QA and deliberately change it only in the production release build.
10. **Website deployment.** Upload all eight HTML legal pages to the public site, verify each URL over HTTPS from outside the developer session, confirm no login/geoblocking, and enter the exact Privacy Policy URL in Play Console.
11. **Signing.** Confirm the release keystore, alias, passwords and backup are secure. Do not commit `key.properties` or keystore files to GitHub. Enable Play App Signing as appropriate.
12. **Assets and licences.** Verify rights and licence notices for every bundled icon, font, logo, screenshot, banner and store-listing asset. User-responsibility terms do not cure infringement in bundled assets or marketing.
13. **Store declarations.** Complete Ads declaration, content rating, target audience, app access, Data safety, privacy policy and country availability consistently.
14. **Device verification.** Re-test mobile and Android TV, including POFRA Connect, Cast, QR permissions, remote navigation, network failure and local HTTP warnings on the final Release build.

## 3. Technical facts to preserve

- `applicationId`: `com.pofra.media`; `minSdk`: 24; `targetSdk`: 36.
- `versionName`: `1.0.0`; `versionCode`: `1`.
- Declared versions: Media3 `1.11.1`, GMA Next-Gen `1.7.0`, UMP `4.0.0`, Cast `22.3.0`, ZXing Android Embedded `4.3.0`.
- `USE_TEST_ADS = true`.
- Source manifest: `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, optional camera; `allowBackup=false`; `usesCleartextTraffic=true`.
- HTTP streams and POFRA Connect local HTTP are not encrypted.
- No app-owned account or cloud playlist sync was found in the reviewed source.
- Playlist URLs may contain credentials or tokens; do not expose them in logs or support messages.

## 4. Build / test status

No Gradle compilation, signed AAB generation, Play Console submission, external website deployment, or Google Play approval is claimed by this audit. ZIP integrity is not a build test.

## 5. Release decision

**Do not call this package a production-ready release yet.** It is the final policy/source revision candidate. Move to the Release phase only after all P0 items are checked and the Release AAB passes compilation, device testing, Data safety reconciliation and market-specific legal review.
