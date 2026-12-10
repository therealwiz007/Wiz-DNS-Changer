# ASO notes: Wiz DNS (2.1.0 (4); history below is the 2.0.0 research)

**2.1.0 update:** the VPN is gone and the app only helps the user set Android's Private DNS, so the listing no longer says it changes DNS. Title is now `Wiz DNS: Private DNS & Speed` (28/30). "DNS changer" is dropped from title, short, full text and launcher label. Short: "Test DNS speed and set up Android Private DNS in a few taps. No root." Words VPN, connect, protect and pause are not used anywhere in the listing.

---

# 2.0.0 notes (superseded)

Research date 2026-12-09 (Play search pages via the built-in browser, `gl=US` plus `gl=IN` and `hl=hi`, and local-language terms). Re-check date: **2027-01-08**.
Time-boxed (about 30 min). The search page shows title, developer, rating and (for the first hit only) short line and installs, so rival short descriptions and install counts were NOT collected for most apps.

## Decisions
- **Title kept: `Wiz DNS Changer: Private DNS` (28/30).** "DNS Changer" is the brand and the head term; "Private DNS" scored highest of the long tails with only 2 of the top-10 titles using it. A tighter alternative ("DNS over HTTPS" in the title) does not fit 30 chars with the brand.
- Short (69/80): `Change DNS, no root. DNS over HTTPS, speed test, ad & family filters.` Carries keywords #3 (no root), #2 (DNS over HTTPS) and the benefits. No rival names, no promo words.
- Full: first 167 chars hold "DNS changer", "no-root", "private DNS over HTTPS", "fast DNS provider"; sections FEATURES / HOW IT WORKS / PRIVACY / FAQ; footer cross-links the five Wiz apps; developer Wiz Labs.
- Never used: "no ads", "100% offline", "no internet", "0 permissions", "best", "#1", "top", "free", "new", rival names.

## Keyword scores (Intent 1-5 x Volume 1-5 / (1 + top-10 titles containing it))
Intent and volume are judgement scores from Play autocomplete-style results and result depth (no Trends access); n = titles in the top 10 of that term's search (US) containing the keyword.

| Keyword | Intent | Volume | n | Score | Use |
|---|---|---|---|---|---|
| private dns | 5 | 4 | 2 | 6.7 | title |
| dns over https | 4 | 3 | 1 | 6.0 | short, full 4x |
| custom dns | 3 | 3 | 1 | 4.5 | full |
| doh | 4 | 2 | 1 | 4.0 | full |
| dns changer | 5 | 5 | 7 | 3.1 | title (brand) |
| change dns no root | 4 | 3 | 3 | 3.0 | short, full |
| fast dns | 4 | 4 | 5 | 2.7 | full |
| encrypted dns | 4 | 2 | 2 | 2.7 | full |
| secure dns | 4 | 4 | 6 | 2.3 | full |
| ad blocker dns | 4 | 4 | 7 | 2.0 | full (FAQ, filter profile) |
| family dns | 3 | 2 | 2 | 2.0 | full, short |
| dns speed test | 3 | 2 | 2 | 2.0 | full |
| 1.1.1.1 dns | 4 | 4 | brand | skip | Cloudflare brand, never in title/short |

Top 10 keywords: private dns, dns over https, custom dns, doh, dns changer, no root, fast dns, encrypted dns, secure dns, ad blocker dns / family dns.

## Competitor table (US, term "dns changer" and others; rating from Play search)
| App | Developer | Title pattern | Rating |
|---|---|---|---|
| DNS Changer | BGN CAPITAL | plain head term (IN: 4.4, 1.02M reviews, 10M+) | 4.5 |
| DNSChanger for IPv4/IPv6 | Frostnerd | head term + IP versions | 4.4 |
| DNS Changer - IPv4 & IPv6 | AppPlanex | head term + IP versions | 4.5 |
| DNS Changer - Fast & Secure | Protectstar | head + fast/secure | 4.0 |
| DNS Changer: Fast & Secure DNS | StarVPN | head + fast/secure | 4.1 |
| My DNS - DNS Changer & VPN | Veliu Labs | brand + head + VPN | 4.2 |
| Aura DNS: Private DNS Changer | TheCodeStorm | brand + private | n/a |
| Nebulo - DNS Changer DoH/DoT | Frostnerd | brand + DoH/DoT | 4.3 |
| Rethink: DNS + Firewall + VPN | Celzero | brand + firewall | 4.0 |
| DNS Ad Blocker & App Firewall | LL Cloud Apps | ad blocker | 4.4 |
| Change DNS (No Root 5G/Wifi) / Pro | CoolCool Studio | "No Root" in title | 4.2 / 4.6 (Pro paid) |
| 1.1.1.1 + WARP | Cloudflare | brand (100M+, 4.1, 1.39M reviews) | 4.1 |
| AdGuard DNS | AdGuard | brand | 3.6 |
| Private DNS Quick Setting | Senxian Z | needs Shizuku/ADB (100K+, 4.3) | 4.4 |
| ZeroAds / SafeNest | various | family DNS | 4.2 / n/a |

