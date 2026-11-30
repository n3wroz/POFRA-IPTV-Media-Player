> **Historical audit — superseded by the 28 November 2026 age-screen / Families ads revision.** This file records an earlier source state. For current behavior, use `AGE_SCREEN_AND_FAMILIES_ADS_REVISION_2026-11-28.md`, `POFRA_ADMOB_AND_LANGUAGES_NOTES.md`, and `DATA_SAFETY_REVIEW_2026-11-28.md`.

# POFRA — Global privacy and distribution compliance matrix

**Review date:** 27 November 2026  
**Application:** POFRA IPTV Media Player (`com.pofra.media`)  
**Publisher:** Harun Evik, individual developer; N3WROZ Interactive is an independent developer brand, not a separate company.  
**Status:** Engineering/publisher risk assessment only. Not legal advice, certification, or proof of compliance in every country.

## 1. Product facts used

- POFRA plays local media selected by the user and external media / M3U / M3U8 sources supplied by the user; it does not curate or provide a channel, film, series, subscription, or stream catalogue.
- Favorites, saved playlist entries, playback history and preferences are stored locally in app-private SharedPreferences.
- The reviewed source has no developer-operated user account, playlist upload, cloud sync or backend.
- User-provided URLs can contain credentials or access tokens and are sent to the destination server when opened.
- GMA Next-Gen and UMP are used on mobile; Cast Sender is present; POFRA Connect sends a media URL/title over temporary local-network HTTP, which is not encrypted.
- The 28 November source review found no first-launch ad age choice or age-based ad routing. Mobile UMP/GMA runs without age differentiation; Android TV skips this path.

## 2. Jurisdiction matrix

| Market | Potentially relevant rules | POFRA-specific assessment | Required action before distribution |
|---|---|---|---|
| EU / EEA | GDPR; national ePrivacy implementation; consumer law; Google Play Families rules where children are targeted | GDPR can apply to a non-EU publisher where processing relates to offering services to people in the EU or monitoring their behaviour. Mere technical accessibility is not the complete territorial-scope test. | Document Article 3 territorial scope, legal bases, data flows, processor terms and transfer mechanisms. Assess GDPR Article 27 EU representative requirement; if required, appoint in writing and publish verified details before EU distribution. Check member-state child-consent ages where relevant. |
| United Kingdom | UK GDPR; Data Protection Act 2018; ICO Age Appropriate Design Code; consumer law; Google Play Families rules | Because the intended audience includes 13–17, the Children's Code needs a specific assessment. ICO says the code covers online services likely to be accessed by children, including many apps and streaming services, not only child-directed services. | Complete and retain a child-focused DPIA/risk assessment; review best interests, age-appropriate transparency, data minimisation, default settings, profiling, geolocation and age assurance. Assess UK GDPR Article 27 representative requirement; if required, appoint in writing and publish verified details before UK distribution. |
| United States | COPPA (under 13); state privacy laws including California CCPA/CPRA and other state laws; consumer-protection / advertising laws | COPPA can apply to child-directed online services collecting personal information from under-13s and general-audience services with actual knowledge of such collection. California CCPA applies only when statutory business/threshold tests are met; it is not automatically applicable to every small independent developer. Other state laws have different thresholds and definitions. | Do not target under-13s unless COPPA notice/consent, rights, retention and SDK controls are implemented. Reassess if actual knowledge of under-13 collection arises. Determine state-law applicability based on revenue, volume, sale/share, targeted advertising and business model. Do not claim “no sale/share” without analysing actual ad flows. |
| Brazil | LGPD; ANPD regulations and guidance | LGPD rights, transparency, security, legal bases, international transfer rules and controller contact / encarregado rules may apply depending on territorial scope and role. ANPD guidance discusses the encarregado contact channel and relief for certain small processing agents; applicability must be checked. | Determine whether LGPD applies; publish a clear rights channel; assess whether an encarregado is required or an exemption applies; verify international transfer mechanism under ANPD rules. |
| Canada | PIPEDA and applicable provincial private-sector privacy statutes | PIPEDA can apply to commercial activity crossing provincial or national borders; Alberta, British Columbia and Quebec have their own private-sector regimes for many intraprovincial activities. Foreign processing does not remove accountability where PIPEDA applies. | Map data and vendor locations; identify federal/provincial applicability; provide access/correction and complaint route; verify processor safeguards and cross-border transparency. |
| Australia | Privacy Act 1988 and Australian Privacy Principles (APPs), including APP 8; state/territory rules as relevant | The Privacy Act has turnover and entity-scope tests, with exceptions. It may apply to some foreign organisations carrying on business in Australia and collecting/holding Australian personal information. | Assess whether the publisher is an APP entity; if applicable, explain overseas disclosures, access/correction, complaints and retention; check child-safety obligations for the service and distribution model. |
| Other countries | Local privacy, consumer, advertising, children’s, transfer, tax and digital-service rules | This matrix is not an exhaustive survey of every jurisdiction. Availability in a country can create obligations that differ from EU/UK rules. | Before enabling each additional country, check local law, age thresholds, consent, representative/local contact, transfer, advertising and consumer requirements. Use staged country rollout if checks are incomplete. |

## 3. EU / UK representative issue — unresolved release gate

EU GDPR Article 27 and UK GDPR Article 27 contain representative requirements for certain controllers/processors outside the relevant territory when Article 3(2) applies. Both contain a limited exception for occasional processing that is low risk and does not involve large-scale special-category or criminal-offence data. The exception is fact-specific.

