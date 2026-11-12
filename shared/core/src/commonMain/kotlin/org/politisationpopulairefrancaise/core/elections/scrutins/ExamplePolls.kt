package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.decider.Election
import org.politisationpopulairefrancaise.core.decider.ElectionRound
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.core.time.CivilDate

/**
 * [EXEMPLE] Two fictional polls of two fictional institutes about the fictional election of the example comparator
 * (`content/decider/comparateur/comparateur-election-exemple.md`), for the tests and the previews of the « Élections »
 * rubric only. No real institute, no real medium, no real person, no real figure. The application itself reads polls
 * from signed contents (`ppf-type` = `sondage`).
 */
object ExamplePolls {
    const val ELECTION_ID: String = "election-exemple"
    const val ELECTION_LABEL: String = "[EXEMPLE] Élection présidentielle d’exemple"

    /** The rounds of the fictional election, as its comparator sheet gives them: they set the two silent days. */
    val ROUNDS: List<ElectionRound> = listOf(
        ElectionRound(1, CivilDate(2027, 3, 7), CivilDate(2027, 3, 7), 20, 0),
        ElectionRound(2, CivilDate(2027, 3, 21), CivilDate(2027, 3, 20), 20, 0),
    )

    private fun score(slug: String, tenths: Int, author: String) = PollScore(ExampleElectionResults.sheet(slug, author), null, PollShare(tenths))

    /** The two fictional polls; [author] is the key that signed the sheets of the candidates. */
    fun polls(author: String = EditorialTrust.EXAMPLE_EDITOR): List<PublishedPoll> {
        val election = Election(ELECTION_ID, ELECTION_LABEL, CivilDate(2027, 3, 7))
        return listOf(
            PublishedPoll(
                article = null,
                kind = ElectionKind.PRESIDENTIELLE,
                election = election,
                institute = "[EXEMPLE] Institut d’exemple A",
                sponsor = "[EXEMPLE] Journal d’exemple",
                fieldworkFrom = CivilDate(2026, 10, 12),
                fieldworkTo = CivilDate(2026, 10, 13),
                sampleSize = 1_000,
                sampleDescription = "[EXEMPLE] personnes inscrites sur les listes électorales",
                method = "[EXEMPLE] Questionnaire en ligne, méthode des quotas",
                marginsMention = "[EXEMPLE] Marge d’erreur de 1,4 à 3,1 points selon le score",
                noticeUrl = "https://example.org/exemple/notice-sondage-a",
                publishedOn = CivilDate(2026, 10, 15),
                publishedBy = "[EXEMPLE] Journal d’exemple",
                publicationUrl = "https://example.org/exemple/sondage-a",
                hypotheses = listOf(
                    PollHypothesis(
                        "h1", 1, "[EXEMPLE] Premier tour, cinq candidats testés",
                        listOf(
                            score("alex-modele", 245, author), score("camille-exemple", 270, author), score("dominique-fictif", 225, author),
                            score("sacha-temoin", 160, author), PollScore(null, ExampleElectionResults.NAME_WITHOUT_SHEET, PollShare(100)),
                        ),
                    ),
                    PollHypothesis("h2", 2, "[EXEMPLE] Second tour, Camille Exemple et Dominique Fictif", listOf(score("camille-exemple", 510, author), score("dominique-fictif", 490, author))),
                ),
                sources = emptyList(),
            ),
            PublishedPoll(
                article = null,
                kind = ElectionKind.PRESIDENTIELLE,
                election = election,
                institute = "[EXEMPLE] Institut d’exemple B",
                sponsor = "[EXEMPLE] Radio d’exemple",
                fieldworkFrom = CivilDate(2026, 11, 2),
                fieldworkTo = CivilDate(2026, 11, 4),
                sampleSize = 1_503,
                sampleDescription = "[EXEMPLE] personnes inscrites sur les listes électorales",
                method = "[EXEMPLE] Questionnaire en ligne, méthode des quotas",
                marginsMention = "[EXEMPLE] Marge d’erreur de 1,1 à 2,5 points selon le score",
                noticeUrl = "https://example.org/exemple/notice-sondage-b",
                publishedOn = CivilDate(2026, 11, 5),
                publishedBy = "[EXEMPLE] Radio d’exemple",
                publicationUrl = null,
                hypotheses = listOf(
                    PollHypothesis(
                        "h1", 1, "[EXEMPLE] Premier tour, cinq candidats testés",
                        listOf(
                            score("alex-modele", 250, author), score("camille-exemple", 260, author), score("dominique-fictif", 235, author),
                            score("sacha-temoin", 155, author), PollScore(null, ExampleElectionResults.NAME_WITHOUT_SHEET, PollShare(100)),
                        ),
                    ),
                ),
                sources = emptyList(),
            ),
        )
    }

    fun catalog(author: String = EditorialTrust.EXAMPLE_EDITOR): PollCatalog = PollCatalog.of(polls(author))
}
