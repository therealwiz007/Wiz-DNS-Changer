# Wiz DNS Changer — STATUS

**Current stage:** 4 done. Next: stage 5 — release build 1.1.0. **Model: Sonnet.**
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

## Decisions taken
- Version 1.1.0 / versionCode 2.
- Pause options are 5/15/60 min. Pause is disabled when always-on lockdown is on.
- Widget uses RemoteViews, with no Glance dependency.
- One custom provider slot. It must answer a live test query before it is saved.
- Excluded apps (split tunnel) are not built (user did not pick it).
- Custom DNS reverses the 1.0.0 "fixed 5 providers" design (user chose it 2026-11-23).
- Stage 4: Data safety answers stay as in 1.0.0; no re-ask needed because no data collection changed.
- Custom provider is named by its hostname. Pause resume uses AlarmManager `setAndAllowWhileIdle` (inexact, no permission). Widget has no config screen.

## Pending / blocked
- **Pending: stage 5 release (Sonnet).** Next action: open a new session, pick Sonnet, type `Follow TokenSavinPlan.md. Continue Wiz DNS Changer.` Fix the "Five trusted providers" subtitle, commit, push, let CI build the signed AAB, validate it.
- Pending (user): test the widget and Doze auto-resume on the phone (see Not verified).
- Then stage 6 listing (screenshots may need a 1.1.0 refresh), stage 7 Play Console.
- Untracked/uncommitted: all stage 2 and 3 work. Nothing committed or pushed.
- Blocked: none.
