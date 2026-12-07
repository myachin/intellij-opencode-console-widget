# Design

## Context

Репозиторий greenfield: исходников и системы сборки нет, но уже есть OpenSpec root, `vision.md`, `roadmap.md` и утверждённая продуктовая рамка. Целевая среда — WebStorm 2026.3.0.1, build 263.7307.348; разработка на Kotlin и JDK 21.

Контракт API:

- база `https://opencode.ai/console/api`, заголовок `Authorization: Bearer <token>`;
- `GET usage/summary?range=24h` возвращает `totalCostMicroCents` строкой;
- `GET go/status` возвращает `access.meters.month.limitMicroCents` и `usedMicroCents` строками;
- расход в USD = `totalCostMicroCents / 100000000`;
- процент месячного лимита = `usedMicroCents / limitMicroCents * 100`;
- другие метры (`fiveHour`, `week`) не используются.

Мотивация — в `proposal.md`, поведение — в delta-спеках. Здесь описано, как это реализовать.

## Goals / Non-Goals

**Goals:**

- Создать Gradle IntelliJ Platform проект на Kotlin под WebStorm 2026.3.
- Реализовать API-клиент, чистые функции расчёта и форматирования, состояние, планировщик обновлений, настройки, виджет Main Toolbar и popup.
- Сделать бизнес-логику тестируемой без запуска IDE; покрыть сценарии TDD-тестами.
- Обеспечить безопасное хранение токена и отсутствие мутаций аккаунта.

**Non-Goals:**

- Tool Window, уведомления, управление аккаунтом, Marketplace, поддержка других IDE.
- Сохранение последних значений между перезапусками IDE (этап 3 roadmap).
- Автоматические повторы и backoff при 429 (этап 3 roadmap).

## Decisions

### D1. Сборка и платформа

- Gradle IntelliJ Platform Plugin 2.x, Kotlin JVM, toolchain JDK 21.
- Целевая платформа — WebStorm 2026.3, build 263.7307.348; `since-build`/`until-build` ограничены `263.*`.
- Если точная сборка недоступна в репозитории плагинов, использовать локальную установку WebStorm для разработки и зафиксировать версию платформы в `gradle.properties`.
- Plugin ID — `dev.local.opencode.usage`, имя — `OpenCode Usage Widget`.
- Альтернативы: ручная настройка DevKit (отклонена — менее воспроизводима); Java вместо Kotlin (отклонена — Kotlin лаконичнее и стандартен для платформы).

### D2. Слои

- `api`: интерфейс `OpenCodeApi` и реализация `HttpOpenCodeApi`, DTO и типизированные ошибки.
- `domain`: чистые `UsageCalculator` и `UsageFormatter`, модель `UsageSnapshot`.
- `state`: `UsageStateStore` как application service с `UsageWidgetState` и слушателями.
- `refresh`: `UsageRefreshService` — планировщик, координация запросов и защита от дублей.
- `settings`: `OpenCodeSettings` (только интервал), `TokenStore` поверх PasswordSafe, `OpenCodeConfigurable`.
- `ui`: `OpenCodeUsageWidgetAction` (`CustomComponentAction`), `UsageWidgetComponent`, `UsageDetailsPopup`.

UI остаётся тонким: расчёты, форматирование и переходы состояний тестируются без IDE.

### D3. HTTP и JSON

- Запросы выполняются через `com.intellij.util.io.HttpRequests`: платформа учитывает настройки прокси IDE.
- Таймауты: connect 5 секунд, read 10 секунд. Заголовок `Authorization: Bearer <token>`.
- База `https://opencode.ai/console/api` — константа; в MVP не настраивается.
- Разбор JSON — Gson, поставляемый с платформой; при проблемах с classpath добавляется явная зависимость. Поля читаются как строки и валидируются через `toLongOrNull()`, неизвестные поля игнорируются.
- Только GET. Ошибки 401, 429, 5xx, сетевые сбои и некорректный JSON отображаются в типизированный `ApiError`.
- Альтернативы: JDK `HttpClient` (нужно вручную учитывать прокси), OkHttp (лишняя зависимость), kotlinx.serialization (дополнительный compiler plugin). Выбран минимальный платформенный вариант.

### D4. Расчёт и форматирование

- `totalCostMicroCents` → `BigDecimal(value).movePointLeft(8)`; вывод `$` и два знака, `RoundingMode.HALF_UP`. Пример: `119049775` → `$1.19`.
- Месячный процент: `usedMicroCents / limitMicroCents * 100`, `BigDecimal`, один знак, `HALF_UP`. Пример: `625422489 / 6000000000` → `10.4%`.
- Если `limitMicroCents` равен нулю или отсутствует — процент `—`.
- Если процент больше нуля, но меньше `0.05`, показывается `<0.1%`, чтобы не терять ненулевое значение.
- Если процент `100` или больше, показывается фактическое значение с одним знаком, без ограничения сверху.
- Обновление атомарное: при ошибке любого из двух запросов сохраняется последний полный снимок и показывается ошибка. Частичное обновление отклонено в MVP как усложняющее состояние.

### D5. Модель состояния

```kotlin
sealed interface UsageWidgetState {
    data object NoToken : UsageWidgetState
    data class Loading(val cached: UsageSnapshot?) : UsageWidgetState
    data class Ready(val snapshot: UsageSnapshot) : UsageWidgetState
    data class Error(val message: String, val cached: UsageSnapshot?) : UsageWidgetState
}
```

`UsageSnapshot` содержит расход, процент (nullable), использованную и лимитную суммы, время сброса и время последнего обновления. `UsageStateStore` — application service с `PropertyChangeSupport`; UI подписывается и обновляется на EDT.

### D6. Автообновление

