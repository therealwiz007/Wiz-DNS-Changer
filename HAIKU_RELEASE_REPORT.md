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

## Play Console: NOT DONE
- Steps 12-15 not performed. Needs signed-in Chrome session.
- Earlier release 1.1.0 (2) was in review on 2026-11-23 per docs; current status NOT CHECKED.
- Upload to Closed testing - Alpha ("3 (2.0.0)"), store-asset replacement, Data safety draft, App content declarations, and review submission are all outstanding.
- Production: not requested, not prepared. Needs a separate explicit yes later, plus 12+ testers for 14 days on personal accounts.

## Outstanding issues (from SONNET_TO_HAIKU.md, unchanged)
- NOT TESTED on device: Quick Settings tile, home-screen widget, Doze auto-resume, Always-on VPN lockdown notice, TalkBack, tablet/landscape, API 26-29, Persian and 9 other locales visually.
- Splash wordmark and animation not seen on a device. baseline-prof.txt not regenerated.
- Local release APK was not signed by me; the signed AAB is from CI.

## Production approval status
- Not approved. No production action taken.
