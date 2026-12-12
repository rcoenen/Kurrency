# converter-ui Specification
## Purpose

Provides the primary single-screen two-currency converter layout and full-bleed arithmetic keypad so users can convert amounts instantaneously with zero clutter, clear circular country flags, and effortless currency switching.

## Requirements

### Requirement: Two-currency live conversion display
The system SHALL display a full-width wordmark header above two spacious currency rows (defaulting to USD and EUR on first launch) with flat circular country/crypto icons, bold ISO codes, and large right-aligned numbers where one row is active for input and the paired row recalculates live on every keystroke.

#### Scenario: Live conversion on digit entry
- **WHEN** the user taps digits on the keypad while a currency row is active
- **THEN** the active row displays the entered value (up to 15 characters) and the paired row immediately updates with its converted value formatted for readability

#### Scenario: Switching active input currency
- **WHEN** the user taps the other currency row
- **THEN** that row becomes the highlighted active input row, any pending arithmetic operator is cleared, and typing a new digit replaces the previous displayed value

#### Scenario: Switching a row's currency
- **WHEN** the user taps a row's circular flag or ISO code
- **THEN** the Currency Picker opens and selecting a currency replaces that row's currency, persists the change, and recalculates immediately

### Requirement: Built-in edge-to-edge 4x5 calculator keypad
The system SHALL provide a fixed edge-to-edge 4-column, 5-row flat calculator keypad containing `C`, backspace (`←`), swap (`⇅`), `÷`, `7`, `8`, `9`, `×`, `4`, `5`, `6`, `−`, `1`, `2`, `3`, `+`, `%`, `0`, decimal separator (`.`), and `=`.

#### Scenario: Basic arithmetic evaluation
- **WHEN** the user enters a number, taps an operator (`+`, `−`, `×`, `÷`), enters a second number, and taps `=` (or another operator)
- **THEN** the active currency value updates to the evaluated result and the paired row converts from that result

#### Scenario: Percentage calculation
- **WHEN** the user taps `%` while an addition or subtraction operator is pending with a prior operand
- **THEN** the current entry is replaced by that percentage of the prior operand; otherwise the current entry is divided by 100

#### Scenario: Clear and backspace
- **WHEN** the user taps `C`
- **THEN** the active value resets to `0` and any pending operator and stored operand are cleared
- **WHEN** the user taps backspace (`←`)
- **THEN** the rightmost character of the active value is removed, falling back to `0` when empty

#### Scenario: Instant conversion reversal
- **WHEN** the user taps swap (`⇅`)
- **THEN** the top and bottom currencies exchange positions and values recalculate immediately

### Requirement: Minimal bottom footer bar and clipboard/audio feedback
The system SHALL display a minimal bottom bar with a manual refresh button on the left, the live unit pair rate and freshness label centered, and a settings button on the right, and SHALL support long-press copy/paste and optional keypad click sound feedback.

#### Scenario: Copy and paste value
- **WHEN** the user long-presses a currency row and selects Copy
- **THEN** that row's numeric value is placed on the system clipboard
- **WHEN** the user long-presses a currency row and selects Paste with a valid number on the clipboard
- **THEN** that row becomes active, its value is set to the parsed number, and the paired row recalculates

#### Scenario: Optional key click sound
- **WHEN** click sound is enabled in settings and the user taps a keypad button
- **THEN** the app plays a low-latency system click sound without blocking input
