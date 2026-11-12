package org.politisationpopulairefrancaise.core.elections.argent

import org.politisationpopulairefrancaise.core.decider.DeciderTags
import org.politisationpopulairefrancaise.core.decider.Election
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.elections.scrutins.PartialDate
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VoirTags.at
import org.politisationpopulairefrancaise.core.voir.VoirTags.fields
import org.politisationpopulairefrancaise.core.voir.VoirTags.value

// The official scale of the allowances and of the means of a mandate (barème).

/** What a line of a scale is. The means of a mandate are « ce n'est pas un salaire »: the screens say so. */
enum class AllowanceKind(val tagValue: String, val notASalary: Boolean = false) {
    ALLOWANCE("indemnite"),
    FUNCTION_ALLOWANCE("indemnite-fonction"),

    /** The ceiling of cumulated allowances (« écrêtement »). */
    CUMULATION_CEILING("plafond-cumul"),
    MANDATE_EXPENSES("frais-mandat", notASalary = true),
    STAFF_CREDIT("credit-collaborateurs", notASalary = true),
    OTHER_MEANS("autre-moyen", notASalary = true),
    ;

    companion object {
        fun fromTag(value: String?): AllowanceKind? = entries.firstOrNull { it.tagValue == value?.trim() }
    }
}

enum class AllowancePeriod(val tagValue: String) {
    MONTH("mois"),
    YEAR("an"),
    ;

    companion object {
        fun fromTag(value: String?): AllowancePeriod? = entries.firstOrNull { it.tagValue == value?.trim() }
    }
}

/** What an official amount is, exactly as its source says it: gross, net, or neither said. */
enum class AmountBasis(val tagValue: String) {
    GROSS("brut"),
    NET("net"),

    /** The source gives the amount without saying gross or net (a ceiling, a budget of means): never labelled otherwise. */
    AS_PUBLISHED("montant"),
    ;

    companion object {
        fun fromTag(value: String?): AmountBasis? = entries.firstOrNull { it.tagValue == value?.trim() }
    }
}

/** One official amount, for a period, with its page and its date. The gross and the net of one allowance are two lines. */
data class AllowanceItem(
    val kind: AllowanceKind,
    val label: String,
    val amount: Amount,
    val basis: AmountBasis,
    val period: AllowancePeriod,
    val url: String,
    /** The date the source gives to the amount (« janvier 2026 »: the first day of the month). */
    val sourceDate: PartialDate,
)

/**
 * The official scale of one kind of mandate (`ppf-type` = `bareme`): the same amounts for every holder of the mandate,
 * never an individual payslip. [mandate] is an identifier (`depute`, `senateur`, `depute-europeen`, `ministre`…).
 */
data class AllowanceScale(val article: Article?, val mandate: String, val items: List<AllowanceItem>) {
    /** The lines of [kind]: the gross and the net of an allowance, or the one amount of a means. */
    fun items(kind: AllowanceKind): List<AllowanceItem> = items.filter { it.kind == kind }

    fun item(kind: AllowanceKind, basis: AmountBasis): AllowanceItem? = items.firstOrNull { it.kind == kind && it.basis == basis }

    companion object {
        private val ALLOWED = setOf(MoneyTags.MANDATE, MoneyTags.ALLOWANCE)

        fun isMandateId(value: String): Boolean = value.isNotEmpty() && value.all { it in 'a'..'z' || it in '0'..'9' || it == '-' }

        /**
         * `allowance-item: kind | label | amount | basis (brut, net or montant) | period (mois or an) | page (https) | date of
         * the source (AAAA, AAAA-MM or AAAA-MM-JJ)`; one kind and basis once.
         */
        fun from(article: Article): AllowanceScale? {
            if (article.type != ArticleType.BAREME) return null
            val event = article.event
            if (!MoneyFields.onlyAllowed(event, ALLOWED)) return null
            val mandate = event.value(MoneyTags.MANDATE)?.takeIf(::isMandateId) ?: return null
            val items = event.fields(MoneyTags.ALLOWANCE).map { f ->
                val kind = AllowanceKind.fromTag(f.at(0)) ?: return null
                val label = f.at(1) ?: return null
                val amount = Amount.parse(f.at(2)) ?: return null
                val basis = AmountBasis.fromTag(f.at(3)) ?: return null
                val period = AllowancePeriod.fromTag(f.at(4)) ?: return null
                val url = f.at(5)?.takeIf(MoneyFields::isHttps) ?: return null
                val date = PartialDate.parse(f.at(6)) ?: return null
                AllowanceItem(kind, label, amount, basis, period, url, date)
            }
            if (items.isEmpty() || items.map { it.kind to it.basis }.distinct().size != items.size) return null
            return AllowanceScale(article, mandate, items)
        }
    }
}

