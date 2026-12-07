package dev.local.opencode.usage.ui

import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.UIUtil
import dev.local.opencode.usage.domain.UsageSnapshot
import dev.local.opencode.usage.state.UsageStateStore
import dev.local.opencode.usage.state.UsageWidgetState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant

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
        val component = UsageWidgetComponent(store)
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
        val component = UsageWidgetComponent(store)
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
        val component = UsageWidgetComponent(store) { refreshes++ }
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
        val component = UsageWidgetComponent(store) { refreshes++ }
        try {
            assertEquals(0, refreshes)
        } finally {
            component.dispose()
        }
    }
}
