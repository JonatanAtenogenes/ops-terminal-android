package com.opsterminal.app.ui.appearance

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.opsterminal.app.ui.theme.Appearance
import com.opsterminal.app.ui.theme.AppearanceStore
import com.opsterminal.app.ui.theme.OpsPalette
import com.opsterminal.app.ui.theme.OpsStyle
import com.opsterminal.app.ui.theme.appearanceFrom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceTest {

    private class FakeStore(var saved: Appearance = Appearance()) : AppearanceStore {
        override fun load() = saved
        override fun save(appearance: Appearance) {
            saved = appearance
        }
    }

    @Test
    fun `the saved names are restored and unknown ones use the default`() {
        assertEquals(Appearance(OpsPalette.Lcd, OpsStyle.Terminal), appearanceFrom("Lcd", "Terminal"))
        assertEquals(Appearance(OpsPalette.Mojave, OpsStyle.Clean), appearanceFrom(null, null))
        assertEquals(Appearance(OpsPalette.Mojave, OpsStyle.Terminal), appearanceFrom("Removed", "Terminal"))
    }

    @Test
    fun `theme and style are saved without changing each other`() {
        val store = FakeStore()
        val viewModel = AppearanceViewModel(store)

        viewModel.setPalette(OpsPalette.Bone)
        viewModel.setStyle(OpsStyle.Terminal)

        val expected = Appearance(OpsPalette.Bone, OpsStyle.Terminal)
        assertEquals(expected, viewModel.appearance.value)
        assertEquals(expected, store.saved)
        // Same as opening the app again
        assertEquals(expected, AppearanceViewModel(store).appearance.value)
    }

    // WCAG asks for 4.5:1 in normal text
    @Test
    fun `text is readable in every theme and style`() {
        for (palette in OpsPalette.entries) {
            for (style in OpsStyle.entries) {
                val colors = palette.colors(style)
                val pairs = listOf(
                    colors.text to colors.background,
                    colors.text to colors.panel,
                    colors.text to colors.inactive,
                    colors.textDim to colors.background,
                    colors.textDim to colors.panel,
                    colors.accent to colors.background,
                    colors.accent to colors.panel,
                    colors.alert to colors.background,
                    colors.alert to colors.panel,
                    colors.onAccent to colors.accent,
                )
                pairs.forEachIndexed { index, (front, back) ->
                    val ratio = contrast(front, back)
                    assertTrue("$palette $style, pair $index: $ratio", ratio >= 4.5f)
                }
            }
        }
    }

    // A wrong flag would leave the status bar icons invisible
    @Test
    fun `only themes with a light background are marked as light`() {
        for (palette in OpsPalette.entries) {
            for (style in OpsStyle.entries) {
                val isLight = palette.colors(style).background.luminance() > 0.3f
                assertEquals("$palette $style", isLight, palette.isLight)
            }
        }
    }

    private fun contrast(a: Color, b: Color): Float {
        val lighter = maxOf(a.luminance(), b.luminance())
        val darker = minOf(a.luminance(), b.luminance())
        return (lighter + 0.05f) / (darker + 0.05f)
    }
}