Pattern: 12 of the top 30 for "dns changer" repeat the exact phrase; "Fast & Secure" is the crowded modifier. Low-rated leaders (AdGuard DNS 3.6, Rethink 4.0, Protectstar 4.0) leave room at 4.5.
Hindi/India (hl=hi): results show localized titles ("Aura DNS: प्राइवेट DNS चेंजर", "DNS चेंजर: तेज़ व सुरक्षित DNS", "Android TV के लिए DNS चेंजर"); both "डीएनएस चेंजर" and "DNS चेंजर" return the same set, so the Latin "DNS" is kept in all Hindi text.
Local terms checked: es "cambiar dns" (rivals: "Cambiar DNS", "Cambiar DNS Privado"), pt-BR "trocar dns" (rivals: "Trocar DNS", "Mudar DNS Rápido", "Alterar DNS sem Root"), id "ganti dns" (rivals: "Ubah DNS", "Ubah DNS Pro"). These verbs are in the shorts of es/pt/id/hi.

## Gap table (true claims, not seen in top-8 titles; rival short descriptions were not read, so verify before calling them unique)
| Claim | Built in the app | Where used |
|---|---|---|
| No root, DNS-only VPN, other traffic untouched | yes | short, how it works |
| Custom DoH server tested before saving, no plaintext fallback | yes | features, FAQ |
| DNS speed test with one-tap "Use fastest" | yes | features |
| DNS health check that confirms apps use your provider | yes | features |
| Private DNS assistant (no-VPN mode, copy hostname) | yes | features |
| Pause with auto-resume, widget, Quick Settings tile, Always-on VPN | yes | features |
| No account, query names never stored | yes | privacy |
| 12 UI languages incl. Arabic/Persian | yes | features |

## Machine translation flags
Hand-written: en-US (copied to en-IN, en-GB, en-AU, en-CA) and hi-IN (wording checked against Hindi Play results; still worth a native read).
Machine-translated, need native review: es-419 (copied to es-ES, es-US), pt-BR (copied to pt-PT: should become European Portuguese, e.g. "alterar" and "toque" wording), id, ar, ru-RU, tr-TR, vi, fr-FR (copied to fr-CA), de-DE, fa. Keywords were researched in Play search only for es, pt-BR, id and hi; ar, ru, tr, vi, fr, de, fa use the standard local term ("تغيير DNS", "смена DNS", "DNS değiştirme", "đổi DNS", "changer de DNS", "DNS ändern", "تغییر DNS") without a Play check.
Latin brand terms kept untranslated everywhere: DNS over HTTPS, DoH, Private DNS (Android feature name is localized only where Android's own UI does so, not verified).

## Store art vs WIZAPPS_PLAN section 12.4 (gaps only, nothing rebuilt)
- Icon 512 (512x512 RGB): present, matches shield launcher art. Not checked: whether any old launcher PNG copies remain (res has only `mipmap-anydpi-v26`, so none).
- Feature graphic 1024x500 RGB: present, correct size. Not visually checked here (15% safe margin, small text).
- Screenshots 1.png-8.png, 1080x1920: present, real emulator captures in `raw/`. Gaps: no localised sets for ar, hi, ru, id (CAPTIONS.md says other locales reuse the English images); no `PHOTO_CREDITS.md` and no locale-matched landmark demo content (the app shows no photos or maps, so only the network/Private DNS names could be localised); shot 8 is the only RTL/locale shot; mascot appears on shot 6 only (ok, max 2).
- No tablet screenshots; no promo video (15-30 s YouTube) recorded in the repo.
- Landing page: `index.html` exists in the repo; language versions not checked.
