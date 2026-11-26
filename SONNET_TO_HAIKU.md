# SONNET to HAIKU handoff: Wiz DNS Changer 2.0.0 (3)

Written 2026-11-26 by Claude Sonnet. Actual values only. Anything not tested says NOT TESTED.

## Implementation summary (by handoff section)
- §9-11 Cobalt Shield tokens, Space Grotesk + JetBrains Mono (`ui/theme/DnsTokens.kt`, `res/font/`), type scale, shapes, light card shadow.
- §12 Screens redone: Onboarding (3 pages + profile pick, Skip, Back = previous page), Home (wordmark, Health shortcut, StatusCard with Ping, ConnectOrb, pause chips, profile chips, session stats, Network card, notices with Retry/Open Health), Providers (Profiles | Providers segments, ProfileCard, ProviderCard with monogram + latency chip, custom editor with Ping 32 dp), Speed (Ping header, Use fastest, mono ms, signal bars), Settings (Language row, widget hint, version in mono, banner slot), Health (ring + Ping 72 dp, dots, per-row fix lines, N6 row, IPv6, Private DNS row), Private DNS (Ping 72 dp), About (hero shield, wordmark, licences), Widget/notification restyle.
- §13-14 Ping: `ui/mascot/{PingArt,PingPose,Ping}.kt`, `engine/PingBrain.kt` (pure Kotlin, 13 tests), all 8 expressions and 12 actions, still frame under Battery Saver / animator scale 0 / unfocused / 9 s idle. SVG + PNG in `store-assets/mascot/`.
- §15 Text-free adaptive icon (background, foreground, monochrome, round), splash via API 31 theme attributes + wordmark branding image, 512 px Play icon.
- §6 N1-N7 built. Nothing else added.
- §16/16A Ad SDK removed, wiz-ads 0.3 `--no-sdk`, `AdsSetup` + guard + test.
- §20-23A Listings (12 locales), 8 screenshots, feature graphic, old art deleted.

## Branch and commit
`redesign/wiz-dns-v2.0.0` @ `dfc4fe5` is the last code and asset commit. The branch tip is one docs commit later (`docs: SONNET_TO_HAIKU and Haiku prompt`); use `git log -1` for the exact tip. Not merged into `main`.

## Modified files
`git diff --stat main...HEAD`: 139 files changed (graphify-out is git-ignored). Run the command for the list. Main areas: `app/src/main/java/com/wizlabs/dnschanger/{ui,engine,dns}`, `app/src/main/java/com/wizlabs/ads` (re-synced), `app/src/main/res` (drawables, mipmap, fonts, strings in 12 locales), `store-assets/`, README, STATUS, privacy policy x2, tests.

## New assets (replaced / deleted)
- Launcher: `res/drawable/ic_launcher_{background,foreground,monochrome}.xml`, `mipmap-anydpi-v26/ic_launcher.xml` + `ic_launcher_round.xml` (new). No PNG/WebP launcher files exist.
- Splash: `res/drawable/ic_splash.xml`, `splash_wordmark.xml`, `res/values-v31/themes.xml`. Notification icon `ic_stat_dns.xml` redrawn (monochrome). Widget `widget_bg.xml` restyled.
- Play icon: `store-assets/icon-512.png` (512x512, RGB, no text). Concepts: `store-assets/icon-concepts/{A,B,C}*.svg` (A chosen).
- Feature graphic: `store-assets/feature-graphic-1024x500.png` (source `feature.html`).
- Screenshots: `store-assets/screenshots/1.png`...`8.png` (1080x1920, order and headlines in `store-assets/CAPTIONS.md`), raw real captures in `store-assets/raw/`, frame `store-assets/shot-frame.html`.
- Mascot: `store-assets/mascot/ping.svg`, `ping-512.png`, `ping-1024.png` (transparent).
- DELETED: old `store-assets/raw/{2-speed,2b-paused,3-providers,4-health,5-privatedns,6-arabic}.png`, old screenshots 1-7 (replaced), old `ic_launcher_*` yellow art. No tablet or localised-image folders existed. No `fastlane/` folder.
- Listing text: `store-assets/listing/<locale>/{title,short,full}.txt` for en-US, es-419, pt-BR, id, hi-IN, ar, ru-RU, tr-TR, vi, fr-FR, de-DE, fa; counts in `store-assets/listing/COUNTS.md` (en-US 28/30, 77/80, 1635/4000). Release notes: `store-assets/listing/release-notes-2.0.0.txt` (327 chars). Non-English text is machine-written, flagged for native review.

## Final architecture
Unchanged: single activity, own tab host, `AppViewModel`, DataStore, DNS-only `VpnService` with DoH. New: `engine/PingBrain.kt`, `ui/mascot/*`, `ui/theme/*`, `ui/Cards.kt` (StatusCard, NetworkCard, ProfileCard, Segmented), `ui/ConnectButton.kt` (ConnectOrb), `dns/NetworkInfo.kt` (one NetworkCallback while Home is resumed), `AdsSetup.kt`. `DnsWire`, `IpPacket`, `DohClient` and the service logic were not touched.

## Identity and SDKs
Application ID `com.wizlabs.dnschanger`. Version `2.0.0` / versionCode `3` (app/build.gradle.kts). minSdk 26, targetSdk 36, compileSdk 36.

