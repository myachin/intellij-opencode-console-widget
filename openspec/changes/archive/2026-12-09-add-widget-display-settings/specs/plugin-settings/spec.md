# Delta for plugin-settings

## ADDED Requirements

### Requirement: Widget display settings

The system SHALL provide two independent widget display settings — 24-hour spend and monthly limit usage — both enabled by default and persisted in the plugin XML state.

#### Scenario: Default display settings

- **WHEN** the user has not changed the widget display settings
- **THEN** both the 24-hour spend and the monthly limit indicators are enabled

#### Scenario: Disable 24-hour spend

- **WHEN** the user disables `Show 24-hour spend` and saves settings
- **THEN** the 24-hour spend indicator is hidden and the monthly limit indicator remains governed by its own setting

#### Scenario: Disable monthly limit

- **WHEN** the user disables `Show monthly limit` and saves settings
- **THEN** the monthly limit indicator is hidden and the 24-hour spend indicator remains governed by its own setting

#### Scenario: Persist display settings

- **WHEN** the user saves one enabled and one disabled display setting and then restarts the IDE
- **THEN** the plugin loads the saved combination of display settings

#### Scenario: Settings block present

- **WHEN** the user opens plugin settings
- **THEN** a `Widget settings` block shows the `Show 24-hour spend` and `Show monthly limit` checkboxes

### Requirement: Settings changes trigger widget update

The system SHALL apply changed widget display settings to the widget when the user saves settings, without requiring an IDE restart.

#### Scenario: Apply display settings

- **WHEN** the user changes a widget display setting and saves settings
- **THEN** the widget re-renders using the saved settings

#### Scenario: Cancel display settings

- **WHEN** the user changes a widget display setting and cancels the settings dialog
- **THEN** the widget keeps using the previously saved settings

## MODIFIED Requirements

### Requirement: Read-only settings

The system SHALL NOT expose actions that modify the OpenCode account, such as top-up, key management, or plan changes.

#### Scenario: Settings contain no mutation actions

- **WHEN** the user opens plugin settings
- **THEN** only token, refresh interval, widget display settings, and token validation controls are available
