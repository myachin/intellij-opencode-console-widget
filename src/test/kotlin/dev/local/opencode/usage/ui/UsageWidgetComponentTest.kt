package dev.local.opencode.usage.ui

import com.intellij.openapi.util.IconLoader
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import dev.local.opencode.usage.domain.UsageSnapshot
import dev.local.opencode.usage.settings.OpenCodeSettings
import dev.local.opencode.usage.state.UsageStateStore
import dev.local.opencode.usage.state.UsageWidgetState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.awt.BorderLayout
import java.awt.Container
import java.math.BigDecimal
import java.time.Instant
import javax.swing.JLabel

class UsageWidgetComponentTest {
    private val snapshot = UsageSnapshot(
        spendUsd = BigDecimal("1.19049775"),
        monthlyPercent = BigDecimal("10.42370815"),
        monthlyUsedMicroCents = 625422489,
        monthlyLimitMicroCents = 6000000000,
        monthlyResetsAt = null,
        lastUpdated = Instant.parse("2026-12-07T10:00:00Z")
    )

    @Test
    fun `renders ready state`() {
        val store = UsageStateStore()
        store.update(UsageWidgetState.Ready(snapshot))
        val component = UsageWidgetComponent(store, settings = OpenCodeSettings())
        try {
            val label = requireNotNull(UIUtil.findComponentOfType(component, JBLabel::class.java))
            assertEquals("$1.19 · 10.4%", label.text)
            assertNull(label.icon)
        } finally {
            component.dispose()
        }
    }

    @Test
    fun `renders error indicator with cached data`() {
        val store = UsageStateStore()
        store.update(UsageWidgetState.Error("Network error", snapshot))
        val component = UsageWidgetComponent(store, settings = OpenCodeSettings())
        try {
            val label = requireNotNull(UIUtil.findComponentOfType(component, JBLabel::class.java))
            assertEquals("$1.19 · 10.4%", label.text)
            assertNotNull(label.icon)
            assertEquals("Network error", component.toolTipText)
        } finally {
            component.dispose()
        }
    }

    @Test
    fun `requests refresh when first displayed without data`() {
        val store = UsageStateStore()
        var refreshes = 0
        val component = UsageWidgetComponent(store, refreshOnDisplay = { refreshes++ }, settings = OpenCodeSettings())
        try {
            assertEquals(1, refreshes)
        } finally {
            component.dispose()
        }
    }

    @Test
    fun `does not request refresh when first displayed with data`() {
        val store = UsageStateStore()
        store.update(UsageWidgetState.Ready(snapshot))
        var refreshes = 0
        val component = UsageWidgetComponent(store, refreshOnDisplay = { refreshes++ }, settings = OpenCodeSettings())
        try {
            assertEquals(0, refreshes)
        } finally {
            component.dispose()
        }
    }

    @Test
    fun `renders only enabled indicator from settings`() {
        val store = UsageStateStore()
        store.update(UsageWidgetState.Ready(snapshot))
        val settings = OpenCodeSettings().apply { showMonthlyLimit = false }
        val component = UsageWidgetComponent(store, refreshOnDisplay = {}, settings = settings)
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
        val component = UsageWidgetComponent(store, refreshOnDisplay = {}, settings = settings)
        try {
            val label = requireNotNull(UIUtil.findComponentOfType(component, JBLabel::class.java))
            assertEquals("OpenCode", label.text)
        } finally {
            component.dispose()
        }
    }

    @Test
    fun `renders neutral label without token when both indicators are disabled`() {
        val store = UsageStateStore()
        val settings = OpenCodeSettings().apply {
            show24hSpend = false
            showMonthlyLimit = false
        }
        val component = UsageWidgetComponent(store, refreshOnDisplay = {}, settings = settings)
        try {
            val label = requireNotNull(UIUtil.findComponentOfType(component, JBLabel::class.java))
            assertEquals("OpenCode", label.text)
        } finally {
            component.dispose()
        }
    }

    @Test
    fun `renders logo with metrics`() {
        val store = UsageStateStore()
        store.update(UsageWidgetState.Ready(snapshot))
        val component = UsageWidgetComponent(store, settings = OpenCodeSettings())
        try {
            val logo = logoOf(component)
            assertNotNull(logo.icon)
            val label = requireNotNull(UIUtil.findComponentOfType(component, JBLabel::class.java))
            assertEquals("$1.19 · 10.4%", label.text)
        } finally {
            component.dispose()
        }
    }

    @Test
    fun `renders logo without token`() {
        val store = UsageStateStore()
        val component = UsageWidgetComponent(store, refreshOnDisplay = {}, settings = OpenCodeSettings())
        try {
            assertNotNull(logoOf(component).icon)
            val label = requireNotNull(UIUtil.findComponentOfType(component, JBLabel::class.java))
            assertEquals("Set token", label.text)
        } finally {
            component.dispose()
        }
    }

    @Test
    fun `renders logo when both indicators are disabled`() {
        val store = UsageStateStore()
        store.update(UsageWidgetState.Ready(snapshot))
        val settings = OpenCodeSettings().apply {
            show24hSpend = false
            showMonthlyLimit = false
        }
        val component = UsageWidgetComponent(store, refreshOnDisplay = {}, settings = settings)
        try {
            assertNotNull(logoOf(component).icon)
            val label = requireNotNull(UIUtil.findComponentOfType(component, JBLabel::class.java))
            assertEquals("OpenCode", label.text)
        } finally {
            component.dispose()
        }
    }

    @Test
    fun `places logo left of text and keeps error indicator on text`() {
        val store = UsageStateStore()
        store.update(UsageWidgetState.Error("Network error", snapshot))
        val component = UsageWidgetComponent(store, settings = OpenCodeSettings())
        try {
            val logo = logoOf(component)
            val label = requireNotNull(UIUtil.findComponentOfType(component, JBLabel::class.java))
            val layout = component.layout as BorderLayout
            assertEquals(BorderLayout.WEST, layout.getConstraints(logo))
            assertEquals(BorderLayout.CENTER, layout.getConstraints(label))
            assertNotNull(logo.icon)
            assertNotNull(label.icon)
        } finally {
            component.dispose()
        }
    }

    @Test
    fun `renders logo at compact-friendly size`() {
        val store = UsageStateStore()
        store.update(UsageWidgetState.Ready(snapshot))
        val component = UsageWidgetComponent(store, settings = OpenCodeSettings())
        try {
            val icon = requireNotNull(logoOf(component).icon)
            assertEquals(JBUI.scale(14), icon.iconHeight)
            assertEquals(JBUI.scale(14), icon.iconWidth)
        } finally {
            component.dispose()
        }
    }

    @Test
    fun `loads both logo theme variants`() {
        assertNotNull(javaClass.getResource("/dev/local/opencode/usage/icons/opencode.svg"))
        assertNotNull(javaClass.getResource("/dev/local/opencode/usage/icons/opencode_dark.svg"))
    }

    @Test
    fun `platform resolves dark logo variant`() {
        val light = IconLoader.getIcon("/dev/local/opencode/usage/icons/opencode.svg", javaClass)
        val dark = IconLoader.getDarkIcon(light, true)
        assertNotNull(dark)
        assertNotSame(light, dark)
    }

    private fun logoOf(component: UsageWidgetComponent): JLabel =
        requireNotNull(findLabelByName(component, UsageWidgetComponent.LOGO_NAME))

    private fun findLabelByName(root: Container, name: String): JLabel? {
        for (child in root.components) {
            if (child is JLabel && child.name == name) return child
            if (child is Container) findLabelByName(child, name)?.let { return it }
        }
        return null
    }
}
