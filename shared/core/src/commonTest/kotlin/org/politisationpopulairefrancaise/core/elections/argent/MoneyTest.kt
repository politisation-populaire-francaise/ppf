package org.politisationpopulairefrancaise.core.elections.argent

import org.politisationpopulairefrancaise.core.decider.DeciderTags
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.editorial.ContentOrigin
import org.politisationpopulairefrancaise.core.elections.scrutins.PartialDate
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.VoirTags
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The family « Argent et intérêts » (section 10.7 of the contract): only what the law makes public, copied as published,
 * never a name, an address or an account, never the declaration of assets of a member of Parliament or of a local
 * elected official.
 */
class MoneyTest {
    private val keys = IdentityKeys.generate()
    private val author = keys.publicKey.hex

    private fun address(slug: String) = ContentAddress(Article.KIND, author, slug)
    private val person = listOf(VoirTags.LINK, address("camille-exemple").toString(), "", VoirTags.ROLE_PERSON)

    private fun block(type: ArticleType, tags: List<List<String>>, title: String = "[EXEMPLE] Contenu", slug: String = "contenu", updatedAt: Long = 1_794_000_000): Article {
        val unsigned = Article.build(keys.publicKey, slug, title, null, emptyList(), type, ContentOrigin.HUMAN, 1_793_000_000, updatedAt, "Corps.", extraTags = tags)
        return Article.from(SignedEvent(unsigned.idHex(), unsigned.pubkey, unsigned.createdAt, unsigned.kind, unsigned.tags, unsigned.content, "0".repeat(128)))!!
    }

    @Test
    fun amountsAreReadAsPublishedWithTwoDecimalsAtMost() {
        assertEquals(Amount(763_739), Amount.parse("7 637,39"))
        assertEquals(Amount(763_739), Amount.parse("7637.39 €"))
        assertEquals(Amount(1_146_300), Amount.parse("11 463"))
        assertEquals("7 637,39 €", Amount(763_739).toFrench())
        assertEquals("11 463 €", Amount(1_146_300).toFrench())
        assertEquals("1 240 000 €", Amount(124_000_000).toFrench())
        assertEquals("400 €", Amount(40_000).toFrench())
        assertEquals("7,50 €", Amount(750).toFrench())
        // A sign only where it means something (a net flow); never more than two decimals, never words.
        assertNull(Amount.parse("-45 000"))
        assertEquals(Amount(-4_500_000), Amount.parse("-45 000", signed = true))
        assertEquals("-45 000 €", Amount(-4_500_000).toFrench())
        listOf("7 637,391", "environ 7 600", "", ",5", "7,", null).forEach { assertNull(Amount.parse(it), "$it") }
        assertEquals(Percentage(1250), Percentage.parse("12,5"))
        assertEquals("12,5 %", Percentage(1250).toFrench())
        assertEquals("3 %", Percentage(300).toFrench())
        assertNull(Percentage.parse("100,01"))
    }

