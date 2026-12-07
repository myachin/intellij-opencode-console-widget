# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Проект

IntelliJ Platform plugin `opencode-intellij-widget`: отображает в UI IDE данные личного кабинета сервиса OpenCode. Первая поверхность — виджет Main Toolbar (расход за 24 часа и месячный лимит); следующий этап — отдельный Tool Window с полной картиной. Аутентификация — токен пользователя. Конкретные методы API и метрики задаёт пользователь; не выдумывать эндпоинты и поля, пока они не предоставлены.

Текущее состояние — ранняя стадия. В репозитории есть `openspec/` (root, `vision.md`, `roadmap.md`, `config.yaml`), `CLAUDE.md`, `.gitignore`, `.idea/`, `.agents/skills/` (OpenSpec-навыки), `.claude/` и `project-icon.svg`. Исходников, системы сборки и README пока нет; git-репозиторий инициализирован, remote пока не добавлен. Не предполагать наличие Gradle-задач, тестов или lint-конфигурации; этот раздел нужно обновить, когда сборка появится.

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

Установлено: `openspec` 2.0.0, Node.js 24, JDK 21 (Temurin). Gradle и wrapper отсутствуют.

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

Сборка, тесты и lint пока не настроены; команд для них нет. Не выдумывать `./gradlew ...` — сначала должен появиться build-файл.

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
