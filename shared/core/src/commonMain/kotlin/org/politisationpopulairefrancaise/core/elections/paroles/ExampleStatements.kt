package org.politisationpopulairefrancaise.core.elections.paroles

import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.SourceKind

/**
 * [EXEMPLE] Three fictional statements of two fictional candidates of the example comparator and one change of
 * position, for the tests and the previews of the « Élections » rubric only. No real person, no real words, no real
 * medium. They mirror the signed contents `content/decider/elections/declaration-exemple-*.md` and
 * `changement-position-exemple-alex-retraites.md` line by line.
 */
object ExampleStatements {
    const val EARLIER_SLUG: String = "declaration-exemple-alex-retraites-2024"
    const val LATER_SLUG: String = "declaration-exemple-alex-retraites-2026"
    const val OTHER_SLUG: String = "declaration-exemple-camille-sante-2026"
    const val CHANGE_SUBJECT: String = "[EXEMPLE] Âge de départ à la retraite"

    private fun address(slug: String, author: String) = ContentAddress(Article.KIND, author, slug)

    private fun source(name: String, page: String) = listOf(Source(SourceKind.STATEMENT, name, "https://example.org/exemple/$page", CivilDate(2026, 11, 12)))

    /** The three fictional statements with the address each one would have once signed by [author]. */
    fun statementsByAddress(author: String = EditorialTrust.EXAMPLE_EDITOR): Map<ContentAddress, PublicStatement> = mapOf(
        address(EARLIER_SLUG, author) to PublicStatement(
            article = null,
            person = address("alex-modele", author),
            quote = "[EXEMPLE] Je ne toucherai pas à l’âge de départ à la retraite.",
            saidOn = CivilDate(2024, 3, 12),
            context = "[EXEMPLE] Entretien au Journal d’exemple",
            themes = listOf("retraites"),
            sources = source("[EXEMPLE] Journal d’exemple, entretien du 12 mars 2024", "entretien-alex-2024"),
        ),
        address(LATER_SLUG, author) to PublicStatement(
            article = null,
            person = address("alex-modele", author),
            quote = "[EXEMPLE] Il faudra repousser d’un an l’âge de départ à la retraite.",
            saidOn = CivilDate(2026, 9, 30),
            context = "[EXEMPLE] Discours à Exempleville",
            themes = listOf("retraites"),
            sources = source("[EXEMPLE] Texte du discours du 30 septembre 2026", "discours-alex-2026"),
        ),
        address(OTHER_SLUG, author) to PublicStatement(
            article = null,
            person = address("camille-exemple", author),
            quote = "[EXEMPLE] Chaque ville moyenne doit garder une maternité.",
            saidOn = CivilDate(2026, 10, 5),
            context = null,
            themes = listOf("sante", "services-publics"),
            sources = source("[EXEMPLE] Radio d’exemple, émission du 5 octobre 2026", "radio-camille-2026"),
        ),
    )

    /** The fictional change of position: the two statements of the same fictional person on the same subject. */
    fun change(author: String = EditorialTrust.EXAMPLE_EDITOR): PositionChange = PositionChange(
        article = null,
        person = address("alex-modele", author),
        subject = CHANGE_SUBJECT,
        themes = listOf("retraites"),
        earlier = address(EARLIER_SLUG, author),
        later = address(LATER_SLUG, author),
    )

    fun catalog(author: String = EditorialTrust.EXAMPLE_EDITOR): StatementCatalog {
        val byAddress = statementsByAddress(author)
        val addresses = byAddress.entries.associate { (address, statement) -> statement to address }
        return StatementCatalog.of(byAddress.values.toList(), listOf(change(author)), addressOf = { addresses[it] })
    }
}
