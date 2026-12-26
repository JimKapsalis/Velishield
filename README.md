<div align="center">

# 🛡️ VeilShield · Zero-Log Privacy & Encrypted DNS Tunnel
### *Production-Grade Android Privacy Engine · Zero Disk Logs · RAM-Only DNS Sinkhole · RFC 8484 DoH · k-Anonymity Breach Intelligence*

[![Android CI](https://github.com/aistudio/veilshield/actions/workflows/android.yml/badge.svg)](https://github.com/aistudio/veilshield/actions)
[![Kotlin 2.0](https://img.shields.io/badge/Kotlin-2.0-blue.svg?style=flat&logo=kotlin)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-M3-green.svg?style=flat&logo=jetpackcompose)](https://developer.android.com/jetpack/compose)
[![Download APK](https://img.shields.io/badge/Download-APK%20v1.0-success.svg?style=for-the-badge&logo=android)](app/release_apk/veilshield-v1.0-debug.apk)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

</div>

---

## 📥 Direct APK Download

You can download the compiled and signed Android APK directly from this repository:
- **[📥 Download VeilShield v1.0 Debug APK](app/release_apk/veilshield-v1.0-debug.apk)** *(~22 MB)*

---

## ⚡ Overview

**VeilShield** is an advanced, privacy-focused Android cybersecurity application built with **Kotlin** and **Jetpack Compose**. It provides a fully on-device local VPN service (`VpnService`) that intercepts UDP port-53 DNS queries (both IPv4 and IPv6), sinkholes ad, tracker, telemetry, and malware domains in volatile RAM with zero disk persistence, and forwards allowed queries over encrypted **DNS-over-HTTPS (RFC 8484 TLS 1.3)** upstreams.

---

## ✨ Core Features

| Feature | Architecture & Implementation |
| :--- | :--- |
| **Encrypted DoH VPN** | Local `VpnService` TUN interface (`10.111.222.1` / `fd00:1::1`) routing through Cloudflare, Google, AdGuard, Quad9, NextDNS, or custom DoH upstreams with auto-fallback. |
| **Zero-Log Ad Sinkhole** | In-memory pattern matcher blocking ads, trackers, telemetry, and cryptominers instantly with `0.0.0.0` / `::` / `NXDOMAIN` responses. |
| **Volatile RAM DNS Cache** | 64-entry micro-LRU cache in RAM reducing network wakeups and optimizing battery life. |
| **Email Leak Scanner** | Real-time cybersecurity audit querying XposedOrNot (`/v1/check-email` & `/v1/breach-analytics`) with risk scoring and exposed data classes. |
| **k-Anonymity Password Check** | SHA-1 prefix hashing where only the first 5 characters leave the device (the password and remaining 35 hex chars never touch network). |
| **Liquid Glass UI** | Modern Material 3 dark mode with frosted obsidian glass cards, diagonal specular bevels, spring physics animations, and shimmer skeletons. |

---

## 🏛️ Architecture & Project Structure

```tree
com.example/
├── data/
│   ├── Models.kt              # Immutable data classes & enums
│   └── PreferencesRepository.kt # Client-only DataStore preferences
├── network/
│   └── PrivacyNetworkClient.kt  # OkHttp client for IP exposure, DoH pings & leak APIs
├── vpn/
│   ├── AdBlockEngine.kt         # Categorized in-memory domain filter
│   ├── DnsPacketUtils.kt        # IPv4/IPv6 UDP DNS packet parser & sinkhole builder
│   └── VeilVpnService.kt        # Local Android VpnService & DoH forwarder
├── ui/
│   ├── VeilViewModel.kt         # MVVM ViewModel managing state & async flows
│   ├── components/              # VeilCard, PowerShieldButton, Sparkline, GlassShimmer
│   └── screens/                 # ShieldScreen, BlockerScreen, LeaksScreen, Network, Privacy
└── MainActivity.kt              # Edge-to-edge UI container & floating glass dock
```

---

## 🚀 Building from Source

1. Clone the repository:
   ```bash
   git clone https://github.com/aistudio/veilshield.git
   cd veilshield
   ```
2. Build the debug APK using Gradle:
   ```bash
   ./gradlew assembleDebug
   ```
3. Run local unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```

---

## 🔒 Security & Privacy Guarantee

- **0 Bytes on Disk:** No logs, browsing history, queried domains, or email search terms are ever written to local storage or cloud databases.
- **k-Anonymity:** Password checks use standard HIBP k-Anonymity so plaintext passwords never leave the device.
- **Open Source:** Licensed under the MIT License.
