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
