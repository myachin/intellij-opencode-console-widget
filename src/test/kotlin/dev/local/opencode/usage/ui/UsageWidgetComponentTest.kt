package dev.local.opencode.usage.ui

import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.UIUtil
import dev.local.opencode.usage.domain.UsageSnapshot
import dev.local.opencode.usage.state.UsageStateStore
import dev.local.opencode.usage.state.UsageWidgetState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant

class UsageWidgetComponentTest {
    @Test
    fun `renders ready state`() {
        val store = UsageStateStore()
        store.update(
            UsageWidgetState.Ready(
                UsageSnapshot(
                    spendUsd = BigDecimal("1.19049775"),
                    monthlyPercent = BigDecimal("10.42370815"),
                    monthlyUsedMicroCents = 625422489,
                    monthlyLimitMicroCents = 6000000000,
                    monthlyResetsAt = null,
                    lastUpdated = Instant.parse("2026-12-07T10:00:00Z")
                )
            )
        )
        val component = UsageWidgetComponent(store)
        try {
            val label = requireNotNull(UIUtil.findComponentOfType(component, JBLabel::class.java))
            assertEquals("$1.19 · 10.4%", label.text)
        } finally {
            component.dispose()
        }
    }
}
