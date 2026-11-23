# Wiz DNS Changer

**Play title:** Wiz DNS Changer: Fast & Safe (28/30 chars) · **Launcher:** Wiz DNS · **Package:** `com.wizlabs.dnschanger` · Wiz Labs

Encrypted DNS in one tap with five trusted providers, or your own DoH server. Kotlin + Jetpack Compose, minSdk 26, targetSdk 36.
Release APK is about 1.6 MB.

## Features (v1.1.0)
- One-tap connect/disconnect. States: Disconnected, Connecting, Connected, Reconnecting, Connection failed.
- Five built-in providers, all over DNS-over-HTTPS (RFC 8484): Cloudflare, Google DNS, Quad9, AdGuard DNS,
  CleanBrowsing Family. Defined once in `dns/Providers.kt`. Endpoints were checked live on 2026-11-16.
- Four profiles (Standard, Security, Ad & Tracker Filtering, Family Protection). Each profile only selects one
  of the five providers.
- **1.1.0:** Custom DNS (one `custom` slot, `https://` only, live DoH test query before saving, no plaintext
  fallback; `dns/CustomDns.kt`). Pause for 5/15/60 min (`Phase.PAUSED`: tunnel down, service stays foreground,
  inexact alarm resumes; off under Always-on lockdown). Session stats card (answered, failed, success %,
  latency sparkline; counts and timings only). Home-screen 2x1 widget (`vpn/DnsWidget.kt`, RemoteViews).
  WizMotion UI overhaul (`ui/Motion.kt`, `Back.kt`, `Haptics.kt`, `Effects.kt`): page transitions, predictive
  back, sliding tab indicator, press scale, rolling numbers, Health ring, Speed shimmer, onboarding hero.
- Provider switching while connected reuses the tunnel and swaps the upstream client. Only one session runs.
- Real connection test after connect: warm-up query, then a timed query. Live median latency of real queries.
- Find Fastest DNS: 1 warm-up query plus 3 rounds × (5 popular domains + 1 random uncached name) per provider.
  Ranked by median. A provider with fewer than half its queries answered is shown as "Unavailable".
- DNS Health: system-path resolution with no cache (DnsResolver `FLAG_NO_CACHE_LOOKUP`), direct provider
  reachability, Android-validated internet, network type, and a Private DNS hostname warning.
- Foreground notification (`systemExempted`, allowed for VPN apps) with a Disconnect action.
- Quick Settings tile. On Android 13+ it can be added in-app via `requestAddTileService`.
- Always-on VPN support (`SUPPORTS_ALWAYS_ON`). Start after reboot uses Android's Always-on setting, so there is
  no boot receiver.
- Private DNS Assistant: copy the DoT hostname and open settings, with step-by-step instructions.
- Themes: System, Light or Dark, in the Wiz black-and-yellow style. Animations are transform-only and settle to
  a still frame, so idle CPU is 0%.
- Wiz update popup (`com.wizlabs.update`, flexible, never blocks) and review card (5 connects on 3 days).
- Ads-ready (`com.wizlabs.ads` 0.2): the SDK is linked but `wizAdsEnabled=false`. A banner slot exists on Home
  and Providers only.

## How the tunnel works (`vpn/DnsVpnService.kt`)
- The VPN has addresses `10.111.222.1/30` and `fd77:697a:646e::1/126`. Its DNS servers are `10.111.222.2` and
  `fd77:697a:646e::2`. **The only routes are those two /32 and /128 addresses**, so all other traffic stays
  on the normal network and is never touched.
- A reader thread polls the TUN fd plus a wake pipe (no busy loop) and parses IPv4/IPv6 UDP to port 53.
  Queries run on a pool limited to 32 coroutines, with at most 256 in flight. Each query is forwarded over
  DoH with ID 0 and answered as a checksummed UDP reply.
- Answers are validated (QR bit, same question, well-formed sections). Oversized answers drop the
  authority/additional sections first, then fall back to TC=1. A provider failure returns SERVFAIL, so apps
  fail fast instead of hanging.
- **Loop prevention:** upstream sockets are `protect()`ed. The provider hostname is resolved on the underlying
  network via `Network.getAllByName`, falling back to bootstrap IPs. TLS still verifies the hostname, and a
  test proves a wrong IP fails with TLS_FAILED. There is never a plaintext fallback.
- **Network changes:** NOT_VPN callbacks are debounced, transport and validation changes are the only
  triggers, `setUnderlyingNetworks()` is updated, the pool is evicted, and the connection is re-verified.
  With no network the state is "Waiting for network". There is no retry loop.
