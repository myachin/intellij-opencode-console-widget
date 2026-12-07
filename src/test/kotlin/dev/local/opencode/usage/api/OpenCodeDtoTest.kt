package dev.local.opencode.usage.api

import com.google.gson.Gson
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class OpenCodeDtoTest {
    private val gson = Gson()

    @Test
    fun `parses usage summary`() {
        val json = """{"totalRequests":"624","totalCostMicroCents":"119049775","services":[]}"""
        val dto = gson.fromJson(json, UsageSummaryDto::class.java)
        assertEquals("119049775", dto.totalCostMicroCents)
    }

    @Test
    fun `parses month meter`() {
        val json = """{"access":{"meters":{"month":{"limitMicroCents":"6000000000","usedMicroCents":"625422489","resetsAt":"2026-12-24T15:45:03.000Z"}}}}"""
        val dto = gson.fromJson(json, GoStatusDto::class.java)
        assertEquals("6000000000", dto.access?.meters?.month?.limitMicroCents)
        assertEquals("625422489", dto.access?.meters?.month?.usedMicroCents)
        assertEquals("2026-12-24T15:45:03.000Z", dto.access?.meters?.month?.resetsAt)
    }

    @Test
    fun `missing month meter is null`() {
        val dto = gson.fromJson("""{"access":{"meters":{}}}""", GoStatusDto::class.java)
        assertNull(dto.access?.meters?.month)
    }
}
