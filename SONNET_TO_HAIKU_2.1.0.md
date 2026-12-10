# SONNET to HAIKU handoff: Wiz DNS 2.1.0 (versionCode 4) to Production

Written 2026-12-10 by Claude Opus/Sonnet. Actual values only. Read STATUS.md "2.1.0 VPN removal" first.

## Situation
- Google Play flagged 2.0.0 (3) under the VpnService policy. The user UNPUBLISHED the app and chose to remove the VPN entirely.
- 2.1.0 (4) has no VpnService, no foreground service, no notification, no tile, no widget. Manifest permissions are only INTERNET and ACCESS_NETWORK_STATE. The app is a DNS speed test plus a Private DNS helper; it does not change DNS itself.
- Code is on branch `fix/remove-vpn-2.1.0` (local, NOT pushed, NOT merged). Package `com.wizlabs.dnschanger`.

## Rules for this job
- Work through Chrome (Claude in Chrome) in the user's own signed-in Play Console. Never type passwords or codes; ask the user.
- Do NOT click "Send changes for review" / "Send for review" / "Publish" / "Start rollout" yourself. STOP at that step and report to the user for approval.
- Do NOT re-publish or change App availability without the user's explicit yes in chat.
- Anything you cannot see or verify: write NOT VERIFIED. Do not guess.

## Step 0: get the signed AAB (needs the user)
1. Ask the user to review the branch and merge or push it: `git push -u origin fix/remove-vpn-2.1.0`, open a PR, merge to `main` (CI only builds on main).
2. `.github/workflows/android.yml` builds the signed APK and AAB (artifact name `Wiz DNS Changer (2.1.0)`; the AAB is a separate artifact). Ask the user to download the AAB from the GitHub Actions run, or point you at the downloaded file.
3. Before upload confirm with the user: versionName 2.1.0, versionCode 4 (Play Console shows this after upload). The signing key must be the same upload key as 2.0.0.
4. DO NOT upload the local unsigned/debug-signed APK. Do not use `app-release-unsigned.apk`.

## Step 1: Store assets are not ready until the user decides
- `store-assets/screenshots/1.png`..`8.png` and `store-assets/feature-graphic-1024x500.png` are 2.0.0 art that show Connect / VPN / pause UI. Do NOT upload them to a 2.1.0 listing. Ask the user whether to (a) keep them only if Play allows leaving the old set (it would be misleading, so recommend NO), or (b) provide new framed screenshots. Raw 1080x2400 captures of the new UI are in `store-assets/screenshots-2.1.0-raw/` (home, providers, speed, health); Play needs a max 2:1 aspect ratio, so they need cropping/framing first. NOT done.
- `store-assets/vpn-declaration/` (demo video and frames) is obsolete. Do not upload it anywhere.

## Step 2: Open the app in Play Console
1. https://play.google.com/console and select the Wiz DNS app (`com.wizlabs.dnschanger`).
2. Check the Dashboard / Publishing overview. The user unpublished it. Note the current status in your report (Unpublished / In review / Production). Do NOT change availability yet (see Step 9).

## Step 3: App content > VPN service declaration
1. Policy and programs > App content (the left menu may be "Policy" > "App content").
2. Find "VPN service" (the declaration that said core functionality was a DNS changer VPN).
3. The app no longer uses `VpnService`. Update/remove the declaration: choose that the app does NOT use the VpnService base class (wording in the form may be "My app doesn't use the VpnService"). If the console shows the declaration as "Required because your app's manifest contains VpnService", it will clear itself after the 2.1.0 bundle is uploaded; in that case re-check after Step 6.
4. Do not claim any VPN functionality. If Play asks for a justification text, write: "Version 2.1.0 removes VpnService entirely. The app is a DNS speed test and Private DNS helper."
5. Save only if the form lets you. Report exactly what the form said.

## Step 4: App content > Foreground service declaration and permissions
1. If Play lists "Foreground service" permissions/types (`systemExempted`) or a Health/other declaration for this app, mark them as no longer applicable (2.1.0 declares none: no FOREGROUND_SERVICE, no FOREGROUND_SERVICE_SYSTEM_EXEMPTED, no POST_NOTIFICATIONS). Play often drops them automatically once the new bundle is the active one. If Play only asks after upload, do it then.
2. Remove any "Exact alarm", "Notifications" or similar declaration if present (2.1.0 has none).

