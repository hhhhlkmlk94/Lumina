package com.example.lumina

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StartupDiagnosticsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun cleanLaunch_doesNotSelfLock() {
        val store = StartupStateStore(tempFolder.root)
        val startedClean = store.consumePreviousAndStart("attachBaseContext")

        assertTrue(startedClean)
        assertFalse(store.hasPendingCrashReport())
        assertNull(store.consumePendingCrashReport())

        // After UI renders, clearing the stage leaves no pending crash for next launch.
        store.clearStage()
        val nextStore = StartupStateStore(tempFolder.root)
        assertTrue(nextStore.consumePreviousAndStart("attachBaseContext"))
        assertFalse(nextStore.hasPendingCrashReport())
    }

    @Test
    fun crashedPreviousLaunch_surfacesReportOnceAndClearsFiles() {
        val firstStore = StartupStateStore(tempFolder.root)
        assertTrue(firstStore.consumePreviousAndStart("attachBaseContext"))
        firstStore.writeStage("geckoRuntime_create_start")

        // Simulate next launch after abrupt native termination.
        val secondStore = StartupStateStore(tempFolder.root)
        val startedClean = secondStore.consumePreviousAndStart("attachBaseContext")

        assertFalse(startedClean)
        assertTrue(secondStore.hasPendingCrashReport())
        val report = secondStore.consumePendingCrashReport()
        assertNotNull(report)
        assertTrue(report!!.contains("geckoRuntime_create_start"))
        assertFalse(secondStore.hasPendingCrashReport())

        // Subsequent launch starts cleanly again.
        val thirdStore = StartupStateStore(tempFolder.root)
        assertTrue(thirdStore.consumePreviousAndStart("attachBaseContext"))
        assertFalse(thirdStore.hasPendingCrashReport())
    }
}
