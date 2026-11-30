> **Historical audit — superseded by the 28 November 2026 age-screen / Families ads revision.** This file records an earlier source state. For current behavior, use `AGE_SCREEN_AND_FAMILIES_ADS_REVISION_2026-11-28.md`, `POFRA_ADMOB_AND_LANGUAGES_NOTES.md`, and `DATA_SAFETY_REVIEW_2026-11-28.md`.

# POFRA IPTV Media Player — privacy and terms release review

**Review date:** 26 November 2026  
**Application ID:** `com.pofra.media`  
**Individual developer:** Harun Evik  
**Developer brand shown in app:** N3WROZ Interactive  
**Privacy contact:** n3wroz.dev@gmail.com  
**Primary official website:** https://n3wroz.com.tr/  
**Primary product page:** https://n3wroz.com.tr/pofra-media-player/

This is an internal engineering/publisher review, not a public policy and not legal advice.

## User-facing documents prepared in this revision

- In-app Privacy Policy: Turkish, English, Spanish, and Arabic.
- In-app User Agreement / Terms of Use: Turkish, English, Spanish, and Arabic.
- Public HTML Privacy Policy: `privacy-policy.html` (English), plus `privacy-policy-tr.html`, `privacy-policy-es.html`, and `privacy-policy-ar.html`.
- Public HTML User Agreement: `terms-of-use.html` (English), plus `terms-of-use-tr.html`, `terms-of-use-es.html`, and `terms-of-use-ar.html`.
- `docs/DATA_SAFETY_REVIEW.md`: internal evidence worksheet only; it is not a completed Play Console declaration.

## Implementation facts used for drafting

