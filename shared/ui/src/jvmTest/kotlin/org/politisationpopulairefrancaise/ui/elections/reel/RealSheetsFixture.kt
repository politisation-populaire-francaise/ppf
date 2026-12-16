package org.politisationpopulairefrancaise.ui.elections.reel

import org.politisationpopulairefrancaise.core.decider.reel.DeciderDataPackage
import org.politisationpopulairefrancaise.core.elus.ElusDigest
import org.politisationpopulairefrancaise.core.publication.ElusDownload
import org.politisationpopulairefrancaise.core.publication.FetchResult
import org.politisationpopulairefrancaise.core.publication.PublicationResult
import org.politisationpopulairefrancaise.core.publication.RemoteEvents
import org.politisationpopulairefrancaise.core.publication.RemoteFilter
import org.politisationpopulairefrancaise.core.signing.SignedEvent

/**
 * A package of real sheets made up for the tests of the screens: invented persons and parties, every one marked
 * [EXEMPLE], never copied from the real files (the repository is public). One person and one party carry every
 * optional part (career, HATVP, campaign accounts, justice; leaders, bodies, elected members, accounts), the others
 * none, to check that an absent part shows nothing.
 */
object RealSheetsFixture {
    private fun source(slug: String, publisher: String = "[EXEMPLE] Éditeur") =
        """{"editeur": "$publisher", "titre": "[EXEMPLE] Page $slug", "url": "https://example.org/exemple/$slug", "consulte_le": "2026-12-16"}"""

    private val LOU = """{
      "schema": "ppf-decider-reel/1", "slug": "lou-essai", "nom": "[EXEMPLE] Lou Essai", "consulte_le": "2026-12-16",
      "fonction": "[EXEMPLE] Députée de la circonscription d’essai",
      "candidature": {"statut": "candidat-declare", "declaree_le": "2026-05-02", "etiquette": "[EXEMPLE] Parti d’essai", "sources": [${source("lou-annonce")}]},
      "parti": {"slug": "parti-essai", "nom": "[EXEMPLE] Parti d’essai"},
      "programme": {"statut": "publie", "points": [
        {"resume": "[EXEMPLE] Un référendum d’initiative citoyenne", "theme": "[EXEMPLE] Démocratie", "source": ${source("lou-programme")}},
        {"resume": "[EXEMPLE] Un second point de programme", "detail": "[EXEMPLE] Son détail en une phrase.", "source": ${source("lou-programme")}}
      ]},
      "parcours": [
        {"fonction": "[EXEMPLE] Députée", "type": "mandat", "lieu": "[EXEMPLE] Circonscription d’essai", "debut": "2022-06", "en_cours": true, "source": ${source("lou-mandat")}},
        {"fonction": "[EXEMPLE] Conseillère municipale", "type": "mandat", "lieu": "[EXEMPLE] Ville d’essai", "debut": "2014", "fin": "2020", "source": ${source("lou-municipal")}},
        {"fonction": "[EXEMPLE] Sans source", "debut": "2010"}
      ],
      "declarations_hatvp": [{"type": "interets", "mandat": "[EXEMPLE] Députée", "deposee_le": "2022-08-01", "publiee_le": "2022-10-03", "source": ${source("lou-hatvp", "[EXEMPLE] HATVP")}}],
      "comptes_campagne": [{"election": "[EXEMPLE] Législatives", "annee": 2022, "depenses_euros": 41250, "remboursement_euros": 20000, "decision": "approuve", "source": ${source("lou-cnccfp", "[EXEMPLE] CNCCFP")}}],
      "justice": [{"affaire": "[EXEMPLE] Affaire d’essai", "statut": "appel-en-cours", "definitive": false, "domaine": "probite",
        "faits": "[EXEMPLE] Faits reprochés en mots neutres.",
        "etapes": [{"date": "2025-03-10", "instance": "[EXEMPLE] Tribunal d’essai", "description": "[EXEMPLE] Jugement de première instance.", "source_officielle": true, "source": ${source("lou-jugement")}}]}]
    }"""

    private val NOA = """{
      "schema": "ppf-decider-reel/1", "slug": "noa-maquette", "nom": "[EXEMPLE] Noa Maquette", "consulte_le": "2026-12-16",
      "candidature": {"statut": "candidature-evoquee", "sources": [${source("noa-annonce")}]},
      "programme": {"statut": "non-releve", "points": []},
      "justice": []
    }"""

