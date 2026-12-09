# Implementation Plan: Widget display settings

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Добавить в настройки блок `Widget settings` с двумя независимыми галочками и научить виджет показывать только включённые показатели.

**Architecture:** Флаги хранятся в `OpenCodeSettings.State` (по умолчанию `true`), проходят через `SettingsModel`/`SettingsController` в `SettingsPanel`. Форматирование остаётся чистым: `UsageFormatter.formatWidget` собирает выбранные части, `WidgetPresenter` принимает `WidgetDisplayOptions` и подставляет `OpenCode`, когда оба показателя выключены. Компонент читает настройки при каждом рендере.

**Tech Stack:** Kotlin 2.5.0, JDK 21, IntelliJ Platform Gradle Plugin 2.20.1, JUnit 5, WebStorm 2026.3 (`263.*`).

## Global Constraints

- Спеки, proposal, design, plan, tasks — на русском; код, идентификаторы, комментарии и UI-строки — на английском.
- UI-подписи: `Widget settings`, `Show 24-hour spend`, `Show monthly limit`.
- Значения по умолчанию обоих флагов — `true`; старый XML без полей должен вести себя как раньше.
- Popup, API-клиент и планировщик не меняются.
- Никакого `docs/superpowers/`; план и результаты — в `openspec/changes/add-widget-display-settings/`.
- Коммиты создаются только по явной просьбе пользователя; шаги ниже их не содержат.
- Перед заявлением о готовности — `./gradlew test` и `openspec validate add-widget-display-settings --strict`.

---

### Task 1: Хранение флагов в OpenCodeSettings

**Files:**
- Modify: `src/main/kotlin/dev/local/opencode/usage/settings/OpenCodeSettings.kt`
- Test: `src/test/kotlin/dev/local/opencode/usage/settings/OpenCodeSettingsTest.kt`

**Interfaces:**
- Consumes: существующий `OpenCodeSettings.State`.
- Produces: `OpenCodeSettings.show24hSpend: Boolean`, `OpenCodeSettings.showMonthlyLimit: Boolean`, поля `State.show24hSpend`, `State.showMonthlyLimit`.

- [ ] **Step 1: Write the failing tests**

Добавить в `OpenCodeSettingsTest`:

```kotlin
@Test
fun `widget display settings are enabled by default`() {
    val settings = OpenCodeSettings()
    assertTrue(settings.show24hSpend)
    assertTrue(settings.showMonthlyLimit)
}

@Test
fun `state defaults enable both widget indicators`() {
    val state = OpenCodeSettings.State()
    assertTrue(state.show24hSpend)
    assertTrue(state.showMonthlyLimit)
}

@Test
fun `stores widget display settings independently`() {
    val settings = OpenCodeSettings()
    settings.show24hSpend = false
    assertFalse(settings.show24hSpend)
    assertTrue(settings.showMonthlyLimit)

    settings.showMonthlyLimit = false
    assertFalse(settings.showMonthlyLimit)
}
```

Заменить импорт `assertFalse` на набор:

```kotlin
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew test --tests "dev.local.opencode.usage.settings.OpenCodeSettingsTest"`

Expected: FAIL — `Unresolved reference: show24hSpend` (компиляция тестов).

- [ ] **Step 3: Write minimal implementation**

В `OpenCodeSettings.kt` заменить `State` и добавить свойства:

```kotlin
data class State(
    var refreshIntervalMinutes: Int = DEFAULT_INTERVAL_MINUTES,
    var show24hSpend: Boolean = true,
    var showMonthlyLimit: Boolean = true
)
```

После свойства `refreshIntervalMinutes` добавить:

```kotlin
var show24hSpend: Boolean
    get() = myState.show24hSpend
    set(value) { myState.show24hSpend = value }

var showMonthlyLimit: Boolean
    get() = myState.showMonthlyLimit
    set(value) { myState.showMonthlyLimit = value }
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew test --tests "dev.local.opencode.usage.settings.OpenCodeSettingsTest"`

Expected: PASS.

---

### Task 2: Флаги в SettingsModel и SettingsController

**Files:**
- Modify: `src/main/kotlin/dev/local/opencode/usage/settings/SettingsController.kt`
- Test: `src/test/kotlin/dev/local/opencode/usage/settings/SettingsControllerTest.kt`

