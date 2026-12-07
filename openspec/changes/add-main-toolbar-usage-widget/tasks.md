# Tasks

Для каждой задачи сначала пишется падающий тест, затем минимальная реализация. Ссылки в backticks — имена сценариев из delta-спек.

## 1. Фундамент и сборка

- [x] 1.1 Создать Gradle IntelliJ Platform проект на Kotlin с JDK 21 и целевой WebStorm 2026.3; проверить, что `./gradlew build` завершается успешно. Предусловие для `Usage summary request` и `Monthly limit request`.
- [x] 1.2 Настроить `plugin.xml`, plugin ID и диапазон `263.*`; проверить `./gradlew build`. Группа `MainToolbar` и загрузка в sandbox проверяются в задачах 8–9. Предусловие для `Successful data display`.
- [x] 1.3 Подключить JUnit 5 и IntelliJ Platform test framework, добавить smoke-тест; проверить `./gradlew test`. Предусловие для `Convert micro-cents to USD` и остальных сценарных тестов.
- [x] 1.4 Обновить README командами сборки, запуска и тестов; проверить, что команды из документации выполняются как написано. `CLAUDE.md` обновляется в задаче 6.4. Документирует проверки `Usage summary request` и `Monthly limit request`.

## 2. API-клиент и расчёты

- [x] 2.1 Определить модель `UsageSummary` и реализовать расчёт `totalCostMicroCents` → USD; тесты `Convert micro-cents to USD` и `Zero spend` проходят. DTO-разбор — в 2.5.
- [x] 2.2 Реализовать форматирование USD `$1.19` с двумя знаками; тесты `Successful data display` (часть расхода) и `Zero spend and zero usage` (часть расхода) проходят.
- [x] 2.3 Определить модель `GoStatus` и расчёт процента; тесты `Calculate monthly percentage`, `Zero limit` и `Missing month meter` проходят. DTO-разбор `access.meters.month` — в 2.5.
- [x] 2.4 Реализовать форматирование процента с одним знаком, `<0.1%`, `100+` и `—`; тесты `Small non-zero percentage`, `Usage at or above the monthly limit` и `Percentage unavailable` проходят.
- [x] 2.5 Реализовать HTTP-клиент с base URL, Bearer-заголовком, таймаутами, только GET и DTO-разбором `totalCostMicroCents` / `access.meters.month`; интеграционные тесты `Usage summary request`, `Monthly limit request` и `Read-only access` проходят.
- [x] 2.6 Реализовать типизированные ошибки 401, 429, 5xx, сети и некорректного JSON; тесты `Unauthorized response`, `Rate-limited response`, `Network failure`, `Malformed response` и `Server error` проходят. Сохранение последнего снимка — в 3.2.
- [x] 2.7 Добавить redaction-проверку токена в логах и сообщениях; тест `Token absent from diagnostics` проходит.

## 3. Состояние и обновление

- [x] 3.1 Реализовать `UsageStateStore` и модель состояний; тесты `Loading state`, `No-token state`, `Error with cached data` и `Error without cached data` проходят.
- [x] 3.2 Реализовать атомарное объединение двух ответов и сохранение последнего полного снимка; тесты `Error with cached data` и `Rate-limited response` проходят.
- [x] 3.3 Реализовать планировщик с интервалом, стартовым обновлением и остановкой при dispose; тесты `Scheduled refresh`, `Refresh on startup` и `Dispose stops refresh` проходят.
- [x] 3.4 Реализовать ручное обновление и защиту от дублей; тесты `Manual refresh` и `Refresh in progress` проходят.

## 4. Настройки и токен

- [x] 4.1 Реализовать `TokenStore` поверх PasswordSafe и `OpenCodeSettings` только с интервалом; тесты `Save token`, `Remove token`, `Token survives restart` и `Default interval` проходят.
- [x] 4.2 Реализовать настройки Tools → OpenCode: токен, интервал, проверка токена; тесты `Valid interval`, `Invalid interval`, `Valid token`, `Invalid token`, `Validation network failure` и `Settings contain no mutation actions` проходят.
- [x] 4.3 Проверить, что токен не попадает в XML и корректно загружается после перезапуска; тесты `Save token` и `Token survives restart` проходят; `Token absent from diagnostics` покрыт в 2.7.

## 5. Виджет и popup

- [ ] 5.1 Реализовать `CustomComponentAction` в Main Toolbar и компонент виджета со всеми состояниями; проверки `Successful data display`, `Zero spend and zero usage`, `Small non-zero percentage`, `Usage at or above the monthly limit`, `Percentage unavailable`, `Loading state`, `No-token state`, `Error with cached data` и `Error without cached data` проходят. Ожидает live-проверки после исправления group id.
- [ ] 5.2 Реализовать popup с расходом, использовано/лимит месяца, временем сброса, временем обновления, Refresh и Settings. Модель popup (`DetailsPresenter`) покрыта `DetailsPresenterTest`; композиция UI popup автоматизированным тестом не покрыта и проверяется живой проверкой `Popup contents` в `verification.md` (сейчас PENDING). Задача остаётся неотмеченной до завершения этой живой проверки.
- [ ] 5.3 Добавить действие ручного обновления в группу toolbar; проверки `Manual refresh` и `Refresh in progress` проходят. Ожидает live-проверки после исправления group id.
- [x] 5.4 Связать изменение настроек с немедленным обновлением виджета; проверка `Scheduled refresh` проходит после смены интервала.

## 6. Интеграция и живая проверка

- [x] 6.1 Прогнать интеграционный тест с локальным HTTP-сервером для обоих эндпоинтов; сценарии `Usage summary request` и `Monthly limit request` проходят end-to-end, `Unauthorized response` и `Malformed response` — unit-тестами API.
- [ ] 6.2 Собрать и установить плагин в sandbox WebStorm 2026.3; с реальным токеном проверить `Successful data display`, `Scheduled refresh`, `Manual refresh`, `No-token state` и `Error without cached data`.
- [ ] 6.3 Записать команды, вывод и дату в `verification.md`; подтвердить `Token absent from diagnostics` и `Token survives restart`.
- [x] 6.4 Проверить, что README и `CLAUDE.md` соответствуют поведению сценариев `Successful data display`, `No-token state` и `Manual refresh`, и командам сборки; при расхождениях обновить. Проверка документации перед PR.

## Workflow follow-up

- Архивировать изменение через `/openspec-archive-change` в этой же ветке после закрытия задач и проверок.
- Обновить основные спеки при архивировании и прогнать `openspec validate --all`.
- Перед PR прогнать `/security-review` по диффу и исправить или явно принять найденное.
- Создать PR только по явной просьбе пользователя.
