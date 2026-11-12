package org.politisationpopulairefrancaise.core.elections.argent

import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.elections.scrutins.PartialDate
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.VoirTags.at
import org.politisationpopulairefrancaise.core.voir.VoirTags.fields
import org.politisationpopulairefrancaise.core.voir.VoirTags.value

/**
 * What is counted in the activity at Parliament (section 10.7, « Activité au Parlement »). The definition of each
 * count is published with it (texts `elections_activity_*` of the strings of the lot 2); never a rank, never a score.
 */
enum class ActivityKind(val tagValue: String) {
    BILLS_TABLED("propositions-de-loi"),
    AMENDMENTS_TABLED("amendements-deposes"),
    AMENDMENTS_ADOPTED("amendements-adoptes"),
    WRITTEN_QUESTIONS("questions-ecrites"),
    ORAL_QUESTIONS("questions-orales"),
    INTERVENTIONS("interventions"),
    REPORTS("rapports"),
    ;

    companion object {
        fun fromTag(value: String?): ActivityKind? = entries.firstOrNull { it.tagValue == value?.trim() }
    }
}

/** One raw count, with the page it was read from and the day it was read. */
data class ActivityCount(val kind: ActivityKind, val count: Int, val url: String, val readOn: CivilDate)

/**
 * The activity of one person in one assembly over one period (`ppf-type` = `activite-parlementaire`): raw counts with
 * their definition, their source and their date, from data.assemblee-nationale.fr, data.senat.fr or the pages of the
 * European Parliament. Each kind is counted at most once; a kind without a line was not read, never « zéro ».
 */
data class ParliamentaryActivity(
    val article: Article?,
    val person: ContentAddress,
    val assembly: Assembly,
    val from: PartialDate,
    val to: PartialDate?,
    /** In the order of [ActivityKind]. */
    val counts: List<ActivityCount>,
) {
    fun count(kind: ActivityKind): ActivityCount? = counts.firstOrNull { it.kind == kind }

    companion object {
        private val ALLOWED = setOf(MoneyTags.ACTIVITY_ASSEMBLY, MoneyTags.ACTIVITY_PERIOD, MoneyTags.ACTIVITY_COUNT)

        fun from(article: Article): ParliamentaryActivity? {
            if (article.type != ArticleType.ACTIVITE_PARLEMENTAIRE) return null
            val event = article.event
            if (!MoneyFields.onlyAllowed(event, ALLOWED)) return null
            val person = MoneyFields.person(event) ?: return null
            val assembly = Assembly.fromTag(event.value(MoneyTags.ACTIVITY_ASSEMBLY))?.takeIf { it != Assembly.GOVERNMENT } ?: return null
            val period = event.fields(MoneyTags.ACTIVITY_PERIOD).firstOrNull() ?: return null
            val from = PartialDate.parse(period.at(0)) ?: return null
            val to = period.at(1)?.let { PartialDate.parse(it) ?: return null }
            if (to != null && to < from) return null
            val counts = event.fields(MoneyTags.ACTIVITY_COUNT).map { f ->
                ActivityCount(
                    kind = ActivityKind.fromTag(f.at(0)) ?: return null,
                    count = f.at(1)?.toIntOrNull()?.takeIf { it >= 0 } ?: return null,
                    url = f.at(2)?.takeIf(MoneyFields::isHttps) ?: return null,
                    readOn = CivilDate.parseIso(f.at(3)) ?: return null,
                )
            }
            if (counts.isEmpty() || counts.map { it.kind }.distinct().size != counts.size) return null
            // Adopted amendments are some of the tabled ones.
            val tabled = counts.firstOrNull { it.kind == ActivityKind.AMENDMENTS_TABLED }?.count
            val adopted = counts.firstOrNull { it.kind == ActivityKind.AMENDMENTS_ADOPTED }?.count
            if (tabled != null && adopted != null && adopted > tabled) return null
            return ParliamentaryActivity(article, person, assembly, from, to, counts.sortedBy { it.kind.ordinal })
        }
    }
}