**Interfaces:**
- Consumes: `OpenCodeSettings.show24hSpend`, `OpenCodeSettings.showMonthlyLimit` из Task 1.
- Produces: `SettingsModel(token, intervalMinutes, show24hSpend, showMonthlyLimit)`; `SettingsController.load()` возвращает флаги; `SettingsController.apply(token, intervalMinutes, show24hSpend, showMonthlyLimit)` — оба флага обязательны.

- [ ] **Step 1: Write the failing tests**

В `SettingsControllerTest` обновить `load returns stored token and interval`:

```kotlin
@Test
fun `load returns stored token and interval`() {
    tokenStore.setToken("saved")
    settings.refreshIntervalMinutes = 20
    settings.show24hSpend = false
    settings.showMonthlyLimit = true

    val model = controller.load()

    assertEquals("saved", model.token)
    assertEquals(20, model.intervalMinutes)
    assertFalse(model.show24hSpend)
    assertTrue(model.showMonthlyLimit)
}
```

Обновить `apply saves token and interval` и добавить проверки флагов:

```kotlin
@Test
fun `apply saves token and interval`() {
    val result = controller.apply("secret", 15, show24hSpend = false, showMonthlyLimit = true)
    assertTrue(result.isSuccess)
    assertEquals("secret", tokenStore.token)
    assertEquals(15, settings.refreshIntervalMinutes)
    assertFalse(settings.show24hSpend)
    assertTrue(settings.showMonthlyLimit)
    assertEquals(1, applied)
}
```

Обновить `invalid interval is rejected without saving token`:

```kotlin
@Test
fun `invalid interval is rejected without saving token`() {
    val result = controller.apply("secret", 0, show24hSpend = false, showMonthlyLimit = false)
    assertTrue(result.isFailure)
    assertEquals(null, tokenStore.token)
    assertTrue(settings.show24hSpend)
    assertTrue(settings.showMonthlyLimit)
    assertEquals(0, applied)
}
```

Добавить импорт `assertFalse`:

```kotlin
import org.junit.jupiter.api.Assertions.assertFalse
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew test --tests "dev.local.opencode.usage.settings.SettingsControllerTest"`

Expected: FAIL — `Unresolved reference: show24hSpend` или несовпадение аргументов `apply`.

- [ ] **Step 3: Write minimal implementation**

В `SettingsController.kt` заменить модель:

```kotlin
data class SettingsModel(
    val token: String?,
    val intervalMinutes: Int,
    val show24hSpend: Boolean = true,
    val showMonthlyLimit: Boolean = true
) {
    override fun toString(): String =
        "SettingsModel(token=<redacted>, intervalMinutes=$intervalMinutes, " +
            "show24hSpend=$show24hSpend, showMonthlyLimit=$showMonthlyLimit)"
}
```

Заменить `load` и `apply`:

```kotlin
fun load(): SettingsModel = SettingsModel(
    token = tokenStore.getToken(),
    intervalMinutes = settings.refreshIntervalMinutes,
    show24hSpend = settings.show24hSpend,
    showMonthlyLimit = settings.showMonthlyLimit
)

fun apply(
    token: String?,
    intervalMinutes: Int,
    show24hSpend: Boolean,
    showMonthlyLimit: Boolean
): Result<Unit> {
    if (intervalMinutes !in OpenCodeSettings.MIN_INTERVAL..OpenCodeSettings.MAX_INTERVAL) {
        return Result.failure(IllegalArgumentException("Interval must be between 1 and 60 minutes"))
    }
    tokenStore.setToken(token)
    settings.refreshIntervalMinutes = intervalMinutes
    settings.show24hSpend = show24hSpend
    settings.showMonthlyLimit = showMonthlyLimit
    onApplied()
    return Result.success(Unit)
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew test --tests "dev.local.opencode.usage.settings.SettingsControllerTest"`

Expected: PASS.

---

### Task 3: Блок Widget settings в SettingsPanel

**Files:**
- Modify: `src/main/kotlin/dev/local/opencode/usage/settings/SettingsPanel.kt`
- Test: `src/test/kotlin/dev/local/opencode/usage/settings/OpenCodeConfigurableTest.kt`

