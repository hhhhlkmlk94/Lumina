package com.example.lumina

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StartupDiagnosticsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun cleanLaunch_hasNoPendingCrashReport() {
        val store = StartupStateStore(tempFolder.root)
        assertNull(store.consumePreviousCrash())
        assertFalse(store.hasPendingCrashReport())
        assertNull(store.consumePendingCrashReport())
    }

    @Test
    fun crashedPreviousLaunch_surfacesCrashReportOnceAndClearsFile() {
        val firstStore = StartupStateStore(tempFolder.root)
        assertNull(firstStore.consumePreviousCrash())
        firstStore.writeCrash("java.lang.RuntimeException: boom")

        val secondStore = StartupStateStore(tempFolder.root)
        assertEquals("java.lang.RuntimeException: boom", secondStore.consumePreviousCrash())
        assertTrue(secondStore.hasPendingCrashReport())
        assertEquals("java.lang.RuntimeException: boom", secondStore.consumePendingCrashReport())
        assertFalse(secondStore.hasPendingCrashReport())

        // Subsequent launch starts cleanly again.
        val thirdStore = StartupStateStore(tempFolder.root)
        assertNull(thirdStore.consumePreviousCrash())
        assertFalse(thirdStore.hasPendingCrashReport())
    }
}
