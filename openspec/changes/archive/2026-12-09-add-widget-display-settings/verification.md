# Verification

Дата проверки: 2026-12-09
Ветка: `change/add-widget-display-settings`
Окружение: macOS (darwin), JDK 21 (Temurin, `/Users/mia/jdks/jdk-21.0.13.1+2/Contents/Home`), локальной сборкой WebStorm 2026.3 (`263.7307.348`).

## Автоматические проверки — 2026-12-09

### `./gradlew test --rerun-tasks`

Первый запуск `./gradlew test` вернул `UP-TO-DATE` (задачи не перезапускались), поэтому для фактического прогона использован `--rerun-tasks`. Из-за недоступности JetBrains CDN (HTTP 451 на `download.jetbrains.com`) на время прогона в `build.gradle.kts` временно подставлена локальная платформа `local("/Applications/WebStorm.app/Contents")`; после прогона файл восстановлен, `git diff -- build.gradle.kts` пуст.

```
> Task :test
BUILD SUCCESSFUL in 6s
14 actionable tasks: 14 executed
```

JUnit XML (`build/test-results/test/*.xml`): 16 suites, **91 tests**, 0 failures, 0 errors, 0 skipped. Прирост дали тест десериализации старого XML без полей отображения (`OpenCodeSettingsTest`), тест `Loading` с кэшем и одним включённым показателем (`WidgetPresenterTest`) и тест `NoToken` с обоими выключенными показателями (`UsageWidgetComponentTest`).

### `openspec validate add-widget-display-settings --strict`

```
Change 'add-widget-display-settings' is valid
```

Код возврата: `0`.

## Живая проверка — WebStorm 2026.3 sandbox — 2026-12-09

**Статус: выполнена.** Пользователь запустил `./gradlew runIde` с реальным токеном и проверил доработанную функциональность в sandbox WebStorm 2026.3.

Проверялись:

- обе галочки в **Settings → Tools → OpenCode → Widget settings** включены по умолчанию;
- выключение `Show 24-hour spend` скрывает стоимость, оставляя процент месячного лимита;
- выключение `Show monthly limit` скрывает процент, оставляя стоимость;
- при обеих выключенных галочках виджет показывает `OpenCode`;
- изменения применяются по **Apply** и не применяются по **Cancel**;
- сохранённая комбинация галочек переживает перезапуск IDE.

Итог: пользователь подтвердил, что вся доработанная функциональность работает корректно. Для `runIde` из-за HTTP 451 на `download.jetbrains.com` временно использовалась локальная платформа `local("/Applications/WebStorm.app/Contents")`; после проверки `build.gradle.kts` восстановлен, временный override в дереве отсутствует.
