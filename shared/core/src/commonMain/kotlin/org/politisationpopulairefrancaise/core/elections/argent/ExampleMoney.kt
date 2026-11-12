package org.politisationpopulairefrancaise.core.elections.argent

import org.politisationpopulairefrancaise.core.decider.Election
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.core.elections.scrutins.PartialDate
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate

/**
 * [EXEMPLE] The family « Argent et intérêts » of the fictional candidates of the example comparator, for the tests and
 * the previews only. It mirrors the signed contents `content/decider/elections/*-exemple-*.md` of this family; the
 * scale of a deputy is the real one (`bareme-depute.md`, fiche 7 of the Assemblée nationale, January 2026), since it
 * names nobody. No real person, no real declaration, no real figure about a person.
 */
object ExampleMoney {
    const val FICHE_7: String =
        "https://www.assemblee-nationale.fr/dyn/contenu/telechargement/631144/file/Fiche%207%20corrig%C3%A9e%20-%20Situation%20mat%C3%A9rielle%20du%20d%C3%A9put%C3%A9_actualis%C3%A9e%20080126.pdf"

    private fun person(slug: String, author: String) = ContentAddress(Article.KIND, author, slug)
    private fun eur(text: String) = checkNotNull(Amount.parse(text, signed = true))
    private val read = RegisterReading(CivilDate(2026, 11, 12), "https://example.org/exemple/registre")

    /** The official scale of a deputy, as `bareme-depute.md` gives it. */
    fun deputyScale(): AllowanceScale {
        val january = PartialDate(2026, 1)
        fun line(kind: AllowanceKind, label: String, amount: String, basis: AmountBasis) = AllowanceItem(kind, label, eur(amount), basis, AllowancePeriod.MONTH, FICHE_7, january)
        return AllowanceScale(
            article = null,
            mandate = "depute",
            items = listOf(
                line(AllowanceKind.ALLOWANCE, "Indemnité parlementaire, brute", "7 637,39", AmountBasis.GROSS),
                line(AllowanceKind.ALLOWANCE, "Indemnité parlementaire, nette", "5 953,34", AmountBasis.NET),
                line(AllowanceKind.CUMULATION_CEILING, "Plafond des indemnités d’un député qui exerce aussi un mandat local", "2 965,98", AmountBasis.AS_PUBLISHED),
                line(AllowanceKind.MANDATE_EXPENSES, "Dotation de fonctionnement parlementaire, député élu en métropole", "7 238,04", AmountBasis.AS_PUBLISHED),
                line(AllowanceKind.STAFF_CREDIT, "Crédit pour rémunérer jusqu’à cinq collaborateurs", "11 463", AmountBasis.AS_PUBLISHED),
            ),
        )
    }

    fun interests(author: String = EditorialTrust.EXAMPLE_EDITOR): InterestsDeclaration = InterestsDeclaration(
        article = null,
        person = person("camille-exemple", author),
        quality = DeclarantQuality.MEMBER_OF_PARLIAMENT,
        declaration = HatvpDeclaration(CivilDate(2024, 9, 10), "https://example.org/exemple/hatvp-camille-2024", CivilDate(2024, 10, 1)),
        incomes = listOf(
            DeclaredIncome("[EXEMPLE] Conseillère municipale d’Exempleville", 2022, eur("4 860")),
            DeclaredIncome("[EXEMPLE] Conseillère municipale d’Exempleville", 2023, eur("4 920")),
            DeclaredIncome("[EXEMPLE] Juriste salariée, Société d’exemple", 2023, eur("38 400")),
        ),
        directorships = listOf(Directorship("[EXEMPLE] Association d’exemple pour le logement", "Présidente bénévole", "2019 à 2024", null)),
        holdings = listOf(Holding("[EXEMPLE] Coopérative d’exemple", 20, null, eur("400"), null)),
        spouseActivity = SpouseActivity("[EXEMPLE] Enseignant", "[EXEMPLE] Éducation nationale"),
        declaredNone = emptySet(),
    )

    fun assets(author: String = EditorialTrust.EXAMPLE_EDITOR): AssetDeclaration = AssetDeclaration(
        article = null,
        person = person("sacha-temoin", author),
        quality = DeclarantQuality.PRESIDENTIAL_CANDIDATE,
        declaration = HatvpDeclaration(CivilDate(2026, 11, 1), "https://example.org/exemple/hatvp-sacha-temoin-patrimoine", CivilDate(2026, 11, 2)),
        totals = mapOf(
            AssetCategory.REAL_ESTATE to eur("320 000"),
            AssetCategory.LIFE_INSURANCE to eur("45 000"),
            AssetCategory.BANK_DEPOSITS to eur("12 500"),
            AssetCategory.DEBTS to eur("180 000"),
        ),
    )

