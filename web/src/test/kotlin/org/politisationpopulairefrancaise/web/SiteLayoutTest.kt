package org.politisationpopulairefrancaise.web

import kotlinx.html.h1
import kotlinx.html.html
import kotlinx.html.stream.createHTML
import org.politisationpopulairefrancaise.core.Space
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SiteLayoutTest {

    private fun render(space: Space? = null): String = createHTML().html {
        siteLayout(pageTitle = "Test", currentSpace = space) {
            h1 { +"Titre de test" }
        }
    }

    @Test
    fun layoutIsFrenchAndAccessible() {
        val html = render()
        assertTrue(html.contains("lang=\"fr\""))
        assertTrue(html.contains("class=\"skip-link\""))
        assertTrue(html.contains("aria-label=\"Navigation principale\""))
        assertTrue(html.contains("<main id=\"contenu\">"))
    }

    @Test
    fun currentRubricAndViewAreMarked() {
        // « En direct » is the first view of « S'informer »: the rubric and its text tab are both marked.
        val live = render(Space.EN_DIRECT)
        assertTrue(live.contains("<a href=\"/en-direct\" class=\"rubric-link\" aria-current=\"page\">"))
        assertTrue(live.contains("<nav class=\"view-tabs\" aria-label=\"Vues de S’informer\">"))
        assertTrue(live.contains("<a href=\"/en-direct\" aria-current=\"page\">En direct</a>"))
        // The rubric of the space opens in the full menu, the others stay closed.
        val html = render(Space.AGIR)
        assertTrue(Regex("<details class=\"menu-rubric\" open").findAll(html).count() == 1)
        assertTrue(html.contains("<a href=\"/agir\" aria-current=\"page\">Pour moi</a>"))
        assertTrue(html.contains("<a href=\"/agenda\">Agenda</a>"))
        // « Vidéos » is open since D-280: a real link, no longer « Bientôt ».
        assertTrue(render(Space.FIL).contains("<a href=\"/fil/videos\">Vidéos</a>"))
        // A page without a rubric (legal pages) has no tabs.
        assertFalse(render().contains("class=\"view-tabs\""))
    }

    @Test
    fun theShellLooksLikeTheApplication() {
        val html = render()
        // The full menu opens without script (a details element); logo, short name, red AIDE, Mon espace.
        val bar = html.substring(html.indexOf("<header class=\"topbar\""), html.indexOf("</header>"))
        assertTrue(bar.contains("<details class=\"menu\"><summary class=\"menu-button\">"))
        assertTrue(bar.contains("aria-label=\"Menu complet\""))
        assertTrue(bar.contains("<span class=\"brand-short\">PPF</span>"))
        assertTrue(bar.contains("<a href=\"/aide\" class=\"help-button\""))
        assertTrue(bar.contains("href=\"/mon-espace\""))
        assertFalse(html.contains("<input"))
        // The icons come from our own sprite; the footer is in columns, without the placeholder of phase 0.
        assertTrue(Regex("<use href=\"/static/icons.svg\\?v=[0-9a-f]+#radio\">").containsMatchIn(html))
        assertTrue(javaClass.classLoader.getResource("static/icons.svg") != null)
        assertTrue(html.contains("class=\"footer-columns\""))
        assertFalse(html.contains("[EXEMPLE]"))
        for (page in LegalPages.ALL) assertTrue(html.contains("href=\"${page.path}\""), page.path)
    }

    @Test
    fun aPageAboutNamedPersonsSaysSoAndStaysOutOfSearchEngines() {
        val html = createHTML().html {
            siteLayout(pageTitle = "Test", personData = PersonDataNotice(org.politisationpopulairefrancaise.core.time.CivilDate(2026, 12, 14), example = true)) { h1 { +"Titre" } }
        }
        assertTrue(html.contains("<meta name=\"robots\" content=\"noindex, nofollow\">"))
        val line = html.substring(html.indexOf("<p class=\"ai-notice\">"), html.indexOf("<h1>"))
        assertTrue(line.contains("Rédigé par l’IA, en cours de relecture"))
        assertTrue(line.contains("Données du 14 décembre 2026"))
        assertTrue(line.contains("<a href=\"/signaler\">Signaler une erreur</a>"))
        assertTrue(line.contains("[EXEMPLE]"))
        // Every page stays out of the search engines for the moment (16 December 2026).
        assertTrue(render().contains("<meta name=\"robots\" content=\"noindex, nofollow\">"))
    }

    @Test
    fun noScriptAndNoExternalResource() {
        val html = render()
        assertFalse(html.contains("<script"))
        // Nothing is loaded from elsewhere: no source or link to another server.
        assertFalse(Regex("""(src|href)="https?://""").containsMatchIn(html))
        // The only absolute address is the preview image of a shared link, on our own domain (D-185).
        val absolute = Regex("""https?://[^"]+""").findAll(html).map { it.value }.toList()
        assertTrue(absolute.all { it.startsWith("https://politisation-populaire-francaise.org/") }, absolute.toString())
    }

    @Test
    fun theSymbolOfPpfIsTheIconOfEveryPage() {
        val html = render()
        assertTrue(html.contains("href=\"/favicon.ico\""))
        assertTrue(html.contains("href=\"/static/favicon-32x32.png\""))
        assertTrue(html.contains("href=\"/static/apple-touch-icon.png\""))
        assertTrue(html.contains("property=\"og:image\" content=\"https://politisation-populaire-francaise.org/static/og-image-1200x630.png\""))
        assertTrue(html.contains("og:image:alt"))
        for (file in listOf("favicon.ico", "favicon-16x16.png", "favicon-32x32.png", "apple-touch-icon.png", "icon-192.png", "icon-512.png", "icon-maskable-192.png", "icon-maskable-512.png", "og-image-1200x630.png")) {
            assertTrue(javaClass.classLoader.getResource("static/$file") != null, "static/$file is served")
        }
        val manifest = javaClass.classLoader.getResource("static/manifest.webmanifest")!!.readText()
        assertTrue(manifest.contains("\"short_name\": \"Politisation\""))
        assertTrue(manifest.contains("/static/icon-maskable-512.png"))
    }

    @Test
    fun theNavigationHasTheFiveRubricsOfTheApplication() {
        // D-242: the same five words in the same order as the application; « Élections » first in the full menu.
        val html = render()
        val start = html.indexOf("<nav class=\"rubrics\"")
        val nav = html.substring(start, html.indexOf("</nav>", start))
        val labels = listOf("S’informer", "Agir", "Carte", "Décider", "Ensemble")
        assertTrue(SiteNavigation.rubrics.map { it.label } == labels)
        val positions = labels.map { nav.indexOf("<span class=\"rubric-label\">$it</span>") }
        assertTrue(positions.all { it >= 0 }, "every label is in the navigation: $positions")
        assertTrue(positions == positions.sorted(), "in this order: $labels")
        val menu = createHTML().html { menuDocument() }
        val body = menu.substring(menu.indexOf("<main"))
        assertTrue(body.indexOf("Élections") in 0 until body.indexOf("S’informer"))
        assertTrue(body.contains("href=\"/agir/appels\""))
        // Every line of the menu page is unfolded.
        assertTrue(Regex("<details class=\"menu-rubric\" open").findAll(body).count() == SiteNavigation.rubrics.count { it.lineCount > 1 })
    }
}
