package com.example

import com.example.ui.theme.CinematicRed
import com.example.ui.theme.ObsidianDark
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeAndConfigTest {

    @Test
    fun netflixBlackAndRedPaletteIsConfigured() {
        assertEquals(Color(0xFF000000), ObsidianDark)
        assertEquals(Color(0xFFE50914), CinematicRed)
    }
}