**Interfaces:**
- Consumes: `SettingsModel` с флагами и `SettingsController.apply(token, interval, show24hSpend, showMonthlyLimit)` из Task 2.
- Produces: чекбоксы `Show 24-hour spend` и `Show monthly limit`, участвующие в `isModified`, `apply`, `reset`.

- [ ] **Step 1: Write the failing tests**

Переписать `OpenCodeConfigurableTest`:

```kotlin
package dev.local.opencode.usage.settings

import com.intellij.ui.TitledSeparator
import com.intellij.util.ui.UIUtil
import dev.local.opencode.usage.testutil.FakeOpenCodeApi
import dev.local.opencode.usage.testutil.FakeTokenStore
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import javax.swing.JButton
import javax.swing.JCheckBox

class OpenCodeConfigurableTest {
    @Test
    fun `settings expose only expected controls`() {
        val controller = SettingsController(FakeTokenStore(), OpenCodeSettings(), FakeOpenCodeApi()) {}
        val component = OpenCodeConfigurable(controller).createComponent()
        val labels = UIUtil.findComponentsOfType(component, JButton::class.java)
            .mapNotNull { it.text?.takeIf(String::isNotBlank) }
        assertTrue(labels.contains("Check token"))
        assertFalse(labels.any { it.contains("top-up", true) || it.contains("key", true) || it.contains("plan", true) })
    }

    @Test
    fun `settings show widget display controls`() {
        val controller = SettingsController(FakeTokenStore(), OpenCodeSettings(), FakeOpenCodeApi()) {}
        val component = OpenCodeConfigurable(controller).createComponent()

        val checkboxes = UIUtil.findComponentsOfType(component, JCheckBox::class.java)
            .associateBy { it.text }

        assertTrue(checkboxes.containsKey("Show 24-hour spend"))
        assertTrue(checkboxes.containsKey("Show monthly limit"))
        assertTrue(checkboxes.values.all { it.isSelected })

        val separator = UIUtil.findComponentOfType(component, TitledSeparator::class.java)
        assertEquals("Widget settings", separator?.text)
    }

    @Test
    fun `resetting display settings restores saved values`() {
        val settings = OpenCodeSettings()
        val controller = SettingsController(FakeTokenStore(), settings, FakeOpenCodeApi()) {}
        val configurable = OpenCodeConfigurable(controller)
        val component = configurable.createComponent()
        val spend = UIUtil.findComponentsOfType(component, JCheckBox::class.java)
            .first { it.text == "Show 24-hour spend" }

        spend.isSelected = false
        assertTrue(configurable.isModified())

        configurable.reset()

        assertFalse(configurable.isModified())
        assertTrue(spend.isSelected)
    }

    @Test
    fun `applying display settings persists them`() {
        val settings = OpenCodeSettings()
        var applied = 0
        val controller = SettingsController(FakeTokenStore(), settings, FakeOpenCodeApi()) { applied++ }
        val configurable = OpenCodeConfigurable(controller)
        val component = configurable.createComponent()
        val limit = UIUtil.findComponentsOfType(component, JCheckBox::class.java)
            .first { it.text == "Show monthly limit" }

        limit.isSelected = false
        configurable.apply()

        assertTrue(settings.show24hSpend)
        assertFalse(settings.showMonthlyLimit)
        assertEquals(1, applied)
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew test --tests "dev.local.opencode.usage.settings.OpenCodeConfigurableTest"`

Expected: FAIL — `Show 24-hour spend` не найден, `TitledSeparator` равен `null`.

- [ ] **Step 3: Write minimal implementation**

В `SettingsPanel.kt` добавить импорты:

```kotlin
import com.intellij.ui.TitledSeparator
import javax.swing.JCheckBox
```

Добавить поля после `intervalSpinner`:

```kotlin
private val show24hSpendCheckBox = JCheckBox("Show 24-hour spend", model.show24hSpend)
private val showMonthlyLimitCheckBox = JCheckBox("Show monthly limit", model.showMonthlyLimit)
```

Добавить блок в форму после `statusLabel`:

