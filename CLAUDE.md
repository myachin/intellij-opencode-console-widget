# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Проект

IntelliJ Platform plugin `opencode-intellij-widget`: показывает в Main Toolbar WebStorm расход OpenCode за 24 часа и процент месячного лимита в формате `$X.XX · Y.Y%`, с popup деталей, автообновлением по интервалу, ручным обновлением и настройками Tools → OpenCode. Аутентификация — токен пользователя, хранящийся в IDE PasswordSafe. Плагин read-only: только `GET` к `https://opencode.ai/console/api`. Следующий этап roadmap — отдельный Tool Window.

Состояние: изменение `add-main-toolbar-usage-widget` заархивировано 2026-12-07 в ветке `change/add-main-toolbar-usage-widget`; основные спеки созданы в `openspec/specs/`. Автотесты, сборка и `openspec validate --all --strict` проходят. Живая проверка в sandbox WebStorm с реальным токеном пройдена 2026-12-07 — см. `openspec/changes/archive/2026-12-07-add-main-toolbar-usage-widget/verification.md`; все задачи закрыты.

## Архитектура

Пакеты `dev.local.opencode.usage`:

- `api` — `OpenCodeApi` / `HttpOpenCodeApi`, DTO и типизированные `ApiError`. Только GET, Bearer-токен, таймауты, разбор через платформенный Gson.
- `domain` — чистые `UsageCalculator`, `UsageFormatter`, модели `UsageSnapshot`, `UsageSummary`, `GoStatus`.
- `state` — `UsageStateStore` (application service) и `UsageWidgetState`; UI подписывается на изменения.
- `refresh` — `UsageRefreshEngine` (атомарное объединение двух ответов, защита от дублей, перевзвод планировщика при `NoToken`, dispose), `UsageRefreshService` (application service), платформенные `AlarmRefreshScheduler` и `PlatformRefreshRunner`.
- `settings` — `OpenCodeSettings` (persistent: интервал обновления и флаги отображения виджета), `TokenStore` / `PasswordSafeTokenStore`, `SettingsController`, `SettingsPanel`, `OpenCodeConfigurable`.
- `ui` — `OpenCodeUsageWidgetAction` (`CustomComponentAction` в группе `MainToolbarRight`, правая секция `MainToolbarNewUI` в WebStorm 2026.3), `UsageWidgetComponent` (при первом показе в `NoToken` инициирует refresh, при рендере учитывает настройки виджета), `UsageDetailsPopup`, `WidgetPresenter`, `DetailsPresenter`.
- `OpenCodeStartupActivity` — запуск обновления при старте IDE.

UI тонкий: расчёты, форматирование и переходы состояний тестируются без запуска IDE. Регистрация сервисов, настроек, startup activity и actions — в `src/main/resources/META-INF/plugin.xml`.

## Ограничения текущей версии

- Нет Tool Window и уведомлений; данные видны только в виджете Main Toolbar и popup.
- Поддерживается только WebStorm 2026.3 (`since-build` / `until-build` — `263` / `263.*`).
- Живая проверка с реальным токеном пройдена 2026-12-07; результаты — в `verification.md`.
- Нет автоматических повторов/backoff при 429; кэш значений не переживает перезапуск IDE.

## Обязательный процесс

Два фреймворка делят ответственность:

- **OpenSpec — «что».** Источник истины о поведении: proposal, delta-спеки, design, tasks и основные спеки в `openspec/specs/`. Любое изменение поведения начинается с папки изменения `openspec/changes/<change>/`.
- **Superpowers — «как».** `brainstorming` — до любого творческого/поведенческого изменения; `test-driven-development` — до реализации; `systematic-debugging` — при любом баге; `verification-before-completion` — до заявлений о готовности. Навыки применяются всегда, когда применимы.

Исключения из папки изменения — исправление ошибки, возвращающее уже описанное поведение; рефакторинг без изменения поведения; документация; CI/инструментарий. Для них `openspec/changes/` не создаётся, но отдельная ветка, TDD и PR обязательны. Если выясняется, что поведение не описано или меняется, сначала создаётся изменение OpenSpec.

Продуктовая рамка создана и утверждена пользователем 2026-12-07: `openspec/vision.md` и `openspec/roadmap.md`. Изменять её можно только через явное обсуждение с пользователем.

### Жизненный цикл изменения

