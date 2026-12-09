# Tasks

## 1. Ресурсы логотипа

- [x] 1.1 Создать `src/main/resources/dev/local/opencode/usage/icons/opencode.svg` для светлой темы и `opencode_dark.svg` для тёмной; проверить, что оба файла открываются как валидный SVG с `viewBox="0 0 240 300"`. Покрывает сценарии: Theme-specific logo.
- [x] 1.2 Проверить, что размер холста 14×14 и пропорции логотипа не искажены; зафиксировать результат в проверке ресурсов. Покрывает сценарии: Logo with metrics, Compact-friendly logo size.

## 2. Тесты компонента (TDD)

- [x] 2.1 Добавить в `UsageWidgetComponentTest` тест наличия логотипа в состоянии Ready и убедиться, что он падает до реализации. Покрывает сценарии: Logo with metrics.
- [x] 2.2 Добавить тест наличия логотипа в состоянии NoToken (`Set token`) и убедиться, что он падает до реализации. Покрывает сценарии: Logo without token.
- [x] 2.3 Добавить тест наличия логотипа при обоих выключенных показателях (`OpenCode`) и убедиться, что он падает до реализации. Покрывает сценарии: Logo with both indicators disabled.
- [x] 2.4 Добавить тест положения: логотип в `BorderLayout.WEST`, текст в `CENTER`, индикатор ошибки остаётся иконкой текстовой метки; убедиться, что он падает до реализации. Покрывает сценарии: Error indicator position, Logo during loading and error.
- [x] 2.5 Добавить ресурсный тест доступности `/dev/local/opencode/usage/icons/opencode.svg` и `/dev/local/opencode/usage/icons/opencode_dark.svg`; убедиться, что он падает до создания ресурсов. Покрывает сценарии: Theme-specific logo.

## 3. Реализация

- [x] 3.1 Добавить в `UsageWidgetComponent` `JLabel` с именем `opencode.usage.logo`, иконкой из `IconLoader` и отступом 4 px в `BorderLayout.WEST`; текстовая метка остаётся в `CENTER`. Покрывает сценарии: Logo with metrics, Logo without token, Logo with both indicators disabled, Logo during loading and error.
- [x] 3.2 Убедиться, что `label.icon` по-прежнему отвечает за индикатор ошибки и порядок отображения — логотип, индикатор, текст. Покрывает сценарии: Error indicator position.
- [x] 3.3 Запустить `./gradlew test --tests "dev.local.opencode.usage.ui.UsageWidgetComponentTest"` и зафиксировать зелёный результат. Покрывает сценарии: все сценарии требования Widget logo.

## 4. Интеграционная проверка

- [x] 4.1 Запустить `./gradlew test` и `./gradlew build`; зафиксировать успешный вывод. Покрывает сценарии: все сценарии требования Widget logo.
- [x] 4.2 Запустить `openspec validate add-widget-logo --strict` и зафиксировать успешную валидацию. Покрывает сценарии: все сценарии требования Widget logo.
- [x] 4.3 Записать живую проверку в `verification.md`: логотип виден слева от метрик в светлой и тёмной темах, порядок с индикатором ошибки сохранён. Покрывает сценарии: Theme-specific logo, Error indicator position.

## 5. Уточнение размера для Compact Mode

- [x] 5.1 Добавить тест `renders logo at compact-friendly size` с ожиданием 14×14 и убедиться, что он падает до правки ресурсов. Покрывает сценарии: Compact-friendly logo size.
- [x] 5.2 Уменьшить `width`/`height` обоих SVG с 16 до 14 и получить зелёный тест размера. Покрывает сценарии: Compact-friendly logo size.
- [x] 5.3 Прогнать полный `./gradlew test`, `./gradlew build` и `openspec validate add-widget-logo --strict`. Покрывает сценарии: все сценарии требования Widget logo.
- [x] 5.4 Живая проверка в обычном режиме и Compact Mode: логотип не выглядит крупнее текста; записать результат в `verification.md`. Покрывает сценарии: Compact-friendly logo size.

## Workflow follow-up

- Архивировать изменение и обновить `openspec/specs/toolbar-usage-widget/spec.md` в ветке изменения.
- Создавать PR только по явной просьбе пользователя.