    fun registers(author: String = EditorialTrust.EXAMPLE_EDITOR): List<PersonRegister> = listOf(
        PersonRegister(
            null, RegisterKind.DEPORTS, person("camille-exemple", author), read,
            deports = listOf(Deport(Assembly.NATIONAL_ASSEMBLY, CivilDate(2025, 3, 4), "[EXEMPLE] Texte sur le logement social, en raison de sa présidence passée d’une association du secteur", "https://example.org/exemple/deport-camille")),
        ),
        PersonRegister(
            null, RegisterKind.GIFTS, person("camille-exemple", author), read,
            gifts = listOf(Gift(CivilDate(2025, 6, 12), "[EXEMPLE] Invitation à un colloque, transport et repas", "150 à 300 €", "[EXEMPLE] Fédération d’exemple", "https://example.org/exemple/don-camille")),
        ),
        PersonRegister(
            null, RegisterKind.MEETINGS, person("sacha-temoin", author), read,
            meetings = listOf(DeclaredMeeting(CivilDate(2025, 2, 18), "[EXEMPLE] Groupement d’exemple des transporteurs", "[EXEMPLE] Règlement sur le fret", "https://example.org/exemple/reunion-sacha")),
        ),
        // Read, and nothing in it: the screen says « Rien de déclaré au 12 novembre 2026 ».
        PersonRegister(null, RegisterKind.RECONVERSIONS, person("dominique-fictif", author), read),
    )

    fun campaign(author: String = EditorialTrust.EXAMPLE_EDITOR): CampaignAccounts = CampaignAccounts(
        article = null,
        person = person("camille-exemple", author),
        election = Election("election-exemple-precedente", "[EXEMPLE] Élection présidentielle d’exemple précédente", CivilDate(2022, 3, 6)),
        decision = CampaignDecision(CampaignVerdict.APPROVED_AFTER_REFORMATION, CivilDate(2022, 10, 20), "https://example.org/exemple/decision-cnccfp-camille"),
        expenses = eur("1 240 000"),
        refund = eur("800 000"),
        ceiling = eur("16 851 000"),
    )

    fun partyMoney(author: String = EditorialTrust.EXAMPLE_EDITOR): PartyMoney = PartyMoney(
        article = null,
        person = person("alex-modele", author),
        loans = listOf(Loan(CivilDate(2021, 11, 5), "[EXEMPLE] Banque mutualiste d’exemple", eur("300 000"), "https://example.org/exemple/pret-alex")),
        flows = listOf(PartyFlow(2022, "[EXEMPLE] Parti d’exemple C", eur("-45 000"), "https://example.org/exemple/comptes-parti-c")),
    )

    fun activity(author: String = EditorialTrust.EXAMPLE_EDITOR): ParliamentaryActivity {
        val day = CivilDate(2026, 11, 12)
        fun count(kind: ActivityKind, value: Int, page: String) = ActivityCount(kind, value, "https://example.org/exemple/$page", day)
        return ParliamentaryActivity(
            article = null,
            person = person("camille-exemple", author),
            assembly = Assembly.NATIONAL_ASSEMBLY,
            from = PartialDate(2024, 7, 18),
            to = null,
            counts = listOf(
                count(ActivityKind.BILLS_TABLED, 4, "an-camille-propositions"),
                count(ActivityKind.AMENDMENTS_TABLED, 312, "an-camille-amendements"),
                count(ActivityKind.AMENDMENTS_ADOPTED, 27, "an-camille-amendements"),
                count(ActivityKind.WRITTEN_QUESTIONS, 58, "an-camille-questions"),
                count(ActivityKind.INTERVENTIONS, 141, "an-camille-interventions"),
            ),
        )
    }

    fun catalog(author: String = EditorialTrust.EXAMPLE_EDITOR): MoneyCatalog = MoneyCatalog(
        scales = listOf(deputyScale()),
        interests = listOf(interests(author)),
        assets = listOf(assets(author)),
        registers = registers(author),
        campaigns = listOf(campaign(author)),
        partyMoney = listOf(partyMoney(author)),
        activities = listOf(activity(author)),
    )
}
