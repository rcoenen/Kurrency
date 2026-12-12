# currency-picker-and-favorites Specification
## Purpose

Allows users to browse, search, favorite, and select from a broad catalog of fiat and cryptocurrency codes to add to or replace rows on the main converter screen.

## Requirements

### Requirement: Searchable currency catalog
The system SHALL provide a currency picker listing all supported fiat and popular crypto currencies with their flag/symbol, ISO/ticker code, and human-readable name, filterable in real time by code or name.

#### Scenario: Instant search filtering
- **WHEN** the user types a query (such as `eur`, `yen`, or `btc`) into the currency picker search field
- **THEN** the list immediately filters case-insensitively to currencies whose code or display name matches the query

#### Scenario: No search matches
- **WHEN** the search query matches no supported currencies
- **THEN** the picker displays a clear "Not found" empty state

### Requirement: Favorites pinning
The system SHALL allow users to mark or unmark currencies as favorites and display favorited currencies in a dedicated top section of the currency picker.

#### Scenario: Pinning a favorite currency
- **WHEN** the user toggles the favorite action on a currency
- **THEN** the currency is persisted in the favorites list and appears in the Favorites section at the top of the currency picker

### Requirement: Selecting a currency for the converter
The system SHALL allow users to tap a currency in the picker either to replace an existing row's currency or to append a new row to the converter list.

#### Scenario: Replacing an existing row's currency
- **WHEN** the user opens the picker from a currency row's flag/code and selects a different currency
- **THEN** that row updates to the chosen currency, persists the change, closes the picker, and recalculates converted values
