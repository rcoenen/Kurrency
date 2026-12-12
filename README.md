<p align="center">
  <img src="assets/kurrency-logo-wide.png" alt="KURRENCY" width="100%" />
</p>

# Kurrency

A **100% free, 100% ad-free, ultra-lightweight** native Android currency converter built for instant cold starts and full offline use.

## Highlights

- **Tiny & Fast-Booting:** Pure Kotlin + native Android Views / ViewBinding (`~525 KB` minified release APK including 146 circular WebP flags). Zero Jetpack Compose, Material Components, OkHttp/Ktor, Room, Ads, or Analytics bloat.
- **Clean Two-Currency Calculator UI:** Full-width **KURRENCY** header, two spacious currency rows with flat circular flags, edge-to-edge 4×5 arithmetic keypad (`+`, `−`, `×`, `÷`, `%`, `=`, `⇅` instant swap), and minimal bottom rate/freshness footer.
- **100% Offline-First:** Bundled baseline rate snapshot (`rates_seed.json`) + atomic single-file persistence (`kurrency_state.json`) + automatic foreground refresh when stale (>1h) + manual refresh.
- **Custom ("Own") Rates:** Override any currency's rate manually for cash exchanges or offline travel — custom rates always take priority over fetched market rates.
- **Free, No-API-Key Institutional/Commercial Data Sources:**
  - **Open ER-API** (`open.er-api.com`) — 166 fiat currencies
  - **Coinbase Public API** (`api.coinbase.com`) — live fiat + crypto (BTC, ETH, USDT, SOL, etc.)
  - **Frankfurter / ECB** (`api.frankfurter.dev`) — official European Central Bank reference rates
  - **Auto mode** merges Open ER-API + Coinbase with automatic fallback to Frankfurter (configurable under **Settings → Advanced**, including live latency testing).

## Build & Install

Requires JDK 17 and Android SDK 35 (`minSdk 26`, `targetSdk 35`).

```bash
# Run unit tests
./gradlew :app:testDebugUnitTest

# Build minified release APK (~525 KB)
./gradlew :app:assembleRelease

# Install on a connected Android device via ADB
adb install -r app/build/outputs/apk/release/app-release.apk
```

## Specs

Canonical OpenSpec specifications live in [`openspec/specs/`](openspec/specs/).
