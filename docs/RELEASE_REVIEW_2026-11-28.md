> **Historical audit — superseded by the 28 November 2026 age-screen / Families ads revision.** This file records an earlier source state. For current behavior, use `AGE_SCREEN_AND_FAMILIES_ADS_REVISION_2026-11-28.md`, `POFRA_ADMOB_AND_LANGUAGES_NOTES.md`, and `DATA_SAFETY_REVIEW_2026-11-28.md`.

# POFRA source review — 28 November 2026

## Changes made in this cleaned source package

- Corrected malformed section-heading HTML in all four localized User Agreement pages (Turkish, English, Spanish, Arabic).
- Removed stale project-document claims that a mobile age-choice screen had been implemented. The reviewed Kotlin source contains no such screen, preference, or ad-routing code.
- Corrected the current advertising-flow description in README and advertising notes: mobile UMP consent information is refreshed on launch; GMA initializes only when UMP reports `canRequestAds()`. Android TV skips mobile ads and UMP.
- Replaced the target-audience decision note with a current explanation of the publisher's broad-audience intention and the unresolved Google Play Families advertising requirement.
- Removed Android Studio, Gradle, Kotlin and prior build output folders, plus the machine-specific `local.properties`, from the distributable ZIP. These are generated/local files and are not needed to open the project in Android Studio.

## Important release blocker — do not ignore

The publisher intends a broad audience including young users and adults, and prefers ads to be shown generally. The current project uses Google Mobile Ads Next-Gen `ads-mobile-sdk:1.7.0`; this artifact is not listed in Google's current Families Self-Certified Ads SDK table. The source does not have a neutral age screen or child/unknown-age ad routing.

Google Play's current Families policy requires a mixed-audience app to use age screening and ensure ads shown to children or users of unknown age come exclusively from Families Self-Certified Ads SDK versions. Consequently, this source package must not be treated as ready to serve the current GMA Next-Gen ads indiscriminately to a declared child-and-adult audience. Resolve this before release by implementing compliant age-based ad routing or using a suitable certified ad SDK with the required child-directed treatment.

Official policy references:
- https://support.google.com/googleplay/android-developer/answer/9893335
- https://support.google.com/googleplay/android-developer/answer/12955712
- https://support.google.com/googleplay/android-developer/answer/9867159

## Other release tasks not completed by this source cleanup

- Android Gradle Sync and a successful Release build have not yet been confirmed.
- No signed APK/AAB has been produced. No signing key or passwords are included.
- The AdMob production/test ad-unit switch remains `USE_TEST_ADS = true`; Google demo ad unit IDs remain active. Do not assume production ads are enabled.
- Data Safety must be completed from the final signed AAB, merged manifest, exact SDK versions and actual AdMob configuration.
- Physical-device testing on Android phone/tablet and Android TV remains necessary.
- Public privacy policy pages must be updated on the website separately; editing this project ZIP does not publish website changes.

## Source integrity

No media playback, playlist, favorites, history, Cast, QR scanner, POFRA Connect, or ad initialization code was intentionally modified in this cleanup. The project source remains at `versionCode 1` / `versionName 1.0.0`.
