package org.politisationpopulairefrancaise.web

import kotlinx.html.h1
import kotlinx.html.html
import kotlinx.html.stream.createHTML
import org.politisationpopulairefrancaise.core.Space
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Guards the defect of 20 December 2026 (navigation shown as a raw bulleted list): every class carried by the
 * shell of the site (top bar, navigation, tabs, full menu, footer) has a rule in the stylesheet that is served,
 * and every icon it references exists in the sprite.
 */
class SiteStylesheetCoverageTest {

    private val css: String = assertNotNull(javaClass.getResource("/static/site.css")).readText()
    private val sprite: String = assertNotNull(javaClass.getResource("/static/icons.svg")).readText()

    private fun shell(space: Space?): String = createHTML().html {
        siteLayout(pageTitle = "Test", currentSpace = space) { h1 { +"Titre" } }
    }

    private fun menuPage(): String = createHTML().html { menuDocument() }

    private val pages: List<String> by lazy { Space.entries.map { shell(it) } + shell(null) + menuPage() }

    /** Classes used on purpose without a rule of their own (`menu` is the bare wrapper of the unfolding menu). */
    private val withoutRule: Set<String> = setOf("icon", "menu")

    @Test
    fun everyClassOfTheShellHasARuleInTheStylesheet() {
        val used = pages.flatMap { html ->
            Regex("class=\"([^\"]+)\"").findAll(html).flatMap { it.groupValues[1].split(' ') }.toList()
        }.filter { it.isNotBlank() }.toSet() - withoutRule
        val missing = used.filter { name -> !Regex("\\.${Regex.escape(name)}(?![A-Za-z0-9_-])").containsMatchIn(css) }
        assertEquals(emptyList(), missing.sorted(), "classes of the shell without a rule in site.css")
    }

    @Test
    fun everyIconOfTheShellExistsInTheSprite() {
        val names = pages.flatMap { html ->
            Regex("<use href=\"/static/icons.svg(?:\\?v=[0-9a-f]+)?#([a-z0-9-]+)\"").findAll(html).map { it.groupValues[1] }.toList()
        }.toSet()
        assertTrue(names.isNotEmpty())
        val missing = names.filter { !sprite.contains("<symbol id=\"$it\"") }
        assertEquals(emptyList(), missing.sorted(), "icons used but absent from icons.svg")
        // Every rubric and every space has its icon, too.
        val declared = SiteNavigation.rubrics.map { it.icon } + Space.entries.map { SiteNavigation.iconOf(it) }
        assertEquals(emptyList(), declared.filter { !sprite.contains("<symbol id=\"$it\"") }.distinct())
    }

    @Test
    fun theStylesheetAndTheSpriteAreAddressedWithTheirFingerprint() {
        val html = shell(null)
        assertTrue(Regex("href=\"/static/site.css\\?v=[0-9a-f]{12}\"").containsMatchIn(html))
        assertTrue(Regex("/static/icons.svg\\?v=[0-9a-f]{12}#").containsMatchIn(html))
    }
}
