# Tasks

Для каждой задачи сначала пишется падающий тест, затем минимальная реализация. Ссылки в backticks — имена сценариев из delta-спек.

## 1. Настройки: хранение и модель

- [x] 1.1 Добавить в `OpenCodeSettings.State` поля `show24hSpend` и `showMonthlyLimit` со значениями по умолчанию `true`; тесты `Default display settings`, `Persist display settings`, `Disable 24-hour spend` и `Disable monthly limit` проходят.
- [x] 1.2 Расширить `SettingsModel` и `SettingsController.load`/`apply` обоими флагами; тесты `Apply display settings` (сохранение значений и вызов `onApplied`) и `Persist display settings` проходят.
- [x] 1.3 Проверить, что старый XML без новых полей получает `true`; тест `Default display settings` проходит при загрузке состояния по умолчанию.

## 2. Настройки: UI

- [x] 2.1 Добавить в `SettingsPanel` блок `Widget settings` и чекбоксы `Show 24-hour spend`, `Show monthly limit`; тест `Settings block present` проходит.
- [x] 2.2 Включить чекбоксы в `isModified`, `apply` и `reset`; тесты `Cancel display settings` и `Settings contain no mutation actions` проходят.

## 3. Отображение виджета

- [x] 3.1 Научить `UsageFormatter.formatWidget` собирать текст из включённых частей и возвращать пустую строку при обоих выключенных флагах; тесты `Both indicators enabled`, `Only 24-hour spend enabled`, `Only monthly limit enabled` и `Only monthly limit enabled without percentage` проходят.
- [x] 3.2 Передавать `WidgetDisplayOptions` в `WidgetPresenter.render`; тесты `Both indicators disabled`, `Both indicators disabled without token` и `Error keeps enabled cached indicator` проходят.
- [x] 3.3 Читать настройки в `UsageWidgetComponent` при каждом рендере; тесты `Apply display settings` и `Both indicators disabled` на уровне компонента проходят.

## 4. Документация и проверка

- [x] 4.1 Обновить `README.md` и `CLAUDE.md`: новые настройки виджета и их значения по умолчанию соответствуют коду.
- [x] 4.2 Прогнать `./gradlew test` и `openspec validate add-widget-display-settings --strict`; записать команды и вывод в `verification.md`.
- [x] 4.3 Выполнить живую проверку в sandbox WebStorm: включить и выключить каждую галочку, проверить виджет до и после Apply, значения по умолчанию и сохранение после перезапуска IDE; записать дату и результат в `verification.md`. Live-проверка пройдена 2026-12-09.

## Workflow follow-up

- Архивировать изменение через `/openspec-archive-change` в этой же ветке после закрытия задач и проверок.
- Обновить Purpose основной спеки `plugin-settings` (упомянуть настройки отображения виджета) и прогнать `openspec validate --all --strict`.
- Перед PR прогнать `/security-review` по диффу и исправить или явно принять найденное.
- Создать PR только по явной просьбе пользователя.
