package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.decider.Election
import org.politisationpopulairefrancaise.core.decider.ElectionRound
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.core.time.CivilDate

/**
 * [EXEMPLE] Two fictional polls of two fictional institutes about the fictional election of the example comparator
 * (`content/tests/exemples/decider/comparateur/comparateur-election-exemple.md`), for the tests and the previews of the « Élections »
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

    private fun fictional(
        institute: String,
        fieldwork: Pair<CivilDate, CivilDate>,
        published: CivilDate,
        hypotheses: List<PollHypothesis>,
        measure: PollMeasure = PollMeasure.VOTING_INTENTION,
    ) = PublishedPoll(
        article = null,
        kind = ElectionKind.PRESIDENTIELLE,
        election = Election(ELECTION_ID, ELECTION_LABEL, CivilDate(2027, 3, 7)),
        institute = institute,
        sponsor = "[EXEMPLE] Journal d’exemple",
        fieldworkFrom = fieldwork.first,
        fieldworkTo = fieldwork.second,
        sampleSize = 1_000,
        sampleDescription = "[EXEMPLE] personnes inscrites sur les listes électorales",
        method = "[EXEMPLE] Questionnaire en ligne, méthode des quotas",
        marginsMention = "[EXEMPLE] Marge d’erreur de 1,4 à 3,1 points selon le score",
        noticeUrl = "https://example.org/exemple/notice-" + institute.substringAfterLast(' ').lowercase() + "-" + published.toIso(),
        publishedOn = published,
        publishedBy = "[EXEMPLE] Journal d’exemple",
        publicationUrl = null,
        hypotheses = hypotheses,
        sources = emptyList(),
        measure = measure,
    )

    private fun firstRound(author: String, alex: Int, camille: Int, dominique: Int, sacha: Int, morgan: Int) = PollHypothesis(
        "h1", 1, "[EXEMPLE] Premier tour, cinq candidats testés",
        listOf(
            score("alex-modele", alex, author), score("camille-exemple", camille, author), score("dominique-fictif", dominique, author),
            score("sacha-temoin", sacha, author), PollScore(null, ExampleElectionResults.NAME_WITHOUT_SHEET, PollShare(morgan)),
        ),
    )

    /** The question of the fictional barometer of the institute D, in its exact words. */
    const val TRUST_QUESTION: String = "[EXEMPLE] Faites-vous confiance à cette personnalité ?"

    /** The question of the fictional barometer of the institute A: another question, so another series. */
    const val OPINION_QUESTION: String = "[EXEMPLE] Avez-vous une bonne opinion de cette personnalité ?"

    /**
     * [EXEMPLE] The polls of the curve (section 10.6): the two polls of [polls], a poll of a third institute C, a later
     * poll of the institute A, and three barometers of popularity (two of the institute D on one question, one of the
     * institute A on another). For the tests and the previews of the curve only.
     */
    fun seriesPolls(author: String = EditorialTrust.EXAMPLE_EDITOR): List<PublishedPoll> = polls(author) + listOf(
        fictional("[EXEMPLE] Institut d’exemple C", CivilDate(2026, 11, 6) to CivilDate(2026, 11, 8), CivilDate(2026, 11, 9), listOf(firstRound(author, 240, 275, 230, 150, 105))),
        fictional("[EXEMPLE] Institut d’exemple A", CivilDate(2026, 11, 9) to CivilDate(2026, 11, 10), CivilDate(2026, 11, 11), listOf(firstRound(author, 255, 265, 225, 150, 105))),
        fictional(
            "[EXEMPLE] Institut d’exemple D", CivilDate(2026, 11, 3) to CivilDate(2026, 11, 5), CivilDate(2026, 11, 6),
            listOf(PollHypothesis("q1", null, TRUST_QUESTION, listOf(score("alex-modele", 410, author), score("camille-exemple", 380, author)))),
            PollMeasure.POPULARITY,
        ),
        fictional(
            "[EXEMPLE] Institut d’exemple D", CivilDate(2026, 11, 9) to CivilDate(2026, 11, 10), CivilDate(2026, 11, 11),
            listOf(PollHypothesis("q1", null, TRUST_QUESTION, listOf(score("alex-modele", 400, author), score("camille-exemple", 390, author)))),
            PollMeasure.POPULARITY,
        ),
        fictional(
            "[EXEMPLE] Institut d’exemple A", CivilDate(2026, 11, 7) to CivilDate(2026, 11, 8), CivilDate(2026, 11, 9),
            listOf(PollHypothesis("q1", null, OPINION_QUESTION, listOf(score("alex-modele", 350, author), score("camille-exemple", 420, author)))),
            PollMeasure.POPULARITY,
        ),
    )

    fun seriesCatalog(author: String = EditorialTrust.EXAMPLE_EDITOR): PollCatalog = PollCatalog.of(seriesPolls(author))
}
