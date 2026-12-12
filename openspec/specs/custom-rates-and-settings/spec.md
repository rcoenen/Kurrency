# custom-rates-and-settings Specification
## Purpose

Enables users to override exchange rates manually for offline or cash-exchange scenarios, choose and test rate data sources under a collapsible Advanced section, and toggle lightweight preferences with zero ads or paywalls.

## Requirements

### Requirement: Custom ("Own") exchange rate overrides
The system SHALL allow users to define, edit, and delete custom exchange rates for any currency and prioritize custom rates over fetched market rates during conversion.

#### Scenario: Custom rate takes precedence over fetched rate
- **WHEN** a user has saved a custom ("Own") rate for a currency and enters an amount on the converter screen
- **THEN** the converter calculates using the custom rate, displays a visual "Own rate" indicator on that row, and continues using it even after market rates refresh

#### Scenario: Removing a custom rate
- **WHEN** the user deletes a custom rate in the Own Rates manager or row menu
- **THEN** the converter immediately reverts to the cached or fetched market rate for that currency

### Requirement: Simple default Settings with collapsible Advanced data-source controls
The system SHALL present a minimal default Settings view (Keypad Click Sound toggle and Own Rates shortcut) with a collapsed-by-default Advanced section containing Data Source selection (Auto, Open ER-API, Coinbase, Frankfurter ECB) and live latency testing.

#### Scenario: Opening Settings shows simple defaults
- **WHEN** the user opens Settings
- **THEN** only Keypad Click Sound, Own Rates, and the collapsed Advanced row are shown

#### Scenario: Latency check across data sources
- **WHEN** the user expands Advanced in Settings or taps Test
- **THEN** the app measures round-trip response latency (in milliseconds) for each configured provider with a 5-second timeout and displays the latency or unreachable status

#### Scenario: Selecting a preferred data source
- **WHEN** the user selects a specific data source (Auto, Open ER-API, Coinbase, or Frankfurter ECB)
- **THEN** the selection is persisted and used for subsequent rate refreshes

### Requirement: Lightweight preferences and ad-free guarantee
The system SHALL persist user preferences locally and SHALL contain zero advertising SDKs, zero analytics/telemetry trackers, and zero paywalls or subscription prompts.

#### Scenario: Toggling keypad click sound
- **WHEN** the user toggles the Click Sound preference in Settings
- **THEN** the preference persists across app restarts and immediately enables or disables keypad click audio
