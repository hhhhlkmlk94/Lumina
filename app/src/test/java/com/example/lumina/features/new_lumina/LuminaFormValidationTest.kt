package com.example.lumina.features.new_lumina

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LuminaFormValidationTest {

    @Test
    fun validateLuminaForm_checksNameAndUrl() {
        assertEquals(LuminaFormError.EmptyName, validateLuminaForm("   ", "https://example.com"))
        assertEquals(LuminaFormError.EmptyUrl, validateLuminaForm("Example", ""))
        assertEquals(LuminaFormError.EmptyUrl, validateLuminaForm("Example", "https://"))
        assertNull(validateLuminaForm("Example", "https://example.com"))
    }

    @Test
    fun newLuminaUiState_defaultsKeepForensicProtectionsEnabled() {
        val state = NewLuminaUiState()
        assertEquals("https://", state.url)
        assertTrue(state.isWebRtcDisabled)
        assertTrue(state.afpEnabled)
        assertTrue(state.randomizeUserAgent)
        assertTrue(state.spoofLocale)
        assertFalse(state.disableJavascript)
        assertNull(state.error)
    }
}
