package com.medlens.ai.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class GeminiResilienceTest {

    @Test
    fun endpointOrderedRoutesPrefersCloudflareProxyFirstWithDirectFailover() {
        val cfg = GeminiEndpointConfig(
            apiKey = "AIzaSyTestKey123",
            proxyUrl = "https://hieudon-gemini-proxy.mr-quynh91.workers.dev"
        )
        assertEquals(listOf(true, false), cfg.orderedRoutes())
        assertTrue(cfg.isReady)
    }

    @Test
    fun endpointUsesBuiltInProxyWhenPersonalKeyIsBlank() {
        val cfg = GeminiEndpointConfig(
            apiKey = "",
            proxyUrl = ""
        )
        assertTrue(cfg.hasProxyRoute)
        assertEquals(listOf(true), cfg.orderedRoutes())
    }

    @Test
    fun injectFastThinkingConfigAddsMinimalOrZeroThinkingSafely() {
        val base = """{"contents":[],"generationConfig":{"temperature":0.3,"maxOutputTokens":850}}"""

        val minimal = GeminiRepository.injectFastThinkingConfig(base, GeminiRepository.FastThinkingMode.MINIMAL_LEVEL)
        assertTrue(minimal.contains("\"thinkingLevel\":\"minimal\""))
        assertTrue(minimal.contains("\"maxOutputTokens\":850"))

        val zero = GeminiRepository.injectFastThinkingConfig(base, GeminiRepository.FastThinkingMode.ZERO_BUDGET)
        assertTrue(zero.contains("\"thinkingBudget\":0"))
        assertTrue(zero.contains("\"temperature\":0.3"))

        val none = GeminiRepository.injectFastThinkingConfig(base, GeminiRepository.FastThinkingMode.NONE)
        assertEquals(base, none)
        assertFalse(none.contains("thinkingConfig"))
    }

    @Test
    fun formatNetworkErrorProducesFriendlyVietnameseMessages() {
        val dnsMsg = GeminiRepository.formatNetworkError(
            UnknownHostException("Unable to resolve host \"generativelanguage.googleapis.com\"")
        )
        assertTrue(dnsMsg.contains("DNS") || dnsMsg.contains("Wi-Fi"))

        val timeoutMsg = GeminiRepository.formatNetworkError(SocketTimeoutException("timeout"))
        assertTrue(timeoutMsg.contains("thời gian chờ") || timeoutMsg.contains("dự phòng"))
    }
}
