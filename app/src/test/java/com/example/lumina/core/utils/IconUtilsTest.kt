package com.example.lumina.core.utils

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Radio
import org.junit.Assert.assertEquals
import org.junit.Test

class IconUtilsTest {

    @Test
    fun mediaAndBuildIcons_roundTripViaIconUtils() {
        val icons = listOf(
            Icons.Default.PlayCircle,
            Icons.Default.Movie,
            Icons.Default.MusicNote,
            Icons.Default.Radio,
            Icons.Default.Build
        )
        icons.forEach { icon ->
            val name = IconUtils.getIconName(icon)
            assertEquals(icon, IconUtils.getIconVector(name))
        }
    }
}
