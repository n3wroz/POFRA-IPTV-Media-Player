# POFRA IPTV Media Player — age screening, AdMob, UMP, languages, and release notes

Revision: 28 November 2026

## Age-screen implementation

- A neutral date-of-birth screen is shown once on first launch on Android phones/tablets and Android TV.
- The screen has blank day, month, and year selectors (no prefilled age or suggested qualifying date) and is localized in Turkish, English, Spanish, and Arabic.
- The date is processed only in memory on the device to calculate an age category. The exact date is not stored in preferences, logged, or sent by POFRA to its servers or the advertising SDK.
- Only `child` (under 18) or `adult` (18 and over) is stored in the app's private preferences.
- The date screen is mandatory before the main app flow. If no valid date is selected, no age category is saved and no ad SDK is initialized.
- Android TV uses the same age gate with remote-friendly NumberPicker controls. TV continues to skip mobile ads and UMP.

## Advertising SDK and Families treatment

- Mobile dependency: `com.google.android.gms:play-services-ads:25.5.0` (Google Mobile Ads SDK Legacy).
- Consent dependency: `com.google.android.ump:user-messaging-platform:4.0.0`.
- Google Play's current Families Self-Certified Ads SDK list includes the AdMob Maven artifact `com.google.android.gms:play-services-ads` at version 19.0.0 or later. Recheck the official list before every release; certification is version/list dependent.
- The Google Mobile Ads SDK Legacy is not supported on Android TV. This project does not request ads on Android TV.
- Under-18 users: UMP request is tagged under the age of consent; ad requests use `AgeRestrictedTreatment.CHILD` and maximum ad content rating `G`. Personalized advertising and remarketing are disabled by Google's child treatment. No MA-rated content is requested.
- 18+ users: ad requests use `AgeRestrictedTreatment.UNSPECIFIED` and maximum ad content rating `T`. This excludes MA-rated ads while allowing general/teen-rated inventory.
- UMP consent update and form flow must still be tested in every intended distribution region. The UMP under-age tag is a technical setting, not a substitute for parent/guardian authorization or legal review.
- `USE_TEST_ADS = true` remains enabled. Google demo banner and native ad unit IDs are used. Do not switch to production IDs until AdMob setup, privacy messages, test results, and publisher approval are complete.
- Existing mobile placements remain: home banner and hamburger-menu native ad. Android TV has no ad placement in this source.
- The GMA Next-Gen dependency has been removed because the current Google Play Families self-certified SDK list does not include that Maven artifact. The app now uses the listed AdMob Legacy artifact for mobile ad requests to children. Google currently recommends Next-Gen as its preferred general Android SDK; this project chooses the Legacy artifact specifically because its Families self-certified listing is the relevant policy requirement. Reassess this if Google updates the Families list.

## Critical Families content-suitability blocker

The age screen and certified ads SDK address age routing and child-safe ad requests only. POFRA is a player for user-supplied IPTV/M3U/media URLs and does not curate, verify, moderate, or filter the external content. Google Play Families policy separately requires content accessible to child target audiences to be appropriate for children. A date-of-birth screen and a certified ads SDK do not solve that content requirement.

Before selecting child age groups in Play Console or claiming Families compliance, the publisher must decide whether the app can genuinely be made appropriate for children and add/verify suitable safeguards for user-supplied streams. If this cannot be established, do not declare children as a target audience merely to serve child-rated ads; choose the actual target audience honestly and seek legal/policy review.

## Privacy and data disclosures

- Exact DOB is not persisted or transmitted by POFRA; only the calculated category is stored locally.
- The age category is a device-local setting and is removed when app data is cleared or the app is uninstalled.
- Google's current Google Mobile Ads SDK Legacy 25.5.0 Play data disclosure describes automatic collection/sharing of IP address, app interactions, diagnostic information, and device/account identifiers for advertising, analytics, and fraud prevention. TLS is used in transit according to Google.
- The developer must complete Play Console Data safety from the final Release AAB, merged manifest, resolved dependency graph, SDK disclosures, and actual ad configuration. Do not treat this note as a completed Data safety declaration.
- Website and in-app privacy/user agreement texts are updated in Turkish, English, Spanish, and Arabic. They must be published and checked at their final HTTPS URLs before Play submission.

## App configuration retained

- Application ID: `com.pofra.media`
- `minSdk = 24`, `compileSdk = 37`, `targetSdk = 36`
- `versionName = 1.0.0`, `versionCode = 1` (increment before uploading an update if this package follows a previously uploaded version)
- Android TV still skips mobile ad and UMP initialization.
- Playback, playlists, favorites, history, Cast, POFRA Connect, player layouts, and existing ad placement locations are intended to remain unchanged.

## Manual verification still required

1. Gradle Sync and Debug/Release build using the required Android SDK/JDK.
2. Test first-run age screen on multiple phone sizes, touch, landscape, Arabic RTL, and Android TV remote navigation.
3. Test valid, invalid, leap-day, future, and boundary dates (17/18).
4. Verify the exact DOB is not present in SharedPreferences, logs, network requests, backups, or analytics; only `age_group` should persist.
5. Verify under-18 requests are configured as CHILD/G and adult requests as UNSPECIFIED/T before the first ad request.
6. Test UMP behavior and privacy options in all intended regions; confirm parent/guardian and age-of-consent requirements with counsel.
7. Verify banner/native test ads and menu lifecycle on real mobile devices. Android TV must make no ad requests.
8. Inspect the final merged Release manifest and dependency graph; complete Play Console Data safety, target audience, content rating, ads, and Families declarations.
9. Resolve the external user-supplied stream content-suitability issue before declaring children as a target audience.
10. Publish and verify all eight public legal HTML pages plus the English `/en/` aliases.

## Official references

- Google Play Families Policy: https://support.google.com/googleplay/android-developer/answer/9893335
- Families Self-Certified Ads SDK list: https://support.google.com/googleplay/android-developer/answer/12955712
- Target audience and content: https://support.google.com/googleplay/android-developer/answer/9867159
- Google Mobile Ads SDK targeting: https://developers.google.com/admob/android/targeting
- Google Mobile Ads SDK Legacy data disclosure: https://developers.google.com/admob/android/privacy/play-data-disclosure
- Google UMP / GDPR and under-age-of-consent: https://developers.google.com/admob/android/privacy/gdpr
