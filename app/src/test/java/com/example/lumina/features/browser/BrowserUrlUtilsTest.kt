package com.example.lumina.features.browser

import org.junit.Assert.assertEquals
import org.junit.Test

class BrowserUrlUtilsTest {

    private val searchBase = "https://www.google.com/search?q="

    @Test
    fun buildNavigationUrl_handlesSpecialAboutAndDirectUrls() {
        assertEquals("about:config", buildNavigationUrl("about:config", searchBase))
        assertEquals("about:support", buildNavigationUrl("ABOUT:SUPPORT", searchBase))
        assertEquals("https://example.com/a?b=1&c=2", buildNavigationUrl("https://example.com/a?b=1&c=2", searchBase))
        assertEquals("example.org", buildNavigationUrl("  example.org  ", searchBase))
    }

    @Test
    fun buildNavigationUrl_urlEncodesSearchQueriesWithSpacesAndSpecialChars() {
        assertEquals(
            "https://www.google.com/search?q=privacy+browser+%26+test%231",
            buildNavigationUrl("privacy browser & test#1", searchBase)
        )
        assertEquals(
            "https://www.google.com/search?q=%E4%B8%AD%E6%96%87+%E6%B5%8B%E8%AF%95",
            buildNavigationUrl("中文 测试", searchBase)
        )
    }
}
