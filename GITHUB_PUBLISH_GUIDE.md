# GitHub publishing guide — POFRA IPTV Media Player

The project ZIP is prepared locally. It has **not** been pushed to GitHub by this workflow.

## Repository intent and license

- Repository visibility: **Public** (source can be read and inspected).
- Project licensing: **POFRA Source-Available License — All Rights Reserved** (`LICENSE`). If GitHub asks for a license classification, choose **Other / custom license**; do not select MIT, Apache, GPL, or another open-source license.
- This is **not an open-source license**. Viewing and private, non-commercial evaluation of an unmodified copy are permitted by the custom terms. Modification, derivative works, integration into another product, redistribution, republishing, sublicensing, public deployment, and commercial use require prior written permission.
- Third-party dependencies and assets retain their own licenses. Review `THIRD_PARTY_NOTICES.md` and confirm ownership of all original artwork before publishing.

## Create and publish the repository

1. Sign in to GitHub as the intended publisher and create a repository named `POFRA-Media-Player` with Public visibility.
2. Extract the ZIP and open `POFRA_IPTV_Media_Player` in GitHub Desktop or use Git from the `POFRA_IPTV_Media_Player` folder containing `.gitignore`, `README.md`, and `settings.gradle.kts`.
3. Review `LICENSE`, `LICENSE_SCOPE.md`, and `THIRD_PARTY_NOTICES.md` before the first commit.
4. Run a secret scan. Never commit `.jks`, `.keystore`, `key.properties`, passwords, tokens, `local.properties`, signing credentials, private keys, or private publisher information.
5. Check that no personal playlists, stream URLs, credentials, tokens, user logs, or test data are included.
6. Review all bundled artwork and confirm ownership or distribution permission.
7. Commit and push only after the checks above and the Android build/test steps are complete.

## Suggested repository metadata

**Repository:** `POFRA-Media-Player`  
**Description:** `Source-available Android media player for user-provided media and M3U/M3U8 playlists, with Android TV, Google Cast sender support, and local-network POFRA Connect.`  
**Website:** https://n3wroz.com.tr/  
**Product page:** https://n3wroz.com.tr/pofra-media-player/  
**Contact:** n3wroz.dev@gmail.com

## Privacy policy hosting

The four language versions of the Privacy Policy and User Agreement are supplied as HTML source files. Deploy them to the official website, verify each public HTTPS URL in a private browser session, and enter the exact Privacy Policy URL in Play Console. Do not assume the product page URL is the privacy-policy URL.

## Security and release checks

- Keep the upload keystore outside the repository and ZIP exports.
- Keep `key.properties` local; it is excluded by `.gitignore`.
- Scan the complete Git history before making the repository public.
- Review the merged Release manifest and resolved dependency/SBOM report.
- Do not claim Google Play approval, full device verification, or legal compliance until the corresponding checks are complete.
