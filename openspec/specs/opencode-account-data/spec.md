# opencode-account-data Specification

## Purpose
Описывает получение и интерпретацию данных OpenCode: расход за 24 часа и процент использования месячного лимита, включая аутентификацию, преобразование значений и обработку ошибок.

## Requirements

### Requirement: Bearer-authenticated API access

The system SHALL send all OpenCode API requests to `https://opencode.ai/console/api` with the header `Authorization: Bearer <token>` and SHALL use only HTTP GET.

#### Scenario: Usage summary request

- **WHEN** the plugin requests 24-hour usage with a configured token
- **THEN** it sends `GET https://opencode.ai/console/api/usage/summary?range=24h` with `Authorization: Bearer <token>`

#### Scenario: Monthly limit request

- **WHEN** the plugin requests the monthly limit with a configured token
- **THEN** it sends `GET https://opencode.ai/console/api/go/status` with `Authorization: Bearer <token>`

#### Scenario: Read-only access

- **WHEN** the plugin refreshes account data
- **THEN** it performs only GET requests and does not send POST, PUT, PATCH, or DELETE requests

### Requirement: 24-hour spend calculation

The system SHALL calculate 24-hour spend in US dollars by dividing `totalCostMicroCents` from the usage summary by 100000000.

#### Scenario: Convert micro-cents to USD

- **WHEN** the usage summary returns `totalCostMicroCents` = `"119049775"`
- **THEN** the calculated spend is `1.19049775` USD

#### Scenario: Zero spend

- **WHEN** the usage summary returns `totalCostMicroCents` = `"0"`
- **THEN** the calculated spend is `0` USD

### Requirement: Monthly limit percentage

The system SHALL calculate monthly limit usage as `usedMicroCents / limitMicroCents * 100` using `access.meters.month` from the go status response.

#### Scenario: Calculate monthly percentage

- **WHEN** `limitMicroCents` = `"6000000000"` and `usedMicroCents` = `"625422489"`
- **THEN** the calculated percentage is `10.42370815`

#### Scenario: Zero limit

- **WHEN** `limitMicroCents` = `"0"`
- **THEN** the system reports that the percentage is unavailable and does not divide by zero

#### Scenario: Missing month meter

- **WHEN** `access.meters.month` is absent
- **THEN** the system reports that the monthly limit is unavailable

### Requirement: API error classification

The system SHALL classify API failures into unauthorized, rate-limited, network, malformed-response, and server-error categories and SHALL preserve the last successful values when a refresh fails.

#### Scenario: Unauthorized response

- **WHEN** the API returns HTTP 401
- **THEN** the system reports an invalid or expired token

#### Scenario: Rate-limited response

- **WHEN** the API returns HTTP 429
- **THEN** the system reports a temporary rate limit and preserves the last values

#### Scenario: Network failure

- **WHEN** the request fails with a connection or timeout error
- **THEN** the system reports a network error and preserves the last values

#### Scenario: Malformed response

- **WHEN** the response body is missing required fields or contains non-numeric values
- **THEN** the system reports a malformed response and preserves the last values

#### Scenario: Server error

- **WHEN** the API returns HTTP 5xx
- **THEN** the system reports a server error and preserves the last values

### Requirement: Token confidentiality

The system SHALL NOT write the token to logs, error messages, request URLs, or persisted XML settings.

#### Scenario: Token absent from diagnostics

- **WHEN** an API request fails and the plugin records diagnostics
- **THEN** the token value does not appear in logs, exception messages, or UI error text
