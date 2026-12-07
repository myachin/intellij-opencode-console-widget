# toolbar-usage-widget Specification

## Purpose
Описывает виджет Main Toolbar, который показывает расход за 24 часа и процент месячного лимита, состояния загрузки и ошибок, popup с деталями, а также автоматическое и ручное обновление.

## Requirements

### Requirement: Toolbar display format

The system SHALL display the 24-hour spend and monthly limit percentage in the Main Toolbar as `<spend> · <percentage>`, where spend is USD with two decimals and percentage is one decimal followed by `%`, `<0.1%` for a non-zero value below 0.05, or `—` when unavailable.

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

### Requirement: Widget states

The system SHALL show loading, success, no-token, error, and stale-data states without blocking the IDE.

#### Scenario: Loading state

- **WHEN** a refresh starts and no cached value exists
- **THEN** the widget shows a loading indicator and remains interactive

#### Scenario: No-token state

- **WHEN** no token is configured
- **THEN** the widget shows a prompt to configure the token and does not call the API

#### Scenario: Error with cached data

- **WHEN** a refresh fails and a previous successful value exists
- **THEN** the widget keeps showing the previous value with an error indicator and a tooltip describing the failure

#### Scenario: Error without cached data

- **WHEN** a refresh fails and no previous successful value exists
- **THEN** the widget shows an error state and a retry action

### Requirement: Details popup

The system SHALL open a popup with details when the user clicks the widget.

#### Scenario: Popup contents

- **WHEN** the user clicks the widget with successful data
- **THEN** the popup shows 24-hour spend, monthly used and limit amounts, monthly reset time, last updated time, a refresh action, and a settings action

#### Scenario: Popup from error state

- **WHEN** the user clicks the widget while an error is displayed
- **THEN** the popup shows the error message, the last updated time if available, and a retry action

### Requirement: Automatic refresh

The system SHALL refresh data automatically at the configured interval while the IDE is running and SHALL stop scheduling when the plugin is disposed.

#### Scenario: Scheduled refresh

- **WHEN** the configured interval elapses
- **THEN** the system requests fresh usage and limit data

#### Scenario: Refresh on startup

- **WHEN** the plugin starts and a token is configured
- **THEN** the system requests data without waiting for the first interval

#### Scenario: Dispose stops refresh

- **WHEN** the plugin is disposed
- **THEN** no further scheduled requests are made

### Requirement: Manual refresh

The system SHALL provide a manual refresh action in the widget popup and in the plugin's toolbar action group.

#### Scenario: Manual refresh

- **WHEN** the user triggers refresh
- **THEN** the system requests fresh data and updates the last updated time on success

#### Scenario: Refresh in progress

- **WHEN** a refresh is already in progress and the user triggers refresh again
- **THEN** the system does not start a duplicate request