- `UsageRefreshService` использует `Alarm(Alarm.ThreadToUse.POOLED_THREAD, disposable)`.
- При старте плагина, если токен есть, запрос выполняется сразу, затем планируется следующий через интервал.
- Если токен ещё не доступен (`NoToken`), планировщик всё равно перевзводится, чтобы обновление восстановилось автоматически; API при этом не вызывается.
- При первом показе виджета в состоянии `NoToken` `UsageWidgetComponent` инициирует `UsageRefreshService.refresh()`, поэтому начальное обновление не зависит только от project-scoped startup activity.
- Ручное обновление запускается немедленно; флаг in-flight предотвращает дубли.
- При dispose alarm отменяется, слушатели освобождаются.
- В MVP нет автоматических повторов; 429 показывает временную ошибку, повтор — вручную. Backoff — этап 3.
- Альтернатива: корутины/`ScheduledExecutorService`; `Alarm` нативнее для платформы и дружит с `Disposable`.

### D7. Токен и настройки

- Токен хранится в `PasswordSafe` с `CredentialAttributes(serviceName = "OpenCode", userName = "api-token")`.
- `OpenCodeSettings` — `PersistentStateComponent`, хранит только `refreshIntervalMinutes` (по умолчанию 10, диапазон 1–60) в `opencode.xml`.
- Настройки: Tools → OpenCode. Поле токена (password), spinner интервала, кнопка «Check token», статус проверки.
- Apply сохраняет токен в PasswordSafe и интервал в state, затем запускает обновление. «Check token» вызывает `go/status` с введённым значением, не сохраняя его.
- Токен не пишется в XML, логи, URL и тексты ошибок; передаётся только в заголовке.
- Альтернативы: переменная окружения (отклонена), хранение в XML (отклонено).

### D8. Виджет Main Toolbar

- `OpenCodeUsageWidgetAction` реализует `CustomComponentAction` и добавляется в группу `MainToolbarRight` (правая секция `MainToolbarNewUI` в WebStorm 2026.3) через `plugin.xml`.
- Компонент — `JBLabel` с иконкой и текстом; tooltip показывает время обновления или ошибку; клик открывает `JBPopup`.
- Состояния: загрузка (индикатор, при наличии — кэш), нет токена («Set token»), готово (`$1.19 · 10.4%`), ошибка (кэш + предупреждение или текст ошибки).
- Popup: расход за 24 часа, использовано/лимит месяца в USD, время сброса, время обновления, действия Refresh (в состоянии ошибки — Retry) и Settings.
- Ручное обновление также доступно отдельным действием в группе `MainToolbarRight`.
- API `CustomComponentAction` проверяется в WebStorm 2026.3; если кастомный компонент в Main Toolbar не поддерживается, fallback — кнопка, открывающая popup.
- Строки UI — английские через `OpenCodeBundle.properties`; документация — русская. Локализация UI может быть добавлена позже.

### D9. Тестирование

- JUnit 5 для чистых тестов; IntelliJ Platform test framework для платформенных проверок.
- Unit-тесты: разбор DTO, конвертация micro-cents, форматирование, процент, граничные случаи (`0`, `<0.1`, `100+`, нулевой/отсутствующий лимит).
- Fake-реализации `OpenCodeApi`, `TokenStore`, `RefreshScheduler`: переходы состояний, защита от дублей, dispose, сохранение последнего снимка при ошибке.
- Интеграционный тест HTTP-клиента на `com.sun.net.httpserver.HttpServer`: URL, заголовок Authorization, только GET, маппинг статусов.
- Платформенные тесты: `OpenCodeSettings` не сохраняет токен в XML; компонент виджета отображает состояния.
- Живая проверка в WebStorm 2026.3 с реальным токеном; результаты — в `verification.md`.
- TDD: для каждой задачи сначала падающий тест.

### D10. Read-only и безопасность

- Только GET-запросы; действий, меняющих аккаунт, нет.
- Тест redaction проверяет, что токен не появляется в логах и сообщениях об ошибках.
- Тест настроек проверяет отсутствие токена в XML.
- Телеметрия не отправляется.

## Risks / Trade-offs

- API недокументирован или изменится → терпимые DTO, контрактные тесты, понятные ошибки без падения плагина.
- Утечка токена → PasswordSafe, запрет логирования, redaction-тесты, передача только в заголовке.
- Различия API Main Toolbar в WebStorm 2026.3 → проверить `CustomComponentAction`; fallback на кнопку с popup.
- Точная сборка WebStorm недоступна в Gradle-репозитории → локальная установка WebStorm и фиксация версии в `gradle.properties`.
- Ошибки округления и граничные случаи процента → отдельный форматтер и тесты для `0`, `<0.1`, `100+`, нулевого и отсутствующего лимита.
- Прокси и сеть → `HttpRequests` с настройками IDE, таймауты, состояние ошибки без блокировки UI.
- Нарушения EDT → сеть на pooled thread, обновление UI через `invokeLater`, тесты переходов состояния.
- Атомарное обновление задерживает второе значение при сбое одного запроса → принято для MVP; частичное обновление можно добавить позже.
- Нет кэша между перезапусками → после рестарта значения теряются; персистентность — этап 3 roadmap.
- 429 и лимиты API → интервал по умолчанию 10 минут, без авто-повторов в MVP, ручной retry; backoff — этап 3.
- Часовые пояса при показе `resetsAt` → использовать instant из API и форматировать в локальном времени IDE.
- Риски scaffolding → проверить Gradle IntelliJ Platform Plugin и WebStorm 2026.3 в первой задаче, до реализации поведения.

## Migration Plan

Не применимо: плагин новый, пользователей и данных нет. Откат — удалить плагин из IDE; состояние аккаунта не меняется.
