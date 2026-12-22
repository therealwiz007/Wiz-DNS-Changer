# Haiku release report: Wiz DNS Changer 2.0.0 (3)

Date: 2026-11-26. Branch: redesign/wiz-dns-v2.0.0. Merged to main (fast-forward) and pushed: main 5cafab8 -> 96d9f69.

## Version
- applicationId com.wizlabs.dnschanger, versionCode 3, versionName 2.0.0, minSdk 26, targetSdk 36, compileSdk 36 (verified in app/build.gradle.kts and in the built APK via aapt2).

## Build and tests (run locally, offline Gradle 8.11.1)
- :app:testDebugUnitTest: 75 tests, 0 failures, 0 errors, 0 skipped (from test-results XML). Gradle reported most tasks UP-TO-DATE, so this is a cached result, not a fresh run.
- :app:assembleRelease: BUILD SUCCESSFUL. Unsigned APK 1,743,432 bytes.

## CI signed build
- Workflow "Wiz DNS Changer - Production APK and AAB" run 45781922177 on push to main: success.
- Artifacts downloaded to dist/ci/run-45781922177/ (gitignored): AAB 3,614,357 bytes, APK 1,445,404 bytes.
- Signer: CN=Wiz Labs, OU=Wiz Labs, O=Wiz Labs, L=Ambala, ST=Haryana, C=IN (keytool). Secrets not printed.
- AAB file name is "Wiz DNS Changer (2.0.0).aab" (about 3.6 MB, under 10 MB, no split needed).
- Note: the AAB is 3.6 MB, not the ~2 MB the prompt expected. Not a blocker.

## Store assets
- icon-512.png 512x512; feature-graphic-1024x500.png 1024x500; screenshots/1-8.png 1080x1920.
- Old screenshots 1-7 and old raw captures deleted (per SONNET_TO_HAIKU.md). Not visually reviewed by Haiku.

