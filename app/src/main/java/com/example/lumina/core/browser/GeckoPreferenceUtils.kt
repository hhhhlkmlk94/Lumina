package com.example.lumina.core.browser

import org.mozilla.geckoview.ExperimentalGeckoViewApi
import org.mozilla.geckoview.GeckoPreferenceController

/**
 * Helper utilities for safely applying Gecko runtime/user preferences.
 */
object GeckoPreferenceUtils {

    /**
     * Safely writes a preference value on GeckoView's user branch, ignoring failures
     * when a preference is unsupported in the current GeckoView build.
     */
    @OptIn(ExperimentalGeckoViewApi::class)
    fun setPrefSafely(name: String, value: Any) {
        runCatching {
            when (value) {
                is Boolean -> GeckoPreferenceController.setGeckoPref(
                    name,
                    value,
                    GeckoPreferenceController.PREF_BRANCH_USER
                )
                is Int -> GeckoPreferenceController.setGeckoPref(
                    name,
                    value,
                    GeckoPreferenceController.PREF_BRANCH_USER
                )
                is String -> GeckoPreferenceController.setGeckoPref(
                    name,
                    value,
                    GeckoPreferenceController.PREF_BRANCH_USER
                )
            }
        }
    }
}