1. Брейншторм (`superpowers:brainstorming`) → `proposal.md` и `design.md`.
2. Delta-спеки → `specs/<capability>/spec.md`.
3. Пользователь утверждает артефакты. **До одобрения — никакого кода.**
4. План (`superpowers:writing-plans`) → `plan.md`.
5. Разработка по TDD: сначала падающий тест, затем минимальная реализация. Прогресс — в `tasks.md`.
6. Проверка: каждый `#### Scenario:` покрыт автотестом; живые проверки записаны в `verification.md`; затем `superpowers:verification-before-completion`.
7. Архивирование (`/openspec-archive-change`) в той же ветке — обновление основных спек входит в PR. PR создаётся только по явной просьбе пользователя.

### Размещение артефактов

Никакого `docs/superpowers/`. Всё планирование — в `openspec/`:

| Путь | Содержимое |
|---|---|
| `openspec/changes/<change>/proposal.md` | Why, What Changes, Capabilities, Impact |
| `openspec/changes/<change>/design.md` | Decisions, Risks |
| `openspec/changes/<change>/specs/<capability>/spec.md` | Delta-спека |
| `openspec/changes/<change>/plan.md` | Детальный план исполнения: файлы, шаги, код; справочный документ |
| `openspec/changes/<change>/tasks.md` | Чеклист для apply/status; прогресс отмечается здесь, со ссылками на сценарии |
| `openspec/changes/<change>/mockups/` | Макеты, схемы, прототипы |
| `openspec/changes/<change>/verification.md` | Команда, вывод, дата живой проверки |
| `openspec/vision.md` | Видение продукта |
| `openspec/roadmap.md` | Roadmap |

Правила из `openspec/config.yaml` действуют автоматически и обязательны: тестируемость сценариев, Risk → Mitigation, трассировка task → scenario.

### Синтаксис OpenSpec

Ключевые слова — только английские, иначе `openspec validate` не распознает структуру: `### Requirement:`, `#### Scenario:`, `WHEN`/`THEN`, `## ADDED/MODIFIED/REMOVED/RENAMED Requirements`, `## Purpose`.

## Команды

Инструменты: Gradle wrapper 9.9.3, IntelliJ Platform Gradle Plugin 2.20.1, Kotlin 2.5.0, JDK 21 (Temurin), целевая платформа WebStorm 2026.3 (`263.*`, локальная сборка `263.7307.348`), `openspec` 2.0.0, Node.js 24.

```bash
./gradlew test                                                        # все тесты (JUnit 5)
./gradlew test --tests "dev.local.opencode.usage.domain.UsageCalculatorTest"  # один тест
./gradlew build                                                       # полная сборка
./gradlew buildPlugin                                                 # zip в build/distributions
./gradlew runIde                                                      # sandbox WebStorm (нужен GUI)
```

`runIde` запускает GUI и требует реального токена для живой проверки; агентам не запускать его без явной необходимости.

OpenSpec root создан в `openspec/` (`schema: spec-driven`), `openspec list --json` возвращает объект `root`. Повторно `openspec init` не запускать.

Типовой цикл:

```bash
openspec list --json                                  # проверить root и список изменений
openspec context --json                               # контекст проекта
openspec new change "<change-name>"                   # создать папку изменения (kebab-case)
openspec status --change "<change-name>" --json       # порядок и статус артефактов
openspec instructions <artifact> --change "<change-name>" --json
openspec validate "<change-name>" --strict            # либо --all
openspec archive "<change-name>"
```

## Языки

- Спецификации, proposal, design, tasks, plan, обсуждения — русский.
- Код, идентификаторы, комментарии, коммиты, названия веток, PR — английский.
- Ключевые слова OpenSpec — только английские.

## Git, PR, безопасность

- Репозиторий инициализирован, remote пока не добавлен; стартовый bootstrap-коммит сделан в `main`. Все последующие изменения — только в отдельной ветке, имя содержит slug изменения; напрямую в основную ветку не коммитить.
- Перед каждым PR: `/security-review` по диффу; найденное — исправить или явно принять в описании PR.
- Перед каждым PR: проверить, что `CLAUDE.md`, README и спеки соответствуют коду.
- PR: английские заголовок и описание; ссылка на изменение OpenSpec и перечень покрытых сценариев. Создавать PR только по явной просьбе пользователя.
- `.claude/settings.local.json` уже запрещает `git push` без подтверждения и запрашивает подтверждение для `rm -rf`.

## Уточняющие вопросы

Задавать через `AskUserQuestion`, а не обычным текстом: один вызов — один вопрос, 2–4 коротких варианта с пояснениями, рекомендуемый — первым. Вопрос должен быть самодостаточным: пользователь видит только диалог, поэтому весь контекст — в формулировке, без ссылок на «план» или предыдущие сообщения. Свободный ответ — через «Other»; варианты не дублировать в тексте. Для статусов, объяснений и выводов `AskUserQuestion` не использовать.
