package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.text.FrenchText

/*
 * The catalog of the themes of the programme (docs/integration/elections-criteres.md, section 2): six domains,
 * their themes, the sub-themes of each. A PROPOSAL waiting for the owner's answer: the screens read this catalog
 * and nothing else, so the list changes here without touching them. The words are those shown on screen (French,
 * the only language for now); they move to the translated resources with the second language.
 *
 * The identifier of a theme is stable: it is the `ppf-theme` of the positions of « Décider » and, for the fifteen
 * themes of the demands wall, the identifier of the wall. The identifier of a sub-theme is derived from its words
 * and is frozen the day the list is validated.
 */

/** The domains of the programme, from the owner's own words (« mesures sociales, économiques, environnementales »). */
enum class ProgrammeDomain(val id: String) {
    SOCIAL("social"),
    ECONOMY("economie"),
    ENVIRONMENT("environnement"),
    INSTITUTIONS("institutions"),
    WORLD("europe-et-monde"),
    TERRITORIES("culture-et-territoires"),
    OTHER("autres"),
    ;

    companion object {
        /** The domain of a theme in the default catalog; a theme nobody listed goes to [OTHER], never dropped. */
        fun of(theme: String): ProgrammeDomain = ProgrammeCatalog.DEFAULT.theme(theme)?.domain ?: OTHER
    }
}

/** A precision of a theme. */
data class ProgrammeSubTheme(val id: String, val label: String)

/** One theme: its stable identifier, its domain, its words and its sub-themes, in their order. */
data class ProgrammeTheme(val id: String, val domain: ProgrammeDomain, val label: String, val subThemes: List<ProgrammeSubTheme>)

class ProgrammeCatalog(val themes: List<ProgrammeTheme>) {
    private val byId: Map<String, ProgrammeTheme> = themes.associateBy { it.id }

    init {
        require(byId.size == themes.size) { "A theme is listed once" }
        themes.forEach { theme -> require(theme.subThemes.map { it.id }.distinct().size == theme.subThemes.size) { "The sub-themes of ${theme.id} are listed once" } }
    }

    fun theme(id: String): ProgrammeTheme? = byId[id]

    /** The themes by domain, in the order of the domains then of the catalog. */
    val ordered: List<ProgrammeTheme> get() = themes.sortedBy { it.domain.ordinal }