// Registers kept by the assemblies and the Government: one content per person and register, with the day it was read.

/** A declared abstention (« déport »), copied from its register. */
data class Deport(val register: Assembly, val date: CivilDate, val subject: String, val url: String)

/** A gift, an advantage or an invitation received above the threshold of the register. The donor is named only when it is a legal person. */
data class Gift(val date: CivilDate, val description: String, val valueAsPublished: String, val legalPersonDonor: String?, val url: String)

/** A meeting declared by a member of the European Parliament. */
data class DeclaredMeeting(val date: CivilDate, val organisation: String, val subject: String?, val url: String)

/** The kinds of opinions of the HATVP on a move to the private sector that are public. */
enum class ReconversionVerdict(val tagValue: String) {
    INCOMPATIBLE("incompatibilite"),
    WITH_RESERVATIONS("compatibilite-avec-reserves"),
    ;

    companion object {
        fun fromTag(value: String?): ReconversionVerdict? = entries.firstOrNull { it.tagValue == value?.trim() }
    }
}

/** A public opinion of the HATVP on a move to the private sector: only the incompatible ones and those with reservations are published. */
data class ReconversionOpinion(val date: CivilDate, val verdict: ReconversionVerdict, val activity: String, val url: String)

/** The kind of a register content and what each line is. */
enum class RegisterKind(val type: ArticleType, val lineTag: String) {
    DEPORTS(ArticleType.DEPORT, MoneyTags.DEPORT),
    GIFTS(ArticleType.DON_AVANTAGE, MoneyTags.GIFT),
    MEETINGS(ArticleType.REUNION_DECLAREE, MoneyTags.MEETING),
    RECONVERSIONS(ArticleType.AVIS_RECONVERSION, MoneyTags.RECONVERSION),
}

/**
 * What a register says of one person on the day it was read ([read]): its lines copied as they are, or none, which
 * the screens say « Rien de déclaré au … ». Exactly one kind of line is filled, the one of [kind].
 */
data class PersonRegister(
    val article: Article?,
    val kind: RegisterKind,
    val person: ContentAddress,
    val read: RegisterReading,
    val deports: List<Deport> = emptyList(),
    val gifts: List<Gift> = emptyList(),
    val meetings: List<DeclaredMeeting> = emptyList(),
    val reconversions: List<ReconversionOpinion> = emptyList(),
) {
    val address: ContentAddress? get() = article?.address

    /** Nothing declared on the day of [read]. */
    val isEmpty: Boolean get() = deports.isEmpty() && gifts.isEmpty() && meetings.isEmpty() && reconversions.isEmpty()

    val isExample: Boolean get() = article?.title?.trimStart()?.startsWith(VoirCatalog.EXAMPLE_MARKER) == true

    companion object {
        /**
         * Reads a register; null when the block is not well formed: no person or several, no day of reading with its
         * https page, a line that cannot be read, a line of another register, or a field this family never carries.
         */
        fun from(article: Article): PersonRegister? {
            val kind = RegisterKind.entries.firstOrNull { it.type == article.type } ?: return null
            val event = article.event
            if (!MoneyFields.onlyAllowed(event, setOf(MoneyTags.REGISTER_READ, kind.lineTag))) return null
            val person = MoneyFields.person(event) ?: return null
            val read = MoneyFields.registerReading(event) ?: return null
            val lines = event.fields(kind.lineTag)
            fun day(text: String?) = CivilDate.parseIso(text)
            fun page(text: String?) = text?.takeIf(MoneyFields::isHttps)
            return when (kind) {
                RegisterKind.DEPORTS -> PersonRegister(article, kind, person, read, deports = lines.map { f ->
                    Deport(Assembly.fromTag(f.at(0)) ?: return null, day(f.at(1)) ?: return null, f.at(2) ?: return null, page(f.at(3)) ?: return null)
                })
                RegisterKind.GIFTS -> PersonRegister(article, kind, person, read, gifts = lines.map { f ->
                    Gift(day(f.at(0)) ?: return null, f.at(1) ?: return null, f.at(2) ?: return null, f.at(3), page(f.at(4)) ?: return null)
                })
                RegisterKind.MEETINGS -> PersonRegister(article, kind, person, read, meetings = lines.map { f ->
                    DeclaredMeeting(day(f.at(0)) ?: return null, f.at(1) ?: return null, f.at(2), page(f.at(3)) ?: return null)
                })
                RegisterKind.RECONVERSIONS -> PersonRegister(article, kind, person, read, reconversions = lines.map { f ->
                    ReconversionOpinion(day(f.at(0)) ?: return null, ReconversionVerdict.fromTag(f.at(1)) ?: return null, f.at(2) ?: return null, page(f.at(3)) ?: return null)
                })
            }
        }
    }
}

