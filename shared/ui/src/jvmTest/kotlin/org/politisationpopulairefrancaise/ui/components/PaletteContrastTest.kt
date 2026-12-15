package org.politisationpopulairefrancaise.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.politisationpopulairefrancaise.ui.theme.DarkPalette
import org.politisationpopulairefrancaise.ui.theme.LightPalette
import org.politisationpopulairefrancaise.ui.theme.PpfPalette
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The tokens of the common card and of the curves, in light and in dark: the card stands out from the page at least as
 * much as the old tint did, stays apart from the colour of what is chosen, keeps every text readable (WCAG 1.4.3), and
 * every colour of a series keeps 3:1 on every background a curve is drawn on (WCAG 1.4.11).
 */
class PaletteContrastTest {

    private val palettes = listOf("light" to LightPalette, "dark" to DarkPalette)

    @Test
    fun theCardStandsOutFromThePageAndStaysApartFromTheChosenTint() {
        palettes.forEach { (mode, palette) ->
            val againstPage = contrast(palette.cardSurface, palette.surface1)
            val tintAgainstPage = contrast(palette.brandTint, palette.surface1)
            assertTrue(againstPage >= tintAgainstPage, "$mode: card $againstPage against the page, the old tint made $tintAgainstPage")
            assertTrue(palette.cardSurface != palette.brandTint, "$mode: the card is never the colour of a chosen chip")
        }
    }

    @Test
    fun everyTextKeeps45To1OnTheCard() {
        palettes.forEach { (mode, palette) ->
            texts(palette).forEach { (name, color) ->
                val ratio = contrast(color, palette.cardSurface)
                assertTrue(ratio >= 4.5, "$mode: $name at $ratio on the card")
            }
        }
    }

    @Test
    fun theColoursOfTheSeriesKeep3To1OnEveryBackground() {
        palettes.forEach { (mode, palette) ->
            val backgrounds = listOf("card" to palette.cardSurface, "page" to palette.surface1, "surface2" to palette.surface2, "brandTint" to palette.brandTint)
            (palette.chartSeries + palette.brand).forEach { color ->
                backgrounds.forEach { (name, background) ->
                    val ratio = contrast(color, background)
                    assertTrue(ratio >= 3.0, "$mode: series colour $color at $ratio on $name")
                }
            }
            assertTrue(palette.chartSeries.toSet().size == palette.chartSeries.size, "$mode: no colour twice")
            assertTrue(palette.brand !in palette.chartSeries, "$mode: the brand colour stays for the average")
        }
    }

    @Test
    fun theRuleOfTheCardAndTheMarkedRailsAreVisibleOnIt() {
        palettes.forEach { (mode, palette) ->
            val ratio = contrast(palette.borderStrong, palette.cardSurface)
            assertTrue(ratio >= 2.4, "$mode: the marked rule at $ratio on the card")
        }
    }

    private fun texts(palette: PpfPalette): List<Pair<String, Color>> = listOf(
        "ink" to palette.ink,
        "inkMuted" to palette.inkMuted,
        "inkSubtle" to palette.inkSubtle,
        "brand" to palette.brand,
        "accent" to palette.accent,
        "accentInk" to palette.accentInk,
        "success" to palette.success,
        "warning" to palette.warning,
    )

    private fun contrast(a: Color, b: Color): Double {
        val (light, dark) = listOf(a.luminance().toDouble(), b.luminance().toDouble()).sortedDescending()
        return (light + 0.05) / (dark + 0.05)
    }
}
