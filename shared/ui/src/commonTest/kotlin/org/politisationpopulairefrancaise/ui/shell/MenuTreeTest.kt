package org.politisationpopulairefrancaise.ui.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.ui.PpfApp
import org.politisationpopulairefrancaise.ui.decider.DeciderTags
import org.politisationpopulairefrancaise.ui.elections.ElectionsDestination
import org.politisationpopulairefrancaise.ui.elections.ElectionsScrutins
import org.politisationpopulairefrancaise.ui.elections.ElectionsTags
import org.politisationpopulairefrancaise.ui.elections.comparateur.ElectionsComparatorTags
import org.politisationpopulairefrancaise.ui.elections.scrutin.ScrutinPageTags
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionKind
import org.politisationpopulairefrancaise.ui.theme.DarkPalette
import org.politisationpopulairefrancaise.ui.theme.LightPalette
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The tree of the menu around the rubric « Élections » (owner's request of 12 November 2026,
 * `docs/integration/elections.md`, sections 2 and 10): the very first rubric, its nine lines in her
 * order, what stands out, and the two lines that left « Se politiser ».
 */
@OptIn(ExperimentalTestApi::class)
class MenuTreeTest {

    private val lines = MenuRubric.ELECTIONS.entries

    @Test
    fun electionsIsTheVeryFirstRubricAndOpensItsSpace() {
        // « Sa place dans le menu : ça doit être la toute première rubrique » (owner, 12 November 2026).
        val rubrics = MenuRubric.entries
        assertEquals(
            listOf(MenuRubric.ELECTIONS, MenuRubric.INFORMER, MenuRubric.COMPRENDRE, MenuRubric.TEMOIGNER, MenuRubric.REVENDIQUER, MenuRubric.UNIR, MenuRubric.POLITISER, MenuRubric.AGIR),
            rubrics.toList(),
        )
        // The same place on the rail of tablets, under the daily entries.
        assertEquals(Space.ELECTIONS, Space.more.first())
        assertEquals(Space.ELECTIONS, MenuRubric.ELECTIONS.home)
        assertEquals(MenuRubric.ELECTIONS, rubricFor(Space.ELECTIONS))
        assertEquals("elections", MenuRubric.ELECTIONS.id)
        assertEquals("elections", Space.ELECTIONS.id)
    }

    @Test
    fun theNineLinesFollowTheOrderOfTheOwnerUnderTheirStableIdentifiers() {
        assertEquals(
            listOf("comparateur", "presidentielle", "legislatives", "europeennes", "regionales", "departementales", "municipales", "outre-mer-etranger", "referendums"),
            lines.map { it.id },
        )
        // The comparator is the home of the rubric: its first line, and what its title opens.
        assertEquals(MenuTarget.Elections(ElectionsDestination.Comparator), lines.first().target)
        assertEquals(lines.first(), MenuRubric.ELECTIONS.opensWhenUnfolded)
        // Every other line opens the page of its ballot, named by the same identifier.
        assertEquals(ElectionsScrutins.ids, lines.drop(1).map { it.id })
        for (line in lines.drop(1)) assertEquals(MenuTarget.Elections(ElectionsDestination.Scrutin(line.id)), line.target)
        assertTrue(lines.all { it.space == Space.ELECTIONS })
        // The other rubrics open nothing by themselves when they unfold.
        for (rubric in MenuRubric.entries - MenuRubric.ELECTIONS) assertEquals(null, rubric.opensWhenUnfolded, rubric.id)
    }

    @Test
    fun thePresidentialElectionAloneIsInRedAndTheHomesStandOut() {
        val accent = MenuRubric.entries.flatMap { it.entries }.filter { it.emphasis == MenuEmphasis.ACCENT }
        assertEquals(listOf("presidentielle"), accent.map { it.id })
        // The comparator stands out exactly as the « Accueil de … » lines do, and nothing else does.
        val homes = MenuRubric.entries.flatMap { it.entries }.filter { it.emphasis == MenuEmphasis.HOME }
        assertEquals(listOf("comparateur", "informer-accueil", "comprendre-accueil", "agir-accueil"), homes.map { it.id })
        for (rubric in MenuRubric.entries) {
            assertTrue(rubric.entries.drop(1).none { it.emphasis == MenuEmphasis.HOME }, "${rubric.id}: a home is the first line")
        }
    }

    @Test
    fun theRedOfThePresidentialElectionIsReadableInLightAndDark() {
        for (palette in listOf(LightPalette, DarkPalette)) {
            // Red in every state, current or not; never the ink of the other lines.
            for (current in listOf(false, true)) assertEquals(palette.accent, subRubricColor(palette, current, soon = false, emphasis = MenuEmphasis.ACCENT))
            assertEquals(palette.ink, subRubricColor(palette, current = false, soon = false, emphasis = MenuEmphasis.HOME))
            assertEquals(palette.inkMuted, subRubricColor(palette, current = false, soon = false, emphasis = MenuEmphasis.NONE))
            // WCAG 2.2 AA for a text of this size: 4.5:1 on the background of the menu.
            for (color in listOf(palette.accent, palette.ink, palette.inkMuted)) {
                assertTrue(contrast(color, palette.surface0) >= 4.5, "contrast ${contrast(color, palette.surface0)} of $color on ${palette.surface0}")
            }
            // The line of the screen on view alone takes the tint of « you are here »; its label, red or ink, stays readable on it.
            assertEquals(palette.brandTint, subRubricBackground(palette, current = true))
            assertEquals(Color.Transparent, subRubricBackground(palette, current = false))
            for (emphasis in MenuEmphasis.entries) {
                val color = subRubricColor(palette, current = true, soon = false, emphasis = emphasis)
                assertTrue(contrast(color, palette.brandTint) >= 4.5, "contrast ${contrast(color, palette.brandTint)} of $color on ${palette.brandTint}")
            }
        }
    }

