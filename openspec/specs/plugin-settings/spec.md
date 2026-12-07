# plugin-settings Specification

## Purpose
Описывает настройки плагина: хранение токена в PasswordSafe, интервал автоматического обновления и проверку токена. Настройки не изменяют состояние аккаунта OpenCode.

## Requirements

### Requirement: Token storage

The system SHALL store the OpenCode token in the IDE PasswordSafe and SHALL NOT persist it in the plugin's XML state or project files.

#### Scenario: Save token

- **WHEN** the user saves a non-empty token in plugin settings
- **THEN** the token is written to PasswordSafe and is not written to the plugin XML state

#### Scenario: Remove token

- **WHEN** the user clears the token and saves settings
- **THEN** the token is removed from PasswordSafe and the widget shows the no-token state

#### Scenario: Token survives restart

- **WHEN** the IDE restarts and the token remains in PasswordSafe
- **THEN** the plugin loads the token and refreshes data without asking the user to re-enter it

### Requirement: Refresh interval setting

The system SHALL provide a configurable refresh interval in minutes with a default of 10 minutes and a valid range of 1 to 60 minutes.

#### Scenario: Default interval

- **WHEN** the user has not changed the interval
- **THEN** the plugin uses 10 minutes

#### Scenario: Valid interval

- **WHEN** the user saves an interval between 1 and 60 minutes
- **THEN** the plugin uses the new interval for subsequent automatic refreshes

#### Scenario: Invalid interval

- **WHEN** the user enters an interval outside 1 to 60 minutes
- **THEN** the settings UI rejects the value and does not save it

### Requirement: Token validation

The system SHALL validate the token by calling `go/status` when the user requests validation in settings.

#### Scenario: Valid token

- **WHEN** the user validates a token and `go/status` returns HTTP 200
- **THEN** the settings UI reports that the token is valid

#### Scenario: Invalid token

- **WHEN** the user validates a token and `go/status` returns HTTP 401
- **THEN** the settings UI reports that the token is invalid or expired

#### Scenario: Validation network failure

- **WHEN** the user validates a token and the request fails with a network error
- **THEN** the settings UI reports the network error without discarding the entered token

### Requirement: Read-only settings

The system SHALL NOT expose actions that modify the OpenCode account, such as top-up, key management, or plan changes.

#### Scenario: Settings contain no mutation actions

- **WHEN** the user opens plugin settings
- **THEN** only token, refresh interval, and token validation controls are available