    @Test
    fun theOfficialScaleOfADeputyIsReadLineByLineEachWithItsBasis() {
        val page = ExampleMoney.FICHE_7
        fun line(kind: String, label: String, amount: String, basis: String) = listOf(MoneyTags.ALLOWANCE, kind, label, amount, basis, "mois", page, "2026-01")
        val tags = listOf(
            listOf(MoneyTags.MANDATE, "depute"),
            line("indemnite", "Indemnité parlementaire, brute", "7 637,39", "brut"),
            line("indemnite", "Indemnité parlementaire, nette", "5 953,34", "net"),
            line("plafond-cumul", "Plafond des indemnités d’un député qui exerce aussi un mandat local", "2 965,98", "montant"),
            line("frais-mandat", "Dotation de fonctionnement parlementaire, député élu en métropole", "7 238,04", "montant"),
            line("credit-collaborateurs", "Crédit pour rémunérer jusqu’à cinq collaborateurs", "11 463", "montant"),
        )
        val scale = assertNotNull(AllowanceScale.from(block(ArticleType.BAREME, tags, title = "Indemnité et moyens d’un député")))
        assertEquals("depute", scale.mandate)
        assertEquals(Amount(763_739), scale.item(AllowanceKind.ALLOWANCE, AmountBasis.GROSS)?.amount)
        assertEquals(Amount(595_334), scale.item(AllowanceKind.ALLOWANCE, AmountBasis.NET)?.amount)
        assertEquals(2, scale.items(AllowanceKind.ALLOWANCE).size)
        assertEquals(PartialDate(2026, 1), scale.items.first().sourceDate)
        // The means of the mandate are not a salary; the allowance is.
        assertTrue(AllowanceKind.MANDATE_EXPENSES.notASalary && AllowanceKind.STAFF_CREDIT.notASalary)
        assertFalse(AllowanceKind.ALLOWANCE.notASalary)
        // The example built in code gives the same lines as the signed format.
        assertEquals(scale.copy(article = null), ExampleMoney.deputyScale())
        // An unknown kind or basis, an amount with words, no page, the same kind and basis twice: not read.
        assertNull(AllowanceScale.from(block(ArticleType.BAREME, listOf(tags[0], line("prime", "x", "1", "brut")))))
        assertNull(AllowanceScale.from(block(ArticleType.BAREME, listOf(tags[0], line("indemnite", "x", "1", "environ")))))
        assertNull(AllowanceScale.from(block(ArticleType.BAREME, listOf(tags[0], line("indemnite", "x", "sept mille", "brut")))))
        assertNull(AllowanceScale.from(block(ArticleType.BAREME, listOf(tags[0], listOf(MoneyTags.ALLOWANCE, "indemnite", "x", "1", "brut", "mois", "", "2026-01")))))
        assertNull(AllowanceScale.from(block(ArticleType.BAREME, listOf(tags[0], tags[1], tags[1]))))
        assertNull(AllowanceScale.from(block(ArticleType.BAREME, listOf(listOf(MoneyTags.MANDATE, "Député"), tags[1]))))
        assertNull(AllowanceScale.from(block(ArticleType.BAREME, listOf(tags[0]))))
    }

    private val declaration = listOf(MoneyTags.HATVP_DECLARATION, "2024-09-10", "https://example.org/exemple/hatvp-camille-2024", "2024-10-01")
    private val mp = listOf(MoneyTags.QUALITY, "parlementaire")
    private val interests = listOf(
        person, mp, declaration,
        listOf(MoneyTags.INCOME, "[EXEMPLE] Conseillère municipale d’Exempleville", "2022", "4 860"),
        listOf(MoneyTags.INCOME, "[EXEMPLE] Conseillère municipale d’Exempleville", "2023", "4 920"),
        listOf(MoneyTags.INCOME, "[EXEMPLE] Juriste salariée, Société d’exemple", "2023", "38 400"),
        listOf(MoneyTags.DIRECTORSHIP, "[EXEMPLE] Association d’exemple pour le logement", "Présidente bénévole", "2019 à 2024", ""),
        listOf(MoneyTags.HOLDING, "[EXEMPLE] Coopérative d’exemple", "20", "", "400", ""),
    )

    @Test
    fun aDeclarationOfInterestsIsReadAsPublishedAndTheOneOfACandidateIsSaidUnchecked() {
        val read = assertNotNull(InterestsDeclaration.from(block(ArticleType.DECLARATION_INTERETS, interests)))
        assertEquals(address("camille-exemple"), read.person)
        assertEquals(HatvpDeclaration(CivilDate(2024, 9, 10), "https://example.org/exemple/hatvp-camille-2024", CivilDate(2024, 10, 1)), read.declaration)
        assertEquals(listOf(2023, 2022), read.incomesOf("[EXEMPLE] Conseillère municipale d’Exempleville").map { it.year })
        assertEquals(Amount(3_840_000), read.incomesOf("[EXEMPLE] Juriste salariée, Société d’exemple").single().netBeforeTax)
        assertEquals(Holding("[EXEMPLE] Coopérative d’exemple", 20, null, Amount(40_000), null), read.holdings.single())
        assertFalse(read.uncheckedByHatvp)
        assertTrue(read.isExample)
        assertEquals(read.copy(article = null), ExampleMoney.interests(author))
        // A presidential candidate: published by the HATVP without being checked.
        val candidate = assertNotNull(InterestsDeclaration.from(block(ArticleType.DECLARATION_INTERETS, interests.map { if (it == mp) listOf(MoneyTags.QUALITY, "candidat-presidentielle") else it })))
        assertTrue(candidate.uncheckedByHatvp)
        // « Néant » declared for a section, and an income line « néant ».
        val none = assertNotNull(InterestsDeclaration.from(block(ArticleType.DECLARATION_INTERETS, listOf(person, mp, declaration, listOf(MoneyTags.DECLARED_NONE, "participations"), listOf(MoneyTags.INCOME, "[EXEMPLE] Activité", "2023", "neant")))))
        assertEquals(setOf(InterestSection.HOLDINGS), none.declaredNone)
        assertNull(none.incomes.single().netBeforeTax)
        // A section both « néant » and filled is not read.
        assertNull(InterestsDeclaration.from(block(ArticleType.DECLARATION_INTERETS, interests + listOf(listOf(MoneyTags.DECLARED_NONE, "participations")))))
    }

