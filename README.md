# OpenCode Usage Widget

An IntelliJ Platform plugin for WebStorm that shows OpenCode account usage directly in the IDE Main Toolbar.

## What it shows and where

- **Main Toolbar widget** — shows the OpenCode logo followed by the 24-hour spend and monthly limit usage only when the corresponding options in **Widget settings** are enabled. With both enabled the format is `$X.XX · Y.Y%` (for example `$1.19 · 10.4%`); with one enabled only that value is shown; with both disabled the widget shows `OpenCode`. The percentage is `—` when the monthly limit is zero or missing, and `<0.1%` for a non-zero value below 0.05.
- **Widget states** — `Loading…` while a refresh is running, `Set token` when no token is configured, and `Error` when a refresh fails. On failure the last successful value is kept; the tooltip describes the failure.
- **Details popup** — click the widget to see 24-hour spend, monthly used and limit amounts in USD, the monthly reset time, the last updated time, and `Refresh`/`Retry` and `Settings` actions.
- **Refresh action** — a separate refresh action is also available in the Main Toolbar group.

The plugin is read-only: it performs only `GET` requests to `https://opencode.ai/console/api` and never changes account state.

## Settings

Open **Settings → Tools → OpenCode** to configure:

- the OpenCode token (password field, stored in the IDE PasswordSafe);
- the automatic refresh interval in minutes (default 10, valid range 1–60);
- **Check token**, which calls `go/status` without saving the entered token;
- **Widget settings** — `Show 24-hour spend` and `Show monthly limit`, both enabled by default and persisted across IDE restarts.

## Build

Requires JDK 21. The project uses the Gradle 9.9.3 wrapper, IntelliJ Platform Gradle Plugin 2.20.1 and Kotlin 2.5.0.

```bash
./gradlew build
```

To produce the distributable plugin archive:

```bash
./gradlew buildPlugin
# archive: build/distributions/opencode-intellij-widget-0.1.0.zip
```

## Test

```bash
./gradlew test
```

Run a single test class:

```bash
./gradlew test --tests "dev.local.opencode.usage.domain.UsageCalculatorTest"
```

## Run in a sandbox IDE

```bash
./gradlew runIde
```

This starts a WebStorm 2026.3 sandbox with the plugin installed. It requires a GUI environment.

## Security

- The token is stored only in the IDE PasswordSafe. It is never committed, written to plugin XML or project files, logged, or included in request URLs or error messages.
- The token is sent only in the `Authorization: Bearer <token>` header.
- All API access is read-only (`GET` only).

## Current limitations

- No Tool Window — usage is shown only in the Main Toolbar widget and its popup.
- No notifications or alerts when approaching the monthly limit.
- WebStorm 2026.3 only (`since-build` and `until-build` are `263` / `263.*`).
- Live GUI verification against a real OpenCode token passed on 2026-12-07; see `openspec/changes/archive/2026-12-07-add-main-toolbar-usage-widget/verification.md`.
- No automatic retry/backoff for rate limits, and cached values are not persisted across IDE restarts.
