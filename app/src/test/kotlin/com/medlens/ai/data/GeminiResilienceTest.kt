package com.medlens.ai.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class GeminiResilienceTest {

    @Test
    fun endpointOrderedRoutesAlwaysIncludesProxyFailoverWhenDirectKeyIsSet() {
        val cfg = GeminiEndpointConfig(
            apiKey = "AIzaSyTestKey123",
            proxyUrl = "https://hieudon-gemini-proxy.mr-quynh91.workers.dev"
        )
        assertEquals(listOf(false, true), cfg.orderedRoutes())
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
    fun formatNetworkErrorProducesFriendlyVietnameseMessages() {
        val dnsMsg = GeminiRepository.formatNetworkError(
            UnknownHostException("Unable to resolve host \"generativelanguage.googleapis.com\"")
        )
        assertTrue(dnsMsg.contains("DNS") || dnsMsg.contains("Wi-Fi"))

        val timeoutMsg = GeminiRepository.formatNetworkError(SocketTimeoutException("timeout"))
        assertTrue(timeoutMsg.contains("thời gian chờ") || timeoutMsg.contains("dự phòng"))
    }
}