    @Test
    fun aDeclarationWithAFieldForANameAnAddressOrAnAccountIsNeverRead() {
        listOf("ppf-spouse-name", "ppf-conjoint-nom", "ppf-address", "ppf-adresse", "ppf-bank-account", "ppf-compte-bancaire", "ppf-iban", "ppf-banque", "ppf-family", "ppf-collaborator").forEach { field ->
            assertNull(InterestsDeclaration.from(block(ArticleType.DECLARATION_INTERETS, interests + listOf(listOf(field, "[EXEMPLE] Valeur")))), field)
        }
        // Any field the type does not know is refused as well.
        assertNull(InterestsDeclaration.from(block(ArticleType.DECLARATION_INTERETS, interests + listOf(listOf("ppf-commentaire", "[EXEMPLE] Remarque")))))
        // Nothing about the spouse, not even their activity (owner's decision): every such field is refused, so is « néant » for it.
        listOf("ppf-spouse-activity", "ppf-spouse", "ppf-conjoint", "ppf-activite-conjoint", "ppf-partner-activity", "ppf-epouse", "ppf-epoux").forEach { field ->
            assertNull(InterestsDeclaration.from(block(ArticleType.DECLARATION_INTERETS, interests + listOf(listOf(field, "[EXEMPLE] Enseignant")))), field)
        }
        assertNull(InterestsDeclaration.from(block(ArticleType.DECLARATION_INTERETS, listOf(person, mp, declaration, listOf(MoneyTags.DECLARED_NONE, "conjoint")))))
        assertEquals(listOf("revenus", "fonctions", "participations"), InterestSection.entries.map { it.tagValue })
        // An unknown quality, no declaration page, an income year that is not a year, a holding with words.
        assertNull(InterestsDeclaration.from(block(ArticleType.DECLARATION_INTERETS, interests.map { if (it == mp) listOf(MoneyTags.QUALITY, "maire") else it })))
        assertNull(InterestsDeclaration.from(block(ArticleType.DECLARATION_INTERETS, interests - setOf(declaration))))
        assertNull(InterestsDeclaration.from(block(ArticleType.DECLARATION_INTERETS, listOf(person, mp, declaration, listOf(MoneyTags.INCOME, "[EXEMPLE] Activité", "23", "100")))))
        assertNull(InterestsDeclaration.from(block(ArticleType.DECLARATION_INTERETS, listOf(person, mp, declaration, listOf(MoneyTags.HOLDING, "[EXEMPLE] Société", "beaucoup", "", "", "")))))
    }

    private fun assets(quality: String, url: String = "https://www.hatvp.fr/livraison/dossiers/exemple.pdf", title: String = "Déclaration de patrimoine", totals: List<List<String>> = emptyList()) = block(
        ArticleType.PATRIMOINE,
        listOf(person, listOf(MoneyTags.QUALITY, quality), listOf(MoneyTags.HATVP_DECLARATION, "2026-11-01", url, "")) +
            totals.ifEmpty { listOf(listOf(MoneyTags.ASSET_TOTAL, "immeubles", "320 000"), listOf(MoneyTags.ASSET_TOTAL, "dettes", "180 000")) },
        title = title,
    )

