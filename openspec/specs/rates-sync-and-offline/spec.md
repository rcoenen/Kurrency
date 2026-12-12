# rates-sync-and-offline Specification
## Purpose

Ensures exchange rates are immediately available offline from first launch, kept fresh automatically when online via free public no-key data sources with mirror fallback, and clearly communicates rate age and connectivity status to the user.

## Requirements

### Requirement: Zero-wait offline-first initialization
The system SHALL bundle a baseline snapshot of exchange rates inside the application package and persist the latest fetched rates, timestamp, and user state atomically to local storage so conversions work immediately on cold start without network access.

#### Scenario: First launch completely offline
- **WHEN** the app launches for the first time with no internet connection
- **THEN** the app loads the bundled seed rates immediately and displays working conversions without blocking, crashing, or showing an empty screen

#### Scenario: Subsequent launch with cached rates
- **WHEN** the app launches with previously cached rates newer than the bundled seed
- **THEN** the app immediately displays conversions using the cached rates before any network call completes

#### Scenario: Atomic state persistence
- **WHEN** rates or user preferences are saved to local storage
- **THEN** the app writes to a temporary file and atomically renames it into place so interrupted writes never corrupt saved state

### Requirement: Multi-mirror free public rate fetching
The system SHALL fetch USD-base exchange rates (covering major fiat and crypto currencies) over HTTPS from free, public, no-API-key data sources with automatic fallback if the primary endpoint fails.

#### Scenario: Primary fetch succeeds
- **WHEN** a rate refresh is triggered while online and the selected primary source responds with valid JSON
- **THEN** the app updates in-memory rates, persists the new rates and update timestamp locally, and recalculates all displayed rows

#### Scenario: Automatic mirror fallback on failure
- **WHEN** the primary source times out or returns a non-200 response while online
- **THEN** the app automatically retries against the configured fallback mirrors in order until one succeeds

#### Scenario: Offline refresh failure
- **WHEN** a rate refresh is triggered while the device has no network connectivity
- **THEN** the app retains the existing cached rates silently without clearing values and displays a non-intrusive offline indicator

### Requirement: Foreground auto-refresh and manual refresh with freshness badge
The system SHALL automatically refresh rates in the background when the app enters the foreground, allow user-triggered manual refresh from the header, and display a color-coded relative age label (`Just now`, `X hours ago`, `Yesterday`, `X days ago`).

#### Scenario: Automatic foreground refresh
- **WHEN** the user opens or returns to the app and cached rates are older than the freshness threshold (1 hour)
- **THEN** the app initiates a background rate refresh without blocking UI interaction

#### Scenario: Manual refresh
- **WHEN** the user taps the refresh button in the header
- **THEN** the app shows a brief visual refresh indicator, fetches fresh rates from the active source, and updates the freshness label upon completion

#### Scenario: Freshness indicator coloring
- **WHEN** the latest rates were updated on the current calendar day
- **THEN** the freshness indicator displays in the fresh/active accent color (`Just now` under 1 hour, otherwise `X hours ago`)
- **WHEN** the latest rates are from a prior calendar day
- **THEN** the freshness indicator displays in a stale warning accent (`Yesterday` or `X days ago`)
