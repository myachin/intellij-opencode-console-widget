# Spec Delta

## ADDED Requirements

### Requirement: Widget logo

The system SHALL display the OpenCode logo immediately before the widget text in every widget state at a size that fits both standard and compact toolbar modes, and SHALL keep the existing text, error indicator, tooltip, and click behavior unchanged.

#### Scenario: Logo with metrics

- **WHEN** the widget displays 24-hour spend, monthly percentage, or both
- **THEN** the OpenCode logo appears to the left of the metrics text

#### Scenario: Logo without token

- **WHEN** no token is configured and the widget displays the token prompt
- **THEN** the OpenCode logo appears to the left of the prompt

#### Scenario: Logo with both indicators disabled

- **WHEN** both widget display settings are disabled and the widget displays the neutral label `OpenCode`
- **THEN** the OpenCode logo appears to the left of the label

#### Scenario: Logo during loading and error

- **WHEN** the widget is loading or showing an error
- **THEN** the OpenCode logo remains visible to the left of the text

#### Scenario: Error indicator position

- **WHEN** the widget displays an error indicator
- **THEN** the error indicator appears between the logo and the text

#### Scenario: Compact-friendly logo size

- **WHEN** the widget renders the logo in the standard or compact interface mode
- **THEN** the logo icon is 14×14 logical pixels

#### Scenario: Theme-specific logo

- **WHEN** the IDE uses the light theme or the dark theme
- **THEN** the widget uses the matching light or dark logo variant

Автоматизация: наличие обоих ресурсов и загрузка светлого варианта проверяются unit-тестом; выбор `_dark`-варианта платформой и визуальный контраст проверяются живой проверкой в обеих темах.