    @Test
    fun theDeclarationOfAssetsOfAMemberOfParliamentOrOfALocalOfficialIsAlwaysRefused() {
        // Article 26 III of the law of 11 October 2013: never published, even one figure.
        assertNull(AssetDeclaration.from(assets("parlementaire")))
        assertNull(AssetDeclaration.from(assets("depute-europeen")))
        assertNull(AssetDeclaration.from(assets("elu-local")))
        assertNull(AssetDeclaration.from(assets("inconnue")))
        // Ministers in office, former ministers, presidential candidates: read, on a page of the HATVP.
        listOf("ministre", "ancien-ministre", "candidat-presidentielle").forEach { quality -> assertNotNull(AssetDeclaration.from(assets(quality)), quality) }
        val candidate = assertNotNull(AssetDeclaration.from(assets("candidat-presidentielle")))
        assertTrue(candidate.uncheckedByHatvp)
        assertEquals(listOf(AssetCategory.REAL_ESTATE, AssetCategory.DEBTS), candidate.totals.keys.toList())
        assertEquals(Amount(18_000_000), candidate.totals[AssetCategory.DEBTS])
        // Not a page of the HATVP: refused; a demonstration may point to example.org, a real content never.
        assertNull(AssetDeclaration.from(assets("ministre", url = "https://journal.example.org/patrimoine")))
        assertNull(AssetDeclaration.from(assets("ministre", url = "https://example.org/exemple/hatvp")))
        assertNotNull(AssetDeclaration.from(assets("ministre", url = "https://example.org/exemple/hatvp", title = "[EXEMPLE] Déclaration de patrimoine")))
        // Only totals by category: a category twice, an unknown category or a detail line is refused.
        assertNull(AssetDeclaration.from(assets("ministre", totals = listOf(listOf(MoneyTags.ASSET_TOTAL, "immeubles", "1"), listOf(MoneyTags.ASSET_TOTAL, "immeubles", "2")))))
        assertNull(AssetDeclaration.from(assets("ministre", totals = listOf(listOf(MoneyTags.ASSET_TOTAL, "maison-de-campagne", "1")))))
        assertNull(AssetDeclaration.from(block(ArticleType.PATRIMOINE, listOf(person, listOf(MoneyTags.QUALITY, "ministre"), listOf(MoneyTags.HATVP_DECLARATION, "2026-11-01", "https://www.hatvp.fr/a.pdf", ""), listOf(MoneyTags.ASSET_TOTAL, "immeubles", "1"), listOf("ppf-asset-detail", "Appartement")))))
        assertNull(AssetDeclaration.from(block(ArticleType.PATRIMOINE, listOf(person, listOf(MoneyTags.QUALITY, "ministre"), listOf(MoneyTags.HATVP_DECLARATION, "2026-11-01", "https://www.hatvp.fr/a.pdf", ""), listOf(MoneyTags.ASSET_TOTAL, "immeubles", "1"), listOf("ppf-adresse", "1 rue d’Exemple")))))
    }

    @Test
    fun aRegisterSaysItsLinesOrThatNothingWasDeclaredOnTheDayItWasRead() {
        val reading = listOf(MoneyTags.REGISTER_READ, "2026-11-12", "https://example.org/exemple/registre")
        val deports = assertNotNull(PersonRegister.from(block(ArticleType.DEPORT, listOf(person, reading, listOf(MoneyTags.DEPORT, "assemblee", "2025-03-04", "[EXEMPLE] Texte sur le logement social", "https://example.org/exemple/deport")))))
        assertEquals(RegisterKind.DEPORTS, deports.kind)
        assertEquals(Deport(Assembly.NATIONAL_ASSEMBLY, CivilDate(2025, 3, 4), "[EXEMPLE] Texte sur le logement social", "https://example.org/exemple/deport"), deports.deports.single())
        assertEquals(RegisterReading(CivilDate(2026, 11, 12), "https://example.org/exemple/registre"), deports.read)
        // Read and empty: « Rien de déclaré au 12 novembre 2026 ».
        val empty = assertNotNull(PersonRegister.from(block(ArticleType.AVIS_RECONVERSION, listOf(person, reading))))
        assertTrue(empty.isEmpty)
        // A gift names its donor only when it is a legal person; the value as published.
        val gift = assertNotNull(PersonRegister.from(block(ArticleType.DON_AVANTAGE, listOf(person, reading, listOf(MoneyTags.GIFT, "2025-06-12", "[EXEMPLE] Invitation", "150 à 300 €", "", "https://example.org/exemple/don"))))).gifts.single()
        assertNull(gift.legalPersonDonor)
        assertEquals("150 à 300 €", gift.valueAsPublished)
        val meeting = assertNotNull(PersonRegister.from(block(ArticleType.REUNION_DECLAREE, listOf(person, reading, listOf(MoneyTags.MEETING, "2025-02-18", "[EXEMPLE] Groupement", "", "https://example.org/exemple/r"))))).meetings.single()
        assertNull(meeting.subject)
        val opinion = assertNotNull(PersonRegister.from(block(ArticleType.AVIS_RECONVERSION, listOf(person, reading, listOf(MoneyTags.RECONVERSION, "2025-01-10", "compatibilite-avec-reserves", "[EXEMPLE] Conseil", "https://example.org/exemple/avis"))))).reconversions.single()
        assertEquals(ReconversionVerdict.WITH_RESERVATIONS, opinion.verdict)
        // Without the day of reading, with a line of another register, an unknown register, a private donor field: not read.
        assertNull(PersonRegister.from(block(ArticleType.DEPORT, listOf(person))))
        assertNull(PersonRegister.from(block(ArticleType.DEPORT, listOf(person, reading, listOf(MoneyTags.GIFT, "2025-06-12", "x", "x", "", "https://example.org/exemple/d")))))
        assertNull(PersonRegister.from(block(ArticleType.DEPORT, listOf(person, reading, listOf(MoneyTags.DEPORT, "mairie", "2025-03-04", "x", "https://example.org/exemple/d")))))
        assertNull(PersonRegister.from(block(ArticleType.DON_AVANTAGE, listOf(person, reading, listOf("ppf-private-donor", "Jean")))))
        assertNull(PersonRegister.from(block(ArticleType.AVIS_RECONVERSION, listOf(person, reading, listOf(MoneyTags.RECONVERSION, "2025-01-10", "compatible", "x", "https://example.org/exemple/avis")))))
        assertEquals(4, ExampleMoney.registers(author).size)
    }