Because the publisher intends to distribute POFRA globally and make it available to EU/EEA and UK users, do not assume the exception applies. Assess whether the app is being offered to people in those territories or monitors their behaviour, and whether processing is occasional and low risk. If a representative is required:
- appoint a representative in writing in an appropriate EU Member State and separately in the UK;
- authorize them to act as the contact for data subjects and supervisory authorities;
- publish verified contact details in the relevant privacy notice;
- keep the arrangement current.

No EU or UK representative has been identified or appointed in the reviewed project. Do not enable EU/UK distribution until this question is resolved and any required appointment is completed. Never invent an address or representative identity.

## 4. UK Children's Code — unresolved assessment

The ICO says the Age Appropriate Design Code applies to information society services likely to be accessed by children, including many apps and streaming services, and is not limited to services specifically directed at children. Standards include best interests of the child, a DPIA, risk-based age assurance or applying the standards to all users, and age-appropriate transparency.

The publisher's stated target audience includes 13–15 and 16–17. POFRA can play user-supplied media of varying suitability and does not curate every source. Before UK launch:
- document whether the service is likely to be accessed by children;
- perform a child-focused DPIA/risk assessment;
- review privacy defaults, profiling/advertising and data minimisation;
- ensure privacy information is understandable to children;
- review whether age assurance is proportionate;
- review content suitability and safeguards for user-added streams.

No age-choice screen exists in the source reviewed on 28 November 2026. If an age-screening measure is later implemented for advertising, it would not by itself complete a Children's Code assessment.

## 5. Google Play mixed-audience advertising

Google Play's current Families policy says that where an app's target audience includes children and older users, the publisher must use age screening (for example, a neutral age screen) and ensure ads shown to children come exclusively from Families Self-Certified Ads SDK versions. Ads shown to children or users of unknown age must not use interest-based advertising or remarketing.

The reviewed GMA Next-Gen artifact `com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk:1.7.0` is not listed by that Maven coordinate in the current Families Self-Certified Ads SDK list checked on 27 November 2026. The list includes a separate legacy Google AdMob artifact `com.google.android.gms:play-services-ads` at listed eligible versions. Do not treat those artifacts as interchangeable.

The source reviewed on 28 November 2026 does not implement an age-choice screen or ad-age routing. The current GMA Next-Gen integration therefore does not implement the mixed-audience routing described above. Before serving ads to children or users of unknown age, implement compliant neutral age screening and routing or migrate to an appropriate Families Self-Certified Ads SDK integration. Recheck the live Families list before each Play submission.

## 6. Data protection and transparency actions

- Maintain a data-flow inventory for the app, GMA, UMP, Cast, user-selected media servers, hosting provider, website analytics (if any), and support tools.
- Identify controller/processor roles for each flow; do not describe all Google processing as controlled solely by the app developer.
- Confirm legal basis by purpose where GDPR/UK GDPR applies.
- Confirm retention periods with providers; do not invent Google's retention periods.
- Identify international recipients and verify transfer mechanisms in current contracts/terms (adequacy, SCCs, UK IDTA/Addendum, or another valid mechanism as applicable).
- Provide an accessible rights-request route and respond within applicable deadlines.
- Keep in-app and hosted privacy notices, Play Data safety, and actual SDK configuration consistent.
- Review website hosting logs, cookies, analytics and contact forms separately; they are outside this Android source ZIP.

## 7. Official sources reviewed

- EU GDPR, Articles 3 and 27: https://eur-lex.europa.eu/eli/reg/2016/679
- UK GDPR, Article 27: https://www.legislation.gov.uk/eur/2016/679/2026-03-31
- ICO, UK representative: https://ico.org.uk/for-organisations/uk-gdpr-guidance-and-resources/international-transfers/receiving-personal-information-from-the-eea/
- ICO, services covered by Children's Code: https://ico.org.uk/for-organisations/uk-gdpr-guidance-and-resources/childrens-information/childrens-code-guidance-and-resources/age-appropriate-design-a-code-of-practice-for-online-services/services-covered-by-this-code/
- ICO, Children's Code standards: https://ico.org.uk/for-organisations/uk-gdpr-guidance-and-resources/childrens-information/childrens-code-guidance-and-resources/age-appropriate-design-a-code-of-practice-for-online-services/code-standards/
- FTC, COPPA FAQs: https://www.ftc.gov/business-guidance/resources/complying-coppa-frequently-asked-questions
- California CPPA, CCPA applicability guide: https://cppa.ca.gov/pdf/business_comply.pdf
- ANPD, LGPD FAQ: https://www.gov.br/anpd/pt-br/acesso-a-informacao/perguntas-frequentes
- ANPD, international transfers: https://www.gov.br/anpd/pt-br/assuntos/assuntos-internacionais/transferencia-internacional-de-dados
- Canadian OPC, privacy and outsourcing: https://www.priv.gc.ca/en/privacy-topics/employers-and-employees/outsourcing/02_05_d_57_os_01/
- Australian OAIC, overseas transfers: https://www.oaic.gov.au/privacy/privacy-guidance-for-organisations-and-government-agencies/handling-personal-information/sending-personal-information-overseas
- Google Play Families Self-Certified Ads SDK list: https://support.google.com/googleplay/android-developer/answer/12955712
- Google Play Families Policy: https://support.google.com/googleplay/android-developer/answer/9893335

## 8. Limitations

This matrix is a practical engineering and publishing checklist, not a country-by-country legal opinion. It does not establish whether the publisher meets every territorial-scope test, small-business exemption, representative exception, or local registration requirement. A lawyer familiar with the publisher's business model and target markets should review the final app, ad configuration, website and distribution plan before worldwide launch.
