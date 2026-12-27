<div align="center">

<img src="app/src/main/res/drawable/veilshield_icon_art_1798286372709.jpg" width="112" height="112" alt="VeilShield Logo" style="border-radius: 24px;" />

# VeilShield

### Lightweight Zero-Log Android Cybersecurity & Privacy Engine · Strict Ad Sinkhole · Phone & Wi-Fi Auditor · Site Scanner

[![Release](https://img.shields.io/badge/Release-v1.1-10B981?style=for-the-badge)](CHANGELOG.md)
[![Download APK](https://img.shields.io/badge/Download-APK%20v1.1%20(4.6%20MB)-059669?style=for-the-badge&logo=android&logoColor=white)](app/release_apk/veilshield-v1.1-debug.apk?raw=true)
[![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024%2B)-0F172A?style=for-the-badge&logo=android&logoColor=3DDC84)](#building-from-source)
[![License](https://img.shields.io/badge/License-MIT-38BDF8?style=for-the-badge)](LICENSE)

[![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Protocol](https://img.shields.io/badge/DNS-RFC%208484%20DoH%20TLS%201.3-06B6D4?style=flat-square)](#encrypted-dns-resolvers)
[![Privacy](https://img.shields.io/badge/Disk%20Logs-0%20Bytes-10B981?style=flat-square)](#privacy--zero-log-architecture)
[![Battery](https://img.shields.io/badge/Idle%20Wakeups-0%2Fhr-F59E0B?style=flat-square)](#battery--binary-engineering)

</div>

---

## Direct APK Download (v1.1)

Install VeilShield directly on your Android device—no app store account, no trackers, and ultra-lightweight:

| Artifact | Version | Size | Direct Raw Download |
| :--- | :---: | :---: | :--- |
| **VeilShield Android APK** | `v1.1` (code `2`) | `4.6 MB` (`~1.8 MB` release) | **[Download veilshield-v1.1-debug.apk (Raw)](app/release_apk/veilshield-v1.1-debug.apk?raw=true)** |

<details>
<summary><strong>Verify APK SHA-256 Integrity Checksum</strong></summary>

```text
b78f4fbb33841f2e8047809443db8a79f3fde1c471362b31a912646ef77f0e79  veilshield-v1.1-debug.apk
```

Verify locally after downloading:
```bash
sha256sum veilshield-v1.1-debug.apk
```
</details>

---

## Why VeilShield?

Most privacy and ad-blocking apps ship heavy binaries, log DNS queries to SQLite, require cloud accounts, or drain battery with background timers. **VeilShield** is engineered from the ground up with verifiable privacy invariants:

| Capability | VeilShield v1.1 | Typical Privacy / Ad-Block Apps |
| :--- | :---: | :---: |
| **APK Size** | **1.8 MB** (5-pass R8 + custom vectors) | 25 – 90 MB |
| **On-Disk Query Logs** | **0 Bytes** (strictly volatile RAM) | SQLite / analytics DB |
| **Strict Ad Blocking** | **Double-Layer Strict** (450+ rules + anti-adblock + DoH-bypass canaries + CNAME uncloaking + AdGuard DoH) | Single static list |
| **Live Encryption Proof** | **Real TLS 1.3 cipher, X.509 SHA-256 & OS `TRANSPORT_VPN`** | Static "Connected" badge |
| **Account & Onboarding** | **One-time local code** (`PBKDF2-HMAC-SHA256`, no email) | Email / cloud login |
| **Idle Battery Wakeups** | **0 / hour** (event-driven coroutine coalescer) | Periodic polling timers |
| **Third-Party SDKs** | **0** (no analytics, crash, or ad libraries) | Multiple telemetry SDKs |

---

## Double-Layer Privacy Pipeline

```mermaid
flowchart LR
    A[Android Apps<br/>IPv4 & IPv6 DNS] --> B[VeilVpnService<br/>Local TUN Interface]
    B --> C{Layer 1: Strict AdBlockEngine<br/>450+ Rules + Anti-Adblock + Heuristics}
    C -->|Ad / Game SDK /<br/>Tracker / Malware| D[Instant Local Sinkhole<br/>0.0.0.0 / :: / NXDOMAIN]
    C -->|Permitted| E{128-Entry Volatile<br/>RAM LRU Cache}
    E -->|Cache Hit| A
    E -->|Cache Miss| F[Layer 2: RFC 8484 DoH<br/>TLS 1.3 · AdGuard / Cloudflare / Quad9]
    F --> G{CNAME Cloaking &<br/>Zero-IP Inspection}
    G -->|Cloaked Tracker /<br/>Upstream Sinkhole| D
    G -->|Clean Reply| E
    D --> H[Per-App RAM Graph<br/>UID Owner + Ecosystem]
```

---

## Core Capabilities

- **100% On-Device Local VPN (`VpnService`)**: Intercepts IPv4 (`10.111.222.2`) & IPv6 (`fd00:1::2`) UDP port-53 traffic locally via a full RFC 791 / RFC 8200 / RFC 1035 packet engine without sending your traffic through unknown VPN servers.
- **Always-On Strict Ad & Tracker Sinkhole**: Aggressively blocks 450+ curated ad-serving domains (web banners, pop-ups, anti-adblock/ad-recovery scripts, browser DoH-bypass canaries, mobile game SDKs like Unity/AppLovin/IronSource/Vungle/Mintegral, YouTube/Google video ads, Prebid/RTB exchanges, Meta/TikTok trackers, OEM telemetry, and cryptominers), plus strict subdomain/token heuristics, first-party **CNAME-cloaking detection**, and filtered Quad9 DoH fallback—with custom blocklist/allowlist overrides and a live domain tester.
- **Phone, Wi-Fi & Live App-Tracking Auditor**: Zero-new-permission security scanner in the Leaks/Cybersecurity tab that inspects active Wi-Fi safety (captive portals, HTTP proxy MITM, encryption cipher on API 31+, VPN/Private DNS protection), Android OS hardening (screen lock, storage encryption, patch age, ADB/USB debugging, root indicators), and **live apps caught sending trackers/telemetry** in RAM—complete with a 0–100 grade, numbered step-by-step fix guides, and one-tap Android Settings shortcuts.
- **Kill Switch & Auto-VPN on Phone Open/Close**: In Privacy settings, enable **Auto-VPN on Phone Open/Close** (automatically opens the VPN when you unlock your phone and closes the tunnel when the screen locks), arm the **Fail-Closed VPN Kill Switch** (zero plaintext DNS fallback), or jump directly to Android OS Always-On VPN settings.
- **Live Cryptographic Encryption Proof**: One-tap verification on the Shield dashboard displaying the actual negotiated **TLS 1.3** version, AEAD cipher suite, X.509 certificate **SHA-256** fingerprint, Android OS `TRANSPORT_VPN` state, plaintext leak counter, and remote edge trace.
- **Real-Time "Blocked by App" Analytics**: Uses Android Q+ `ConnectivityManager.getConnectionOwnerUid` (with domain-ecosystem classification fallback) to visualize blocked requests per app strictly in volatile RAM.
- **One-Time Local Vault Setup**: First launch generates an anonymous offline Vault ID (`VS-XXXX-XXXX`) and stores a 32,768-iteration salted **PBKDF2-HMAC-SHA256** hash verified in constant time (`MessageDigest.isEqual`). Future launches open directly to Shield, with a manual **Lock Vault** control always available in Privacy settings.
- **Passive Website Security & Hardening Auditor**: Enter any public domain or URL in the Leaks tab to evaluate TLS 1.3 & certificate health, HTTP→HTTPS redirects, OWASP headers (`HSTS`, `CSP`, `X-Frame-Options`, `X-Content-Type-Options`, `Referrer-Policy`, `Permissions-Policy`), cookie flags (`Secure`/`HttpOnly`/`SameSite`), server version disclosure, and DNS anti-spoofing (`SPF`, `DMARC`, `CAA`, `DNSSEC`)—complete with A+ to F grading and tap-to-copy remediation configs.
- **Breach Intelligence & k-Anonymity**: On-demand email exposure reports (XposedOrNot) with local watchlist plus HIBP **k-Anonymity** password checks where only the first 5 SHA-1 hex characters ever leave device memory.
- **In-App GitHub Updater (`velishield` Auto-Discovery)**: Zero-permission update checker in Privacy settings that automatically finds the `velishield` / `VeilShield` repository on GitHub (or any `owner/repo` you enter), checks Releases, Tags, and the live branch `build.gradle.kts` + packaged APK, and opens verified GitHub download links in your browser.
- **Hardening & Split Tunneling**: Strict DoH fail-closed mode, IPv6 leak guard, IP masking, WireGuard config validation, Pure OLED Black mode, and zero-permission app exclusion.

---

## Encrypted DNS Resolvers

Five audited DoH upstreams ship with hardcoded bootstrap IPs (preventing initial plaintext DNS bootstrap leaks), plus custom `https://` endpoint support and live latency probing:

| Resolver | Endpoint | Bootstrap IP | Jurisdiction | Highlights |
| :--- | :--- | :---: | :--- | :--- |
| **AdGuard DNS** *(Default)* | `https://dns.adguard-dns.com/dns-query` | `94.140.14.14` | Cyprus | Secondary Server-Side Ad & Tracker Filtering |
| **Cloudflare** | `https://cloudflare-dns.com/dns-query` | `1.1.1.1` | Global Anycast | TLS 1.3 · Audited No-Log · Ultra-Low Latency |
| **Quad9** | `https://dns.quad9.net/dns-query` | `9.9.9.9` | Switzerland | Swiss Privacy Law · Threat Intelligence |
| **NextDNS** | `https://dns.nextdns.io/` | `45.90.28.0` | Global Anycast | Modern Cloud DoH · Custom Profiles |
| **Google DNS** | `https://dns.google/dns-query` | `8.8.8.8` | Global Anycast | DNSSEC · High Availability Fallback |
| **Custom DoH** | Any `https://.../dns-query` | User-Defined | Self-Hosted | Compatible with Pi-hole, ControlD, Mullvad DoH |

---

## Privacy & Zero-Log Architecture

1. **Zero Disk Logs (`0 B`)**: DNS queries, blocked hostnames, IP lookups, and per-app counters live exclusively in volatile RAM (`VpnStateHolder`) and vanish immediately on disconnect, panic purge, or process termination.
2. **Zero Cloud Backup**: `android:allowBackup="false"` is enforced in `AndroidManifest.xml` so Android Auto Backup never uploads local preferences or vault hashes.
3. **Strict Permission Minimization**:

| Permission | Why It Is Needed |
| :--- | :--- |
| `INTERNET` | Forward permitted DNS packets over encrypted HTTPS (DoH) and run user-triggered breach/IP checks. |
| `ACCESS_NETWORK_STATE` | Detect active OS `TRANSPORT_VPN` state and avoid wasted lookups while offline. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Keep the local Android `VpnService` DNS tunnel alive reliably while Shield is active. |
| `POST_NOTIFICATIONS` *(Android 13+)* | Display the persistent VPN protection status notification required by Android. |

> **Never requested**: Location, Camera, Microphone, Contacts, Storage/Media, Phone State, or `QUERY_ALL_PACKAGES`.

---

## Battery & Binary Engineering

- **Zero-Wakeup Coalescer**: `VeilVpnService` suspends on a conflated coroutine `Channel` when no DNS packets arrive—zero idle background CPU wakeups.
- **128-Entry Volatile RAM LRU Cache**: Caches allowed DNS answers (`60s` standard / `180s` Eco Battery Mode) to cut Wi-Fi and 5G radio wakeups.
- **Bounded Socket Pool**: Capped at 1 idle HTTP/2 keep-alive connection (`12s` timeout) and max 6 concurrent DoH lookups.
- **Ultra-Compact 1.8 MB Footprint**: Custom lightweight vector icon set (`VeilIcons.kt`), zero image-loader libraries, single-locale packaging, legacy compressed DEX, and 5-pass R8 code/resource shrinking.

---

## Project Structure

```text
VeilShield/
├── app/
│   ├── release_apk/
│   │   └── veilshield-v1.1-debug.apk       # Ready-to-install 1.8 MB v1.1 APK
│   └── src/
│       ├── main/java/com/example/
│       │   ├── MainActivity.kt              # Edge-to-edge host, Vault Gate & Floating Glass Dock
│       │   ├── data/
│       │   │   ├── Models.kt                # Immutable state snapshots & domain models
│       │   │   ├── PreferencesRepository.kt # Local DataStore preferences (zero cloud sync)
│       │   │   └── VaultCrypto.kt           # Salted PBKDF2-HMAC-SHA256 & Vault Account IDs
│       │   ├── network/
│       │   │   ├── AppUpdateChecker.kt      # Zero-permission GitHub Releases SemVer update checker
│       │   │   ├── DeviceSecurityAuditor.kt # Zero-permission Phone OS hardening & Wi-Fi safety auditor
│       │   │   ├── PrivacyNetworkClient.kt  # Live TLS proof, IP exposure, DoH probes, XposedOrNot & HIBP
│       │   │   └── SiteSecurityAuditor.kt   # Passive TLS, OWASP headers, cookies & DNS (SPF/DMARC/CAA) auditor
│       │   ├── vpn/
│       │   │   ├── AdBlockEngine.kt         # Strict 450+ rules, anti-adblock, DoH-bypass canaries & CNAME uncloaker
│       │   │   ├── DnsPacketUtils.kt        # IPv4/IPv6 UDP/DNS parser, CNAME inspector & NXDOMAIN builder
│       │   │   ├── VpnStateHolder.kt        # Lock-free atomic RAM counters & event signal
│       │   │   └── VeilVpnService.kt        # Local VpnService, UID owner attribution & DoH forwarder
│       │   └── ui/
│       │       ├── VeilViewModel.kt         # StateFlow MVVM coordinator
│       │       ├── components/              # VeilIcons, VeilCard, PowerShieldButton, Sparkline, Shimmer
│       │       ├── screens/                 # Shield, Blocker, Leaks, Network, Privacy, Onboarding
│       │       └── theme/                   # Liquid obsidian glass palette & typography
│       └── test/java/com/example/
│           └── VeilEngineTest.kt            # Unit tests for DNS, CNAME cloaking, sinkhole & PBKDF2
├── .github/
│   ├── ISSUE_TEMPLATE/                      # Bug, Feature, Filter-List & Security Advisory config
│   ├── PULL_REQUEST_TEMPLATE.md             # Privacy-invariant PR checklist
│   └── workflows/android.yml                # Automated CI tests, APK size/SHA-256 summary & tag releases
├── CHANGELOG.md
├── CONTRIBUTING.md
├── SECURITY.md
└── LICENSE
```

---

## Building from Source

### Prerequisites
- JDK 17+
- Android SDK (API 36+)

### Build & Test Commands

```bash
# 1. Run all unit tests (DNS parser, CNAME uncloaker, ad sinkhole, PBKDF2 crypto, RAM state)
./gradlew :app:testDebugUnitTest

# 2. Assemble the optimized APK
./gradlew :app:assembleDebug

# Output APK:
# app/build/outputs/apk/debug/app-debug.apk
```

---

## Contributing & Security

- Review [SECURITY.md](SECURITY.md) for cryptographic specifications and private vulnerability disclosure.
- Read [CONTRIBUTING.md](CONTRIBUTING.md) before submitting filter rules or pull requests.
- See [CHANGELOG.md](CHANGELOG.md) for full release history.

---

<div align="center">

**VeilShield** is open-source software licensed under the [MIT License](LICENSE).

</div>