## Listing text
- Measured in UTF-16 code units (Play's method): all 12 locales within title 30, short 80, full 4000. en-US: title 28, short 77, full 1635.
- Banned-word scan on en-US: no hits.
- Non-English text is machine-written; needs native review.

## Ads-ready and SDK-free
- AdsSetup.ENABLED = false. No ads or UMP dependency in the release runtime classpath (checked with :app:dependencies). AD_ID and ACCESS_ADSERVICES_* removed via tools:node="remove".
- Merged permissions: INTERNET, ACCESS_NETWORK_STATE, FOREGROUND_SERVICE, FOREGROUND_SERVICE_SYSTEM_EXEMPTED, POST_NOTIFICATIONS, app-private DYNAMIC_RECEIVER permission. Same as 1.1.0.
- Play Console "Contains ads" stays No.

## Privacy policy
- https://therealwiz007.github.io/Wiz-DNS-Changer/privacy-policy.html returns HTTP 200 (checked 2026-11-26, after the merge; Pages deploy was in progress at merge time, re-check).
- Data safety not yet entered in Play Console (see below).

## Play Console (Chrome, 2026-11-26)
- 1.1.0 (2) was already live: "Available to testers on Google Play" on Closed testing - Alpha, released 2026-11-23. No wait needed.
- Release "3 (2.0.0)" created on Closed testing - Alpha: AAB 2.0.0 (versionCode 3) uploaded, Target SDK 36, 1.1.0 bundle not included. One non-blocking warning (no debug symbols).
- Release notes en-US pasted (from store-assets/listing/release-notes-2.0.0.txt, Health line corrected to "answers lookups").
- Default store listing updated: app name "Wiz DNS Changer: Private DNS", short and full description from store-assets/listing/en-US. Full description Health line corrected.
- Graphics: app icon replaced (icon-512.png); feature graphic replaced; old phone screenshots 1-7 deleted; new screenshots 1-8 uploaded in order. Draft saved.
- Only the default English listing exists on Play. No translated listings, so no localized graphics to fix. The other 11 locale listings in the repo are not on Play yet.
- Submitted for review: "1 change sent for review" and "Changes in review: 3 (2.0.0), Closed testing - Alpha" (seen on Publishing overview). Review outcome NOT YET KNOWN.
- Not re-checked this session: Data safety form and App content declarations (VpnService, foreground service type, target audience, ads = No). They were complete for 1.1.0; the 2.0.0 code adds no new data collection.
- Production: not requested, not prepared. Needs a separate explicit yes later, plus 12+ testers for 14 days on personal accounts.

## Outstanding issues (from SONNET_TO_HAIKU.md, unchanged)
- NOT TESTED on device: Quick Settings tile, home-screen widget, Doze auto-resume, Always-on VPN lockdown notice, TalkBack, tablet/landscape, API 26-29, Persian and 9 other locales visually.
- Splash wordmark and animation not seen on a device. baseline-prof.txt not regenerated.
- Local release APK was not signed by me; the signed AAB is from CI.

## Production approval status
- Not approved. No production action taken.

## 2026-12-09 — Production release attempt (Wiz DNS Changer 2.0.0, code 3)

- Git: `aso/dns-production-2.0.0` (49c493d) merged `--no-ff` into `main` as 39b3abd, pushed. PASS.
- Play Console: own tab used; the other tab (Wiz Photo Fit) was not touched.
- App content > VPN service (overdue declaration): answers selected but NOT saved.
  Core purpose = Yes; General VPN service = No; Data collection = No; Monetization redirect = No.
  Video instructions field left empty. Save stayed disabled, so the declaration cannot be saved.
  BLOCKED: the form needs a video link (90 s or shorter showing the app and VPN in use). No such video exists and none was created. The user must supply the video or confirm how to proceed.
- Stopped per step 3. Not done: store listing translations (step 4), Production countries/release/notes (step 5), send for review (step 6).
- Production status: NOT live, not in review. Nothing was sent to Play.

## 2026-12-09 — Production release (Wiz DNS Changer 2.0.0, code 3) — SENT FOR REVIEW

- YouTube demo (own Chrome tab): uploaded `vpn_demo.mp4`, title "Wiz DNS Changer – VPN service demo", audience "not made for kids", visibility **Unlisted** (radio verified before Save; "Video published"). Link https://youtu.be/_aDexAmVWos (also shown by YouTube as https://youtube.com/shorts/_aDexAmVWos). Link opened and plays the title.
- App content > VPN service (PASS, saved): Core purpose = Yes; General VPN service = No; personal/sensitive data = No; redirect/manipulate traffic for monetization = No; video instructions = https://youtu.be/_aDexAmVWos. App content overview now shows "You're all caught up" (no overdue declaration).
- Store listing, default en-US (PASS, draft saved): title 28, short 69, full 2431 (matches COUNTS.md).
- Translations (PASS, draft saved): 19 locales added via Manage languages and filled with title/short/full from store-assets/listing/<locale>/ (counts checked against COUNTS.md for every locale). The copy locales en-AU, en-CA, en-GB, en-IN and the es-ES/es-US files are identical to their parents; text was checked the same way. Play offered every repo locale (none missing): ar, en-AU, en-CA, en-GB, en-IN, fr-CA, fr-FR, de-DE, hi-IN, id, fa, pt-BR, pt-PT, ru-RU, es-419, es-ES, es-US, tr-TR, vi. Graphics inherit from the default listing; no per-locale graphics were added.
- Production (PASS): countries = 178 (all available, same as Alpha). Release "3 (2.0.0)" with version code 3 from library. Release notes: tagged block for 20 locales (en-US default plus 19), no locales dropped. Rollout: Publishing overview shows "Start full rollout" (100 %, not staged).
- Review errors: none after countries were added (the first attempt had 1 error: "No countries or regions have been selected for this track", now fixed).
- Warnings: 1 — native code without debug symbols (non-blocking; symbol file not uploaded).
- Publishing overview: "Submit 24 changes for review" > "Send changes for review" clicked (24 changes: release 3 (2.0.0) full rollout, 2 country changes, VPN declaration update, store listing and translations).
- Status seen after send: "Changes in review" with "Running quick checks ... Up to 14 minutes remaining. Changes will be sent for review as soon as checks complete successfully." Google review has NOT started yet; final review outcome not known.

## 2026-12-10 — 2.1.0 Production release (partial, stopped before submission)

Status: NOT SUBMITTED. Nothing sent for review, availability not changed.

### What was done
- Production > Create release (Releases tab): uploaded `D:\Claude Code\Wiz-DNS-Changer\dist\ci\run-48554300121\Wiz DNS Changer (2.1.0) AAB\Wiz DNS Changer (2.1.0).aab`. Play showed version `4 (2.1.0)`, Target SDK 36, API levels 26+. Release name `4 (2.1.0)`.
- The previous bundle `3 (2.0.0)` is listed under "Not Included" (not carried into the release).
- Release notes: pasted 20 `<locale>...</locale>` blocks from `store-assets/listing/<locale>/release_notes.txt` (en-US first, then the rest in file order). Play's per-locale counter was not read back (NOT VERIFIED). Text was set with the form tool, not typed.
- Countries: not changed in the release step.
- Clicked Save on the Review step. Play showed the modal: "Your change has been saved. To send it to Google for review, go to Publishing overview." Not sent.
- VPN service declaration: opened and inspected, then discarded my own unsaved edits. Nothing saved (see below).

### Play statuses and messages seen (verbatim)
- Policy status / Publishing overview banner: "Some recent changes were rejected" / "Some changes that you recently sent for review were rejected by Google. Fix the issues and make sure that your app meets all policy requirements before sending changes for review again."
- Publishing overview: "Managed publishing off"; "Last published on November 26, 2026"; button "Submit 25 changes for review" (not clicked).
- Quick checks: "Running quick checks for commonly found issues" ("Up to 14 minutes remaining" at time of check).
- Production track summary: "Active • Release 3 (2.0.0) rejected • 178 countries / regions • 17 installs".
- Release review warning (only one, for version code 4): "This App Bundle contains native code, and you've not uploaded debug symbols. We recommend you upload a symbol file to make your crashes and ANRs easier to analyze and debug. Learn More"
- App content > Need attention: "You're all caught up. See completed declarations on the Actioned tab. Any policy declarations that you need to complete in the future will be shown here."
- App content > Actioned: "11 actioned declarations". VPN service: "Ready to send for review", last edited Dec 9, 2026.

### Pending changes found in "Changes not yet submitted for review" (NOT created by this session, NOT approved)
Publishing overview lists 25 changes. Submitting them all would send more than the 2.1.0 release. Items seen:
- Production: `4 (2.1.0)` "Start full rollout" (this release).
- Production: Countries / regions "Add 177 countries / regions: Albania, Algeria, and 175 more" (Affects other tracks; expanded: "The following tracks will be updated because they already share country targeting with production: Open testing").
- Production: Countries / regions "Add rest of world" (Affects other tracks).
- Closed testing - Alpha: Testers "Remove 2 Google Groups: aitricker-testers@googlegroups.com, testers-community@googlegroups.com".
- Store listings: several "Add language" entries, e.g. Arabic – ar "Provided app name (Wiz DNS Changer: DNS خاص)" and English (Australia) – en-AU "Provided app name (Wiz DNS Changer: Private DNS)". The old-name wording suggests stale drafts. Not all 25 were read.
- The pending 2.0.0 "Start full rollout" seen earlier is gone; only the 2.1.0 start remains in Production.

### App content > VPN service (NOT CHANGED)
- Saved state: "Your app uses android.permission.BIND_VPN_SERVICE which has been declared". Core purpose: Yes. General VPN service: No. Video instructions: https://youtu.be/_aDexAmVWos. Data collection: No. Monetization: No.
- Required by the corrections: say the app does NOT use VpnService. I set Core purpose to "No" and checked "None of the above" for permitted functionality, then saved nothing: Save stayed disabled, and the demo-video field (which describes VPN use) still appeared. I discarded the edits ("Changes discarded").
- Open question for the user: is it OK to answer "No" / "None of the above" and to remove or replace the demo video (the video field is required by the form)?

### Not done
- Step 3 Main store listing (20 locales, title/short/full) and graphics (screenshots 1-6, feature graphic): NOT DONE.
- Step 5 Data safety: NOT CHECKED.
- Step 6 "Send changes for review": NOT DONE (blocked by the pending changes above and the VPN declaration).
- Step 7 App availability (un-unpublish, same countries as before): NOT DONE.

### NOT VERIFIED
- Release notes counter per locale in Play (COUNTS.md UTF-16 limits are 343-476 for all locales; raw byte counts of the files are higher, which is not the Play limit).
- Whether the country additions are the availability restore or an unrelated change.
- Whether the VPN declaration needs video or a different answer in 2.1.0.
- Policy status detail text (the Policy status page was loading when checked).

### Continuation 2026-12-10 (coordinator follow-up, steps A-F)

Still NOT SUBMITTED. Nothing sent for review. No testers, countries or track settings changed. Nothing reverted (including the Alpha tester-group removal).

A) Closed testing - Alpha new release: PASS (saved, not submitted)
- Track id 4700960242962022007. Created release 4 with the SAME bundle `4 (2.1.0)` via Add from library (library showed 4 (2.1.0), 2 (1.1.0), 1 (1.0.0)). Not uploaded again.
- Previous-release section: "Not Included: 3 (2.0.0)".
- Release name `4 (2.1.0)`. Release notes: same 20 tagged blocks as Production.
- Review step: "We found some problems with your release", "1 Warning" (not expanded, NOT VERIFIED).
- Clicked Save: modal "Your change has been saved. To send it to Google for review, go to Publishing overview." Dismissed with Not now.
- Before: Alpha "Rollout halted at 100% on Dec 10. New users will get your previous release 1.1.0 (2)." Track summary "Release halted (3 (2.0.0))", "178 countries / regions". 1.1.0 (2) "Available to testers on Google Play".