    @Test
    fun theTwoDuplicatesLeftSePolitiserAndDeciderKeepsItsEntry() {
        assertEquals(listOf("s-engager", "interpeller", "documents"), MenuRubric.POLITISER.entries.map { it.id })
        val ids = MenuRubric.entries.flatMap { it.entries }.map { it.id }
        assertFalse("elections" in ids)
        assertFalse("comparer" in ids)
        assertEquals(ids.size, ids.toSet().size, "every line has its own identifier")
        // The tags of the spaces that only live in the menu: "Décider" by « Interpeller mes élus », « Élections » by its comparator.
        assertEquals("interpeller", spaceTagHolders[Space.DECIDER])
        assertEquals("comparateur", spaceTagHolders[Space.ELECTIONS])
        assertEquals(Space.more.toSet(), spaceTagHolders.keys)
    }

    @Test
    fun theTitleOpensTheComparatorAndEachLineItsPage() = runComposeUiTest {
        // Within the default window of the test (1024 x 768): a taller box would be centred in it and its bottom cut.
        setContent { Box(Modifier.requiredSize(1000.dp, 760.dp)) { PpfApp() } }
        onNodeWithTag(ShellTags.subItem("presidentielle")).assertDoesNotExist()
        onNodeWithTag(rubricTag(MenuRubric.ELECTIONS)).performScrollTo().performClick()
        waitForIdle()
        // The title « Élections » unfolds its lines and shows its home, the comparator.
        onNodeWithTag(ElectionsTags.SCREEN).assertExists()
        onNodeWithTag(ElectionsComparatorTags.PAGE).assertExists()
        val labels = listOf(
            ShellTags.navItem(Space.ELECTIONS) to "Comparateur",
            ShellTags.subItem("presidentielle") to "Élections présidentielles",
            ShellTags.subItem("legislatives") to "Élections législatives",
            ShellTags.subItem("europeennes") to "Élections européennes",
            ShellTags.subItem("regionales") to "Élections régionales",
            ShellTags.subItem("departementales") to "Élections départementales",
            ShellTags.subItem("municipales") to "Élections municipales",
            ShellTags.subItem("outre-mer-etranger") to "Outre-mer et Français de l’étranger",
            ShellTags.subItem("referendums") to "Référendums",
        )
        for ((tag, label) in labels) onNodeWithTag(tag).performScrollTo().assertIsDisplayed().assert(hasText(label))

        onNodeWithTag(ShellTags.subItem("presidentielle")).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(ScrutinPageTags.page(ElectionKind.PRESIDENTIELLE)).assertExists()
        onNodeWithTag(ShellTags.navItem(Space.ELECTIONS)).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(ElectionsComparatorTags.PAGE).assertExists()

        // « Se politiser » lost its two duplicates; "Décider" is still one touch away, nothing built is removed.
        onNodeWithTag(rubricTag(MenuRubric.POLITISER)).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(ShellTags.subItem("elections")).assertDoesNotExist()
        onNodeWithTag(ShellTags.subItem("comparer")).assertDoesNotExist()
        onNodeWithTag(ShellTags.navItem(Space.DECIDER)).performScrollTo().assert(hasText("Interpeller mes élus")).performClick()
        waitForIdle()
        onNodeWithTag(DeciderTags.SCREEN).assertExists()
    }

    @Test
    fun aTabletReachesThePagesOfTheBallotsThroughItsMenu() = runComposeUiTest {
        // A tablet in portrait: the rail shows the spaces, the menu of the top bar their sub-rubrics.
        setContent { Box(Modifier.requiredSize(800.dp, 740.dp)) { PpfApp() } }
        onNodeWithTag(ShellTags.SHELL_MEDIUM).assertExists()
        onNodeWithTag(ShellTags.MENU_BUTTON).performClick()
        waitForIdle()
        onNodeWithTag(rubricTag(MenuRubric.ELECTIONS)).performScrollTo().performClick()
        waitForIdle()
        // The lines keep their own tags there: the rail carries the tag of the space, once.
        onNodeWithTag(ShellTags.navItem(Space.ELECTIONS)).assertExists()
        onNodeWithTag(ShellTags.subItem(ElectionsScrutins.COMPARATOR)).performScrollTo().assertIsDisplayed()
        onNodeWithTag(ShellTags.subItem(ElectionsScrutins.LEGISLATIVES)).performScrollTo().assertIsDisplayed().performClick()
        waitForIdle()
        onNodeWithTag(ScrutinPageTags.page(ElectionKind.LEGISLATIVES)).assertExists()
    }

    private fun contrast(a: Color, b: Color): Double {
        val (light, dark) = listOf(a.luminance().toDouble(), b.luminance().toDouble()).sortedDescending()
        return (light + 0.05) / (dark + 0.05)
    }
}
