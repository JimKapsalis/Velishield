# Changelog

All notable changes to **VeilShield** are documented in this file.

## [1.1] - 2026-12-26

### Added
- **Kill Switch & Auto-VPN on Phone Open/Close**: Added a **Kill Switch & Auto-VPN** card in Privacy settings with **Auto-VPN on Phone Open/Close** (automatically opens VPN on unlock and closes the VPN tunnel when the screen locks), a **Fail-Closed VPN Kill Switch** (zero plaintext DNS fallback), and a one-tap Android OS Kill Switch shortcut.
- **Live "Apps Tracking You" Detector & Protection Guide**: Added real-time per-app tracker/telemetry/ad detection (with sample blocked tracker domains and tailored step-by-step protection guides + Android Privacy Settings shortcut) inside the Phone Security tab.
- **Phone & Wi-Fi Security Auditor**: Added a zero-new-permission **Phone** mode in the Leaks/Cybersecurity tab that audits active Wi-Fi safety (captive portals, HTTP proxy MITM, encryption cipher on API 31+, VPN/Private DNS protection, active DNS servers) and device hardening (screen lock, storage encryption, security patch age, USB debugging/ADB, developer options, root/test-keys indicators), scored 0–100 (A+ to F) with numbered step-by-step How-To-Fix guides and one-tap settings/VPN fixes.
- **Strict Mode Ad & Tracker Sinkhole**: Upgraded `AdBlockEngine` to 450+ built-in rules with anti-adblock/ad-recovery blocking, browser DoH-bypass canary sinkholing (`use-application-dns.net`, `mask.icloud.com`), stricter subdomain/token heuristics, first-party **CNAME-cloaking detection**, and filtered Quad9 DoH fallback.
- **In-App GitHub Updater (`velishield` Auto-Discovery)**: Pre-configured for `velishield` with automatic GitHub repo lookup, GitHub Releases/Tags checking, and live default-branch `build.gradle.kts` + `release_apk` inspection so updates and direct APK downloads work even before a formal Release tag is published.
- **Passive Website Security & Hardening Auditor**: Added a **Site** audit mode inside the Leaks tab that inspects public domains/URLs for TLS & certificate health, HTTP→HTTPS enforcement, OWASP security headers (`HSTS`, `CSP`, `X-Frame-Options`, `X-Content-Type-Options`, `Referrer-Policy`, `Permissions-Policy`), cookie hardening, version leaks, and DNS records (`SPF`, `DMARC`, `CAA`, `DNSSEC`), grading sites A+ to F with copy-ready remediation fixes.
- **Live Cryptographic Encryption Proof**: One-tap verification on the Shield dashboard displaying real negotiated TLS 1.3 version, AEAD cipher suite, X.509 certificate SHA-256 fingerprint, Android OS `TRANSPORT_VPN` status, plaintext leak count, and remote edge trace.
- **One-Time Anonymous Local Vault**: Streamlined first-launch setup generates an offline account ID (`VS-XXXX-XXXX`) and sets a salted PBKDF2-HMAC-SHA256 access code in a single step, opening directly to Shield on future launches with manual Lock Vault anytime in Privacy settings.
- **Real-Time "Blocked by App" Graph**: Live horizontal bar graphs on both the Shield dashboard and Blocker tab powered by Android Q+ `ConnectivityManager.getConnectionOwnerUid` (with automatic domain-ecosystem classification fallback) in volatile RAM.
- **Complete Open-Source GitHub Suite**: Automated CI & tag-release workflow with APK size/SHA-256 summary, dedicated issue & filter-submission templates, PR privacy checklist, `SECURITY.md`, and `CONTRIBUTING.md`.

### Improved
- **Ultra-Compact 1.8 MB APK (91% Smaller)**: Replaced Material icon packs and external image loaders with a custom 40-icon Compose vector set (`VeilIcons.kt`), compressed visual assets, single-locale packaging, legacy compressed DEX, and 5-pass R8 optimization.
- **Streamlined Blocker Screen**: Kept all four core sinkhole categories (Ads, Trackers, Telemetry, Malware) active automatically without redundant toggle clutter, highlighting live traffic stats, per-app breakdown, domain rule tester, and custom block/allow overrides.
- **Zero-Wakeup Battery Engine**: Replaced periodic background polling in `VeilVpnService` with an event-driven conflated `Channel` coalescer and expanded the volatile RAM LRU DNS cache to 128 entries.

## [1.0] - 2026-12-25

### Added
- Local IPv4 & IPv6 `VpnService` DNS interceptor with RFC 8484 DNS-over-HTTPS forwarding (Cloudflare, AdGuard, Quad9, NextDNS, Google, Custom DoH).
- In-memory ad, tracker, telemetry, and malware DNS sinkhole (`0.0.0.0` / `::` / `NXDOMAIN`).
- XposedOrNot email breach scanner and HIBP k-Anonymity password leak checker.
- On-device WireGuard config validator and zero-permission split-tunnel bypass list.
