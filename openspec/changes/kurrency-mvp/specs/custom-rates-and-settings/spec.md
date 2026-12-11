# Spec Delta

## Purpose

Enables users to override exchange rates manually for offline or cash-exchange scenarios, choose and test rate data sources/mirrors, and toggle lightweight preferences with zero ads or paywalls.

## ADDED Requirements

### Requirement: Custom ("Own") exchange rate overrides
The system SHALL allow users to define, edit, and delete custom exchange rates for any currency pair (stored relative to the active base or pair) and prioritize custom rates over fetched market rates during conversion.

#### Scenario: Custom rate takes precedence over fetched rate
- **WHEN** a user has saved a custom ("Own") rate for a currency and enters an amount on the converter screen
- **THEN** the converter calculates using the custom rate, displays a visual "Own rate" indicator on that row, and continues using it even after market rates refresh

#### Scenario: Removing a custom rate
- **WHEN** the user deletes a custom rate in the Own Rates screen
- **THEN** the converter immediately reverts to the cached or fetched market rate for that currency

### Requirement: Data source and mirror selection with latency check
The system SHALL provide a Settings screen where users can view available free public data sources/mirrors, run a latency test against them, and select Auto (primary + automatic fallback) or a specific mirror.

#### Scenario: Latency check across mirrors
- **WHEN** the user opens the Server / Data Source section in Settings or taps refresh
- **THEN** the app measures round-trip response latency (in milliseconds) for each configured mirror with a 5-second timeout and displays the latency or unreachable status

#### Scenario: Selecting a preferred data source
- **WHEN** the user selects a specific data source (e.g., Auto, Open ER-API, Coinbase, or Frankfurter ECB)
- **THEN** the selection is persisted and used for subsequent rate refreshes

### Requirement: Lightweight preferences and ad-free guarantee
The system SHALL persist user preferences (such as keypad click sound toggle) locally and SHALL contain zero advertising SDKs, zero analytics/telemetry trackers, and zero paywalls or subscription prompts.

#### Scenario: Toggling keypad click sound
- **WHEN** the user toggles the Click Sound preference in Settings
- **THEN** the preference persists across app restarts and immediately enables or disables keypad click audio
