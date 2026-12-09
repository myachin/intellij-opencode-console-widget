# Delta for toolbar-usage-widget

## ADDED Requirements

### Requirement: Indicator visibility

The system SHALL show each widget indicator only when its corresponding widget display setting is enabled, and SHALL show the neutral label `OpenCode` when both indicators are disabled.

#### Scenario: Both indicators enabled

- **WHEN** both widget display settings are enabled and data is available
- **THEN** the widget shows `<spend> · <percentage>`

#### Scenario: Only 24-hour spend enabled

- **WHEN** only the 24-hour spend setting is enabled and data is available
- **THEN** the widget shows the spend without a percentage or separator

#### Scenario: Only monthly limit enabled

- **WHEN** only the monthly limit setting is enabled and the percentage is available
- **THEN** the widget shows only the percentage

#### Scenario: Only monthly limit enabled without percentage

- **WHEN** only the monthly limit setting is enabled and the percentage is unavailable
- **THEN** the widget shows `—`

#### Scenario: Both indicators disabled

- **WHEN** both widget display settings are disabled and data is available
- **THEN** the widget shows `OpenCode` without spend or percentage

#### Scenario: Both indicators disabled without token

- **WHEN** both widget display settings are disabled and no token is configured
- **THEN** the widget shows `OpenCode` instead of the token prompt

#### Scenario: Error keeps enabled cached indicator

- **WHEN** a refresh fails, cached data exists, and only one indicator is enabled
- **THEN** the widget shows only the enabled cached indicator and keeps the error indicator and tooltip

## MODIFIED Requirements

### Requirement: Toolbar display format

The system SHALL display 24-hour spend in USD with two decimals and monthly limit percentage with one decimal followed by `%`, `<0.1%` for a non-zero value below 0.05, or `—` when unavailable. When both indicators are enabled, they SHALL be joined as `<spend> · <percentage>`.

#### Scenario: Successful data display

- **WHEN** spend is `1.19049775` USD and monthly usage is `10.42370815`%
- **THEN** the widget shows `$1.19 · 10.4%`

#### Scenario: Zero spend and zero usage

- **WHEN** spend is `0` USD and monthly usage is `0`%
- **THEN** the widget shows `$0.00 · 0.0%`

#### Scenario: Small non-zero percentage

- **WHEN** monthly usage is greater than `0`% but less than `0.05`%
- **THEN** the widget shows `$1.19 · <0.1%` instead of rounding down to `0.0%`

#### Scenario: Usage at or above the monthly limit

- **WHEN** monthly usage is `100`% or more
- **THEN** the widget shows the actual percentage with one decimal, for example `105.5%`

#### Scenario: Percentage unavailable

- **WHEN** the monthly percentage cannot be calculated because the limit is zero or the month meter is missing
- **THEN** the widget shows `$1.19 · —`
