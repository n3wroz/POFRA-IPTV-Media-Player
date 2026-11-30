> **Historical audit — superseded by the 28 November 2026 age-screen / Families ads revision.** This file records an earlier source state. For current behavior, use `AGE_SCREEN_AND_FAMILIES_ADS_REVISION_2026-11-28.md`, `POFRA_ADMOB_AND_LANGUAGES_NOTES.md`, and `DATA_SAFETY_REVIEW_2026-11-28.md`.

# POFRA IPTV Media Player — Google Play pre-publication policy audit

**Audit date:** 27 November 2026  
**Reviewed source:** `POFRA_Media_Player_Privacy_Legal_Final_Revision.zip`  
**Package:** `com.pofra.media`  
**Status:** Preliminary source-and-document review; **not** legal advice, Play approval, or a completed Play Console declaration.

## Publisher information confirmed by the user

- `N3WROZ Interactive` is a personal/independent developer brand, not a separate company.
- Privacy and copyright contact: `n3wroz.dev@gmail.com`.
- The email is already present in all eight HTML legal pages and in the in-app legal text; this revision standardizes the brand description and removes wording that could imply a corporation.
- The individual developer name supplied for public identity is Harun Evik; any legally required postal details must still be confirmed and must not be fabricated.

## Findings confirmed in the supplied project

1. The project includes Privacy Policy and User Agreement documents in Turkish, English, Spanish, and Arabic, both in-app and as eight standalone HTML files.
2. The Privacy Policy describes local playlist sources, favorites, history and preferences; user-provided URLs may contain credentials; the app has no app-owned account/sync backend in the reviewed source; Android backup is disabled; user-selected media endpoints receive requests; HTTP streams are unencrypted; Google Mobile Ads / UMP are integrated on mobile; mobile ads/UMP are skipped on Android TV.
3. The source currently has `USE_TEST_ADS = true` and selects Google's demo banner/native ad unit IDs. This is a development configuration, not the final production ad setup.
4. The manifest has `INTERNET`, `allowBackup=false`, and `usesCleartextTraffic=true`. The last setting is intentional for HTTP stream compatibility but means HTTP media traffic is not protected by transport encryption.
5. The publisher confirms `N3WROZ Interactive` is an independent personal developer brand, not a separate company. The confirmed privacy/copyright contact is `n3wroz.dev@gmail.com`. The individual developer name supplied for public identity is Harun Evik; any legally required postal details remain unprovided.
6. All eight public HTML policy/agreement pages contained a malformed nested anchor in the POFRA product-page link. This revision corrects that markup to `https://n3wroz.com.tr/pofra-media-player/`.

## Risk / action register

| Area | Current finding | Required before release |
|---|---|---|
| Publisher identity | Independent personal developer brand and contact email are confirmed; individual developer name Harun Evik is supplied; postal contact details are not yet supplied. | Confirm whether the individual legal publisher name and postal details must be disclosed publicly under applicable rules; add them only when supplied and verified. Do not invent these details. |
| Privacy policy URL | HTML files are in the ZIP; this does not prove they are hosted publicly. | Deploy the policy pages; verify public HTTPS, worldwide access, no login/geofencing, and enter the exact Privacy Policy URL in Play Console. |
| Data Safety | `DATA_SAFETY_REVIEW.md` is explicitly an evidence worksheet, not a completed declaration. | Inspect final Release AAB, merged manifest, resolved dependency graph and exact SDK versions; then complete Data Safety consistently with actual SDK and app behavior. |
| Google Ads / UMP | Test ad units are selected; AdMob regional messages and live configuration are not evidenced. | Verify AdMob app/ad unit IDs, region messages, consent flow and privacy-options entry point; keep test IDs for QA and use production IDs only in the deliberate production build. Declare that the app contains ads. |
| Playlist URL privacy | URLs can contain usernames, passwords, tokens or sensitive query parameters and are stored locally; destination servers receive requests when opened. | Keep the warning prominent; do not log full credential-bearing URLs; verify all code paths and backups on the final build. |
| HTTP streams | Cleartext HTTP is permitted. | Explain the trade-off clearly; prefer HTTPS. Decide whether HTTP support is essential. Do not claim all traffic is encrypted. |
| Copyright / IP | Agreement allocates responsibility for user-added content; no evidence in this ZIP proves rights to every bundled logo, font, icon, screenshot, or store asset. | Confirm asset provenance and licenses. Do not bundle or promote unauthorized channel lists, streams, films, series, logos or artwork. A user-responsibility clause does not cure infringement by the app or listing. |
| Third-party licenses | Direct dependency notices are listed, but no resolved release SBOM/license report is included. | Generate the resolved Release dependency/license report and include all required notices. Confirm original artwork ownership. |
| Target audience | Audience / child-directed distribution is not established by source alone. | Choose the actual target audience and content rating in Play Console; reassess ads and data handling if children are included. |
| Legal terms | Terms contain general user obligations and consumer-rights caveats, but no jurisdiction-specific legal review is evidenced. | Have the final terms reviewed for the publisher's country and intended distribution countries. |

