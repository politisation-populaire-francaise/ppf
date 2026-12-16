package org.politisationpopulairefrancaise.core.decider.reel

import org.politisationpopulairefrancaise.core.publication.ElusDownload
import org.politisationpopulairefrancaise.core.publication.FetchResult
import org.politisationpopulairefrancaise.core.publication.PublicationResult
import org.politisationpopulairefrancaise.core.publication.RemoteEvents
import org.politisationpopulairefrancaise.core.publication.RemoteFilter
import org.politisationpopulairefrancaise.core.elus.ElusDigest
import org.politisationpopulairefrancaise.core.signing.SignedEvent

/**
 * A package of the sheets of Décider made up for the tests: invented persons, parties, measures and acts, every one
 * marked [EXEMPLE], never copied from the real files. `origine` is « ia » so that the package reads as real data.
 */
object DeciderDataFixtures {
    const val INDEX: String = """{
  "schema": "ppf-decider-reel/1",
  "consulte_le": "2026-12-16",
  "personnes": [
    {"slug": "lou-essai", "nom": "[EXEMPLE] Lou Essai", "fichier": "personnes/lou-essai.json"},
    {"slug": "noa-maquette", "nom": "[EXEMPLE] Noa Maquette", "fichier": "personnes/noa-maquette.json"}
  ],
  "partis": [
    {"slug": "parti-essai", "nom": "[EXEMPLE] Parti d’essai", "fichier": "partis/parti-essai.json"}
  ]
}"""

    const val ACTS: String = """{
  "format": "ppf-actes/1",
  "election": "presidentielle-2027",
  "origine": "ia",
  "themes": [{"id": "democratie", "titre": "[EXEMPLE] Démocratie"}],
  "mesures": [{"id": "mesure-essai", "theme": "democratie", "titre": "[EXEMPLE] Mesure d’essai"}],
  "actes": [
    {"id": "lou-1", "candidat": "lou-essai", "mesure": "mesure-essai", "type": "programme", "date": "2026-03",
     "position": "pour", "description": "[EXEMPLE] Inscrit la mesure dans son programme.",
     "source": {"titre": "[EXEMPLE] Programme", "url": "https://example.org/exemple/lou-programme", "consulte": "2026-12-16"}},
    {"id": "noa-1", "candidat": "noa-maquette", "mesure": "mesure-essai", "type": "vote", "date": "2025-11-04",
     "position": "contre", "description": "[EXEMPLE] Vote contre la mesure.",
     "source": {"titre": "[EXEMPLE] Scrutin", "url": "https://example.org/exemple/noa-scrutin", "consulte": "2026-12-16"}}
  ]
}"""

    private fun person(slug: String, name: String, party: String?): String = """{
  "schema": "ppf-decider-reel/1",
  "slug": "$slug",
  "nom": "$name",
  "consulte_le": "2026-12-16",
  "candidature": {"statut": "candidat-declare", "declaree_le": "2026-05-02", "etiquette": "[EXEMPLE] Étiquette",
    "sources": [{"titre": "[EXEMPLE] Annonce", "url": "https://example.org/exemple/$slug-annonce", "consulte_le": "2026-12-16"}]},
  ${if (party != null) "\"parti\": {\"slug\": \"$party\", \"nom\": \"[EXEMPLE] Parti d’essai\"}," else ""}
  "programme": {"statut": "publie", "points": []},
  "actes": [],
  "justice": []
}"""

    val PARTY: String = """{
  "schema": "ppf-decider-reel/1",
  "slug": "parti-essai",
  "nom": "[EXEMPLE] Parti d’essai",
  "personnes": [{"slug": "lou-essai", "nom": "[EXEMPLE] Lou Essai", "statut": "candidat-declare"}],
  "sources": [{"titre": "[EXEMPLE] Page du parti", "url": "https://example.org/exemple/parti-essai"}]
}"""

    /** The files of the package, by name, in the order of the index. */
    fun files(): List<Pair<String, String>> = listOf(
        "index.json" to INDEX,
        "actes.json" to ACTS,
        "personnes/lou-essai.json" to person("lou-essai", "[EXEMPLE] Lou Essai", "parti-essai"),
        "personnes/noa-maquette.json" to person("noa-maquette", "[EXEMPLE] Noa Maquette", null),
        "partis/parti-essai.json" to PARTY,
    )

    /** The package as the server serves it. */
    val PACKAGE: String by lazy { DeciderDataPackage.encode(files()) }
}

/** A server of the package in memory: [online] switches it off, [packageText] null means it holds no real data. */
class FakeDeciderServer(var packageText: String?) : RemoteEvents {
    var online: Boolean = true
    val etags = mutableListOf<String?>()

    override suspend fun publish(event: SignedEvent): PublicationResult = PublicationResult.Accepted(event.id)

    override suspend fun fetch(filter: RemoteFilter): FetchResult = FetchResult.Events(emptyList())

    override suspend fun fetchDeciderData(etag: String?): ElusDownload {
        etags += etag
        if (!online) return ElusDownload.Unavailable()
        val bytes = packageText?.encodeToByteArray() ?: return ElusDownload.UnknownPackage
        return if (etag == ElusDigest.sha256Hex(bytes)) ElusDownload.NotModified else ElusDownload.Body(bytes)
    }
}