## Step 5: App content > Data safety (re-check)
2.1.0 collects no data and shares none. Verify the existing answers still hold:
- Data collection and sharing: the app does not collect or share user data. (Speed test lookups go from the device to DNS providers as ordinary network requests; nothing is collected by the developer.)
- Security practices: data encrypted in transit = yes if the form asks (DNS-over-HTTPS); users cannot request data deletion because no data is collected.
- Privacy policy URL: use the user's existing public URL (the repo copy is `privacy-policy.html`; the GitHub Pages site is `https://therealwiz007.github.io/Wiz-DNS-Changer/privacy-policy.html` if it is still the URL on file). The new policy text is in the 2.1.0 branch. If the live site does not yet show "Effective 10 December 2026" and "The app does not change your DNS", tell the user the privacy policy still needs to be published (merge to `main` publishes GitHub Pages if it is enabled). NOT VERIFIED.
- Other App content items (ads declaration = No ads, target audience, content rating, government apps, financial features): leave unchanged; only note anything that Play flags as needing action.

## Step 6: Create the release (Production)
1. Test and release > Production > Create new release (or edit the draft).
2. Upload the CI-signed `.aab` (Step 0). Play shows version name 2.1.0, versionCode 4. If it shows a different code, STOP.
3. Release name: `4 (2.1.0)` (default).
4. Release notes: paste the text from `store-assets/listing/release-notes-2.1.0.txt` (en-US, 396 chars) for en-US. For the other locales, Play asks per-language tags: use `store-assets/listing/<locale>/release_notes.txt` (same 2.1.0 text, translated), wrapped as `<en-US> ... </en-US>` style tags only if you use the bulk text box; the per-locale fields are easier. Each is under 500 chars.
5. Countries/regions: leave unchanged (do not add or remove countries).
6. Pre-launch warnings: read any Play warning about permissions or declarations (there should be none about VPN or foreground services). Report all warnings and errors verbatim.
7. Click "Save" (not "Send for review"). Stop here for the review in Step 8.

## Step 7: Main store listing and translations
Source of truth: `store-assets/listing/<locale>/{title,short,full}.txt` (counts in `store-assets/listing/COUNTS.md`).
1. Grow > Store presence > Main store listing. Default language (en-US):
   - App name: `Wiz DNS: Private DNS & Speed` (28/30).
   - Short description: `Test DNS speed and set up Android Private DNS in a few taps. No root.` (69/80).
   - Full description: contents of `store-assets/listing/en-US/full.txt` (2225/4000).
2. Do NOT keep the old text "Wiz DNS Changer: Private DNS", "VPN", "Always-on", "Pause", "tile" or "widget" anywhere in the listing. The listing must not claim the app changes DNS itself.
3. Store listings > Manage translations. For each locale folder below, add or update the translation and paste title / short / full from the matching folder:
   en-US, en-IN, en-GB, en-AU, en-CA (same text), hi-IN, es-419, es-ES, es-US (same text), pt-BR, pt-PT (same text), id, ar, ru-RU, tr-TR, vi, fr-FR, fr-CA (same text), de-DE, fa.
   Play locale names to match: Indonesian `id`, Persian `fa`, Arabic `ar`, Vietnamese `vi`, Spanish (Latin America) `es-419`.
4. Hindi title is exactly 30 UTF-16 units and Vietnamese is 30: paste exactly, do not retype.
5. Graphics: do NOT replace screenshots or the feature graphic until the user supplies new ones (Step 1). If Play requires at least 2 phone screenshots and the old ones are still there, tell the user; do not remove them without approval.
6. Save each translation. Report any locale that Play rejects (for example a character count shown by Play differing from COUNTS.md).

## Step 8: Review and STOP
1. Publishing overview: list the "Changes ready to send for review" and any errors/warnings.
2. Take note of anything blocking (missing declaration, missing screenshot, privacy policy URL).
3. STOP. Do NOT click "Send changes for review". Report to the user:
   - what you changed and where,
   - the exact release (versionCode, notes),
   - every Play warning,
   - anything NOT VERIFIED,
   and ask the user for approval to send.

## Step 9: Re-publishing (only with user approval)
The user unpublished the app. After the user approves the review submission, availability may need to be restored: Publishing overview or Test and release > Advanced settings > App availability (or the "Publish app" / "Unpublish" control). Only change this if the user says yes in chat, and report the exact button you pressed and the resulting status. If you are unsure, ask.

## What was and was not tested (so you do not over-claim)
- Tested: unit tests 61 pass; release build; merged manifest has no VpnService/BIND_VPN/foreground/notification entries; emulator API 35 smoke test of Home, Providers, Speed, Health, Settings.
- NOT tested: physical phone, Android 8-13 images, non-English UI, the Copy button tap, Play review outcome.
- Non-English listing text and strings are machine-written and not reviewed by native speakers.
