# Spec Delta

## Purpose

Provides the primary single-screen multi-currency converter layout and built-in arithmetic keypad so users can convert amounts across multiple currencies simultaneously with instant live recalculation and zero friction.

## ADDED Requirements

### Requirement: Multi-currency live conversion list
The system SHALL display an active list of currencies (defaulting to 5 currencies on first launch: USD, EUR, GBP, JPY, CHF) where one currency is active for input and all other rows automatically recalculate and update live on every keystroke.

#### Scenario: Live conversion on digit entry
- **WHEN** the user taps digits on the keypad while a currency row is active
- **THEN** the active row displays the entered value (up to 15 characters) and every other row in the list immediately updates with its converted value formatted for readability

#### Scenario: Switching active input currency
- **WHEN** the user taps a different currency row in the list
- **THEN** that row becomes the highlighted active input row, any pending arithmetic operator is cleared, and typing a new digit replaces the previous displayed value

#### Scenario: Adding and removing currency rows
- **WHEN** the user adds a currency via the add action or removes a non-last currency via a row action
- **THEN** the currency list updates immediately, persists the updated list locally, and recalculates converted values

### Requirement: Built-in 4x5 calculator keypad
The system SHALL provide a fixed 4-column, 5-row on-screen calculator keypad below the currency list containing `C`, backspace (`⌫`), `%`, `÷`, `7`, `8`, `9`, `×`, `4`, `5`, `6`, `−`, `1`, `2`, `3`, `+`, swap (`⇅`), `0`, decimal separator (`.` / `,`), and `=`.

#### Scenario: Basic arithmetic evaluation
- **WHEN** the user enters a number, taps an operator (`+`, `−`, `×`, `÷`), enters a second number, and taps `=` (or another operator)
- **THEN** the active currency value updates to the evaluated result and all other rows convert from that result

#### Scenario: Percentage calculation
- **WHEN** the user taps `%` while an addition or subtraction operator is pending with a prior operand
- **THEN** the current entry is replaced by that percentage of the prior operand; otherwise the current entry is divided by 100

#### Scenario: Clear and backspace
- **WHEN** the user taps `C`
- **THEN** the active value resets to `0` and any pending operator and stored operand are cleared
- **WHEN** the user taps backspace (`⌫`)
- **THEN** the rightmost character of the active value is removed, falling back to `0` when empty

#### Scenario: Top pair swap
- **WHEN** the user taps swap (`⇅`) and at least two currencies are in the list
- **THEN** the first and second currencies exchange positions and values recalculate immediately

### Requirement: Clipboard and tactile/audio feedback
The system SHALL support copying any row's formatted numeric value, pasting a numeric value into a row, and optional subtle click sound feedback on keypad presses.

#### Scenario: Copy and paste value
- **WHEN** the user triggers Copy on a currency row
- **THEN** that row's numeric value is placed on the system clipboard
- **WHEN** the user triggers Paste on a currency row with a valid number on the clipboard
- **THEN** that row becomes active, its value is set to the parsed number, and all other rows recalculate

#### Scenario: Optional key click sound
- **WHEN** click sound is enabled in settings and the user taps a keypad button
- **THEN** the app plays a low-latency system click sound without blocking input