B) Other tracks: PASS (read-only)
- Dashboard "Test tracks": Open testing "Inactive"; Closed testing "Active - 1 track"; Internal testing "Inactive".
- Releases overview bundles: 4 = "Active"; 3 = "Inactive"; 2 = "Inactive"; 1 = "Inactive".
- Latest releases: 4 (2.1.0) Production "Full rollout" (Dec 10, 6:54 PM, 178 of 178); 3 (2.0.0) Production "Release not approved" (Dec 9); 3 (2.0.0) Closed testing - Alpha "Rollout halted" (Dec 10, 6:08 PM); 1.1.0 (2) Closed testing - Alpha "Available to testers on Google Play" (Nov 23).
- Not verified: Open and Internal track detail pages were not opened; status taken from the dashboard and bundle list.

C) App content > VPN service: NOT CHANGED (re-read only)
- "Your app uses android.permission.BIND_VPN_SERVICE which has been declared". Core purpose: Yes. General VPN service: No. Save: disabled (no unsaved edits). Still stale.

D) Main store listing en-US: PARTIAL, BLOCKED ON GRAPHICS
- Text saved with "Save as draft" ("Draft saved"). Verified on reload: App name "Wiz DNS: Private DNS & Speed" (28/30); Short description "Test DNS speed and set up Android Private DNS in a few taps. No root." (69/80); Full description "2225 / 4000".
- Phone screenshots: removed all 8 old ones (1.png..8.png) via their remove controls. Upload of new 1.png..6.png: NOT DONE. Asset-library Upload button is a submit button and the Phone-assets drop zone has no file input; file_upload refused both. Play now shows "Upload at least 2 phone or tablet screenshots", so the en-US listing is invalid until screenshots are uploaded. Do NOT restore the old VPN-era screenshots from the asset library.
- Feature graphic: NOT replaced (old feature-graphic-1024x500.png still present; upload blocked as above).

