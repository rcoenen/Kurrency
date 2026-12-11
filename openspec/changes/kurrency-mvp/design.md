# Design

## Context

**Kurrency** is a greenfield Android currency converter inspired by the UX, interaction model, and offline-first refresh architecture of `com.mezhevikin.converter`, rebuilt to be 100% free, 100% ad-free, and dramatically lighter and faster to boot (see `proposal.md` — Why).

Local build environment verified:
- `ANDROID_HOME=/Users/rcoenen/Library/Android/sdk` with platforms `android-34` and `android-35`, build-tools `34.0.0` / `35.0.0`
- OpenJDK 17 and Gradle installed
- Test device connected via wireless ADB: Pixel 6a (`bluejay`, Android 17)

## Goals / Non-Goals

**Goals:**
- **Instant cold start (<100ms to interactive first frame)** and **tiny release APK (<1.5 MB)** by avoiding heavy UI and networking frameworks.
- **100% offline usability from launch #1** via bundled seed rates and atomic single-file persistence.
- **Faithful UX & interaction parity** with the reference app's multi-currency live list, 4×5 calculator keypad, swap/copy/paste, freshness indicators, currency picker + favorites, and custom ("Own") rates.
- **Zero ads, zero trackers, zero API keys, zero proprietary backend**.

**Non-Goals:**
- Historical rate charts, widgets, or Wear OS companion (can be separate future OpenSpec changes).
- User accounts, cloud sync, or developer-hosted backend servers.
- Monetization, billing, or analytics SDKs.

## Decisions

### 1. Ultra-Lightweight Native UI: Android Views + ViewBinding (No Jetpack Compose)
- **Decision:** Build the UI with native Android `View` XML layouts, `ViewBinding`, and `RecyclerView` (using `androidx.core:core-ktx`, `androidx.activity:activity-ktx`, `androidx.recyclerview:recyclerview` only — no Jetpack Compose, no Material Components library bloat).
- **Rationale:** Native Views inflate in a few milliseconds on cold start without Compose runtime/slot-table initialization or Skia/Material3 overhead, keeping cold boot nearly instantaneous and the release APK well under 1.5 MB.
- **Alternatives considered:**
  - *Jetpack Compose + Material 3* (used by the reference app): Great developer ergonomics, but adds significant binary size (~3–5 MB) and measurable cold-start overhead on mid-range hardware.
  - *Flutter / React Native*: Far heavier runtime and slower cold boot; explicitly counter to the fast-booting native goal.

### 2. Zero-Dependency Networking & JSON: `HttpURLConnection` + `org.json` + Single Background `ExecutorService`
- **Decision:** Use the Android SDK's built-in `java.net.HttpURLConnection` for HTTPS GET requests, `org.json.JSONObject` for JSON parsing, and a lightweight `ExecutorService` + main-thread `Handler` for background work.
- **Rationale:** Zero third-party HTTP/serialization dependencies (no Ktor, OkHttp, Retrofit, Gson, or kotlinx.serialization), zero reflection/code-gen startup cost, and complete control over timeouts (5s connect/read) and mirror fallback.
- **Alternatives considered:**
  - *Ktor + kotlinx.serialization* (used by reference app): Clean Kotlin DSL, but adds substantial method count and APK size for a single ~5 KB JSON GET request.
  - *OkHttp + Moshi*: Lighter than Ktor, still unnecessary for one simple GET endpoint.

### 3. Free Institutional/Commercial Multi-Source Data Providers (USD Base)
- **Decision:** Normalize all fetched rates into `RatesSnapshot(timestampEpochSec: Long, ratesToUsd: Map<String, Double>)` where every rate represents `1 USD = X <CODE>`, converting any `from -> to` via `amount * (rateTo / rateFrom)`.
  - **Source S1 — Open ER-API (Primary Fiat):** `https://open.er-api.com/v6/latest/USD` (operated by ExchangeRate-API; 160+ fiat currencies, commercial-grade uptime, no API key, requires a small attribution link in Settings).
  - **Source S2 — Coinbase Public API (Live Fiat + Crypto / Fallback 1):** `https://api.coinbase.com/v2/exchange-rates?currency=USD` (operated by Coinbase; real-time fiat + crypto rates such as BTC, ETH, USDT, SOL in a single no-key JSON response).
  - **Source S3 — Frankfurter / ECB (Institutional Fallback / Optional):** `https://api.frankfurter.dev/v1/latest?base=USD` (official European Central Bank reference rates for ~30 major fiat currencies, open-source, no key).
  - **Auto mode:** Fetches Open ER-API for full 160+ fiat coverage and overlays Coinbase live/crypto rates (or falls back cleanly between Open ER-API → Coinbase → Frankfurter if any endpoint is unreachable).
- **Rationale:** Matches the reference app's `S1`/`S2`/`S3` multi-source resilience and broad fiat+crypto coverage using established commercial/institutional endpoints rather than solo-maintainer GitHub scrapers or a paid private backend.

### 4. Offline-First Persistence & Refresh Policy
- **Decision:**
  - Ship `app/src/main/assets/rates_seed.json` containing a recent USD-base snapshot for all bundled currencies.
  - Persist all app state (`activeCurrencies`, `activeIndex`, `rates`, `ratesTimestampMs`, `ownRates`, `favorites`, `selectedSource`, `soundEnabled`) in a single file `filesDir/kurrency_state.json`, written atomically via `kurrency_state.json.tmp` → `renameTo()`.
  - On startup: load `kurrency_state.json` synchronously (tiny ~10 KB file, `<2ms`), seeding from `rates_seed.json` if missing or older than the bundled seed.
  - On foreground (`onStart`): if `now - ratesTimestampMs > 1 hour`, trigger an async background refresh; silently keep cached rates if offline.
  - Manual refresh button always attempts a fresh fetch with a minimum 400ms spinner animation for tactile feedback.
- **Alternatives considered:**
  - *Room / SQLite*: Overkill for a ~200-entry map and small preference set; adds cold-start DB open overhead.
  - *Jetpack DataStore*: Pulls in Proto/Coroutines transitive weight unnecessarily.

### 5. Flag Icons & Visual Polish
- **Decision:** Render crisp country/currency flag emojis (or custom circular text badges for crypto like BTC/ETH/USDT) alongside clean Material-inspired dark/light system theme colors (`values` + `values-night`) and vector drawable icons (`VectorDrawable` XML) for all keypad & toolbar controls.
- **Rationale:** Eliminates ~200 PNG assets from the APK while looking crisp at every display density (`xxhdpi`/`xxxhdpi`).

## Risks / Trade-offs

- **[Public API format or endpoint change]** → Multi-source fallback across 3 independent commercial/institutional providers (ExchangeRate-API, Coinbase, Frankfurter/ECB) + bundled offline seed ensures the app never breaks if one endpoint goes down.
- **[Floating-point rounding in currency arithmetic]** → Format displayed numbers cleanly (strip trailing zeros, adaptive decimal places: 2 decimals for standard fiat, up to 6 significant digits for small/crypto rates) and guard division-by-zero / NaN / Infinity.
- **[No Material Components library]** → Custom lightweight XML drawables (`ripple`, rounded `shape` selectors) and system `Theme.DeviceDefault.DayNight.NoActionBar` (or minimal `AppCompat`-free `ComponentActivity` theme) give crisp modern styling with near-zero APK footprint, at the cost of hand-crafting a few clean XML styles.
