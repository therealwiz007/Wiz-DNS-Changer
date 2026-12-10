# Wiz DNS

**Play title:** Wiz DNS: Private DNS & Speed (28/30 chars) · **Package:** `com.wizlabs.dnschanger` · Wiz Labs · **Version:** 2.1.0 (4)

A DNS speed test and a Private DNS helper for Android. Wiz DNS measures how fast five trusted providers answer on your
network, then shows each provider's Private DNS (DNS-over-TLS) hostname so you can copy it and paste it into Android's own
Private DNS setting. **The app does not change DNS itself, has no VpnService and routes no traffic.**
Kotlin + Jetpack Compose, minSdk 26, targetSdk 36. Ads-ready, no ad SDK: nothing ad-related loads (`AdsSetup.ENABLED = false`).

## Why 2.1.0 has no VPN
Google Play flagged 2.0.0 under its VpnService policy (an app that only changes DNS through a local VPN is not an allowed VPN
use). 2.1.0 removes the VPN engine entirely: no `VpnService`, no foreground service, no notification, no Quick Settings tile,
no home-screen widget, no pause timers, no session stats, no custom DoH slot.

## Features (v2.1.0)
- **Private DNS helper** (Providers tab, Home, Speed winner): per provider, the DoT hostname with a Copy button and an
  "Open Private DNS settings" button, plus three short steps (copy hostname, open settings, Private DNS > "Private DNS
  provider hostname" > paste > Save). Android has no public intent for the Private DNS dialog, so the app tries
  `android.settings.PRIVATE_DNS_SETTINGS`, then `NETWORK_AND_INTERNET_SETTINGS`, `ACTION_WIRELESS_SETTINGS` and finally
  `ACTION_SETTINGS`, each in try/catch (`ui/PrivateDnsUi.kt`).
- **Home status**: reads Android's Private DNS state with `LinkProperties.isPrivateDnsActive` / `privateDnsServerName`
  (API 28+; below 28 it says "Not available on this Android version"), shows off / automatic / hostname, and whether the
  hostname matches a built-in provider (`Providers.matchHost`, includes aliases such as `1dot1dot1dot1.cloudflare-dns.com`).
- **Find Fastest DNS**: 1 warm-up query plus 3 rounds x (5 popular domains + 1 random uncached name) per provider over
  DNS-over-HTTPS from the app's own sockets. Ranked by median. The winner card offers Copy, Open Private DNS settings
  and "Use fastest" (which only selects the provider shown on Home).
- **DNS Health**: system-path resolution (no cache on Android 10+), direct provider reachability, Android-validated
  internet, IPv6, network type and the current Private DNS setting.
- Five providers defined once in `dns/Providers.kt` (hostnames checked live 2026-11-16): Cloudflare `one.one.one.one`,
  Google `dns.google`, Quad9 `dns.quad9.net`, AdGuard `dns.adguard-dns.com`, CleanBrowsing `family-filter-dns.cleanbrowsing.org`.
- Four profiles (Standard, Security, Ad & Tracker Filtering, Family Filtering); each only selects one provider.
- Themes (System/Light/Dark), 12 languages (en, es, pt-BR, id, hi, ar, ru, tr, vi, fr, de, fa; RTL for ar/fa),
  per-app language picker on Android 13+, Ping mascot (`ui/mascot/`, `engine/PingBrain.kt`).
- Wiz update popup (`com.wizlabs.update`, flexible, never blocks) and review card (5 speed tests on 3 days).

## Manifest
Permissions: `INTERNET`, `ACCESS_NETWORK_STATE` only (plus AndroidX's own `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`
signature permission). No services, receivers or `BIND_VPN_SERVICE`.

## Known limitations
- Wiz DNS cannot apply Private DNS for you (Android does not let apps change it); the user pastes the hostname.
- Private DNS needs Android 9+. On Android 8 the speed test and health check still work.
- Some networks block DNS-over-HTTPS or DNS-over-TLS; the speed test then reports the provider as unavailable.

## Build
```bash
# gradle 8.11.1, Android SDK via ANDROID_HOME
gradle :app:testDebugUnitTest :app:assembleRelease
```
Signed release: push to `main`. `.github/workflows/android.yml` builds the APK and AAB signed with the `KEYSTORE_BASE64`,
`KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` secrets. To build locally set `KEYSTORE_FILE` and the three other
env vars, then run `gradle :app:bundleRelease`.

## Store listing
See `store-assets/listing/<locale>/{title,short,full,release_notes}.txt`, `store-assets/listing/release-notes-2.1.0.txt`
and `store-assets/listing/COUNTS.md`. Non-English locales are machine-written and need native review.
Privacy policy: `privacy-policy.html` (copy bundled at `app/src/main/assets/privacy-policy.html`).

## Release notes 2.1.0 (Play "What's new", under 500 chars)
See `store-assets/listing/release-notes-2.1.0.txt`.

## Changelog
- **2.1.0 (4)** VPN removed. Private DNS helper, Home Private DNS status, Speed winner copy/open settings. Removed tunnel,
  tile, widget, notification, pause, session stats, custom DoH. Launcher label "Wiz DNS".
- **2.0.0 (3)** Cobalt Shield redesign, Ping mascot, Network card, profile cards, Use fastest, Health provider check, new icon.
- **1.1.0 (2)** Custom DNS provider, pause timer, session stats, home-screen widget, motion/UI overhaul.
- **1.0.0 (1)** First release: five DoH providers, profiles, Speed, Health, Private DNS helper, tile.