## Important interpretation

- A disclaimer that the app does not supply channels or streams is useful only if the app's actual behavior, marketing, screenshots, store description, and bundled resources consistently support that statement.
- A clause assigning responsibility to users does not authorize the developer to include infringing material or encourage infringement.
- Local storage does not mean no data is processed by third parties: media endpoints and advertising SDKs have separate data flows.
- `allowBackup=false` does not eliminate SDK data processing or network disclosures.
- UMP integration alone does not prove that consent messages are configured correctly for every intended region.
- This source review cannot establish what Play Console will approve.

## Evidence still missing

- Individual legal publisher/data-controller name and any legally required postal contact details.
- Final hosted Privacy Policy URL(s) and deployment verification.
- Final Release AAB, merged manifest, resolved dependency report / SBOM.
- Version-matched GMA Next-Gen and UMP data disclosure evidence for the exact resolved artifacts.
- AdMob account configuration and regional consent-message test evidence.
- Play Console Data Safety, Ads, target-audience, content-rating and app-access declarations.
- Proof of rights/licenses for every bundled and store-listing asset.
- Legal review for relevant jurisdictions and manual phone / Android TV tests.

## Official Google Play references checked

- User Data / Privacy Policy / Data Safety: https://support.google.com/googleplay/android-developer/answer/10144311
- Prepare app for review / Ads declaration: https://support.google.com/googleplay/android-developer/answer/9859455
- Intellectual Property: https://support.google.com/googleplay/android-developer/answer/9888072
- Ads: https://support.google.com/googleplay/android-developer/answer/9857753



## Global distribution review — 27 November 2026

A separate internal jurisdiction matrix and final release-readiness audit have been added. The public privacy pages and in-app privacy text now describe:
- no age-choice screen or stored age-selection data exists in the reviewed source;
- current mobile ad flow is not age-routed; mixed child/adult audience compliance remains unresolved;
- privacy-rights request route and regulator complaint rights where applicable;
- the individual developer / independent brand relationship;
- Google and user-selected media providers as third-party recipients with their own processing roles;
- international processing and the need to publish verified EU/UK representative details if legally required.

This does not establish complete worldwide legal compliance. Before enabling EU/EEA and UK distribution, assess territorial scope and the EU/UK representative requirements. If a representative is required, appoint one in writing and publish verified contact details before distribution. Also complete the UK Children's Code assessment because the publisher intends to include 13–17-year-olds. Review US COPPA and state privacy laws, Brazil LGPD, Canadian federal/provincial privacy laws, Australian Privacy Act, and all other countries actually enabled in Play Console.

The source reviewed on 28 November 2026 does not include a neutral age screen or age-based ad routing. The current GMA Next-Gen integration must not be assumed Families-certified. If children remain in the declared target audience, implement a compliant neutral age screen and ad routing or migrate to an appropriate Families Self-Certified Ads SDK before serving ads to children or users of unknown age. This is not a complete COPPA, GDPR, UK Children's Code, or global privacy compliance determination.
