package org.politisationpopulairefrancaise.core.elections.argent

import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.signing.ContentAddress

/**
 * Everything of the family « Argent et intérêts », assembled on the device from the trusted editorial contents and
 * downloaded in one block: the server never learns whose money a reader looks at. No total across persons, no rank.
 */
class MoneyCatalog(
    val scales: List<AllowanceScale>,
    val interests: List<InterestsDeclaration>,
    val assets: List<AssetDeclaration>,
    val registers: List<PersonRegister>,
    val campaigns: List<CampaignAccounts>,
    val partyMoney: List<PartyMoney>,
    val activities: List<ParliamentaryActivity>,
) {
    /** The official scale of [mandate] (`depute`, `senateur`…). */
    fun scaleOf(mandate: String): AllowanceScale? = scales.firstOrNull { it.mandate == mandate }

    /** The declarations of interests of [person], the most recently filed first. */
    fun interestsOf(person: ContentAddress): List<InterestsDeclaration> = interests.filter { it.person == person }.sortedByDescending { it.declaration.filedOn }

    /** The published declarations of assets of [person], the most recently filed first. */
    fun assetsOf(person: ContentAddress): List<AssetDeclaration> = assets.filter { it.person == person }.sortedByDescending { it.declaration.filedOn }

    /** The register of [kind] of [person], when it was read. */
    fun registerOf(person: ContentAddress, kind: RegisterKind): PersonRegister? = registers.firstOrNull { it.person == person && it.kind == kind }

    fun campaignsOf(person: ContentAddress): List<CampaignAccounts> = campaigns.filter { it.person == person }.sortedByDescending { it.decision.date }

    fun partyMoneyOf(person: ContentAddress): PartyMoney? = partyMoney.firstOrNull { it.person == person }

    /** The activity of [person] at Parliament, the most recent period first. */
    fun activitiesOf(person: ContentAddress): List<ParliamentaryActivity> = activities.filter { it.person == person }.sortedByDescending { it.from }

    companion object {
        val EMPTY: MoneyCatalog = MoneyCatalog(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())

        /** The editorial types read here, to ask the local copy for them. */
        val TYPES: List<ArticleType> = listOf(
            ArticleType.BAREME, ArticleType.DECLARATION_INTERETS, ArticleType.PATRIMOINE, ArticleType.DEPORT, ArticleType.DON_AVANTAGE,
            ArticleType.REUNION_DECLAREE, ArticleType.AVIS_RECONVERSION, ArticleType.COMPTES_CAMPAGNE, ArticleType.PRET_FLUX_PARTI,
            ArticleType.ACTIVITE_PARLEMENTAIRE,
        )

        /**
         * Builds the catalog from articles already checked (signature, trusted author). Malformed blocks are left
         * out; for a given address only the most recent version counts; for one person, one register of each kind
         * and one party content, the ones updated last.
         */
        fun from(articles: List<Article>): MoneyCatalog {
            val latest = articles.groupBy { it.address }.values.map { versions -> versions.maxBy { it.updatedAt } }.sortedByDescending { it.updatedAt }
            return MoneyCatalog(
                scales = latest.mapNotNull(AllowanceScale::from).distinctBy { it.mandate },
                interests = latest.mapNotNull(InterestsDeclaration::from),
                assets = latest.mapNotNull(AssetDeclaration::from),
                registers = latest.mapNotNull(PersonRegister::from).distinctBy { it.person to it.kind },
                campaigns = latest.mapNotNull(CampaignAccounts::from),
                partyMoney = latest.mapNotNull(PartyMoney::from).distinctBy { it.person },
                activities = latest.mapNotNull(ParliamentaryActivity::from),
            )
        }
    }
}