```kotlin
val component: JComponent = FormBuilder.createFormBuilder()
    .addLabeledComponent("Token:", tokenField)
    .addLabeledComponent("Refresh interval (minutes):", intervalSpinner)
    .addComponent(checkButton)
    .addComponent(statusLabel)
    .addComponent(TitledSeparator("Widget settings"))
    .addComponent(show24hSpendCheckBox)
    .addComponent(showMonthlyLimitCheckBox)
    .addComponentFillVertically(JPanel(), 0)
    .panel
```

Заменить `isModified`:

```kotlin
fun isModified(): Boolean =
    String(tokenField.password) != (model.token ?: "") ||
        intervalSpinner.number != model.intervalMinutes ||
        show24hSpendCheckBox.isSelected != model.show24hSpend ||
        showMonthlyLimitCheckBox.isSelected != model.showMonthlyLimit
```

Заменить `apply`:

```kotlin
fun apply(): Result<Unit> =
    controller.apply(
        String(tokenField.password),
        intervalSpinner.number,
        show24hSpendCheckBox.isSelected,
        showMonthlyLimitCheckBox.isSelected
    ).onFailure { statusLabel.text = it.message ?: "Settings error" }
```

В `reset` добавить строки:

```kotlin
show24hSpendCheckBox.isSelected = newModel.show24hSpend
showMonthlyLimitCheckBox.isSelected = newModel.showMonthlyLimit
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew test --tests "dev.local.opencode.usage.settings.OpenCodeConfigurableTest"`

Expected: PASS.

---

### Task 4: Условное форматирование в UsageFormatter

**Files:**
- Modify: `src/main/kotlin/dev/local/opencode/usage/domain/UsageFormatter.kt`
- Test: `src/test/kotlin/dev/local/opencode/usage/domain/UsageFormatterTest.kt`

**Interfaces:**
- Consumes: существующие `formatSpend` и `formatPercent`.
- Produces: `UsageFormatter.formatWidget(spendUsd, percent, showSpend = true, showMonthlyLimit = true): String`, где выключенные части не попадают в результат, а пустой набор даёт `""`.

- [ ] **Step 1: Write the failing tests**

Добавить в `UsageFormatterTest`:

```kotlin
@Test
fun `formats widget text with spend only`() {
    assertEquals(
        "$1.19",
        UsageFormatter.formatWidget(
            BigDecimal("1.19049775"),
            BigDecimal("10.42370815"),
            showSpend = true,
            showMonthlyLimit = false
        )
    )
}

@Test
fun `formats widget text with monthly limit only`() {
    assertEquals(
        "10.4%",
        UsageFormatter.formatWidget(
            BigDecimal("1.19049775"),
            BigDecimal("10.42370815"),
            showSpend = false,
            showMonthlyLimit = true
        )
    )
}

@Test
fun `formats widget text with no indicators`() {
    assertEquals(
        "",
        UsageFormatter.formatWidget(
            BigDecimal("1.19049775"),
            BigDecimal("10.42370815"),
            showSpend = false,
            showMonthlyLimit = false
        )
    )
}

@Test
fun `formats unavailable percentage when only monthly limit is enabled`() {
    assertEquals(
        "—",
        UsageFormatter.formatWidget(
            BigDecimal("1.19049775"),
            null,
            showSpend = false,
            showMonthlyLimit = true
        )
    )
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew test --tests "dev.local.opencode.usage.domain.UsageFormatterTest"`

Expected: FAIL — `No value passed for parameter 'showSpend'` / `Too many arguments`.

- [ ] **Step 3: Write minimal implementation**

Заменить `formatWidget` в `UsageFormatter.kt`:

```kotlin
fun formatWidget(
    spendUsd: BigDecimal,
    percent: BigDecimal?,
    showSpend: Boolean = true,
    showMonthlyLimit: Boolean = true
): String {
    val parts = buildList {
        if (showSpend) add(formatSpend(spendUsd))
        if (showMonthlyLimit) add(formatPercent(percent))
    }
    return parts.joinToString(" · ")
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew test --tests "dev.local.opencode.usage.domain.UsageFormatterTest"`

Expected: PASS.

---

### Task 5: WidgetDisplayOptions и условный WidgetPresenter

**Files:**
- Modify: `src/main/kotlin/dev/local/opencode/usage/ui/WidgetPresenter.kt`
- Test: `src/test/kotlin/dev/local/opencode/usage/ui/WidgetPresenterTest.kt`

