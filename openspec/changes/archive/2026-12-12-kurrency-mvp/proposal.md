# Proposal

## Why

Existing mobile currency converters like our reference app (`com.mezhevikin.converter`) bundle heavy UI frameworks, ad SDKs, billing paywalls, analytics trackers, and closed backend dependencies that bloat APK size and slow cold startup. **Kurrency** rebuilds the exact fast, multi-currency conversion UX and offline-first refresh model as a 100% free, 100% ad-free, ultra-lightweight native Android app that boots almost instantaneously.

## What Changes

- Scaffold a greenfield, minimal-dependency native Android (Kotlin + Android Views / ViewBinding) project for **Kurrency** (`com.kurrency.app`) targeting Android 8.0+ (`minSdk 26`, `compileSdk/targetSdk 35`) with zero ads, zero tracking, and zero paywalls.
- Replicate the reference app's single-screen split layout: live multi-currency list on top and a 4×5 calculator keypad on the bottom, supporting instant live recalculation, arithmetic expressions (`+`, `-`, `×`, `÷`, `%`, `=`), top-pair swap (`⇅`), copy/paste, and optional click sound.
- Implement an offline-first exchange rate engine modeled on the reference app's refresh policy: bundled seed snapshot inside the APK for instant first-launch offline usability, single-file atomic local cache, automatic foreground refresh with multi-mirror fallback across free no-key public APIs (fiat + crypto), manual refresh, and color-coded freshness badges (`Just now`, `X hours ago`, `Yesterday`, `X days ago`).
- Implement Currency Picker with instant search and Favorites, Custom ("Own") Rate overrides, and a minimal Settings screen (data source / mirror latency test, favorites, own rates, click sound toggle).

## Capabilities

### New Capabilities
- `converter-ui`: Multi-currency conversion list, active input row highlighting, built-in 4×5 arithmetic keypad, swap/copy/paste/add/remove interactions, and optional key click sound.
- `rates-sync-and-offline`: Bundled offline seed rates, atomic local state persistence, foreground auto-refresh and manual refresh, multi-mirror free public FX/crypto data sources with fallback, and freshness/staleness status display.
- `currency-picker-and-favorites`: Searchable fiat and crypto currency catalog (by ISO code or name), favorites management, and adding or replacing currencies on the converter list.
- `custom-rates-and-settings`: User-defined manual ("Own") exchange rate overrides that take precedence over fetched rates, mirror/provider selection with latency checks, and lightweight app preferences.

### Modified Capabilities
<!-- None — greenfield project with no existing specs. -->

## Impact

- **New Android project** in `/Users/rcoenen/Dev/Kurrency` (Gradle Kotlin DSL, single `app` module).
- **Dependencies kept strictly minimal** for fast cold start and tiny APK size: Kotlin stdlib, `androidx.core:core-ktx`, `androidx.activity:activity-ktx`, `androidx.recyclerview:recyclerview` (no Jetpack Compose, no OkHttp/Ktor/Retrofit, no Room/DataStore, no AdMob/Analytics/Billing SDKs).
- **External APIs (free, public, institutional/commercial, no API key):**
  - Primary: **Open ER-API** by ExchangeRate-API (`https://open.er-api.com/v6/latest/USD`, 160+ fiat currencies)
  - Live + Crypto / Fallback 1: **Coinbase Public API** (`https://api.coinbase.com/v2/exchange-rates?currency=USD`, live fiat + crypto)
  - Institutional Fallback / Optional ECB source: **Frankfurter / ECB** (`https://api.frankfurter.dev/v1/latest?base=USD`, official European Central Bank reference rates)
