package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.decider.Election
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.SourceKind

/**
 * [EXEMPLE] Fictional results of a fictional past election, for the four fictional candidates of the example
 * comparator (`content/tests/exemples/decider/comparateur/comparateur-election-exemple.md`) and one candidate without a sheet in
 * « Voir ». For the tests and the previews of the « Élections » rubric only: the application itself reads the same
 * numbers from the signed content `content/decider/elections/resultats-election-exemple-precedente.md`, which this
 * object mirrors line by line. No real person, no real party, no real count.
 */
object ExampleElectionResults {
    const val ELECTION_ID: String = "election-exemple-precedente"
    const val ELECTION_LABEL: String = "[EXEMPLE] Élection présidentielle d’exemple précédente"

    /** The slugs of the sheets of the four fictional candidates in « Voir », in alphabetical order of their names. */
    val CANDIDATE_SLUGS: List<String> = listOf("camille-exemple", "dominique-fictif", "alex-modele", "sacha-temoin")

    /** The candidate of the fictional election who has no sheet in « Voir »: named by the results only. */
    const val NAME_WITHOUT_SHEET: String = "[EXEMPLE] Morgan Essai"

    /** The address of the sheet of a fictional candidate signed by [author] (the key of the bundled examples by default). */
    fun sheet(slug: String, author: String = EditorialTrust.EXAMPLE_EDITOR): ContentAddress = ContentAddress(Article.KIND, author, slug)

    /** The fictional results; [author] is the key that signed the sheets of the candidates. */
    fun results(author: String = EditorialTrust.EXAMPLE_EDITOR): ElectionResults = ElectionResults(
        article = null,
        kind = ElectionKind.PRESIDENTIELLE,
        election = Election(ELECTION_ID, ELECTION_LABEL, CivilDate(2022, 3, 6)),
        rounds = listOf(
            RoundResults(
                number = 1,
                day = CivilDate(2022, 3, 6),
                registered = 1_000_000,
                voters = 742_000,
                expressed = 720_000,
                scores = listOf(
                    CandidateScore(sheet("alex-modele", author), null, 187_200),
                    CandidateScore(sheet("camille-exemple", author), null, 201_600),
                    CandidateScore(sheet("dominique-fictif", author), null, 165_600),
                    CandidateScore(sheet("sacha-temoin", author), null, 108_000),
                    CandidateScore(null, NAME_WITHOUT_SHEET, 57_600),
                ),
            ),
            RoundResults(
                number = 2,
                day = CivilDate(2022, 3, 20),
                registered = 1_000_000,
                voters = 718_000,
                expressed = 690_000,
                scores = listOf(
                    CandidateScore(sheet("camille-exemple", author), null, 358_800),
                    CandidateScore(sheet("dominique-fictif", author), null, 331_200),
                ),
            ),
        ),
        sources = listOf(
            Source(SourceKind.OFFICIAL_TEXT, "[EXEMPLE] Proclamation des résultats de l’élection d’exemple précédente", "https://example.org/exemple/resultats-election-precedente", CivilDate(2026, 11, 12)),
        ),
    )

    fun catalog(author: String = EditorialTrust.EXAMPLE_EDITOR): ElectionResultsCatalog = ElectionResultsCatalog.of(listOf(results(author)))
}
