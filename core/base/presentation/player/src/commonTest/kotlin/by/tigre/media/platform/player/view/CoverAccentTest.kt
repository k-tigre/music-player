package by.tigre.media.platform.player.view

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CoverAccentTest {

    private val covers = listOf(
        Color(0xFFFDD835), Color(0xFFE53935), Color(0xFF1E88E5), Color(0xFF12391A), Color(0xFF8E24AA),
        Color.White, Color.Black, Color(0xFF808080),
    )

    @Test
    fun accentIsReadableOnLightAndDarkSurfaces() {
        listOf(Color(0xFFFAF9FD), Color(0xFF121316)).forEach { surface ->
            covers.forEach { cover ->
                val contrast = cover.readableOn(surface).contrastWith(surface)
                assertTrue(contrast >= 4f, "cover $cover on $surface gives $contrast")
            }
        }
    }

    @Test
    fun readableCoverColorIsKeptAsIs() {
        val color = Color(0xFF6A1B9A)
        assertEquals(color, color.readableOn(Color.White))
    }

    @Test
    fun iconOnAccentIsReadable() {
        covers.forEach { cover ->
            assertTrue(cover.contentColor().contrastWith(cover) >= 3f, "icon on $cover")
        }
    }
}
