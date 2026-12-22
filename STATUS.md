# Wiz DNS — STATUS

## 2.1.0 VPN removal (Sonnet, 2026-12-10) — branch `fix/remove-vpn-2.1.0` (not pushed, not merged)

**Why:** Google Play flagged 2.0.0 under its VpnService policy (a DNS-only local VPN is not an allowed VPN use) and the user unpublished the app. Decision: remove the VPN entirely. The app is now a DNS speed test plus a Private DNS helper.

**What changed**
- Deleted: `vpn/` (DnsVpnService, IpPacket, DnsTileService, DnsWidget, VpnState), `ui/ConnectButton.kt`, `ui/SessionStats.kt`, `ui/Haptics.kt`, `dns/CustomDns.kt`, widget layout/xml/drawable, notification icon, `IpPacketTest`, `CustomDnsTest`. Gone: connect/disconnect, pause alarm, Always-on handling, tile, widget, notification, custom DoH slot, auto-connect, session stats.
- Manifest: only `INTERNET` and `ACCESS_NETWORK_STATE`. No `<service>`, `<receiver>`, `BIND_VPN_SERVICE`, `FOREGROUND_SERVICE*`, `POST_NOTIFICATIONS`. Launcher label is now "Wiz DNS" (was "DNS Changer").
- New Private DNS helper (`ui/PrivateDnsUi.kt`, Providers tab, Home card, Speed winner card): DoT hostname per provider + Copy + "Open Private DNS settings" (PRIVATE_DNS_SETTINGS, NETWORK_AND_INTERNET_SETTINGS, WIRELESS, SETTINGS, all try/catch) + 3 steps.
- Home reads `LinkProperties.isPrivateDnsActive/privateDnsServerName` (API 28+; "Not available on this Android version" below), shows off / automatic / hostname and whether it matches a built-in provider (`Providers.matchHost`, incl. `1dot1dot1dot1.cloudflare-dns.com`). Network card and Health use the same source.
- Speed "Use fastest" winner card now shows hostname, Copy, Open settings, and selects the provider for Home.
- Strings: VPN/connect/protected/pause wording removed in all 12 locales (25 new/changed strings, machine translation). Privacy policy (both copies), index.html, README, store listing (20 locale folders) rewritten; title "Wiz DNS: Private DNS & Speed" (28), release notes `store-assets/listing/release-notes-2.1.0.txt`.
- Version 2.1.0 (versionCode 4). Ads unchanged (`AdsSetup.ENABLED=false`, no ad SDK); `AdsSetup` no-ad screen list and `AdsSetupTest` updated (removed "consent", "privatedns").

**Verified**
- `gradle :app:testDebugUnitTest :app:assembleRelease` (Gradle 8.11.1, online, ANDROID_HOME=`C:/Users/theaa/tools/sdk`): PASS. 61 tests, 0 failures (includes live DoH tests on all 5 providers).
- Release R8 APK (unsigned) 1,429,424 bytes (1.36 MB; 2.0.0 was 1.74 MB). `aapt2 dump permissions` = INTERNET, ACCESS_NETWORK_STATE (+ AndroidX `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`). Merged release manifest has 0 matches for VpnService / BIND_VPN / FOREGROUND / QS_TILE / appwidget / POST_NOTIFICATIONS.
- Emulator `wiz35` (API 35), release build re-signed with the debug key: onboarding, Home with Private DNS off and with `private_dns_mode=hostname` + `one.one.one.one` (headline "Private DNS is on", "Cloudflare · one.one.one.one", Network card Resolver = Cloudflare), Providers (steps, hostnames, Copy), Speed test (all 5 answered, Cloudflare 28 ms winner with hostname/Copy/Open), Health 3/3, Settings; "Open Private DNS settings" opened Settings > Network & internet (fallback; `PRIVATE_DNS_SETTINGS` is not handled on this image). No FATAL EXCEPTION in logcat.

