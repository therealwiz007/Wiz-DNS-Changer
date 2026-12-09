# VPN service declaration demo (Wiz DNS Changer 2.0.0 (3), com.wizlabs.dnschanger)

File: `vpn_demo.mp4` (1080x1920, 68.7 s, 1.3 MB, no audio; kept local, not committed, for YouTube upload).
Recorded on emulator wiz35 (Android API 35) with the release APK from dist/ci/run-45781922177. Caption overlay in first 6 s.

## Shot list (approx. video time)
| Time | Shot |
|---|---|
| 0-4 s | Home screen, "Not protected", VPN Off, Cloudflare selected (caption: DNS-only VPN, DoH) |
| 4-7 s | Tap Connect; in-app explanation dialog ("uses VPN only to send your DNS lookups, encrypted") |
| 7-10 s | Tap Continue; Android "Connection request" VPN consent dialog (frame1) |
| 10-17 s | Tap OK; key icon in status bar, app shows Connected with Cloudflare (frame2) |
| 17-26 s | DNS Health: Resolver Cloudflare, DNS resolution Working, "Apps use this provider: Confirmed: Cloudflare" (frame3) |
| 26-45 s | Speed Test: real lookups answered per provider (18/18) while the VPN stays on |
| 45-58 s | Notification shade: "Wiz DNS - Cloudflare, Encrypted DNS active, DNS-over-HTTPS" with Pause 15 min / Disconnect (frame4) |
| 58-69 s | Tap Disconnect; notification and key icon disappear |

## Frames
frame1_vpn_consent_dialog.png, frame2_connected.png, frame3_dns_health_check.png, frame4_vpn_notification.png

Notes: real status bar used (demo mode hides the VPN key icon); an unrelated emulator "Serial console enabled" system notice is visible in the shade.
