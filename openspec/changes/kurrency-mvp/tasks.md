# Tasks

## 1. Lightweight Android Project Scaffolding

- [x] 1.1 Initialize Gradle Kotlin DSL Android project (`settings.gradle.kts`, root `build.gradle.kts`, `gradle.properties`, `app/build.gradle.kts`, `gradlew`) targeting `minSdk 26`, `compileSdk 35`, `targetSdk 35` with minimal dependencies (`androidx.core:core-ktx`, `androidx.activity:activity-ktx`, `androidx.recyclerview:recyclerview`, JUnit 4 for unit tests) and verify `./gradlew :app:assembleDebug` succeeds.
- [x] 1.2 Create `AndroidManifest.xml` (INTERNET + ACCESS_NETWORK_STATE permissions only), launcher icons, light/dark system themes (`values/themes.xml`, `values-night/themes.xml`), and clean vector drawables for toolbar and keypad icons, and verify resources compile cleanly with `./gradlew :app:compileDebugKotlin`.

## 2. Currency Catalog, Offline Seed & Atomic State Persistence

- [x] 2.1 Create the bundled currency catalog (`CurrencyCatalog.kt` with ~170+ fiat & popular crypto codes, names, and flag/symbol badges) and baseline offline snapshot asset (`app/src/main/assets/rates_seed.json`), and verify unit tests confirm every default and catalog currency resolves cleanly.
- [x] 2.2 Implement atomic JSON state persistence (`AppStateStore.kt` reading/writing `kurrency_state.json` via `.tmp` + `renameTo`, seeding from `rates_seed.json` when missing or older) and verify JVM unit tests cover cold-start seed fallback, round-trip persistence, and corrupt-file recovery.

## 3. Multi-Mirror Rate Fetcher & Refresh Policy

- [x] 3.1 Implement `RateSource` definitions (Auto, Open ER-API primary fiat, Coinbase live fiat+crypto, Frankfurter ECB institutional) and zero-dependency `RatesFetcher.kt` using `HttpURLConnection` + `org.json` with 5s timeouts, automatic multi-source fallback, and latency ping helper; verify unit tests cover JSON parsing for all source payload formats and fallback ordering.
- [x] 3.2 Implement `RatesRepository.kt` managing in-memory rates, background `ExecutorService` + main `Handler` refresh, 1-hour foreground staleness check, manual refresh callback, and relative freshness formatter (`Just now`, `X hours ago`, `Yesterday`, `X days ago`, fresh vs stale flag); verify unit tests cover all freshness buckets and offline preservation.

## 4. Converter Engine & Calculator Logic

- [x] 4.1 Implement pure-Kotlin `ConverterEngine.kt` supporting active row selection, up to 15-char digit entry, decimal handling, arithmetic (`+`, `−`, `×`, `÷`, `%`, `=`), clear (`C`), backspace (`⌫`), top-pair swap (`⇅`), custom ("Own") rate precedence over fetched rates, and clean number formatting; verify comprehensive JVM unit tests pass with `./gradlew :app:testDebugUnitTest`.

## 5. Main Converter Screen & 4x5 Calculator Keypad UI

- [x] 5.1 Build `activity_main.xml` and `item_currency_row.xml` replicating the reference split layout: compact header (color-coded freshness status + manual refresh button + offline badge + settings icon), scrollable `RecyclerView` currency list with active row highlight and "Own rate" badge, add-currency button, and fixed 4×5 calculator keypad with ripple feedback.
- [x] 5.2 Wire `MainActivity.kt` and `CurrencyListAdapter.kt` to `ConverterEngine` and `RatesRepository`, including foreground auto-refresh (`onStart`), tap-to-activate row, tap flag/code to change currency, row context menu (Copy, Paste, Set Own Rate, Remove), optional system click sound, and verify `./gradlew :app:assembleDebug` builds cleanly.

## 6. Currency Picker, Favorites, Own Rates & Settings

- [x] 6.1 Implement Currency Picker bottom sheet / dialog (`CurrencyPickerDialog.kt`) with real-time case-insensitive search by code or name, Favorites top section with star toggle, "Not found" empty state, and replace/add selection modes; verify build and search filtering behavior.
- [x] 6.2 Implement Own Rates dialog/screen (`OwnRatesDialog.kt`) to list, add/edit, and delete custom rate overrides, plus Settings dialog/screen (`SettingsDialog.kt`) with Data Source/Mirror selector + live latency test, Favorites/Own Rates shortcuts, and Click Sound toggle; verify all preferences persist across restarts.

## 7. Device Integration & Performance Verification

- [x] 7.1 Build release/debug APK, inspect APK size (confirm lightweight footprint), install on the connected Pixel 6a via `adb install -r`, launch `MainActivity`, and verify cold-start speed, live conversion, arithmetic keypad, offline mode behavior, and zero crashes in `logcat`.
