<p align="center">
  <img src="assets/kurrency-logo-wide.png" alt="KURRENCY" width="100%" />
</p>

# Kurrency

A **100% free, 100% ad-free, ultra-lightweight** native Android currency converter built for instant cold starts and full offline use.

[![Download the APK](https://img.shields.io/github/v/release/rcoenen/Kurrency?sort=semver&display_name=tag&style=for-the-badge&label=download%20the%20apk&color=10B981)](https://github.com/rcoenen/Kurrency/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/rcoenen/Kurrency/total?style=for-the-badge&label=downloads&color=2563EB)](https://github.com/rcoenen/Kurrency/releases)
[![Build](https://img.shields.io/github/actions/workflow/status/rcoenen/Kurrency/ci.yml?branch=main&style=for-the-badge&label=build)](https://github.com/rcoenen/Kurrency/actions/workflows/ci.yml)
[![License](https://img.shields.io/github/license/rcoenen/Kurrency?style=for-the-badge&label=license)](LICENSE)

## Install (No App Store Required)

- **Direct download:** Grab `Kurrency-release.apk` from the [latest release](https://github.com/rcoenen/Kurrency/releases/latest) (SHA-256 checksum included) and tap to install. Android will ask to allow installing from an unknown source — that is expected for direct APK installs.
- **Automatic updates via Obtainium:** Add `https://github.com/rcoenen/Kurrency` in [Obtainium](https://obtainium.imranr.dev/) to receive verified in-place updates directly from GitHub Releases.

## Highlights

- **Tiny & Fast-Booting:** Pure Kotlin + native Android Views / ViewBinding (`~575 KB` minified release APK including 146 circular WebP flags). Zero Jetpack Compose, Material Components, OkHttp/Ktor, Room, Ads, or Analytics bloat.
- **Clean Two-Currency Calculator UI:** Full-width **KURRENCY** header, two spacious currency rows with flat circular flags, edge-to-edge 4×5 arithmetic keypad (`+`, `−`, `×`, `÷`, `%`, `=`, `⇅` instant swap), and minimal bottom rate/freshness footer.
- **100% Offline-First:** Bundled baseline rate snapshot (`rates_seed.json`) + atomic single-file persistence (`kurrency_state.json`) + automatic foreground refresh when stale (>1h) + manual refresh.
- **Custom ("Own") Rates:** Override any currency's rate manually for cash exchanges or offline travel — custom rates always take priority over fetched market rates.
- **Free, No-API-Key Institutional/Commercial Data Sources:**
  - **Open ER-API** (`open.er-api.com`) — 166 fiat currencies
  - **Coinbase Public API** (`api.coinbase.com`) — live fiat + crypto (BTC, ETH, USDT, SOL, etc.)
  - **Frankfurter / ECB** (`api.frankfurter.dev`) — official European Central Bank reference rates
  - **Auto mode** merges Open ER-API + Coinbase with automatic fallback to Frankfurter (configurable under **Settings → Advanced**, including live latency testing).

## Build Locally

Requires JDK 17 and Android SDK 35 (`minSdk 26`, `targetSdk 35`).

```bash
# Run checks and unit tests
./gradlew check

# Build minified release APK (outputs app/build/outputs/apk/release/Kurrency-release.apk)
./gradlew assembleRelease

# Install on a connected Android device via ADB
adb install -r app/build/outputs/apk/release/Kurrency-release.apk
```

## Specs

Canonical OpenSpec specifications live in [`openspec/specs/`](openspec/specs/).