    @Test
    fun campaignAccountsAndTheMoneyOfThePartyAreReadWithTheirDecisionAndTheirPages() {
        val election = listOf(DeciderTags.ELECTION, "election-exemple-precedente", "[EXEMPLE] Élection présidentielle d’exemple précédente", "2022-03-06")
        val decision = listOf(MoneyTags.CAMPAIGN_DECISION, "approuve-apres-reformation", "2022-10-20", "https://example.org/exemple/decision-cnccfp-camille")
        val read = assertNotNull(
            CampaignAccounts.from(
                block(ArticleType.COMPTES_CAMPAGNE, listOf(person, election, decision, listOf(MoneyTags.CAMPAIGN_EXPENSES, "1 240 000"), listOf(MoneyTags.CAMPAIGN_REFUND, "800 000"), listOf(MoneyTags.CAMPAIGN_CEILING, "16 851 000"))),
            ),
        )
        assertEquals(read.copy(article = null), ExampleMoney.campaign(author))
        assertNull(CampaignAccounts.from(block(ArticleType.COMPTES_CAMPAGNE, listOf(person, election))))
        assertNull(CampaignAccounts.from(block(ArticleType.COMPTES_CAMPAGNE, listOf(person, election, decision, listOf(MoneyTags.CAMPAIGN_EXPENSES, "beaucoup")))))
        assertNull(CampaignAccounts.from(block(ArticleType.COMPTES_CAMPAGNE, listOf(person, election, listOf(MoneyTags.CAMPAIGN_DECISION, "valide", "2022-10-20", "https://example.org/exemple/d")))))

        val party = assertNotNull(
            PartyMoney.from(
                block(ArticleType.PRET_FLUX_PARTI, listOf(
                    listOf(VoirTags.LINK, address("alex-modele").toString(), "", VoirTags.ROLE_PERSON),
                    listOf(MoneyTags.LOAN, "2021-11-05", "[EXEMPLE] Banque mutualiste d’exemple", "300 000", "https://example.org/exemple/pret-alex"),
                    listOf(MoneyTags.PARTY_FLOW, "2022", "[EXEMPLE] Parti d’exemple C", "-45 000", "https://example.org/exemple/comptes-parti-c"),
                )),
            ),
        )
        assertEquals(party.copy(article = null), ExampleMoney.partyMoney(author))
        assertNull(PartyMoney.from(block(ArticleType.PRET_FLUX_PARTI, listOf(person))))
        // A loan is never negative; a flow may be.
        assertNull(PartyMoney.from(block(ArticleType.PRET_FLUX_PARTI, listOf(person, listOf(MoneyTags.LOAN, "2021-11-05", "x", "-1", "https://example.org/exemple/p")))))
    }

