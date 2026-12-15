package org.politisationpopulairefrancaise.core.elections.justice

import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.voir.Fact
import org.politisationpopulairefrancaise.core.voir.FactKind
import org.politisationpopulairefrancaise.core.voir.ProcedureStage
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VoirTags.value

/** The tags of the « Élections » rubric about justice (`docs/integration/elections.md`, section 10.6). */
object JusticeTags {
    /**
     * The domain of a case or of a public accusation: `violences`, `violences-sexistes-sexuelles`, `probite`,
     * `fonctions` or `autres` ([JusticeDomain]). On a case of « Voir » (a fact `affaire`) it is read when the content
     * carries it; the schema of « Voir » must accept it for the database to sign it (not done here: `core/voir/` is not
     * of this lot).
     */
    const val DOMAIN = "ppf-justice-domain"

    /** The domain of a case as the branch `feature/voir-presence` writes it (D-161): `fonctions`, `probite`, `vie-privee`. */
    const val VOIR_CASE_DOMAIN = "ppf-case-domain"
}

/**
 * The domain of a case or of a public accusation (decision of the owner of 12 November 2026, section 10.6: « on
 * inscrit toutes les condamnations, on met en évidence celle concernant les violences, les VSS etc »). The same five
 * words for everyone; the screens show them in full.
 */
enum class JusticeDomain(val tagValue: String) {
    /** « Violences ». */
    VIOLENCE("violences"),

    /** « Violences sexistes et sexuelles ». */
    SEXUAL_VIOLENCE("violences-sexistes-sexuelles"),

    /** « Probité et argent public ». */
    PROBITY("probite"),

    /** « Exercice des fonctions ». */
    DUTIES("fonctions"),

    /** « Autres infractions ». */
    OTHER("autres"),
    ;

    companion object {
        fun fromTag(value: String?): JusticeDomain? = entries.firstOrNull { it.tagValue == value?.trim() }

        /**
         * The domain of a content: its `ppf-justice-domain`, else, for a case written by « Voir », its `ppf-case-domain`
         * when it says one of the domains here (`fonctions`, `probite`). `vie-privee` says nothing of the kind of
         * offence (a violence or another one): it gives no domain. Null when nothing is said: the case is then counted
         * under « Autres infractions » and the signing tool warns the team.
         */
        fun of(event: SignedEvent): JusticeDomain? {
            fromTag(event.value(JusticeTags.DOMAIN))?.let { return it }
            return when (event.value(JusticeTags.VOIR_CASE_DOMAIN)) {
                "probite" -> PROBITY
                "fonctions" -> DUTIES
                else -> null
            }
        }
    }
}

/**
 * The sections of the tab « Affaires judiciaires », in their order: violences and sexist and sexual violences first,
 * highlighted, then the other domains. The same sections for everyone, an empty one said empty.
 */
enum class JusticeSection(val domains: Set<JusticeDomain>) {
    /** « Violences et violences sexistes et sexuelles »: first, with its own title, pictogram and figures. */
    VIOLENCE_AND_SEXUAL_VIOLENCE(setOf(JusticeDomain.VIOLENCE, JusticeDomain.SEXUAL_VIOLENCE)),
    PROBITY(setOf(JusticeDomain.PROBITY)),
    DUTIES(setOf(JusticeDomain.DUTIES)),
    OTHER(setOf(JusticeDomain.OTHER)),
    ;

    val highlighted: Boolean get() = this == VIOLENCE_AND_SEXUAL_VIOLENCE

    companion object {
        /** In the order of the tab. */
        val ORDER: List<JusticeSection> get() = entries

        fun of(domain: JusticeDomain?): JusticeSection = if (domain == null) OTHER else entries.firstOrNull { domain in it.domains } ?: OTHER
    }
}

/**
 * One case of « Voir » seen by the justice of the rubric: its domain and the stage of its procedure. Every
 * conviction is a case, whatever its domain, private-life offences included (conjugal violence, for instance). An
 * amnestied conviction or one erased by rehabilitation is never entered (code pénal, articles 133-11 and 133-16):
 * the database checks it, case by case.
 */
data class JusticeCase(
    /** The fact of « Voir »; null for values built in code (tests, previews). */
    val fact: ContentAddress?,
    val domain: JusticeDomain?,
    val stage: ProcedureStage,
) {
    val section: JusticeSection get() = JusticeSection.of(domain)

    companion object {
        /** A case of « Voir », or null for another kind of fact. */
        fun of(fact: Fact): JusticeCase? {
            if (fact.kind != FactKind.CASE) return null
            val stage = fact.procedure ?: return null
            return JusticeCase(fact.address, JusticeDomain.of(fact.article.event), stage)
        }

        /** Every case of « Voir » about [person]. */
        fun of(voir: VoirCatalog, person: ContentAddress): List<JusticeCase> = voir.factsAbout(person, FactKind.CASE).mapNotNull { of(it) }
    }
}
