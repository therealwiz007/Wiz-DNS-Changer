# Haiku release report: Wiz DNS Changer 2.1.2 (6) - Play submission

Date: 2026-12-23. Repo main. Coordinator pushed 12ad218 (2.1.2, versionCode 6); this run did not push.

## Build
- CI run 51163520128 (commit 12ad218): success. AAB signed CN=Wiz Labs (jarsigner verified).
- APK aapt2: com.wizlabs.dnschanger, versionCode 6, versionName 2.1.2. Permissions: INTERNET, ACCESS_NETWORK_STATE, DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION. No BIND_VPN_SERVICE, no VpnService element.

## Play Console actions
- Production draft: 6 (2.1.2) "Start full rollout" plus country additions (177 + rest of world; 178 total). Sent for review once.
- Store listing en-US: contact email changed to valvetecho77@gmail.com (published immediately). Name, short and full description and screenshot/feature-graphic changes were in the same review send.
- Result: "Submit 8 changes for review" -> "Send 8 changes for review?" -> confirmed. Banner "Some recent changes were rejected" no longer shown after the send.
- Closed testing Alpha: 5 (2.1.1) "Start full rollout", "Pause track", and removal of 2 Google Groups were SAVED FOR LATER, not sent. Alpha still holds the 2.1.1 bundle with BIND_VPN_SERVICE.
- VPN service page (app-content/vpn-permissions) after the send: unchanged, still shows "Your app uses android.permission.BIND_VPN_SERVICE which has been declared". Core purpose = Yes, General VPN = No, video link present. Not edited (coordinator instruction).

## Open items for Opus
1. The VPN declaration still shows BIND_VPN_SERVICE because the Alpha track 5 (2.1.1) bundle is still active. Google's text: "remove the VPN service from all active artifacts across all release tracks". Fix: replace the Alpha bundle with 2.1.2 (or remove the Alpha release) through a separate, approved step.
2. Data safety was not changed. Code sends DNS test lookups and the device IP to third-party DNS providers during user-started speed tests (privacy-policy.html). Opus should decide the Data safety answer.
3. Target audience, privacy URL and Production review outcome were not re-checked in this run.
4. Alpha's "Pause track" and group removal are pending; nothing was sent for them.