    @Test
    fun theActivityAtParliamentIsRawCountsWithTheirSourceOncePerKind() {
        fun count(kind: String, value: String, page: String = "https://example.org/exemple/an") = listOf(MoneyTags.ACTIVITY_COUNT, kind, value, page, "2026-11-12")
        val base = listOf(person, listOf(MoneyTags.ACTIVITY_ASSEMBLY, "assemblee"), listOf(MoneyTags.ACTIVITY_PERIOD, "2024-07-18", ""))
        val read = assertNotNull(
            ParliamentaryActivity.from(
                block(ArticleType.ACTIVITE_PARLEMENTAIRE, base + listOf(
                    count("interventions", "141", "https://example.org/exemple/an-camille-interventions"),
                    count("propositions-de-loi", "4", "https://example.org/exemple/an-camille-propositions"),
                    count("amendements-deposes", "312", "https://example.org/exemple/an-camille-amendements"),
                    count("amendements-adoptes", "27", "https://example.org/exemple/an-camille-amendements"),
                    count("questions-ecrites", "58", "https://example.org/exemple/an-camille-questions"),
                )),
            ),
        )
        // In the order of the kinds, whatever the order of the content.
        assertEquals(listOf(ActivityKind.BILLS_TABLED, ActivityKind.AMENDMENTS_TABLED, ActivityKind.AMENDMENTS_ADOPTED, ActivityKind.WRITTEN_QUESTIONS, ActivityKind.INTERVENTIONS), read.counts.map { it.kind })
        assertNull(read.count(ActivityKind.ORAL_QUESTIONS))
        assertNull(read.to)
        assertEquals(read.copy(article = null), ExampleMoney.activity(author))
        // A kind twice, a negative count, more adopted than tabled amendments, a count without its page, the Government: not read.
        assertNull(ParliamentaryActivity.from(block(ArticleType.ACTIVITE_PARLEMENTAIRE, base + listOf(count("rapports", "1"), count("rapports", "2")))))
        assertNull(ParliamentaryActivity.from(block(ArticleType.ACTIVITE_PARLEMENTAIRE, base + listOf(count("rapports", "-1")))))
        assertNull(ParliamentaryActivity.from(block(ArticleType.ACTIVITE_PARLEMENTAIRE, base + listOf(count("amendements-deposes", "3"), count("amendements-adoptes", "4")))))
        assertNull(ParliamentaryActivity.from(block(ArticleType.ACTIVITE_PARLEMENTAIRE, base + listOf(count("rapports", "1", page = "")))))
        assertNull(ParliamentaryActivity.from(block(ArticleType.ACTIVITE_PARLEMENTAIRE, listOf(person, listOf(MoneyTags.ACTIVITY_ASSEMBLY, "gouvernement"), listOf(MoneyTags.ACTIVITY_PERIOD, "2024", "")) + listOf(count("rapports", "1")))))
        assertNull(ParliamentaryActivity.from(block(ArticleType.ACTIVITE_PARLEMENTAIRE, listOf(person, listOf(MoneyTags.ACTIVITY_ASSEMBLY, "senat"), listOf(MoneyTags.ACTIVITY_PERIOD, "2024", "2023")) + listOf(count("rapports", "1")))))
        assertNull(ParliamentaryActivity.from(block(ArticleType.ACTIVITE_PARLEMENTAIRE, base)))
    }

    @Test
    fun theCatalogGivesEachPersonTheirOwnSheetAndOneRegisterOfEachKind() {
        val reading = { day: String -> listOf(MoneyTags.REGISTER_READ, day, "https://example.org/exemple/registre") }
        val older = block(ArticleType.DEPORT, listOf(person, reading("2026-10-01")), slug = "deports-a", updatedAt = 1_793_500_000)
        val newer = block(ArticleType.DEPORT, listOf(person, reading("2026-11-12")), slug = "deports-b")
        val catalog = MoneyCatalog.from(listOf(older, newer, block(ArticleType.DECLARATION_INTERETS, interests, slug = "interets")))
        assertEquals(CivilDate(2026, 11, 12), catalog.registerOf(address("camille-exemple"), RegisterKind.DEPORTS)?.read?.readOn)
        assertEquals(1, catalog.registers.size)
        assertEquals(1, catalog.interestsOf(address("camille-exemple")).size)
        assertTrue(catalog.interestsOf(address("alex-modele")).isEmpty())
        assertNull(catalog.registerOf(address("camille-exemple"), RegisterKind.GIFTS))
        assertEquals(10, MoneyCatalog.TYPES.size)
        val example = ExampleMoney.catalog(author)
        assertEquals("depute", example.scaleOf("depute")?.mandate)
        assertEquals(1, example.assetsOf(address("sacha-temoin")).size)
        assertTrue(example.assetsOf(address("camille-exemple")).isEmpty())
    }
}