**Interfaces:**
- Consumes: `UsageFormatter.formatWidget(..., showSpend, showMonthlyLimit)` из Task 4.
- Produces: `WidgetDisplayOptions(showSpend = true, showMonthlyLimit = true)`; `WidgetPresenter.render(state, options = WidgetDisplayOptions())`; нейтральный текст `OpenCode`.

- [ ] **Step 1: Write the failing tests**

Добавить в `WidgetPresenterTest`:

```kotlin
@Test
fun `ready state shows only spend when monthly limit is disabled`() {
    val render = WidgetPresenter.render(
        UsageWidgetState.Ready(snapshot),
        WidgetDisplayOptions(showSpend = true, showMonthlyLimit = false)
    )
    assertEquals("$1.19", render.text)
}

@Test
fun `ready state shows only percentage when spend is disabled`() {
    val render = WidgetPresenter.render(
        UsageWidgetState.Ready(snapshot),
        WidgetDisplayOptions(showSpend = false, showMonthlyLimit = true)
    )
    assertEquals("10.4%", render.text)
}

@Test
fun `ready state shows neutral label when both indicators are disabled`() {
    val render = WidgetPresenter.render(
        UsageWidgetState.Ready(snapshot),
        WidgetDisplayOptions(showSpend = false, showMonthlyLimit = false)
    )
    assertEquals("OpenCode", render.text)
}

@Test
fun `no token state shows neutral label when both indicators are disabled`() {
    val render = WidgetPresenter.render(
        UsageWidgetState.NoToken,
        WidgetDisplayOptions(showSpend = false, showMonthlyLimit = false)
    )
    assertEquals("OpenCode", render.text)
}

@Test
fun `loading without cache shows neutral label when both indicators are disabled`() {
    val render = WidgetPresenter.render(
        UsageWidgetState.Loading(),
        WidgetDisplayOptions(showSpend = false, showMonthlyLimit = false)
    )
    assertEquals("OpenCode", render.text)
}

@Test
fun `error keeps enabled cached indicator and warning`() {
    val render = WidgetPresenter.render(
        UsageWidgetState.Error("Network error", snapshot),
        WidgetDisplayOptions(showSpend = true, showMonthlyLimit = false)
    )
    assertEquals("$1.19", render.text)
    assertTrue(render.isError)
    assertEquals("Network error", render.tooltip)
}

@Test
fun `monthly limit only without percentage shows dash`() {
    val noPercent = snapshot.copy(monthlyPercent = null)
    val render = WidgetPresenter.render(
        UsageWidgetState.Ready(noPercent),
        WidgetDisplayOptions(showSpend = false, showMonthlyLimit = true)
    )
    assertEquals("—", render.text)
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew test --tests "dev.local.opencode.usage.ui.WidgetPresenterTest"`

Expected: FAIL — `Unresolved reference: WidgetDisplayOptions`.

- [ ] **Step 3: Write minimal implementation**

Заменить содержимое `WidgetPresenter.kt`:

```kotlin
package dev.local.opencode.usage.ui

import dev.local.opencode.usage.domain.UsageFormatter
import dev.local.opencode.usage.domain.UsageSnapshot
import dev.local.opencode.usage.state.UsageWidgetState

data class WidgetRender(
    val text: String,
    val tooltip: String,
    val isError: Boolean = false
)

data class WidgetDisplayOptions(
    val showSpend: Boolean = true,
    val showMonthlyLimit: Boolean = true
) {
    val hasVisibleIndicators: Boolean get() = showSpend || showMonthlyLimit
}

object WidgetPresenter {
    private const val NEUTRAL_LABEL = "OpenCode"

    fun render(
        state: UsageWidgetState,
        options: WidgetDisplayOptions = WidgetDisplayOptions()
    ): WidgetRender = when (state) {
        UsageWidgetState.NoToken -> WidgetRender(
            if (options.hasVisibleIndicators) "Set token" else NEUTRAL_LABEL,
            "Configure the OpenCode token in Settings → Tools → OpenCode"
        )
        is UsageWidgetState.Loading -> WidgetRender(
            state.cached?.let { snapshotText(it, options) }
                ?: if (options.hasVisibleIndicators) "Loading…" else NEUTRAL_LABEL,
            "Refreshing OpenCode usage"
        )
        is UsageWidgetState.Ready -> WidgetRender(
            snapshotText(state.snapshot, options),
            "Updated ${state.snapshot.lastUpdated}"
        )
        is UsageWidgetState.Error -> WidgetRender(
            state.cached?.let { snapshotText(it, options) }
                ?: if (options.hasVisibleIndicators) "Error" else NEUTRAL_LABEL,
            state.message,
            isError = true
        )
    }

    private fun snapshotText(snapshot: UsageSnapshot, options: WidgetDisplayOptions): String =
        UsageFormatter.formatWidget(
            snapshot.spendUsd,
            snapshot.monthlyPercent,
            options.showSpend,
            options.showMonthlyLimit
        ).ifEmpty { NEUTRAL_LABEL }
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew test --tests "dev.local.opencode.usage.ui.WidgetPresenterTest"`

