# Independent source review — 28 November 2026

## Scope and result

The uploaded `POFRA_Media_Player` source archive was inspected against its current Kotlin source, Gradle dependencies, manifest, README, and public legal HTML files. The age-screen / advertising implementation described in this revision is present in the source. No playback, playlist, favorites, history, Cast, POFRA Connect, or layout implementation was changed during this independent review.

## Source facts verified

- The phone/tablet and Android TV variants use the shared `MainActivity`; the first-run date-of-birth screen is implemented there and is localized in Turkish, English, Spanish, and Arabic.
- The screen uses day, month, and year `NumberPicker` controls. It rejects missing, invalid, and future dates. The entered date is used in memory to calculate the age band; the code persists only `age_group=child` or `age_group=adult` in app-private preferences.
- Mobile ad requests are configured before `MobileAds.initialize`: `CHILD` + maximum `G` for the child band; `UNSPECIFIED` + maximum `T` for the adult band.
- UMP is refreshed on mobile launch. The child band sets UMP's under-age-of-consent request flag. This is a technical setting, not a substitute for parental authorization or jurisdiction-specific legal compliance.
- Android TV displays the age screen but skips mobile GMA and UMP initialization; no TV ad placement/request is implemented in the inspected source.
- The project declares `com.google.android.gms:play-services-ads:25.5.0` and `com.google.android.ump:user-messaging-platform:4.0.0`. `USE_TEST_ADS = true` remains set, and Google demo banner/native ad unit IDs are selected.
- The existing mobile banner and native ad placements remain in their prior locations.
- The source manifest disables Android backup and retains cleartext traffic support for user-supplied HTTP streams and the local POFRA Connect receiver. The privacy notice discloses that local POFRA Connect HTTP traffic is not encrypted.

## Families SDK reference check

On 28 November 2026, Google's Families Self-Certified Ads SDK list showed the AdMob Maven artifact `com.google.android.gms:play-services-ads` at version `19.0.0 or later`. Google's SDK Index showed `25.5.0` as the latest version of the AdMob SDK. This supports the project's selected Maven coordinate/version against the published version threshold at the time of this check; publishers must re-check the live list and SDK Index before each release.

Official references:
- https://support.google.com/googleplay/android-developer/answer/12955712
- https://play.google.com/sdks/details/com-google-android-gms-play-services-ads
- https://developers.google.com/admob/android/targeting

## Website legal files

The archive contains eight standalone legal pages in four languages:
- Privacy Policy: Turkish, English, Spanish, Arabic.
- User Agreement / Terms of Use: Turkish, English, Spanish, Arabic.

It also contains two English `/en/` aliases used by the in-app English legal links. The eight root legal pages and their `website-legal/` copies are byte-for-byte identical. The legal pages describe the DOB flow, local age-band storage, child/adult ad treatment, SDK versions, UMP, Android TV's no-ad behavior, and the important limitation that age classification does not filter user-added IPTV/media sources.

The website pages are source files only; they are not published by this ZIP. Upload the eight root pages to the website public root and the two aliases to `/en/`, then verify all ten HTTPS URLs and language navigation.

## Important policy limitation

The age screen and a Families-listed ad SDK do not make POFRA a Families-compliant app automatically. POFRA plays user-supplied IPTV/M3U/media sources and does not curate, review, moderate, or filter those streams. Before declaring child age groups as a target audience in Play Console, the publisher must resolve how child-appropriate access to external user-supplied content is ensured. Do not claim Families approval based only on the SDK or age-screen implementation.

## Build and runtime verification status

A Gradle build was attempted with the supplied Gradle 9.6.0 wrapper. The wrapper attempted to download Gradle from `services.gradle.org`, but the environment could not resolve that host (`UnknownHostException`). Therefore this review does **not** claim a successful Gradle Sync, APK/AAB build, emulator test, physical-device test, or Google Play approval.

Before release:
1. Complete Gradle Sync and Debug/Release builds in Android Studio with network access.
2. Test the DOB screen on mobile and Android TV remotes in all four languages, including RTL, invalid dates, leap dates, and the 17/18 boundary.
3. Confirm age treatment is applied before every ad request and verify test banner/native ads on physical mobile devices.
4. Confirm TV makes no ad requests.
5. Inspect the merged Release manifest, resolved dependency graph, and final AAB; complete Play Console Data safety from those artifacts.
6. Resolve external-stream content suitability and make an accurate Play Console target-audience declaration.
7. Publish and test all ten legal URLs over HTTPS.