// The money of a campaign and of the party.

/** The decision of the Commission nationale des comptes de campagne (CNCCFP) on a campaign account. */
enum class CampaignVerdict(val tagValue: String) {
    APPROVED("approuve"),
    APPROVED_AFTER_REFORMATION("approuve-apres-reformation"),
    REJECTED("rejete"),
    ;

    companion object {
        fun fromTag(value: String?): CampaignVerdict? = entries.firstOrNull { it.tagValue == value?.trim() }
    }
}

data class CampaignDecision(val verdict: CampaignVerdict, val date: CivilDate, val url: String)

/** The campaign account of a past election, as the CNCCFP and the Journal officiel publish it. */
data class CampaignAccounts(
    val article: Article?,
    val person: ContentAddress,
    val election: Election,
    val decision: CampaignDecision,
    val expenses: Amount?,
    val refund: Amount?,
    val ceiling: Amount?,
) {
    companion object {
        private val ALLOWED = setOf(DeciderTags.ELECTION, MoneyTags.CAMPAIGN_DECISION, MoneyTags.CAMPAIGN_EXPENSES, MoneyTags.CAMPAIGN_REFUND, MoneyTags.CAMPAIGN_CEILING)

        fun from(article: Article): CampaignAccounts? {
            if (article.type != ArticleType.COMPTES_CAMPAGNE) return null
            val event = article.event
            if (!MoneyFields.onlyAllowed(event, ALLOWED)) return null
            val person = MoneyFields.person(event) ?: return null
            val election = event.fields(DeciderTags.ELECTION).firstOrNull()?.let { f ->
                Election(f.at(0) ?: return null, f.at(1) ?: return null, CivilDate.parseIso(f.at(2)))
            } ?: return null
            val decision = event.fields(MoneyTags.CAMPAIGN_DECISION).firstOrNull()?.let { f ->
                CampaignDecision(CampaignVerdict.fromTag(f.at(0)) ?: return null, CivilDate.parseIso(f.at(1)) ?: return null, f.at(2)?.takeIf(MoneyFields::isHttps) ?: return null)
            } ?: return null
            // A figure that is written but cannot be read makes the whole block unread.
            val expenses = event.value(MoneyTags.CAMPAIGN_EXPENSES)?.let { Amount.parse(it) ?: return null }
            val refund = event.value(MoneyTags.CAMPAIGN_REFUND)?.let { Amount.parse(it) ?: return null }
            val ceiling = event.value(MoneyTags.CAMPAIGN_CEILING)?.let { Amount.parse(it) ?: return null }
            return CampaignAccounts(article, person, election, decision, expenses, refund, ceiling)
        }
    }
}

/** A loan of a legal person to the candidate (loi n° 88-227, article 11-7). */
data class Loan(val date: CivilDate, val lender: String, val amount: Amount, val url: String)

/** The net flow of one year between the candidate and a party, as the published accounts give it (negative: from the candidate to the party). */
data class PartyFlow(val year: Int, val party: String, val net: Amount, val url: String)

/** The loans of legal persons and the flows with the party of one candidate. */
data class PartyMoney(val article: Article?, val person: ContentAddress, val loans: List<Loan>, val flows: List<PartyFlow>) {
    companion object {
        private val ALLOWED = setOf(MoneyTags.LOAN, MoneyTags.PARTY_FLOW)

        fun from(article: Article): PartyMoney? {
            if (article.type != ArticleType.PRET_FLUX_PARTI) return null
            val event = article.event
            if (!MoneyFields.onlyAllowed(event, ALLOWED)) return null
            val person = MoneyFields.person(event) ?: return null
            val loans = event.fields(MoneyTags.LOAN).map { f ->
                Loan(CivilDate.parseIso(f.at(0)) ?: return null, f.at(1) ?: return null, Amount.parse(f.at(2)) ?: return null, f.at(3)?.takeIf(MoneyFields::isHttps) ?: return null)
            }
            val flows = event.fields(MoneyTags.PARTY_FLOW).map { f ->
                PartyFlow(f.at(0)?.takeIf { it.length == 4 }?.toIntOrNull() ?: return null, f.at(1) ?: return null, Amount.parse(f.at(2), signed = true) ?: return null, f.at(3)?.takeIf(MoneyFields::isHttps) ?: return null)
            }
            if (loans.isEmpty() && flows.isEmpty()) return null
            return PartyMoney(article, person, loans, flows)
        }
    }
}
