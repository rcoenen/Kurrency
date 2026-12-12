<p align="center">
  <img src="assets/kurrency-logo-wide.png" alt="KURRENCY" width="100%" />
</p>

<h3 align="center">The ~575 KB, zero-ad, instant-boot currency converter for Android.</h3>

<p align="center">
  No ads. No subscriptions. No trackers. No 50 MB bloat.<br/>
  Just open, type, and convert — online or completely offline.
</p>

<p align="center">
  <a href="https://github.com/rcoenen/Kurrency/releases/latest">
    <img src="https://img.shields.io/github/v/release/rcoenen/Kurrency?sort=semver&display_name=tag&style=for-the-badge&label=download%20apk&color=10B981" alt="Download APK" />
  </a>
  <a href="https://github.com/rcoenen/Kurrency/releases">
    <img src="https://img.shields.io/github/downloads/rcoenen/Kurrency/total?style=for-the-badge&label=downloads&color=1E293B" alt="Downloads" />
  </a>
  <a href="https://github.com/rcoenen/Kurrency/actions/workflows/ci.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/rcoenen/Kurrency/ci.yml?branch=main&style=for-the-badge&label=build" alt="Build Status" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/github/license/rcoenen/Kurrency?style=for-the-badge&label=license&color=10B981" alt="MIT License" />
  </a>
</p>

<p align="center">
  <img src="assets/kurrency-screenshot.png" alt="Kurrency Android Screenshot" width="290" />
</p>

---

## Why Kurrency?

Most currency converters on the Play Store are **20–80 MB** wrappers stuffed with full-screen ad SDKs, paywalls, and analytics trackers — just to multiply two numbers.

**Kurrency** is built in pure Kotlin + native Android Views with zero third-party UI, networking, or database bloat:

| | Typical Store Converter | **Kurrency** |
| :--- | :---: | :---: |
| **APK Size** | 15 – 80 MB | **~575 KB** *(including 146 circular flags)* |
| **Ads & Paywalls** | Interstitials / subscriptions | **0 — 100% free forever** |
| **Trackers & Analytics** | AdMob, Firebase, Telemetry | **0 — completely private** |
| **Offline Mode** | Often broken or paywalled | **Built-in from first launch** |
| **API Keys / Accounts** | Required or proprietary | **None** |

---

## Designed for Speed

- **Two-currency focus, zero clutter** — Two large, readable rows with crisp flat circular country & crypto icons and an edge-to-edge 4×5 calculator keypad (`+`, `−`, `×`, `÷`, `%`, `=`, and one-tap `⇅` reverse).
- **100% offline-first** — Ships with a bundled baseline rate snapshot (`rates_seed.json`) and saves every refresh atomically to local storage. Works immediately in airplane mode and refreshes automatically in the background when rates are older than 1 hour.
- **Custom ("Own") Rates** — Traveling with cash or using a bank's custom exchange rate? Long-press any currency to override its rate manually; custom rates always take priority over live feeds.
- **165+ fiat & crypto currencies** — Instant search by code or name, plus pinned Favorites.
- **Trusted, no-key public data sources** — Automatically combines **Open ER-API** (`open.er-api.com`, 166 fiat) and **Coinbase** (`api.coinbase.com`, live fiat + BTC/ETH/SOL/USDT) with automatic fallback to **Frankfurter / ECB** (`api.frankfurter.dev`). Configurable with live latency testing under **Settings → Advanced**.

---

## Install in 10 Seconds (No Play Store Needed)

1. **Direct APK Download:**  
   Download **`Kurrency-release.apk`** from the **[Latest Release](https://github.com/rcoenen/Kurrency/releases/latest)** and tap to install.  
   *(Android will prompt to allow installing from an unknown source — that's normal for direct APK installs. Every release includes a verified `.sha256` checksum.)*

2. **Automatic Updates via Obtainium (Recommended):**  
   Paste `https://github.com/rcoenen/Kurrency` into **[Obtainium](https://obtainium.imranr.dev/)** to receive verified, in-place updates directly from GitHub Releases — without an app store.

---

## Privacy & Permissions

Kurrency requests only **two permissions**:
- `INTERNET` — fetch public exchange rates
- `ACCESS_NETWORK_STATE` — detect offline state cleanly

No accounts, no crash telemetry, no ad networks, no background location, and no hidden services. Every release APK is built transparently in [GitHub Actions](.github/workflows/release.yml) and verified with `apksigner`.

---

<details>
<summary><strong>Build from Source (Developers)</strong></summary>

Requires **JDK 17** and **Android SDK 35** (`minSdk 26`, `targetSdk 35`).

```bash
# Run lint and unit tests
./gradlew check

# Build minified release APK (app/build/outputs/apk/release/Kurrency-release.apk)
./gradlew assembleRelease

# Install via ADB
adb install -r app/build/outputs/apk/release/Kurrency-release.apk
```

Canonical specifications live in [`openspec/specs/`](openspec/specs/).

</details>

---

<p align="center">
  <sub>MIT Licensed · Built with pure Kotlin & native Android Views · 100% free & ad-free</sub>
</p>
