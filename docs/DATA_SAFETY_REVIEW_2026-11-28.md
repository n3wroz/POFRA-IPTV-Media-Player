# POFRA — Data safety review (28 November 2026)

This is an engineering evidence worksheet, not a completed Google Play Data safety declaration. Final answers must be based on the exact signed Release AAB, merged manifest, resolved dependency graph, AdMob account configuration, and actual behavior.

## Current source configuration

- Application ID: `com.pofra.media`
- GMA: `com.google.android.gms:play-services-ads:25.5.0` (Legacy)
- UMP: `com.google.android.ump:user-messaging-platform:4.0.0`
- Cast: `com.google.android.gms:play-services-cast-framework:22.3.0`
- QR: ZXing Android Embedded 4.3.0
- `USE_TEST_ADS = true`; official Google demo banner/native unit IDs are selected.
- Mobile: UMP is refreshed at launch; ads initialize only if `ConsentInformation.canRequestAds()` is true.
- TV: age screen appears, but mobile GMA/UMP are not initialized and no ads are requested.
- Age screen: first launch only; day/month/year are processed in memory. Exact DOB is not persisted, logged, or sent by POFRA. Only `age_group` (`child` / `adult`) is stored in app-private preferences.
- Child requests: `AgeRestrictedTreatment.CHILD`, maximum ad rating `G`, UMP under-age-of-consent tag true.
- Adult requests: `AgeRestrictedTreatment.UNSPECIFIED`, maximum ad rating `T`.

## Google Mobile Ads SDK Legacy 25.5.0 disclosure

Google's current disclosure for the Legacy SDK states that it automatically collects and shares the following data types for advertising, analytics, and fraud prevention:

| Data type / information | SDK disclosure summary | Purpose stated by Google |
|---|---|---|
| IP address | Device IP address; may be used to estimate general location | Advertising, analytics, fraud prevention |
| User product interactions | App launches, taps, video views, and interaction information | Advertising, analytics, fraud prevention |
| Diagnostics | App/SDK performance, crash logs, launch time, hang rate, energy usage | Diagnostics, advertising, analytics, fraud prevention |
| Device/account identifiers | Advertising ID, App Set ID, and applicable account-related identifiers | Advertising, analytics, fraud prevention |

Google states that data collected by the SDK is encrypted in transit using TLS. Advertising ID collection is optional and may be controlled by SDK features or manifest configuration; this project has not intentionally removed the `AD_ID` permission in this source revision. Check the merged manifest and exact resolved SDK behavior before completing the Play form.

Official disclosure: https://developers.google.com/admob/android/privacy/play-data-disclosure

## Age information

- Exact date of birth: entered into UI, processed locally in memory, not saved, logged, or sent by POFRA.
- Age category: `child` or `adult`; stored in Android app-private SharedPreferences so the gate is not shown every launch and ad treatment can be configured.
- The age category may still be personal data under applicable law. It is not sent to a developer-operated backend in the reviewed source.
- Clearing app data or uninstalling removes the locally stored category.
- Do not describe the app as collecting no age-related information: it stores the derived category.

## Other source-level data flows to include in final assessment

- User-supplied IPTV/M3U URLs and credentials are stored locally if the user saves them. When played, the remote media source receives network requests and may receive IP address and URL parameters.
- Favorites, playback history, saved playlist entries, and language preferences are stored locally.
- Camera permission is used by the QR scanner; the QR data is processed for pairing and the camera image is not uploaded by POFRA.
- POFRA Connect transfers media URLs, titles, and a temporary PIN over the local network using unencrypted HTTP. It does not upload media files to a POFRA server.
- Google Cast may process device, network, session, media URL/title, and diagnostics under Google's own terms.
- No user account or developer-operated playlist sync server is present in the reviewed source.

## Items that must be verified before submission

1. Run Gradle Sync and build the exact Release variant.
2. Inspect the final merged Release manifest and resolved dependency tree, including transitive SDKs and permissions.
3. Verify ad unit IDs and that test mode remains enabled during QA.
4. Confirm AdMob regional Privacy & Messaging settings and test UMP behavior.
5. Check whether the under-age-of-consent UMP tag is appropriate for every intended country and obtain legal advice for local consent ages/parental authorization.
6. Verify the ad request configuration is set before any banner or native request.
7. Inspect network traffic and preferences to confirm the exact DOB is not transmitted or persisted.
8. Complete Data safety questions for the app's own behavior and all SDKs; Google's disclosure is guidance, not an automatic answer key.
9. Resolve the Families content suitability issue: POFRA does not curate or filter user-supplied IPTV streams. Do not declare children as target audience or claim Families compliance until the app's content-access model is appropriate for children.
10. Confirm target audience, IARC content rating, ads declaration, app access, privacy policy URL, and any Families questions in Play Console.

## Official references

- Google Mobile Ads SDK Legacy Play data disclosure: https://developers.google.com/admob/android/privacy/play-data-disclosure
- Families Policy: https://support.google.com/googleplay/android-developer/answer/9893335
- Families Self-Certified Ads SDK list: https://support.google.com/googleplay/android-developer/answer/12955712
- UMP under-age-of-consent guidance: https://developers.google.com/admob/android/privacy/gdpr
- Target audience and content: https://support.google.com/googleplay/android-developer/answer/9867159
