> **Historical audit — superseded by the 28 November 2026 age-screen / Families ads revision.** This file records an earlier source state. For current behavior, use `AGE_SCREEN_AND_FAMILIES_ADS_REVISION_2026-11-28.md`, `POFRA_ADMOB_AND_LANGUAGES_NOTES.md`, and `DATA_SAFETY_REVIEW_2026-11-28.md`.

# POFRA IPTV Media Player — closed-test policy handoff

**Date:** 27 November 2026  
**Source:** User-supplied project ZIP, statically inspected.  
**No playback, UI behavior, dependency, permission, or ad configuration was changed in this policy update.**

## Completed in this revision

- Added a four-language copyright / intellectual-property notice to the website User Agreement pages.
- Added the matching four-language notice to the in-app User Agreement text in `MainActivity.kt`.
- Updated the in-app and hosted legal-page dates to 27 November 2026.
- Removed generated sample unit/instrumentation test classes and an unused Android Studio backup-template XML containing a TODO.
- Removed stale one-off development handoff notes from the project root. Retained technical audits, signing instructions, policy documents, and release checklists.
- Added `docs/GOOGLE_PLAY_TARGET_AUDIENCE_DECISION_2026-11-27.md`, now recording the publisher's intended age groups.

## Intentionally not changed

- `USE_TEST_ADS = true` remains in place. It selects Google's demo ad unit IDs and should remain during closed testing. Before production, the publisher must deliberately switch to production ad units after AdMob / UMP configuration and a new release build.
- No age gate or “18+” label was added inside the app.
- No playback, playlist, favorite, history, Cast, POFRA Connect, QR, or cache behavior was changed.
- No Android dependency was added or upgraded.
- The Play Console has not been edited by this archive update.

## Publisher's target-audience decision

The publisher has approved the intended Play Console target groups **13–15, 16–17, and 18+**. The intention is to make the app available to both teenagers and adults. Do not enable **Restrict Minor Access**, and do not add an in-app 18+ access gate.

This is a recorded intention, not a determination that the app has already passed Google's suitability review. Before submitting, verify that the product, store listing, default experience, and safeguards are genuinely appropriate for every selected age group and intended region. Since POFRA plays user-supplied media that it does not curate, this review is particularly important.

Including 13–17-year-olds can trigger Families Policy requirements. Resolve the advertising SDK issue below before ads are served to children or users of unknown age. The target-audience choice must not be treated as permission to show ordinary ads to child users.

## Closed testing / Data safety

The internal-testing exemption does not automatically cover a closed-testing track. Complete the Data safety form for the closed track using the final Release AAB, merged manifest, and exact resolved SDK graph. This ZIP has not been compiled into a new APK/AAB, and no Play Console submission or approval is claimed.

## Before production

1. Verify the final Release AAB and merged manifest.
2. Check exact packaged GMA Next-Gen, UMP, Cast, and ZXing versions.
3. Resolve Families ad compliance for the declared mixed-age audience, including whether a neutral age screen and ad-request routing are required.
4. Configure and test AdMob Privacy & Messaging and the UMP privacy-options flow in relevant regions.
5. Complete the Play Console target-audience and content-rating declarations consistently with the publisher's decision and the app's actual suitability.
6. Deploy and verify all eight HTML pages over public HTTPS.
7. Enter the exact hosted Privacy Policy URL in Play Console.
8. Complete Data safety for the actual Release build and update it whenever SDKs/data flows change.
9. Obtain legal review for the intended countries and confirm any required publisher contact details.

This is an engineering/documentation handoff, not legal advice or a guarantee of Google Play approval.


## Global privacy and mixed-audience update — 27 November 2026

- Project root folder and README Project Structure root are now `POFRA_IPTV_Media_Player`; application ID, namespace, package paths, and in-app product name are unchanged.
- Public Privacy Policy pages and in-app privacy text have been expanded in Turkish, English, Spanish, and Arabic with privacy rights requests, international processing, controller identity, third-party roles and conditional representative disclosures. No age-choice/ad-routing flow is present in the current source.
- The current source does not implement an age choice or age-based ad routing. The mobile UMP/GMA flow runs without age differentiation; resolve mixed-audience Families compliance before child-directed distribution.
- No playback, playlist, favorites, history, Cast, POFRA Connect, QR, or cache behavior was intentionally changed.
- No dependencies or manifest permissions were added or removed.

This remains a source/documentation revision, not a compiled or device-verified release. See `docs/GLOBAL_PRIVACY_COMPLIANCE_MATRIX_2026-11-27.md` and `docs/RELEASE_READINESS_FINAL_AUDIT_2026-11-27.md` for unresolved market and release blockers.
