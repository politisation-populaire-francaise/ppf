package org.politisationpopulairefrancaise.core.elections.justice

import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.core.elections.scrutins.PartialDate
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.ProcedureStage

/**
 * [EXEMPLE] Fictional justice of the fictional candidates of the example comparator, for the tests and the previews
 * only: two public accusations (mirrored by the signed contents `content/decider/elections/accusation-exemple-*.md`)
 * and a few cases at different stages. No real person, no real medium, no real fact.
 */
object ExampleJustice {
    private fun address(slug: String, author: String) = ContentAddress(Article.KIND, author, slug)

    fun accusations(author: String = EditorialTrust.EXAMPLE_EDITOR): List<PublicAccusation> = listOf(
        PublicAccusation(
            article = null,
            person = address("dominique-fictif", author),
            domain = JusticeDomain.SEXUAL_VIOLENCE,
            nature = AccusationNature.PUBLIC_TESTIMONY,
            date = PartialDate(2026, 9),
            accuser = "[EXEMPLE] Deux anciennes collaboratrices, selon le Journal d’exemple",
            accuserCount = 2,
            source = AccusationSource(
                medium = "[EXEMPLE] Journal d’exemple",
                publishedOn = CivilDate(2026, 9, 18),
                title = "[EXEMPLE] Deux anciennes collaboratrices témoignent",
                url = "https://example.org/exemple/temoignages-dominique",
            ),
            quote = "[EXEMPLE] Elles décrivent des gestes déplacés lors de réunions en 2021.",
            response = AccusationResponse(
                day = CivilDate(2026, 9, 19),
                url = "https://example.org/exemple/reponse-dominique",
                quote = "[EXEMPLE] Je conteste fermement ces accusations.",
            ),
            followUp = AccusationFollowUp(AccusationOutcome.INVESTIGATION, CivilDate(2026, 10, 2), "https://example.org/exemple/enquete-ouverte"),
            case = null,
        ),
        PublicAccusation(
            article = null,
            person = address("alex-modele", author),
            domain = JusticeDomain.PROBITY,
            nature = AccusationNature.PRESS_INVESTIGATION,
            date = PartialDate(2024, 2, 5),
            accuser = "[EXEMPLE] Une enquête de la Radio d’exemple, citant trois conseillers municipaux",
            accuserCount = 3,
            source = AccusationSource(
                medium = "[EXEMPLE] Radio d’exemple",
                publishedOn = CivilDate(2024, 2, 5),
                title = "[EXEMPLE] La vente d’un terrain communal en question",
                url = "https://example.org/exemple/enquete-terrain",
            ),
            quote = null,
            response = null,
            followUp = AccusationFollowUp(AccusationOutcome.ACQUITTAL, CivilDate(2025, 12, 10), "https://example.org/exemple/jugement-relaxe"),
            case = address("affaire-alex-relaxe", author),
        ),
    )

    /**
     * Fictional cases, as [JusticeCase.of] reads them from « Voir »: the acquittal of Alex Modèle (the signed fact
     * `affaire-alex-relaxe`), and, for the counts only, a final conviction for violence, a first-instance conviction
     * under appeal for probity and a case whose domain is not said.
     */
    fun cases(author: String = EditorialTrust.EXAMPLE_EDITOR): List<JusticeCase> = listOf(
        JusticeCase(address("affaire-alex-relaxe", author), JusticeDomain.PROBITY, ProcedureStage.ACQUITTAL),
        JusticeCase(null, JusticeDomain.VIOLENCE, ProcedureStage.FINAL_CONVICTION),
        JusticeCase(null, JusticeDomain.PROBITY, ProcedureStage.APPEAL),
        JusticeCase(null, null, ProcedureStage.INVESTIGATION),
    )
}