Expected: PASS, включая существующие тесты с настройками по умолчанию.

---

### Task 6: Чтение настроек в UsageWidgetComponent

**Files:**
- Modify: `src/main/kotlin/dev/local/opencode/usage/ui/UsageWidgetComponent.kt`
- Test: `src/test/kotlin/dev/local/opencode/usage/ui/UsageWidgetComponentTest.kt`

**Interfaces:**
- Consumes: `WidgetDisplayOptions` и `WidgetPresenter.render(state, options)` из Task 5; `OpenCodeSettings.show24hSpend`, `showMonthlyLimit` из Task 1.
- Produces: конструктор `UsageWidgetComponent(store, refreshOnDisplay, settings)` с настройками по умолчанию из `OpenCodeSettings.getInstance()`.

- [ ] **Step 1: Write the failing tests**

Добавить в `UsageWidgetComponentTest` импорт:

```kotlin
import dev.local.opencode.usage.settings.OpenCodeSettings
```

Добавить тесты:

```kotlin
@Test
fun `renders only enabled indicator from settings`() {
    val store = UsageStateStore()
    store.update(UsageWidgetState.Ready(snapshot))
    val settings = OpenCodeSettings().apply { showMonthlyLimit = false }
    val component = UsageWidgetComponent(store, {}, settings)
    try {
        val label = requireNotNull(UIUtil.findComponentOfType(component, JBLabel::class.java))
        assertEquals("$1.19", label.text)
    } finally {
        component.dispose()
    }
}

@Test
fun `renders neutral label when both indicators are disabled`() {
    val store = UsageStateStore()
    store.update(UsageWidgetState.Ready(snapshot))
    val settings = OpenCodeSettings().apply {
        show24hSpend = false
        showMonthlyLimit = false
    }
    val component = UsageWidgetComponent(store, {}, settings)
    try {
        val label = requireNotNull(UIUtil.findComponentOfType(component, JBLabel::class.java))
        assertEquals("OpenCode", label.text)
    } finally {
        component.dispose()
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew test --tests "dev.local.opencode.usage.ui.UsageWidgetComponentTest"`

Expected: FAIL — `Too many arguments for constructor UsageWidgetComponent` или текст не совпадает.

- [ ] **Step 3: Write minimal implementation**

В `UsageWidgetComponent.kt` добавить импорт:

```kotlin
import dev.local.opencode.usage.settings.OpenCodeSettings
```

Заменить конструктор:

```kotlin
class UsageWidgetComponent(
    private val store: UsageStateStore = ApplicationManager.getApplication().getService(UsageStateStore::class.java),
    private val refreshOnDisplay: () -> Unit = {
        ApplicationManager.getApplication().getService(UsageRefreshService::class.java).refresh()
    },
    private val settings: OpenCodeSettings = OpenCodeSettings.getInstance()
) : JPanel(BorderLayout()), Disposable {
```

Заменить `render()`:

```kotlin
private fun render() {
    val render = WidgetPresenter.render(store.state, displayOptions())
    label.text = render.text
    label.icon = if (render.isError) AllIcons.General.Warning else null
    toolTipText = render.tooltip
}

private fun displayOptions() = WidgetDisplayOptions(
    showSpend = settings.show24hSpend,
    showMonthlyLimit = settings.showMonthlyLimit
)
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew test --tests "dev.local.opencode.usage.ui.UsageWidgetComponentTest"`