- POFRA plays local media selected by the user and user-provided media / M3U / M3U8 links. It does not provide channels, films, series, subscriptions, or streams.
- Saved playlist sources, favorites, playback history, and preferences are stored in app-private SharedPreferences.
- A user-provided playlist URL may include credentials, tokens, or sensitive query parameters.
- The reviewed source does not implement user accounts or an app-owned synchronization backend.
- `android:allowBackup="false"` is set in the source manifest.
- The source manifest declares `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, and `CAMERA`, and sets `android:usesCleartextTraffic="true"`. Camera access is used by the QR scanner to read a POFRA Connect code selected by the user.
- Local files are selected through Android's system file picker.
- HTTP media URLs are supported; HTTP is not encrypted. The app's policy must not imply all network traffic is encrypted.
- Google Mobile Ads GMA Next-Gen `1.7.0` and Google UMP `4.0.0` are declared.
- `USE_TEST_ADS = true`; the source selects Google's official test banner/native ad unit IDs.
- The source has no age-choice screen or age-based ad routing. UMP consent information is refreshed on mobile app launch; GMA initialization remains gated by `canRequestAds()`.
- The reviewed source skips mobile ad and UMP initialization on Android TV.
- Google Play services Cast Sender SDK `22.3.0` and ZXing Android Embedded `4.3.0` are now declared.
- POFRA Connect lets Android phones, tablets, and Android TV devices act as sender or receiver. Receiver mode opens a temporary local HTTP listener and displays a device-specific QR code with the local IP, temporary port, and six-digit PIN. The PIN is valid for up to 10 minutes and can be refreshed; five invalid PIN attempts stop the receiver. The sender transmits a media URL, title, and PIN over the same local network. The receiving device fetches the media directly from the URL.
- POFRA Connect does not transfer local file URIs or mirror the full screen. Google Cast sender uses Google's Default Media Receiver ID `CC1AD845`; it is not a registered POFRA Cast Connect receiver.
- The merged Release manifest and resolved dependency graph have not been generated in this review environment.

## Important version-specific Google disclosure caution

Google's current public GMA Next-Gen Data safety page describes its latest SDK version `20.4.0`, while this project declares `1.7.0`. The current page identifies categories such as approximate location inferred from IP, app interactions, diagnostics, and device/account identifiers. Do not treat the current latest-version disclosure as proof of the exact behavior of the older project artifact until the resolved dependency and version-specific documentation are checked.

## Publisher identity — partially confirmed

The publisher has confirmed that `N3WROZ Interactive` is an independent personal developer brand, not a separate company or registered legal entity. The confirmed privacy and copyright contact is `n3wroz.dev@gmail.com`. The public-facing documents identify the app, the independent developer brand, and this contact email. The individual developer name supplied for the public-facing identity is Harun Evik. Any postal/contact details required by Google Play or the laws of intended distribution countries have not been supplied; do not invent them. Confirm whether additional details must be displayed in the public policy or store listing before release.

## Hosting and Play Console requirements

Google Play requires a comprehensive privacy policy, accessible from inside the app and through the Play Console listing. The hosted page must be public, active, non-geofenced, non-editable as a standard webpage, and accessible without sign-in. The exact hosted URL must be entered in Play Console. The in-app text, hosted page, and Data safety answers must agree.

The HTML files in the ZIP are prepared for the website repository. Their presence in this Android project ZIP does not publish them to `n3wroz.com.tr`. After copying them to the website project and deploying, verify each final URL in a browser. Proposed root-level filenames are documented in `docs/POLICY_PUBLICATION_GUIDE.md`; do not enter a URL in Play Console until it has been deployed and tested.

## Required publisher checks before release

1. Confirm the individual legal publisher/data-controller name and any legally required postal/contact details; the brand and email are now confirmed.
2. Deploy the public HTML policies to the official website and test all links/translation pages.
3. Confirm the final Release AAB and merged manifest match the descriptions.
4. Confirm exact resolved GMA/UMP artifacts and their version-specific disclosures.
5. Configure and test AdMob Privacy & Messaging for all intended regions.
6. Complete Play Console Data safety based on the final AAB and SDK graph; do not copy the worksheet as a final answer.
7. Confirm target audience and whether child-directed distribution is intended.
8. Obtain jurisdiction-specific legal review where required.

## Scope preserved

The existing Media3/ExoPlayer playback engine, playlist parser, player controls, SharedPreferences keys, ad implementation, consent implementation, and app identity were retained. This revision adds connection controls to the mobile and TV headers, changes the main-menu row presentation, adds Cast sender and POFRA Connect networking/QR logic, and updates legal text/documentation. These additions have not yet passed a successful Android build or device regression test.

## Revision note — POFRA Connect and Google Cast (26 November 2026)

The in-app policy and all four public-language HTML policies were extended to disclose the new connection flows:

- POFRA Connect starts a temporary local HTTP receiver on the Android device selected by the user (phone, tablet, or Android TV). That device shows its own QR code with its local IP address, temporary port, and six-digit PIN.
- Another POFRA device scans the QR code and sends a media URL, title, and PIN to the receiver on the same local network. A laptop/desktop browser can also open the QR URL and submit a media URL. The receiving device fetches the media directly from the supplied source URL; the app does not upload the media file.
- The sender's local network address is processed as part of the connection. Local receiver traffic is unencrypted HTTP; other devices on the same network may be able to observe the QR/PIN or media URL.
- The PIN is intended to be valid for up to 10 minutes, and five invalid PIN attempts stop the receiver. The receiver is stopped when the app activity is destroyed.
- The QR scanner uses the device camera only to read the selected connection QR code. POFRA does not upload or store a camera image for this scan.
- Google Cast Sender SDK `22.3.0` is included with Google's Default Media Receiver ID `CC1AD845`. Google Play services and the selected receiver may process device/network/session information, media URL, title, and playback commands. The exact Data safety treatment must be verified against the final resolved SDK graph and current Google disclosures.
- POFRA Connect transfers media URLs and titles. It does not transfer local `content://` files and does not mirror the full phone, tablet, or computer screen.

This draft remains an internal review document, not a legal opinion. Confirm actual runtime behavior, final merged manifest, Google SDK disclosures, target countries, and the legal data-controller identity before publication.