    companion object {
        private fun theme(id: String, domain: ProgrammeDomain, label: String, vararg subThemes: String) =
            ProgrammeTheme(id, domain, label, subThemes.map { ProgrammeSubTheme(FrenchText.fold(it).replace(' ', '-'), it) })

        val DEFAULT: ProgrammeCatalog by lazy {
            ProgrammeCatalog(
                listOf(
                    // Mesures sociales
                    theme("pouvoir-d-achat", ProgrammeDomain.SOCIAL, "Pouvoir d’achat", "Salaires et SMIC", "Prix de l’alimentation", "Prix de l’énergie et des carburants", "Minima sociaux et prestations", "Épargne, crédit et surendettement"),
                    theme("travail", ProgrammeDomain.SOCIAL, "Travail et emploi", "Temps de travail", "Contrats et précarité", "Chômage et assurance chômage", "Conditions de travail et santé au travail", "Droit syndical et négociation collective", "Formation professionnelle et apprentissage", "Égalité salariale", "Emploi des jeunes et des seniors"),
                    theme("retraites", ProgrammeDomain.SOCIAL, "Retraites", "Âge de départ", "Durée de cotisation", "Montant des pensions et minimum vieillesse", "Financement du système", "Pénibilité et carrières longues", "Régimes spéciaux"),
                    theme("sante", ProgrammeDomain.SOCIAL, "Santé", "Hôpital public et urgences", "Déserts médicaux et médecine de ville", "Assurance maladie et reste à charge", "Médicaments", "Santé mentale", "Prévention et santé publique", "Personnels soignants", "Fin de vie"),
                    theme("societe", ProgrammeDomain.SOCIAL, "Société et solidarités", "Famille et petite enfance", "Handicap et autonomie", "Grand âge et dépendance", "Pauvreté et exclusion", "Jeunesse", "Égalité entre les femmes et les hommes", "Lutte contre les discriminations", "Bioéthique"),
                    theme("logement", ProgrammeDomain.SOCIAL, "Logement", "Loyers et encadrement", "Logement social", "Construction et foncier", "Sans-abrisme et hébergement d’urgence", "Rénovation des logements", "Accession à la propriété", "Expulsions et rapports locatifs"),
                    theme("education", ProgrammeDomain.SOCIAL, "Éducation et recherche", "École primaire", "Collège et lycée", "Enseignement professionnel", "Enseignement supérieur et vie étudiante", "Recherche", "Recrutement et salaires des enseignants", "Orientation", "Cantine et périscolaire", "Laïcité à l’école"),
                    theme("services-publics", ProgrammeDomain.SOCIAL, "Services publics", "Services publics de proximité", "Fonction publique", "Guichets et démarches en ligne", "La Poste", "Services publics en zone rurale et dans les quartiers"),
                    // Mesures économiques
                    theme("economie", ProgrammeDomain.ECONOMY, "Économie et entreprises", "Industrie et réindustrialisation", "Petites entreprises, artisans et indépendants", "Commerce extérieur et protection des marchés", "Concurrence et régulation", "Banques et finance", "Nationalisations et privatisations", "Économie sociale et solidaire", "Tourisme"),
                    theme("fiscalite", ProgrammeDomain.ECONOMY, "Fiscalité", "Impôt sur le revenu", "Patrimoine et successions", "TVA et taxes sur la consommation", "Fiscalité des entreprises", "Fraude et évasion fiscales", "Niches fiscales", "Fiscalité locale"),
                    theme("finances-publiques", ProgrammeDomain.ECONOMY, "Finances publiques", "Dette et déficit", "Dépense publique", "Financement de la sécurité sociale", "Priorités du budget de l’État"),
                    theme("agriculture", ProgrammeDomain.ECONOMY, "Agriculture et alimentation", "Revenu des agriculteurs", "Modèle agricole et pesticides", "Politique agricole commune", "Alimentation et grande distribution", "Bien-être animal", "Pêche", "Installation et foncier agricole"),
                    theme("transports", ProgrammeDomain.ECONOMY, "Transports et mobilités", "Train", "Transports du quotidien", "Voiture, carburants et routes", "Avion et transport maritime", "Vélo et marche", "Fret et logistique"),
                    theme("numerique", ProgrammeDomain.ECONOMY, "Numérique", "Données personnelles et vie privée", "Intelligence artificielle", "Plateformes et réseaux sociaux", "Souveraineté numérique", "Couverture du territoire et accès au numérique", "Cybersécurité"),
                    // Mesures environnementales
                    theme("environnement", ProgrammeDomain.ENVIRONMENT, "Écologie et climat", "Objectifs climatiques", "Biodiversité et espaces naturels", "Eau", "Pollution de l’air et santé", "Déchets et économie circulaire", "Artificialisation des sols", "Adaptation au changement climatique", "Forêts", "Condition animale"),
                    theme("energie", ProgrammeDomain.ENVIRONMENT, "Énergie", "Nucléaire", "Énergies renouvelables", "Prix et marché de l’électricité et du gaz", "Sobriété et rénovation énergétique", "Énergies fossiles", "Entreprises publiques et réseaux de l’énergie"),
                    // Institutions, libertés, sécurité
                    theme("democratie", ProgrammeDomain.INSTITUTIONS, "Institutions et démocratie", "Référendum et initiative citoyenne", "Mode de scrutin et proportionnelle", "Pouvoirs du Président et du Parlement", "Révision de la Constitution", "Vote blanc, vote obligatoire, droit de vote", "Transparence et lutte contre la corruption", "Lobbies et conflits d’intérêts", "Décentralisation et collectivités", "Statut et cumul des élus", "Conventions citoyennes"),
                    theme("libertes", ProgrammeDomain.INSTITUTIONS, "Libertés publiques", "Droit de manifester", "Liberté de la presse et pluralisme des médias", "Surveillance et fichiers", "Liberté d’association", "Laïcité et cultes", "État d’urgence et mesures d’exception"),
                    theme("securite", ProgrammeDomain.INSTITUTIONS, "Sécurité", "Police et gendarmerie", "Maintien de l’ordre", "Délinquance et prévention", "Terrorisme", "Drogues", "Violences faites aux femmes et aux enfants", "Sécurité civile"),
                    theme("justice", ProgrammeDomain.INSTITUTIONS, "Justice", "Moyens de la justice", "Indépendance de la justice", "Politique pénale et peines", "Prisons", "Justice des mineurs", "Accès au droit"),
                    theme("immigration", ProgrammeDomain.INSTITUTIONS, "Immigration et asile", "Asile", "Immigration de travail", "Titres de séjour et régularisations", "Frontières et éloignement", "Intégration et nationalité", "Mineurs non accompagnés", "Accès aux soins"),
                    // Europe et monde
                    theme("europe", ProgrammeDomain.WORLD, "Europe", "Traités et fonctionnement de l’Union", "Budget européen et règles budgétaires", "Euro et Banque centrale européenne", "Élargissement", "Frontières et espace Schengen", "Politique commerciale de l’Union"),
                    theme("international", ProgrammeDomain.WORLD, "International", "Diplomatie et alliances", "Guerres et conflits en cours", "Aide au développement", "Traités de commerce", "Droits humains dans le monde", "Francophonie"),
                    theme("defense", ProgrammeDomain.WORLD, "Défense", "Budget des armées", "OTAN et défense européenne", "Dissuasion nucléaire", "Service national", "Exportations d’armes", "Opérations extérieures"),
                    // Culture, médias, territoires
                    theme("culture", ProgrammeDomain.TERRITORIES, "Culture, médias et sport", "Audiovisuel public", "Création et intermittents du spectacle", "Patrimoine", "Concentration des médias", "Sport", "Langues régionales"),
                    theme("outre-mer", ProgrammeDomain.TERRITORIES, "Outre-mer", "Vie chère", "Statuts et institutions", "Services publics et santé", "Eau et environnement", "Développement économique"),
                    theme("territoires", ProgrammeDomain.TERRITORIES, "Territoires", "Ruralité", "Quartiers populaires", "Aménagement du territoire"),
                ),
            )
        }
    }
}
