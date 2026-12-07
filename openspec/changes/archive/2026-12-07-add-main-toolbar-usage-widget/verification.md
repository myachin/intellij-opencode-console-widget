# Verification

Date: 2026-12-07
Platform: WebStorm 2026.3.0.1 (build 263.7307.348), macOS (darwin), JDK 21 (Temurin)

## Automated checks

All commands were run from the repository root on branch `change/add-main-toolbar-usage-widget`
at commit `2297c39` (after the startup-refresh fix).

| Command | Outcome |
| --- | --- |
| `./gradlew cleanTest test` | BUILD SUCCESSFUL. JUnit XML reports: 16 suites, **69 tests**, 0 failures, 0 errors, 0 skipped. (`./gradlew test` alone reported `UP-TO-DATE`; `cleanTest` was used to force execution and count results.) |
| `./gradlew buildPlugin` | BUILD SUCCESSFUL. Archive: `/Users/user/rep.localized/opencode-intellij-widget/build/distributions/opencode-intellij-widget-0.1.0.zip` (85,128 bytes). |
| `openspec validate --all --strict` | Passed: `✓ change/add-main-toolbar-usage-widget`, `Totals: 1 passed, 0 failed (1 items)`. |
| `./gradlew build` | BUILD SUCCESSFUL (documented README command re-verified). |
| `./gradlew test --tests "dev.local.opencode.usage.domain.UsageCalculatorTest"` | BUILD SUCCESSFUL (documented single-test command re-verified). |

## Live checks

**Status: PASSED (2026-12-07).** The user performed the live run with a real token on
2026-12-07 and confirmed every item below: token save, interval save/application, automatic
startup refresh without manual Refresh, popup contents, no-token/error states, token persistence
after restart, and absence of the token in `idea.log`. Exact monetary values and the token are
intentionally not recorded here.

**Previous live run (before the fix):** the widget did not appear, and `idea.log` reported
`group with id "MainToolbar" isn't registered`. WebStorm 2026.3 registers the new UI group
`MainToolbarNewUI` with the right section `MainToolbarRight`; the plugin now targets
`MainToolbarRight` (see commit `30e6b17`). Rerun from a fresh sandbox after the fix.

**Previous live run (after MainToolbarRight fix):** the widget appeared but stayed `Set token`
until the user clicked Refresh, and interval refresh did not start. Cause: the only automatic
trigger was the project-scoped startup activity, which could run before the token was readable;
the `NoToken` path did not re-arm the scheduler and the widget did not request a refresh on first
display. Fixed in `2297c39`: the widget requests refresh when first displayed in `NoToken`, and
the engine re-arms the scheduler on `NoToken`. Rerun from a fresh sandbox after the fix.

Shared setup for every scenario:

```bash
./gradlew runIde
```

Wait for the sandbox WebStorm window, then open **Settings → Tools → OpenCode**. Never paste
the real token into this file, a commit, a shell argument, or the repository.

- [x] **Successful data display** — PASSED
  1. In **Settings → Tools → OpenCode**, enter a valid token, set the refresh interval to `10`, click **Check token**, confirm `Token is valid`, then click **Apply**.
  2. Observe the Main Toolbar widget in the right section (`MainToolbarRight`) after the automatic initial refresh, without clicking Refresh first.
  3. Expected: widget text `$X.XX · Y.Y%` with the actual account values (for example `$1.19 · 10.4%`), matching the OpenCode web console. Record the observed text and date.

- [x] **Scheduled refresh** — PASSED
  1. With a valid token, set the refresh interval to `1` minute and click **Apply**.
  2. Note the `Updated:` time in the popup (click the widget).
  3. Wait at least 70 seconds without interacting.
  4. Expected: a new request is made and the `Updated:` time advances. Then restore the interval to `10` and click **Apply**. Record the before/after timestamps and date.

- [x] **Manual refresh** — PASSED
  1. Open the widget popup and click **Refresh** (or use the separate refresh action in the Main Toolbar group).
  2. Expected: fresh data is requested and the popup `Updated:` time advances. Record the before/after timestamps and date.
  3. Optionally trigger Refresh twice quickly and confirm no duplicate request is started.

- [x] **No-token state** — PASSED
  1. Clear the token field in **Settings → Tools → OpenCode** and click **Apply**.
  2. Expected: the widget shows `Set token`; clicking it shows `24h spend: —` and `Token is not configured`; no API request is made. Record the observed widget/popup text and date.

- [x] **Error without cached data** — PASSED
  1. Restart the sandbox (close the IDE and run `./gradlew runIde` again) so no cached snapshot exists.
  2. Enter an invalid/expired token, set interval `10`, click **Apply**, and wait for the refresh to fail.
  3. Expected: the widget shows `Error` (not stale values) with the failure in the tooltip; the popup shows the error message and a **Retry** button. Record the observed error text and date.
  4. Restore the valid token and click **Apply**.

- [x] **Token absent from diagnostics** — PASSED
  1. With an invalid token configured, trigger a failing refresh (Apply or Refresh).
  2. Locate the sandbox log and search it for the token value without echoing it:
     ```bash
     LOG=$(find .intellijPlatform/sandbox -path '*/log/idea.log' 2>/dev/null | head -1)
     if [ -z "$LOG" ]; then
       echo "ERROR: live sandbox log not found (expected */log/idea.log)"
     else
       read -rs OPENCODE_TOKEN   # paste the token at the prompt; input is not echoed
       [ -n "$OPENCODE_TOKEN" ] || { echo "No token entered"; exit 1; }
       if printf '%s\n' "$OPENCODE_TOKEN" | grep -qF -f - "$LOG"; then echo "LEAK FOUND"; else echo "no token occurrence"; fi
       unset OPENCODE_TOKEN
     fi
     ```
  3. Expected: `no token occurrence`. Also confirm the token is absent from the error UI text and `opencode.xml` (`find .intellijPlatform/sandbox -name opencode.xml`). Record `no token occurrence` and the date. Do not record the token.

- [x] **Token survives restart** — PASSED
  1. With a valid token applied, close the sandbox IDE completely.
  2. Run `./gradlew runIde` again.
  3. Expected: without re-entering the token, the widget refreshes on startup and shows `$X.XX · Y.Y%`. Record the observed text and date.

- [x] **Popup contents** — PASSED
  1. With successful data, click the widget.
  2. Expected: the popup shows `24h spend`, `Monthly used`, `Monthly limit`, `Resets at`, `Updated`, a **Refresh** action, and a **Settings** action. Record the observed fields and date.
  3. With an error displayed, click the widget and confirm the popup shows the error message, the last updated time if available, and **Retry**.

## Notes

- The live run was performed by the user on 2026-12-07; all checklist items above are PASSED.
  No token value and no exact account amounts are recorded in this file.
- `tasks.md` 6.2 and 6.3 can be checked; the live checklist is complete.