- **First-connect failure:** after 3 probe attempts the tunnel is torn down, so a dead provider can't cut the
  phone off. Failure mid-session keeps the tunnel and shows "DNS not responding" with Disconnect and
  Try-another actions.
- No DNS data is stored. Release builds have no query logging (debug logs only state changes).

## Verified (2026-11-16)
- 49 JVM tests pass: packet, DNS wire and ranking tests, plus live DoH tests on all 5 providers, the bootstrap
  fallback and the TLS-mismatch rejection.
- On the wiz35 emulator (API 35), with debug and R8 release builds:
  - Onboarding, consent dialog, then connected.
  - Names resolve through the tunnel, and direct TCP is unaffected.
  - Switching provider while connected works.
  - Wi-Fi to mobile to Wi-Fi keeps DNS working.
  - Notification Disconnect stops the service.
  - The tile works, including from a cold process.
  - Speed test and Health give real values.
  - The VPN is metered on cellular and unmetered on Wi-Fi.
  - Idle CPU is 0%.

## Known limitations
- No DNS over TCP inside the tunnel. A truncated answer (rare; answers are trimmed first) can't be retried
  over TCP.
- Android Private DNS in hostname mode overrides any VPN's DNS. The app detects this and warns.
- Some networks or countries block DoH. The app reports the provider as unavailable and never falls back to
  plaintext.
- 12 languages: en, es, pt-BR, id, hi, ar, ru, tr, vi, fr, de, fa (RTL for ar/fa). Per-app language picker on Android 13+.
- Not yet tested on a physical phone, or with another VPN taking over (the `onRevoke` path).

## Build
```bash
~/.local/opt/gradle-8.11.1/bin/gradle --no-daemon :app:testDebugUnitTest :app:assembleDebug
```
Signed release: push to `main`. `.github/workflows/android.yml` builds the APK and AAB as separate
artifacts named `Wiz DNS Changer (<version>)`, signed with the `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`,
`KEY_ALIAS` and `KEY_PASSWORD` secrets. To build locally, set `KEYSTORE_FILE` and the three other env vars,
then run `gradle :app:bundleRelease`.

## Play Console checklist
- VPN declaration in App content: core function "DNS changer / encrypted DNS". Disclose that only DNS is
  routed, nothing is logged, and queries go only to the chosen provider.
- Foreground service type: `systemExempted` (VPN). Category: Tools.
- Data safety: no data collected or shared by the app. If Play services diagnostics apply, follow the
  PDF Master pattern. Privacy policy: `privacy-policy.html` (also bundled in assets).

## Store listing draft
**Short (80):** Encrypted DNS in one tap: Cloudflare, Google, Quad9, AdGuard & family filter.

**Full:**
Wiz DNS Changer switches your phone to encrypted DNS in one tap.

- 5 trusted providers (or add your own DNS-over-HTTPS address): Cloudflare (1.1.1.1), Google Public DNS (8.8.8.8), Quad9 (9.9.9.9),
  AdGuard DNS and CleanBrowsing Family.
- DNS-over-HTTPS encryption, so lookups aren't sent in plain text on your network.
- Profiles: Standard, Security (blocks known malicious domains), Ad & Tracker Filtering, Family Protection.
- Find Fastest DNS: real measured response times from your network, ranked by median.
- DNS Health: check resolution, response time and connectivity.
- Pause protection for 5, 15 or 60 minutes. Home-screen widget and Quick Settings tile.
- Session stats: answered, failed, success rate and a response-time graph.
- Always-on support, light and dark themes.
- Private DNS helper: set Android's built-in Private DNS without a VPN.
- No account. No DNS history. Only DNS lookups use the local VPN; your other traffic is untouched.

DNS response time measures domain lookup speed. It doesn't change overall internet speed or guarantee lower
ping. Filtering covers only the domains each provider filters.

## Release notes 1.1.0 (Play "What's new", under 500 chars)
- Add your own DNS-over-HTTPS server
- Pause protection for 5, 15 or 60 minutes
- Session stats: answered, failed, success rate, response graph
- New home-screen widget
- Smoother animations and predictive back
- Fixes for right-to-left languages

## Changelog
- **1.1.0 (2)** Custom DNS provider, pause timer, session stats, home-screen widget, motion/UI overhaul.
- **1.0.0 (1)** First release: five DoH providers, profiles, Speed, Health, Private DNS helper, tile.