**NOT TESTED / NOT DONE**
- Physical phone, Android 8 (API 26-27) and 9-13 images, Private DNS "Automatic" state visually, strict-mode private DNS failure, non-English locales visually (RTL ar/fa), tablet/landscape, TalkBack, 200% font, clipboard toast on API < 33.
- Copy button was not tap-verified on the emulator (code path only).
- Baseline profile (`baseline-prof.txt`) not regenerated; it may still list deleted classes (harmless).
- Store screenshots `store-assets/screenshots/1..6.png` (1080x1920) and `feature-graphic-1024x500.png` were rebuilt for 2.1.0 from real emulator captures (no VPN/Connect UI). Raw captures in `store-assets/screenshots-2.1.0-raw/`, captions in `store-assets/CAPTIONS.md`. The obsolete `store-assets/vpn-declaration/` was deleted. Still to upload in Play Console.
- Non-English listing and string translations are machine-written, no native review.
- No push, no CI run, no signed AAB. Play Console was not touched.

---

## 2.0.0 redesign (Sonnet, 2026-11-26) — branch `redesign/wiz-dns-v2.0.0`

**Drift from the handoff (checked against the repo):**
- `STATUS.md` was modified and uncommitted at start (kept; now committed with the 2.0.0 notes).
- `wiz-ads/sync.sh --no-sdk` already existed (version 0.3). No tool work needed.
- The old store folder had 7 screenshots plus `raw/` captures (handoff said 7): all deleted and replaced by 8.
- The Speed screen already had a "Use fastest" style button (selects the winner, switches live when connected); it was restyled and re-labelled for N3.
- `ShieldHero` already existed (rings); redrawn as the hex shield with signal arcs.