    private val PARTY = """{
      "schema": "ppf-decider-reel/1", "slug": "parti-essai", "nom": "[EXEMPLE] Parti d’essai", "sigle": "PE", "fonde_le": "2016-04",
      "presentation": "[EXEMPLE] Une présentation neutre et courte du parti d’essai.",
      "dirigeants": [
        {"nom": "[EXEMPLE] Lou Essai", "slug": "lou-essai", "fonction": "Présidente", "depuis": "2023-01-15", "source": ${source("parti-direction")}},
        {"nom": "[EXEMPLE] Ancien Dirigeant", "fonction": "Président", "depuis": "2016-04", "jusqu_a": "2023-01-15", "source": ${source("parti-direction")}}
      ],
      "instances": [{"nom": "[EXEMPLE] Bureau national", "role": "[EXEMPLE] Dirige le parti entre deux congrès.", "source": ${source("parti-statuts")}}],
      "elus": [{"mandat": "Députés", "nombre": 12, "au": "2026-12-01", "groupe": "[EXEMPLE] Groupe d’essai", "source": ${source("parti-elus")}}],
      "finances": [
        {"annee": 2024, "aide_publique_euros": 1250000, "recettes_euros": 3400000, "depenses_euros": 3100000, "source": ${source("parti-comptes", "[EXEMPLE] CNCCFP")}},
        {"annee": 2023}
      ],
      "personnes": [
        {"slug": "lou-essai", "nom": "[EXEMPLE] Lou Essai", "statut": "candidat-declare", "fonction": "Présidente"},
        {"slug": "sans-fiche", "nom": "[EXEMPLE] Personne sans fiche"}
      ],
      "sources": [${source("parti")}]
    }"""

    private val BARE_PARTY = """{"schema": "ppf-decider-reel/1", "slug": "parti-nu", "nom": "[EXEMPLE] Parti sans détail", "personnes": [], "sources": []}"""

    private const val ACTS = """{"format": "ppf-actes/1", "election": "presidentielle-2027", "origine": "ia",
      "themes": [{"id": "democratie", "titre": "[EXEMPLE] Démocratie"}],
      "mesures": [{"id": "mesure-essai", "theme": "democratie", "titre": "[EXEMPLE] Mesure d’essai"}],
      "actes": [
        {"id": "lou-1", "candidat": "lou-essai", "mesure": "mesure-essai", "type": "programme", "date": "2026-03", "position": "pour",
         "description": "[EXEMPLE] Inscrit la mesure dans son programme.", "source": {"titre": "[EXEMPLE] Programme", "url": "https://example.org/exemple/lou"}},
        {"id": "noa-1", "candidat": "noa-maquette", "mesure": "mesure-essai", "type": "vote", "date": "2025-11-04", "position": "contre",
         "description": "[EXEMPLE] Vote contre la mesure.", "source": {"titre": "[EXEMPLE] Scrutin", "url": "https://example.org/exemple/noa"}}
      ]}"""

    val PACKAGE: String = DeciderDataPackage.encode(
        listOf(
            "index.json" to """{"schema": "ppf-decider-reel/1", "consulte_le": "2026-12-16",
              "personnes": [{"slug": "lou-essai", "fichier": "personnes/lou-essai.json"}, {"slug": "noa-maquette", "fichier": "personnes/noa-maquette.json"}],
              "partis": [{"slug": "parti-essai", "fichier": "partis/parti-essai.json"}, {"slug": "parti-nu", "fichier": "partis/parti-nu.json"}]}""",
            "actes.json" to ACTS,
            "personnes/lou-essai.json" to LOU,
            "personnes/noa-maquette.json" to NOA,
            "partis/parti-essai.json" to PARTY,
            "partis/parti-nu.json" to BARE_PARTY,
        ),
    )

    /** The sheets of [PACKAGE], read as the application reads them. */
    fun sheets(): RealDeciderSheets = RealDeciderSheets.of(requireNotNull(DeciderDataPackage.read(PACKAGE)))
}

/** A server of the package in memory: [online] switches it off, [packageText] null means it holds no real data. */
class FakeRealServer(var packageText: String?) : RemoteEvents {
    var online = true

    override suspend fun publish(event: SignedEvent): PublicationResult = PublicationResult.Accepted(event.id)

    override suspend fun fetch(filter: RemoteFilter): FetchResult = FetchResult.Events(emptyList())

    override suspend fun fetchDeciderData(etag: String?): ElusDownload {
        if (!online) return ElusDownload.Unavailable()
        val bytes = packageText?.encodeToByteArray() ?: return ElusDownload.UnknownPackage
        return if (etag == ElusDigest.sha256Hex(bytes)) ElusDownload.NotModified else ElusDownload.Body(bytes)
    }
}
