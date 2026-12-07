# Proposal

## Why

Разработчик, использующий OpenCode в WebStorm, не видит расход за последние 24 часа и остаток месячного лимита, не переключаясь в браузер. Это отвлекает и приводит к позднему обнаружению приближения к лимиту.

## What Changes

- Добавить виджет Main Toolbar с форматом `$1.19 · 10.4%`: расход за 24 часа и процент использования месячного лимита.
- Добавить настройки плагина: токен в PasswordSafe и интервал автообновления.
- Добавить API-клиент для `GET https://opencode.ai/console/api/usage/summary?range=24h` и `GET https://opencode.ai/console/api/go/status` с заголовком `Authorization: Bearer <token>`.
- Добавить автоматическое обновление по интервалу и ручное обновление.
- Добавить состояния загрузки, ошибки, отсутствия токена и устаревших данных.
- Добавить popup с деталями по клику на виджет.
- Плагин остаётся read-only: выполняются только GET-запросы, состояние аккаунта не меняется.

Не входит в изменение: Tool Window, уведомления, управление аккаунтом, status bar, публикация в Marketplace.

## Capabilities

### New Capabilities

- `opencode-account-data`: получение и интерпретация данных OpenCode API — расход за 24 часа, процент месячного лимита, Bearer-аутентификация, обработка ошибок и защита токена.
- `toolbar-usage-widget`: отображение данных в Main Toolbar, состояния виджета, popup с деталями, автоматическое и ручное обновление.
- `plugin-settings`: хранение токена в PasswordSafe, настройка интервала обновления и проверка токена.

### Modified Capabilities

Нет.

## Impact

- Новый Gradle IntelliJ Platform проект на Kotlin с JDK 21; целевая платформа — WebStorm 2026.3 (build 263.7307.348).
- Новые зависимости: IntelliJ Platform, Kotlin, библиотека разбора JSON, тестовый HTTP-сервер.
- Внешний API `https://opencode.ai/console/api`; сетевые запросы выполняются из IDE.
- PasswordSafe IDE, новые настройки плагина и действие в Main Toolbar.
- README и `CLAUDE.md` обновляются после появления сборки.