**Results (verified):**
- Unit tests: 75 pass, 0 fail (54 old + 13 PingBrain + 3 NetworkInfo + 4 AdsSetup + AdGate).
- Release R8 APK (unsigned): 1,743,432 bytes = 1.66 MB (limit 2.8 MB, 1.1.0 was 2.03 MB).
- Release APK (debug-signed copy) on `wiz35` API 35: cold start 488 / 228 / 279 ms (median 279 ms, limit 1200); PSS 27.5 MB (limit 130); idle CPU 0.0% 10 s after last touch.
- Emulator (real release build): onboarding, Home off/connected/paused, connect, provider switch while connected (Cloudflare to Quad9, status kept "Protected"), disconnect, Providers (profiles and providers), custom DNS saved (dns.google, Ping success row) and an invalid concatenated URL (error shown, nothing saved), Speed test + "Use fastest" (switched provider, Health then showed "Confirmed: Cloudflare"), Health connected 4/4 and off 3/3 ("Could not confirm"), Arabic RTL light, 200% font scale (usable, scrolls), animator scale 0 (no crash, CPU 0).
- Dependencies: `releaseRuntimeClasspath` has no ads-mobile-sdk or user-messaging-platform; `grep` of `com.google.android.(libraries.ads|ump)` in `app/src` = 0; `FFC400` in `app/src` = 0.
- Contrast (computed): dark text/bg 17.3, muted/bg 6.7, primary/bg 5.1, primary/surface 4.8, dark onPrimary (#070B14)/primary 5.1; light text/bg 17.5, muted/bg 5.3, primary/surface 5.9, white/primary 5.9, good 5.0, warn 5.6, bad 5.3, signal 5.4 (see deviations).

**NOT TESTED / NOT DONE:** see `SONNET_TO_HAIKU.md` (widget on a launcher, tile toggle, Doze resume, Always-on lockdown notice, TalkBack, jank numbers, tablet/small phone/landscape/API 26-29, Persian and other locales visually, splash animation, baseline profile update).

**Decisions taken (no questions asked):**
- Kept the `Pal` adapter name over the new `DnsColors` tokens (screens read one palette) instead of deleting it: less churn, same tokens. Tokens live in `ui/theme/DnsTokens.kt`.
- Dark `onPrimary` is `#070B14`, not white (white on `#3D7BFF` is only 3.8:1). Light-theme good/warn/bad/signal were darkened (`#0B7F58`, `#8F5D12`, `#C42B2B`, `#0E7490`) to reach 4.5:1 for small text. Spec dark tokens and primaries are unchanged.
- Fonts: both variable fonts subset to Latin with fonttools, 100 KB total (`res/font/`); body text stays system sans.
- Icon concept A (shield + signal arcs + antenna dot) chosen from `store-assets/icon-concepts/` (A shield, B bot visor, C orb). Reason: it is the handoff §15 brief, reads at 48 px as one bold silhouette, and differs from rival generic glyphs. B (the bot face) was the most distinctive but too similar to generic assistant icons at 48 px.
- Splash: theme attributes only (API 31 `windowSplashScreen*`, icon = shield, branding image = "Wiz DNS" wordmark converted to a vector path from Space Grotesk). No splash animation (AVD) built.
- "Use fastest" button sits in the winner card above the ranked list (the card already existed there), not under the list.
- Ads: added `AdsSetup.kt` (slots home/speed native, settings banner, adfree rewarded row; all render nothing), debug guard, `AdsSetupTest`. Providers is treated as a no-ad screen entirely. The global bottom banner was removed. The rewarded "adfree" row is not drawn in Settings because there is no rewarded ad in this build.
- Widget restyled via colours and background only (keeps the existing layout, state-tinted shield icon); `previewLayout` added.
- Launcher label is `app_label` = "DNS Changer" (app, widget). In-app wordmark and strings still say "Wiz DNS".
- Status bar scrim added in `MainActivity` so scrolled content never runs under the clock.
- Bottom bar labels stop scaling at 130% and the pause row scrolls horizontally, so 200% font scale works.
- Translations of 55 new strings in 11 locales and the store listings are machine-written, not native-reviewed.
- Privacy policy (both copies) updated: Network card, no ad SDK, "ads by Google AdMob may come later", new colours, date 26 Nov 2026.
- Listing keeps title "Wiz DNS Changer: Private DNS" (28/30).

**Current stage:** 7 submitted 2026-11-23, in Google review. Remaining: confirm publication.
**Shipped:** 1.0.0 (versionCode 1). Verified on wiz35 emulator 2026-11-16 (see README).
**Full plan:** `/Users/aashish/.claude/plans/hashed-popping-phoenix-of-9ae0134e-9449-437d-9749-035a8b2b2dcc.md`

## Completed
- 2026-11-23 Stage 1 (Opus, plan mode): code reviewed against `WIZ_STYLE_GUIDE.md`. The user chose the 1.1.0 scope: UI/motion overhaul + session stats, Pause timer, Home-screen widget, Custom DNS provider. Verified by user approval of the plan.

## Stage 2 result (2026-11-23, Sonnet): M0–M6 built
Verified by build only: `gradle --offline :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease` passes (54 tests, 0 failures; release R8 APK 1.93 MB). **Nothing has run on a device yet.**
- [x] **M0** graphify set up (hook, `CLAUDE.md`, `.graphifyignore`, `graphify-out/` ignored, AST graph built).
- [x] **M1** WizMotion kit: `ui/Motion.kt`, `Back.kt`, `Haptics.kt`, `Effects.kt` (shimmer, popIn, HealthRing, ShieldHero). Applied: page transition spec, predictive back (`WizBackHandler` + `backPeek`), sliding tab pill, pressScale on chips/tabs, enterRise on Home, RollingNumber on latency, connect/fail haptics, Health ring, Speed shimmer + winner pop-in, onboarding hero, `baseline-prof.txt`.
  - Deviation: profileinstaller stays **1.4.0** (1.4.1 not in the offline Gradle cache).
  - Deviation: the connect burst is the existing ripple plus haptics. No new burst was drawn.
- [x] **M2** Session stats card (`ui/SessionStats.kt`, `VpnStatus.recentMs`, 24 points, counts and timings only).
- [x] **M3** Pause 5/15/60 (`Phase.PAUSED`, `ACTION_PAUSE`/`ACTION_RESUME`, inexact alarm, `pauseAllowed` false under lockdown). Resume works from the notification, tile, widget and Home. The notification shows a Pause 15 min action.
- [x] **M4** Widget `vpn/DnsWidget.kt` (+ layout, info xml, manifest receiver). Click target is picked at draw time. Refreshed from the service state collector.
- [x] **M5** Custom DNS (`dns/CustomDns.kt`, Settings `custom_url`, editor card on the Providers tab, listed in Providers and Speed, service resolves it). Tests: `CustomDnsTest` (5).
- [x] **M6** Strings for 27 new keys in all 12 locales, version 1.1.0 / versionCode 2, README + changelog + store draft, privacy policy (both copies).

## Stage 3 result (2026-11-23, Sonnet)
Verified on wiz35 emulator (headless, 2 cores; host RAM tight, first emulator hit a systemui ANR and was rebooted):
- Unit tests: 54 pass, 0 fail. Debug build OK. R8 release (debug-signed copy) installs, launches, connects. No crash in logcat.
- Home renders; connect works; stats card updates (answered/success, latency rolls); Pause 5 min shows PAUSED + countdown, alarm `RESUME` ELAPSED_WAKEUP registered; Resume now works.
- Custom DNS: `https://dns.google/dns-query` tested, saved, selected, connects ("Encrypted DNS via dns.google", DoH).
- Arabic RTL: layout OK; pause chips fit, no clipping.
- Idle CPU ~1% (noisy, host loaded).
**Bugs fixed:**
1. Keyboard covered the Custom DNS field (edge-to-edge, no IME inset). Added `imePadding()` on the root Column in `MainActivity.kt`.
2. RTL: RollingNumber reversed digits/`%` ("%001"). Forced LTR inside `RollingNumber` (`ui/SessionStats.kt`).
3. RTL: bottom-bar pill highlighted Settings while Home selected. Mirrored pill X in `BottomBar` (`MainActivity.kt`).
**Not verified (remaining):**
- Home-screen widget (never rendered; needs launcher add on phone). Check `getForegroundService` connect from home screen.
- Auto-resume firing under real Doze (alarm is set; firing not observed). Test on phone: Pause 5 min, lock screen.
- Invalid-URL (`http://`) rejection message seen only via unit tests; custom test while VPN already on worked.
- Persian RTL, other locales, light theme not visually checked.
- Providers subtitle still says "Five trusted providers" though a custom slot exists (cosmetic; fix with the strings in stage 5).
- Shimmer freeze mid-speed-test not checked.

## Stage 4 result (2026-11-23, Opus): security, privacy, optimize
Verified by build: `gradle --offline :app:testDebugUnitTest :app:assembleRelease` passes (54 tests, 0 failures). Release R8 APK 2.03 MB (2,026,394 bytes).
Checked, no change needed:
- Manifest: VPN service `exported=false` + `BIND_VPN_SERVICE`; tile needs `BIND_QUICK_SETTINGS_TILE`; widget receiver only handles `APPWIDGET_UPDATE` (redraw only). AD_ID and ad-services permissions removed. No new permissions in 1.1.0 (alarm is inexact, needs none).
- All PendingIntents are `FLAG_IMMUTABLE` and explicit.
- Custom DNS: https only, no userinfo/query/fragment, host checked, live test before save. No redirects. Platform TLS + hostname checks, no custom TrustManager. No plaintext fallback.
- Upstream sockets are `protect()`ed; DNS wire parsing is bounds-checked (`skipName` guard, `skipRecords`, `fitToSize`).
- Logging: only `Log.d` behind `BuildConfig.DEBUG`. No query names stored or logged.
- Backup: only the settings DataStore (now includes the custom URL). Privacy policy (both copies) already covers custom DNS and backup.
- Data safety: unchanged from 1.0.0 (no data collected or shared; custom DNS goes to a server the user picks, not to Wiz Labs).
Fixed:
1. `DohClient` read the whole response body before the 64 KB check, so a hostile custom server could exhaust memory. Now it rejects by `Content-Length` and reads at most 65,535 bytes (`dns/DohClient.kt`).
Not tested: no unit test for the oversized body (MockWebServer not in offline cache).

## Stage 5 result (2026-11-23, Sonnet): release build
- Fixed `providers_sub` in all 12 locales (no more "Five"). Version 1.1.0 / versionCode 2 already set; README changelog present.
- Local: `~/.local/opt/gradle-8.11.1/bin/gradle --offline :app:testDebugUnitTest :app:assembleRelease` passes.
- Committed `e952950`, pushed to main. CI run 45178582000 passed, built signed APK + AAB.
- AAB downloaded to `dist/ci/` (gitignored). Checked: signed by CN=Wiz Labs, contains 1.1.0 manifest, 181 entries, 35.7 MB uncompressed. Not checked: versionCode inside the binary manifest (no bundletool offline).
- onb1_body still says "five trusted providers" (true list; custom is extra). Left as is.

## Stage 6 result (2026-11-23, Sonnet): listing refresh
- Rebuilt debug APK (old install had stale "Five" subtitle), ran on wiz35, captured fresh 1080x2400 raws: home (connected, stats card, pause chips), paused, speed (ranked), providers (custom DNS editor). Health, Private DNS, Arabic raws reused from 1.0.0 (UI unchanged there).
- Framed 7 screenshots 1080x1920 via `store-assets/shot-frame.html` -> `store-assets/screenshots/1..7.png`. Captions in `store-assets/CAPTIONS.md`. Feature graphic and 512 icon unchanged.
- Short/full description already current in README (mentions custom DNS, pause, stats, widget). Added 1.1.0 release notes (README, under 500 chars).
- Privacy policy already covers custom DNS (stage 4).
- Not done: Arabic/Health shots not recaptured; emulator killed. Providers shot has status bar over a card (cosmetic).
- Remaining: stage 7 only.

## Stage 7 result (2026-11-23, Sonnet, Chrome): Play Console, NOT yet sent for review
- Closed testing - Alpha (same track as 1.0.0): created release `1.1.0 (2)`, uploaded `Wiz DNS Changer (1.1.0).aab` (versionCode 2 confirmed by Play), release notes pasted (en-US, 6 bullets). Only warning: no native debug symbols (same as 1.0.0, ignored). Saved to Publishing overview. Not submitted.
- Main store listing (en-US): deleted 6 old 1.0.0 screenshots, uploaded the 7 new ones (7/8), Home first. Saved as draft. Icon and feature graphic unchanged.
- 2026-11-23: user approved. Submitted 1 change ("1.1.0 (2) Start full rollout", Closed testing - Alpha) from Publishing overview. Status "Changes in review"; Play was still running its quick pre-checks (up to ~14 min), then review (typically up to 7 days).
- Remaining: check Publishing overview / Submission activity later to confirm review passed and 1.1.0 is live to testers. Check the screenshot order on the live listing.
- Data safety: unchanged from 1.0.0, no edits made.
- Note: 1.0.0 is on Closed testing only (no production release yet). The new release replaces it on that track.

## Decisions taken
- Stage 7: release goes to the same closed-testing track as 1.0.0; release name `1.1.0 (2)`.
- Stage 6: 7 screenshots (Play allows 2-8); captions short, no CTA/ranking words.
- Version 1.1.0 / versionCode 2.
- Pause options are 5/15/60 min. Pause is disabled when always-on lockdown is on.
- Widget uses RemoteViews, with no Glance dependency.
- One custom provider slot. It must answer a live test query before it is saved.
- Excluded apps (split tunnel) are not built (user did not pick it).
- Custom DNS reverses the 1.0.0 "fixed 5 providers" design (user chose it 2026-11-23).
- Stage 4: Data safety answers stay as in 1.0.0; no re-ask needed because no data collection changed.
- Custom provider is named by its hostname. Pause resume uses AlarmManager `setAndAllowWhileIdle` (inexact, no permission). Widget has no config screen.

## Pending / blocked
- **Pending: stage 7 Play Console (Sonnet, Chrome).** Next action: new session, pick Sonnet, type `Follow TokenSavinPlan.md. Continue Wiz DNS Changer.` Upload `dist/ci` AAB, paste release notes, upload `store-assets/screenshots/1-7.png`. Stop for approval before Data safety and before submit.
- Pending (user): test the widget and Doze auto-resume on the phone (see Not verified).
- All work committed and pushed.
- Blocked: none.

## KPIs 2026-12-22 (Haiku pull)

| Date | Production (live) | Alpha / closed | Review / publishing | Installs 28 d (card) | Device acq. 28 d | Conversion 90 d | Avg rating | Crash | ANR | Vitals recs | Gaps |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 2026-12-22 | live version not read; Production Active, 8 active devices (dashboard) | not read | REJECTED: Some recent changes were rejected; 11 changes unsubmitted incl. Production 5 (2.1.1) start full rollout; not submitted | 6 | 6 | 85.71 % | n/a | n/a | n/a | no data | do not submit without policy check |

