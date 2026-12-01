package com.example.lumina.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppPreferencesTest {

    @Test
    fun dnsProviderFromName_mapsKnownAndCustomProviders() {
        assertEquals(DnsProvider.Cloudflare, DnsProvider.fromName("Cloudflare"))
        assertEquals(DnsProvider.Google, DnsProvider.fromName("Google"))
        assertEquals(DnsProvider.AdGuard, DnsProvider.fromName("AdGuard"))
        assertEquals(DnsProvider.Quad9, DnsProvider.fromName("Quad9"))
        assertEquals(DnsProvider.System, DnsProvider.fromName("System"))

        val custom = DnsProvider.fromName("Custom", "https://dns.example/dns-query")
        assertTrue(custom is DnsProvider.Custom)
        assertEquals("https://dns.example/dns-query", custom.uri)
        assertEquals(2, custom.mode)
    }

    @Test
    fun dnsProviderFromName_unknownFallsBackToCloudflare() {
        assertEquals(DnsProvider.Cloudflare, DnsProvider.fromName("UnknownProvider"))
    }

    @Test
    fun searchEngineFromName_mapsKnownAndFallsBackToGoogle() {
        assertEquals(SearchEngine.Google, SearchEngine.fromName("Google"))
        assertEquals(SearchEngine.DuckDuckGo, SearchEngine.fromName("DuckDuckGo"))
        assertEquals(SearchEngine.Brave, SearchEngine.fromName("Brave Search"))
        assertEquals(SearchEngine.Google, SearchEngine.fromName("Other"))
    }

    @Test
    fun autoCloseTimeoutFromMinutes_mapsKnownAndFallsBackToNever() {
        assertEquals(AutoCloseTimeout.Never, AutoCloseTimeout.fromMinutes(0L))
        assertEquals(AutoCloseTimeout.OneMinute, AutoCloseTimeout.fromMinutes(1L))
        assertEquals(AutoCloseTimeout.FiveMinutes, AutoCloseTimeout.fromMinutes(5L))
        assertEquals(AutoCloseTimeout.ThirtyMinutes, AutoCloseTimeout.fromMinutes(30L))
        assertEquals(AutoCloseTimeout.OneHour, AutoCloseTimeout.fromMinutes(60L))
        assertEquals(AutoCloseTimeout.Never, AutoCloseTimeout.fromMinutes(999L))
    }
}