Expected: PASS, включая существующие тесты.

---

### Task 7: Документация, полный прогон и verification.md

**Files:**
- Modify: `README.md`
- Modify: `CLAUDE.md`
- Create: `openspec/changes/add-widget-display-settings/verification.md`
- Modify: `openspec/changes/add-widget-display-settings/tasks.md`

**Interfaces:**
- Consumes: реализация Tasks 1–6.
- Produces: документация, соответствующая коду, и запись автоматических проверок.

- [ ] **Step 1: Update README**

В разделе «What it shows and where» заменить описание виджета:

```markdown
- **Main Toolbar widget** — shows the 24-hour spend and monthly limit usage only when the corresponding options in **Widget settings** are enabled. With both enabled the format is `$X.XX · Y.Y%` (for example `$1.19 · 10.4%`); with one enabled only that value is shown; with both disabled the widget shows `OpenCode`. The percentage is `—` when the monthly limit is zero or missing, and `<0.1%` for a non-zero value below 0.05.
```

В разделе «Settings» добавить пункт:

```markdown
- **Widget settings** — `Show 24-hour spend` and `Show monthly limit`, both enabled by default and persisted across IDE restarts.
```

- [ ] **Step 2: Update CLAUDE.md**

В разделе «Архитектура» заменить строку про `settings`:

```markdown
- `settings` — `OpenCodeSettings` (persistent: интервал обновления и флаги отображения виджета), `TokenStore` / `PasswordSafeTokenStore`, `SettingsController`, `SettingsPanel`, `OpenCodeConfigurable`.
```

В строке про `ui` добавить упоминание условного отображения:

```markdown
- `ui` — `OpenCodeUsageWidgetAction` (`CustomComponentAction` в группе `MainToolbarRight`, правая секция `MainToolbarNewUI` в WebStorm 2026.3), `UsageWidgetComponent` (при первом показе в `NoToken` инициирует refresh, при рендере учитывает настройки виджета), `UsageDetailsPopup`, `WidgetPresenter`, `DetailsPresenter`.
```

- [ ] **Step 3: Run the full test suite**

Run: `./gradlew test`

Expected: BUILD SUCCESSFUL, все тесты проходят.

- [ ] **Step 4: Validate OpenSpec**

Run: `openspec validate add-widget-display-settings --strict`

Expected: `Change 'add-widget-display-settings' is valid`.

- [ ] **Step 5: Record automated verification**

Создать `verification.md` с командами, выводом и датой (пример структуры; вывод вставить фактический):

```markdown
# Verification

## Automated checks — 2026-12-09

### `./gradlew test`

```
BUILD SUCCESSFUL
```

### `openspec validate add-widget-display-settings --strict`

```
Change 'add-widget-display-settings' is valid
```

## Live check — WebStorm 2026.3 sandbox

Запланирована: включить и выключить каждую галочку, проверить виджет до и после Apply, значения по умолчанию и сохранение после перезапуска IDE. Результат и дата добавляются после выполнения.
```

Вывод команд вставить фактический, а не шаблонный.

- [ ] **Step 6: Update tasks.md**

Отметить выполненные задачи `1.1`–`4.2`; задачу `4.3` (живая проверка) оставить незакрытой до выполнения в sandbox.

---

## Self-Review

- `Default display settings`, `Persist display settings`, `Disable 24-hour spend`, `Disable monthly limit`, `Settings block present`, `Apply display settings`, `Cancel display settings` покрыты Tasks 1–3 и 6.
- `Both indicators enabled`, `Only 24-hour spend enabled`, `Only monthly limit enabled`, `Only monthly limit enabled without percentage`, `Both indicators disabled`, `Both indicators disabled without token`, `Error keeps enabled cached indicator` покрыты Tasks 4–6.
- `Settings contain no mutation actions` покрыт обновлённым `OpenCodeConfigurableTest`.
- Сигнатуры согласованы: `WidgetDisplayOptions(showSpend, showMonthlyLimit)`, `SettingsModel(token, intervalMinutes, show24hSpend, showMonthlyLimit)`, `UsageWidgetComponent(store, refreshOnDisplay, settings)`.
