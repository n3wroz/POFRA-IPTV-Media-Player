> **Historical note — superseded 28 November 2026:** This document describes the earlier decision state before the age-screen and Families advertising revision. The current implementation and unresolved policy blockers are documented in `AGE_SCREEN_AND_FAMILIES_ADS_REVISION_2026-11-28.md` and `POFRA_ADMOB_AND_LANGUAGES_NOTES.md`. Do not use this historical note as the current app behavior.

# Google Play target audience and advertising — corrected 28 November 2026

## Publisher's latest intention

The publisher says POFRA is intended for a broad audience, including young users and adults. This is an intention, not a completed or approved Play Console declaration. Select only age groups for which the actual product, user-supplied-content model, store listing, default experience, and safeguards are genuinely appropriate. Do not select every age group merely to maximize reach.

## Important current source-code finding

The reviewed `MainActivity.kt` does **not** implement an age-choice screen, neutral age screen, stored age selection, or age-based ad suppression. The mobile app requests UMP consent information on launch and initializes Google Mobile Ads when `ConsentInformation.canRequestAds()` is true. Android TV skips the mobile ads/UMP path.

Some earlier project notes incorrectly claimed that a one-time under-18 / 18+ ad choice had been implemented. Those claims were not supported by the source code and are superseded by this corrected note.

## Blocking advertising-policy issue for a child + adult audience

The project currently declares Google Mobile Ads Next-Gen `com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk:1.7.0`. The current Google Play Families Self-Certified Ads SDK list includes the legacy Google AdMob Maven artifact `com.google.android.gms:play-services-ads` at listed eligible versions, but does not list the Next-Gen artifact used by this project. Do not assume the Next-Gen artifact is Families-certified.

Google Play says that if an app's target audience includes children and older users, ads shown to children or users of unknown age must come exclusively from Families Self-Certified Ads SDK versions. It also requires age screening measures (for example, a neutral age screen) for mixed audiences. The current UMP consent flow is not an age screen and does not perform this routing.

**Therefore this project is not ready to serve its current standard GMA Next-Gen ad requests indiscriminately to a declared child-and-adult audience.** Before launch, choose and implement one compliant route: (a) a properly designed neutral age screen and routing so this non-listed SDK serves only users who are not children, while child/unknown-age users receive no ads or compliant certified ads; or (b) migrate to a suitable Families Self-Certified Ads SDK integration and implement all child-directed ad treatment, content rating, privacy, and data safeguards required by the SDK and law. Do not simply remove age screening while declaring children as a target audience.

If the publisher does not intend to design and safeguard the app for children, reassess the intended target audience honestly rather than declaring children just because the app is generally accessible. POFRA plays user-selected external media and does not curate that content, so age suitability needs particular attention.

## Required checks before Play Console submission

- Decide and accurately declare target age groups in Play Console.
- Resolve Families advertising compliance before serving ads to children or users of unknown age.
- Complete the content rating questionnaire accurately.
- Complete Data safety from the final signed AAB, merged manifest, and exact resolved SDK versions.
- Configure and test AdMob privacy messages for intended regions.
- Keep the public and in-app privacy notices consistent with the final SDK and ad behavior.

Official Google references:
- Target audience and app content: https://support.google.com/googleplay/android-developer/answer/9867159
- Families Policy: https://support.google.com/googleplay/android-developer/answer/9893335
- Families Self-Certified Ads SDK list: https://support.google.com/googleplay/android-developer/answer/12955712
- Data safety: https://support.google.com/googleplay/android-developer/answer/10144311