## Signing
Local build is unsigned; the emulator copy was signed with the Android debug key (not for release). CI signing: `.github/workflows/android.yml` reads secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` and exports `KEYSTORE_FILE`; `app/build.gradle.kts` reads `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. No secrets touched. No release was signed by me.

## Build results
- `~/.local/opt/gradle-8.11.1/bin/gradle --offline --no-daemon :app:testDebugUnitTest :app:assembleDebug`: PASS (baseline on main also PASS).
- `... :app:assembleRelease`: PASS. APK app-release-unsigned.apk = 1,743,432 bytes (1.66 MB).
- `:app:dependencies --configuration releaseRuntimeClasspath`: no ads-mobile-sdk, no user-messaging-platform.

## Test results
- Unit tests: 75 passed, 0 failed.
- Emulator `wiz35` (API 35, release build): see STATUS.md "Results". Evidence: `store-assets/raw/*.png`, `store-assets/qa/2026-11-26/`.
- PASS: connect, disconnect, provider switch while connected, custom DNS valid + invalid, pause 5 min + countdown + resume, Speed test + Use fastest, Health (connected and off), Private DNS screen opens, Arabic RTL light, dark theme, 200% font, animator scale 0, cold start 279 ms median, PSS 27.5 MB, idle CPU 0%.
- NOT TESTED: Quick Settings tile toggle (no emulator tile UI driven), home-screen widget on a launcher, Doze auto-resume, Always-on VPN lockdown notice, notification Pause action, TalkBack, jank (gfxinfo) percentage, tablet / 360x640 / landscape, API 26-29 devices, Persian and the other 9 locales visually, Private DNS copy button, WebView privacy page, update popup with a real Play update, splash on API 31+ (theme attributes only, not seen), real phone.

## Acceptance checklist (§25)
- F1-F16 regression: F1, F2 (provider switch), F3 profiles, F4 custom, F5 speed, F6 health, F8 stats, F9 pause (manual resume path; Doze NOT TESTED), F12/F13/F10/F11 NOT TESTED, F7 screen opens, F14 en/ar only, F15/F16 build-verified only (no update popup run).
- N3 PASS (Use fastest switched provider; Health confirmed Cloudflare).
- N4 PARTIAL: Network card shows Wi-Fi / IPv6 Yes / Private DNS Off / VPN Active|Off / resolver; not compared against `dumpsys connectivity` output.
- N5 PASS (4 cards, selecting selects its provider, Recommended on Standard).
- N6 PASS ("Confirmed: Cloudflare" only when connected and lookup works; "Could not confirm" when off or paused).
- Ping expressions: unit tests PASS; screenshots seen for neutral, happy, sleepy, cheer (Speed), worried not captured (NOT TESTED visually).
- No `FFC400` in app/src: PASS. Icons text-free: PASS (visual). Light + dark: Home, Providers, Speed, Health, Onboarding seen in dark; Home in light; other screens in light NOT TESTED.
- Performance: cold start PASS, idle CPU PASS, memory PASS, APK size PASS, contrast PASS after fixes (values in STATUS.md), touch targets by code (chips 48 dp, buttons 52 dp, rows 48+), font scale PASS (Home), reduce motion no crash.
- Release: version 2.0.0 (3), 12 locales build, R8 builds, both handoff files written.

## Permissions diff
Merged release manifest: INTERNET, ACCESS_NETWORK_STATE, FOREGROUND_SERVICE, FOREGROUND_SERVICE_SYSTEM_EXEMPTED, POST_NOTIFICATIONS (+ the app-private DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION). Identical to 1.1.0. AD_ID and ACCESS_ADSERVICES_* stay removed.

## Data collected / shared
Unchanged: none collected, none shared by the app. The new Network card reads connection type, IPv6 availability and Private DNS state on the device only (`dns/NetworkInfo.kt`), nothing stored or sent. DNS lookups go to the provider the user chose. Play In-App Update/Review talk to Google Play. No ad SDK is present now.

## Privacy policy
https://therealwiz007.github.io/Wiz-DNS-Changer/privacy-policy.html. Both copies (root and `app/src/main/assets/`) updated together. The live site updates only after the branch is merged to `main` (Pages): Haiku must check the URL after the merge.

## ASO content
See "New assets". Title `Wiz DNS Changer: Private DNS`.

## Known issues / blockers
- 1.1.0 (2) was in Google review at last record (2026-11-23). Do not upload 2.0.0 until that review finishes (re-check, do not ask).
- Play VPN policy: keep the DNS-only description honest; answer any VPN declaration form from the README checklist.
- Wordmark/branding image on splash and splash animation not seen on a device. Splash animated icon is static.
- `baseline-prof.txt` not regenerated for the new screens (startup is already 279 ms).
- Text translations are machine-written. Locale screenshots reuse the English images.
- Local release APK was not signed with the release key.

## Release instructions
Track: Closed testing - Alpha. Release name `3 (2.0.0)`. Notes: `store-assets/listing/release-notes-2.0.0.txt`. Re-check declarations: VpnService usage (Play VPN policy declaration if Play asks), foreground service type systemExempted, Data safety (no data collected), target audience 18+, Contains ads = No. Replace icon, feature graphic and all phone screenshots (handoff §23A). Merge to `main` is pre-approved in the Haiku prompt after its checks pass.

## Decisions taken
See STATUS.md "Decisions taken" (top of the file). No questions were asked.