E) Translations: NOT DONE (19 locales). Title, short and full were not edited for ar, en-AU, en-CA, en-GB, en-IN, fr-CA, fr-FR, de-DE, hi-IN, id, fa, pt-BR, pt-PT, ru-RU, es-419, es-ES, es-US, tr-TR, vi. Direct URL .../store-listings/<tag>/edit fails with "An unexpected error has occurred (46031813)"; the locale editor is reached via "Next language" from the default listing.

F) Publishing overview: read verbatim. Header "Changes not yet submitted for review", button "Submit 26 changes for review" (NOT clicked). Rows:
- Production: "4 (2.1.0)" - "Start full rollout"
- Production: Countries / regions - "Add 177 countries / regions: Albania, Algeria, and 175 more" - "Affects other tracks" (expanded: "The following tracks will be updated because they already share country targeting with production: Open testing")
- Production: Countries / regions - "Add rest of world" - "Affects other tracks"
- Closed testing - Alpha: "4 (2.1.0)" - "Start full rollout" (from step A)
- Closed testing - Alpha: Testers - "Remove 2 Google Groups: aitricker-testers@googlegroups.com, testers-community@googlegroups.com" (NOT reverted)
- Store listings (default-listing rows, "Default store listing"):
  - Arabic - ar: "Add language. Provided app name (Wiz DNS Changer: DNS خاص), and all other required information."
  - English (Australia) - en-AU: "Add language. Provided app name (Wiz DNS Changer: Private DNS), and all other required information."
  - English (Canada) - en-CA: same wording as en-AU
  - English (United Kingdom) - en-GB: same wording
  - English - en-IN: same wording
  - Spanish (Latin America) - es-419: "Add language. Provided app name (Wiz DNS Changer: DNS privado), and all other required information."
  - Spanish (Spain) - es-ES: same as es-419
  - Spanish (United States) - es-US: same as es-419
  - Portuguese (Brazil) - pt-BR: same as es-419
  - Portuguese (Portugal) - pt-PT: same as es-419
  - French (Canada) - fr-CA: "Add language. Provided app name (Wiz DNS Changer: DNS privé), and all other required information."
  - French (France) - fr-FR: same as fr-CA
  - German - de-DE: "Add language. Provided app name (Wiz DNS Changer: Privates DNS), and all other required information."
  - Hindi - hi-IN: "Add language. Provided app name (Wiz DNS Changer: प्राइवेट DNS), and all other required information."
  - Indonesian - id: "Add language. Provided app name (Wiz DNS Changer: DNS pribadi), and all other required information."
  - Persian - fa: "Add language. Provided app name (Wiz DNS Changer: DNS خصوصی), and all other required information."
  - Russian - ru-RU: "Add language. Provided app name (Wiz DNS Changer: Частный DNS), and all other required information."
  - Turkish - tr-TR: "Add language. Provided app name (Wiz DNS Changer: Özel DNS), and all other required information."
  - Vietnamese - vi: "Add language. Provided app name (Wiz DNS Changer: DNS riêng tư), and all other required information."
  - English (United States) - en-US: "Change short description to 'Change DNS, no root. DNS over HTTPS, speed test, ad & family filters.'" (STALE row: the saved short description is the 2.1.0 text, see D. Re-check after reload.)
  - English (United States) - en-US: "Change full description" (row has no preview text; saved full description is 2.1.0 text, see D.)
- "What you've told us": "App content: 'VPN service' declaration updated" (this is the page's own note, not verified against the declaration in C).

Summary for the main session
- Blockers for submission: en-US has no phone screenshots (upload blocked); feature graphic not replaced; 19 translations still have old "Wiz DNS Changer" names and VPN-era text; VPN service declaration still says BIND_VPN_SERVICE / Core purpose Yes; pending country additions and Alpha tester-group removal still pending.
- Needs a decision: whether the 177-country and rest-of-world rows are the availability restore; whether the Alpha tester-group removal stays; whether the VPN declaration answers can be changed (No / "None of the above", and the required demo video).
- Not done: E (translations), D graphics, F already read; no submission; no availability change.
