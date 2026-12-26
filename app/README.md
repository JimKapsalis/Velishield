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

## 📥 Direct APK Download & Raw Release

You can download the compiled, signed, and production-ready Android APK directly from this repository:
- **[📥 Download VeilShield v1.0 Debug APK (Raw)](https://github.com/aistudio/veilshield/raw/main/app/release_apk/veilshield-v1.0-debug.apk)** *(~22 MB, direct raw download)*

---

## ⚡ Overview

**VeilShield** is an advanced, ultra-secure Android privacy application built with **Kotlin** and **Jetpack Compose**. It provides a fully on-device local VPN service (`VpnService`) that intercepts UDP port-53 DNS queries (both IPv4 and IPv6), sinkholes ads, tracking SDKs, telemetry beacons, and cryptominers instantly in volatile RAM with zero disk logging, while forwarding permitted traffic over encrypted **DNS-over-HTTPS (RFC 8484 TLS 1.3)** upstreams.

---

## 🚫 Advanced Ad & YouTube Ad Blocking

VeilShield features a comprehensive in-memory sinkhole (`AdBlockEngine`) that blocks advertisements across apps and streaming video services:
- **YouTube Ad Blocking:** Intercepts and blocks ad-serving endpoints (`ads.youtube.com`, `s.youtube.com`, `video-stats.l.google.com`, `imasdk.googleapis.com`, `pagead2.googlesyndication.com`, etc.).
- **In-App & SDK Ad Blocking:** Sinkholes mobile ad networks (AdMob, AppLovin, Unity Ads, IronSource, Tapjoy).
- **Cross-App Trackers:** Stops behavioral analytics, attribution beacons, and telemetry fingerprints (Google Analytics, Firebase Crashlytics, AppsFlyer, Adjust, Amplitude).
- **Zero Disk Persistence:** All queries and sinkhole decisions remain strictly in volatile RAM.

---

## ✨ Core Architecture Features

| Feature | Implementation Details |
| :--- | :--- |
| **Encrypted DoH VPN** | Local `VpnService` TUN interface (`10.111.222.1` / `fd00:1::1`) routing through Cloudflare, Google, AdGuard, Quad9, NextDNS, or custom DoH upstreams with encrypted auto-fallback. |
| **Eco Battery Mode** | Relaxed background polling intervals and connection pool optimization ensuring near-zero background CPU wakeups and minimal battery usage. |
| **Blocked Source Graph** | Real-time visual breakdown of blocked traffic across YouTube ads, web browsers, social trackers, and system telemetry. |
| **Email Leak Scanner** | Real-time cybersecurity audit querying XposedOrNot (`/v1/check-email` & `/v1/breach-analytics`) with risk scoring and exposed data classes. |
| **k-Anonymity Password Check** | SHA-1 prefix hashing where only the first 5 characters leave the device (the plaintext password never touches the network). |
| **Liquid Glass UI** | Modern Material 3 dark theme with frosted obsidian glass cards, diagonal specular bevels, spring physics animations, and secure local passkey onboarding. |

---

## 🏛️ Project Structure

```tree
com.example/
├── data/
│   ├── Models.kt              # Immutable data classes & enums
│   └── PreferencesRepository.kt # Client-only DataStore preferences
├── network/
│   └── PrivacyNetworkClient.kt  # OkHttp client for IP exposure, DoH pings & leak APIs
├── vpn/
│   ├── AdBlockEngine.kt         # Categorized in-memory domain filter (Ads, YouTube, Trackers)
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
