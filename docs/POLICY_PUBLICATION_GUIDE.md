# Publishing POFRA legal pages on n3wroz.com.tr

Revision: 28 November 2026

The four-language legal texts were revised for the first-run age screen, local-only DOB calculation, local age-category storage, child/adult ad request treatment, UMP, and the limits of age-based advertising controls. Publish the Privacy Policy and User Agreement together so the public pages match the app.

The ZIP contains eight standalone, responsive HTML pages. They are prepared for the official website, but **they are not live merely because they are in this Android project ZIP**.

## Files to copy to the website project

### Privacy Policy
- `privacy-policy.html` — English
- `privacy-policy-tr.html` — Turkish
- `privacy-policy-es.html` — Spanish
- `privacy-policy-ar.html` — Arabic

### User Agreement / Terms of Use
- `terms-of-use.html` — English
- `terms-of-use-tr.html` — Turkish
- `terms-of-use-es.html` — Spanish
- `terms-of-use-ar.html` — Arabic

## Suggested public URLs after deployment

If the website host serves these files from its public root, the expected URLs will be:

- `https://n3wroz.com.tr/privacy-policy.html`
- `https://n3wroz.com.tr/privacy-policy-tr.html`
- `https://n3wroz.com.tr/privacy-policy-es.html`
- `https://n3wroz.com.tr/privacy-policy-ar.html`
- `https://n3wroz.com.tr/terms-of-use.html`
- `https://n3wroz.com.tr/terms-of-use-tr.html`
- `https://n3wroz.com.tr/terms-of-use-es.html`
- `https://n3wroz.com.tr/terms-of-use-ar.html`

These are proposed paths, not verified live URLs. Confirm the deployed routes before linking to them or entering a URL in Play Console.

## Website integration checklist

1. Copy all eight files into the website's public/static root (or configure equivalent routes).
2. Deploy the website.
3. Open every URL in a private/incognito browser window without signing in.
4. Confirm HTTPS works, the page is not blocked by region, and language navigation works.
5. Add links to the Privacy Policy and User Agreement in the website footer and the POFRA product page.
6. Add the exact public Privacy Policy URL to the Google Play Console store listing.
7. Keep the in-app text, hosted HTML, and Data safety declaration aligned after every app or SDK update.

## Publisher identity check

The publisher confirms N3WROZ Interactive is an independent personal developer brand, not a separate company, and confirms n3wroz.dev@gmail.com as the privacy contact. The individual developer name supplied for public identity is Harun Evik. Any legally required postal/contact details and the precise publisher/data-controller disclosure requirements still need confirmation; do not invent missing details.

## Connection feature policy check

The eight HTML files and the in-app policy/agreement were updated on 27 November 2026 to cover POFRA Connect, local HTTP, QR/PIN, the QR scanner camera use, and Google Cast data flows in Turkish, English, Spanish, and Arabic. Before deployment, compare each HTML page with the matching in-app language and test that the statements match the final Release build. In particular, do not describe POFRA Connect as encrypted, cloud-relayed, local-file transfer, or full-screen mirroring.


## Copyright notice update — 27 November 2026

The four User Agreement HTML files now include a dedicated copyright and intellectual-property notice section. The matching in-app User Agreement text was updated in the same four languages. This notice explains that POFRA does not host or distribute user-added media, is not designed to bypass DRM or other access protections, prohibits unauthorized copying/retransmission/sharing, and provides `n3wroz.dev@gmail.com` for rights-holder notices.

The notice does not guarantee immunity from liability and is not a substitute for jurisdiction-specific legal review. Publish the four updated User Agreement pages together with the four Privacy Policy pages.


## English `/en/` routes used by the app

The in-app English legal-page buttons currently open:
- `https://n3wroz.com.tr/en/privacy-policy.html`
- `https://n3wroz.com.tr/en/terms-of-use.html`

The project includes matching alias files in `website-legal/en/`. Upload these two files to the website's `/en/` directory, or change the in-app URLs to the actual routes your website uses. The alias pages link back to the four root language pages.

## Age and advertising disclosures

All four Privacy Policy pages now state that:
- the exact DOB is processed temporarily on-device and is not stored or sent by POFRA;
- only the derived under-18 / 18+ category is stored locally;
- under-18 mobile ad requests use CHILD treatment and G maximum ad rating;
- adult mobile ad requests use T maximum ad rating, so MA inventory is not requested;
- Android TV displays the age screen but does not initialize mobile ads/UMP;
- age/ad settings do not filter user-supplied IPTV streams.

These are descriptions of the source configuration. Confirm the final AAB, SDK version, AdMob configuration, and regional legal requirements before publication. In particular, do not state or imply that POFRA is Families-compliant until the child-suitability of user-supplied external streams has been resolved.
