package org.politisationpopulairefrancaise.core.elections.paroles

import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate

/**
 * [EXEMPLE] Two fictional press mentions about the participation in the votes of two fictional candidates of the
 * example comparator, for the tests and the previews only. No real medium, no real journalist, no real words. They
 * mirror the signed contents `content/decider/elections/mention-presse-exemple-*.md`.
 */
object ExamplePressMentions {
    private fun person(slug: String, author: String) = ContentAddress(Article.KIND, author, slug)

    fun mentions(author: String = EditorialTrust.EXAMPLE_EDITOR): List<PressMention> = listOf(
        PressMention(
            article = null,
            person = person("camille-exemple", author),
            criterion = PressMentionTags.CRITERION_PARTICIPATION,
            medium = "[EXEMPLE] Journal d’exemple",
            publishedOn = CivilDate(2026, 10, 3),
            title = "[EXEMPLE] Les députés d’Exempleville et les votes de l’automne",
            url = "https://example.org/exemple/article-participation-camille",
            quote = "[EXEMPLE] La députée a pris part à la plupart des scrutins publics de la session.",
            author = "[EXEMPLE] Rédaction du Journal d’exemple",
        ),
        PressMention(
            article = null,
            person = person("dominique-fictif", author),
            criterion = PressMentionTags.CRITERION_PARTICIPATION,
            medium = "[EXEMPLE] Radio d’exemple",
            publishedOn = CivilDate(2025, 9, 15),
            title = "[EXEMPLE] Avant son entrée au gouvernement, un député très présent",
            url = "https://example.org/exemple/emission-participation-dominique",
            quote = "[EXEMPLE] Il était souvent dans l’hémicycle les soirs de vote.",
            author = null,
        ),
    )

    fun catalog(author: String = EditorialTrust.EXAMPLE_EDITOR): PressMentionCatalog = PressMentionCatalog.of(mentions(author))
}
