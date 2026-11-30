# POFRA age screen and Families advertising revision

Date: 28 November 2026

## Implemented in source

- Added one-time date-of-birth age screening to the shared `MainActivity`, so it applies to Android phones/tablets and Android TV.
- The screen uses blank day/month/year NumberPickers, is localized in Turkish, English, Spanish, and Arabic, and is navigable with touch or Android TV D-pad.
- The exact date is used only in memory to calculate an age category. The code does not save the date, include it in logs, or send it to POFRA servers or the ad SDK.
- Only `age_group=child` or `age_group=adult` is stored in the existing app-private preferences.
- The age screen is shown only when no valid category exists; existing installs receive it once after this update.
- Android TV continues to skip mobile ad/UMP initialization and has no ad requests.
- Migrated mobile ads from GMA Next-Gen 1.7.0 to `com.google.android.gms:play-services-ads:25.5.0`, which is in the current Families self-certified list under the AdMob Maven artifact/version rule.
- Preserved the home banner and hamburger-menu native ad placements and retained official Google demo ad unit IDs (`USE_TEST_ADS = true`).
- Under-18 ad requests are configured with `AgeRestrictedTreatment.CHILD` and max ad rating `G`.
- 18+ ad requests are configured with `AgeRestrictedTreatment.UNSPECIFIED` and max ad rating `T`, excluding MA-rated ads.
- Under-18 UMP requests are tagged with `setTagForUnderAgeOfConsent(true)`; Google's UMP documentation states that this prevents UMP from requesting consent directly from that user. Legal/parental consent obligations still require jurisdiction-specific review.
- Updated in-app Privacy Policy and User Agreement text and the four-language website HTML pages.

## Why the SDK was changed

Google Play's Families Self-Certified Ads SDK list includes `com.google.android.gms:play-services-ads` version 19.0.0 or later. The GMA Next-Gen Maven coordinate previously used by POFRA is not present in the current list. For child ad requests, the project now uses the AdMob SDK artifact currently listed by Google Play. Google currently describes Next-Gen as its preferred general Android SDK, but that does not make it Families self-certified by default.

Google references:
- Families policy: https://support.google.com/googleplay/android-developer/answer/9893335
- Self-certified SDK list: https://support.google.com/googleplay/android-developer/answer/12955712
- GMA Legacy targeting: https://developers.google.com/admob/android/targeting
- UMP under-age-of-consent: https://developers.google.com/admob/android/privacy/gdpr

## Important unresolved policy blocker: external media content

POFRA is a general-purpose player for user-supplied IPTV/M3U/media URLs. It does not select, curate, verify, moderate, or filter the streams users add. The Families policy separately requires content accessible to child target audiences to be appropriate for children. A neutral age screen and Families self-certified ad SDK do not make uncontrolled external streams child-appropriate.

Therefore:
- The source now implements age-based ad request treatment, but this is not a declaration of Google Play Families approval.
- Do not select child age groups in Play Console or claim Families compliance until the publisher has established that all content accessible to children is appropriate and that the app meets all Families requirements.
- If POFRA cannot control or otherwise ensure child-appropriate access to user-supplied media, the publisher must reconsider whether children are genuinely an intended target audience and declare only age groups supported by the actual product.
- Obtain legal/policy review for local definitions of children, parental consent, UMP under-age treatment, and the app's external-content model.

## Website legal files

Updated source files in the project root:
- `privacy-policy-tr.html`, `privacy-policy.html`, `privacy-policy-es.html`, `privacy-policy-ar.html`
- `terms-of-use-tr.html`, `terms-of-use.html`, `terms-of-use-es.html`, `terms-of-use-ar.html`

The pages describe local-only DOB processing, local age-category storage, child/adult ad treatment, UMP, and the limitation that age-based ad settings do not filter user-supplied streams. English pages are also copied to `website-legal/en/` to match the in-app `/en/` URLs.

## Build and test status

This revision is source-level only. It is not a signed APK/AAB and is not Google Play approved. A Gradle build was attempted in the packaging environment, but the Gradle 9.6.0 wrapper distribution could not be downloaded because DNS/network access to `services.gradle.org` was unavailable (`UnknownHostException`). Therefore no full Gradle compilation, AAB generation, emulator test, or physical-device test is claimed. XML and HTML parsing plus source-level assertions were completed.

Required before release:
1. Gradle Sync and Debug/Release compilation.
2. Test the age screen on Android mobile and TV, including remote focus, all four languages, RTL, leap dates, invalid dates, and the 17/18 boundary.
3. Inspect SharedPreferences, logs, network traffic, and backups to confirm no exact DOB is persisted or transmitted.
4. Verify child/adult RequestConfiguration is set before the first ad request.
5. Test UMP in all target regions and confirm parental/age-of-consent obligations with counsel.
6. Test banner/native ads with test IDs on physical mobile devices; verify Android TV requests no ads.
7. Inspect merged manifest, exact resolved dependency graph, and final Release AAB.
8. Complete Google Play Data safety, Target audience and content, content rating, ads, and any Families declarations.
9. Resolve child suitability of external IPTV/media content before declaring children as a target audience.
10. Deploy and verify the eight legal pages and English `/en/` aliases over HTTPS.
