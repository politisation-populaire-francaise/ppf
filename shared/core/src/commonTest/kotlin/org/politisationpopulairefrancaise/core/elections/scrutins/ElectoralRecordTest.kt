package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.decider.DeciderTags
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.editorial.ContentOrigin
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.VoirTags
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The dates as their source gives them, and the electoral record of one candidate (sections 10.5 of the contract). */
class ElectoralRecordTest {
    private val keys = IdentityKeys.generate()

    private fun address(slug: String) = ContentAddress(Article.KIND, keys.publicKey.hex, slug)

    private fun record(vararg tags: List<String>, title: String = "[EXEMPLE] Parcours électoral", slug: String = "parcours-exemple-alex-modele", updatedAt: Long = 1_794_000_000): Article {
        val all = listOf(listOf(VoirTags.LINK, address("alex-modele").toString(), "", DeciderTags.ROLE_CANDIDATE)) + tags.toList()
        val unsigned = Article.build(keys.publicKey, slug, title, null, emptyList(), ArticleType.PARCOURS_ELECTORAL, ContentOrigin.HUMAN, 1_793_000_000, updatedAt, "Corps.", extraTags = all)
        return Article.from(SignedEvent(unsigned.idHex(), unsigned.pubkey, unsigned.createdAt, unsigned.kind, unsigned.tags, unsigned.content, "0".repeat(128)))!!
    }

    private fun line(vararg fields: String) = listOf(ElectoralRecordTags.RESULT) + fields.toList()

    @Test
    fun aDateIsKeptAsPreciseAsItsSourceNeverCompleted() {
        assertEquals(PartialDate(2017), PartialDate.parse("2017"))
        assertEquals(PartialDate(2017, 6), PartialDate.parse(" 2017-06 "))
        assertEquals(PartialDate(2017, 6, 18), PartialDate.parse("2017-06-18"))
        listOf("17", "2017-6", "2017-13", "2017-02-30", "2017/06", "juin 2017", "", null).forEach { assertNull(PartialDate.parse(it), "$it") }
        assertEquals("2017", PartialDate(2017).toFrench())
        assertEquals("juin 2017", PartialDate(2017, 6).toFrench())
        assertEquals("18 juin 2017", PartialDate(2017, 6, 18).toFrench())
        assertEquals(listOf("2017", "2017-06", "2017-06-18"), listOf(PartialDate(2017), PartialDate(2017, 6), PartialDate(2017, 6, 18)).map { it.toIso() })
        // The first and the last day it may be: a February of a leap year ends on the 29th.
        assertEquals(CivilDate(2024, 2, 1) to CivilDate(2024, 2, 29), PartialDate(2024, 2).let { it.earliest to it.latest })
        assertEquals(CivilDate(2017, 1, 1) to CivilDate(2017, 12, 31), PartialDate(2017).let { it.earliest to it.latest })
        assertNull(PartialDate(2017, 6).exactDay)
        assertEquals(CivilDate(2017, 6, 18), PartialDate(2017, 6, 18).exactDay)
        // A year comes before its months, a month before its days: sorting never invents an order.
        assertEquals(
            listOf(PartialDate(2017), PartialDate(2017, 6), PartialDate(2017, 6, 1), PartialDate(2017, 6, 18), PartialDate(2018)),
            listOf(PartialDate(2018), PartialDate(2017, 6, 18), PartialDate(2017, 6), PartialDate(2017), PartialDate(2017, 6, 1)).sorted(),
        )
    }

    @Test
    fun aShareOfAnOfficialSourceIsReadWithTwoDecimalsAtMost() {
        assertEquals(VoteShare(2195), VoteShare.parse("21,95"))
        assertEquals(VoteShare(2190), VoteShare.parse("21.9 %"))
        assertEquals(VoteShare(2200), VoteShare.parse("22"))
        assertEquals("21,90 %", VoteShare.parse("21,9")?.toFrench())
        listOf("21,955", "-1", "100,01", "101", "", ",5", "21,", "vingt", null).forEach { assertNull(VoteShare.parse(it), "$it") }
    }

    @Test
    fun theRecordOfACandidateIsReadLineByLineTheMostRecentFirst() {
        val read = assertNotNull(
            ElectoralRecord.from(
                record(
                    line("legislatives", "2017-06-11", "[EXEMPLE] 1re circonscription d’Exempleville", "1", "12 345", "31,2", "second-tour", "https://example.org/exemple/legislatives-2017-t1"),
                    line("legislatives", "2017-06-18", "[EXEMPLE] 1re circonscription d’Exempleville", "2", "20 001", "52,05", "elue", "https://example.org/exemple/legislatives-2017-t2"),
                    line("europeennes", "2019-05-26", "France", "", "", "", "liste : 3 sièges", "https://example.org/exemple/europeennes-2019", "[EXEMPLE] Liste d’exemple", "4"),
                    line("municipales", "2014-03", "[EXEMPLE] Exempleville", "", "", "", "elu ; liste : 25 sièges", "https://example.org/exemple/municipales-2014"),
                    line("senatoriales", "2023", "[EXEMPLE] Département d’exemple", "", "", "", "non-elu", "https://example.org/exemple/senatoriales-2023"),
                    listOf(ElectoralRecordTags.NONE, "presidentielle", "[EXEMPLE] n’était pas candidat(e) aux élections présidentielles de 2007 à 2022"),
                    listOf(VoirTags.SOURCE, "texte-officiel", "[EXEMPLE] Résultats officiels", "https://example.org/exemple/resultats", "2026-11-12"),
                ),
            ),
        )
        assertEquals(address("alex-modele"), read.candidate)
        assertTrue(read.isExample)
        // The most recent first; for the same ballot, the second round before the first.
        assertEquals(listOf("senatoriales", "europeennes", "legislatives", "legislatives", "municipales"), read.lines.map { it.ballot })
        assertEquals(listOf(2, 1), read.linesOf("legislatives").map { it.round })
        val second = read.linesOf("legislatives").first()
        assertEquals(PartialDate(2017, 6, 18), second.day)
        assertEquals(20_001L, second.votes)
        assertEquals(VoteShare(5205), second.share)
        assertEquals(ElectoralOutcome.ELECTED, second.outcome)
        assertEquals(ElectionKind.LEGISLATIVES, second.kind)
        assertEquals(ElectoralOutcome.RUNOFF, read.linesOf("legislatives").last().outcome)
        val european = read.linesOf("europeennes").single()
        assertEquals("[EXEMPLE] Liste d’exemple" to 4, european.list to european.listRank)
        assertEquals(3, european.listSeats)
        assertNull(european.outcome)
        assertNull(european.votes)
        assertEquals(ElectoralOutcome.ELECTED to 25, read.linesOf("municipales").single().let { it.outcome to it.listSeats })
        // A senatorial election is a ballot of the record, never a kind of the menu.
        assertNull(read.linesOf("senatoriales").single().kind)
        assertEquals(PartialDate(2023), read.linesOf("senatoriales").single().day)
        assertTrue(read.absenceOf("presidentielle")!!.words.contains("n’était pas candidat"))
        assertNull(read.absenceOf("legislatives"))
    }

    @Test
    fun aRecordWithAFigureThatCannotBeReadIsNotReadAtAll() {
        val source = "https://example.org/exemple/source"
        assertNotNull(ElectoralRecord.from(record(line("legislatives", "2017-06-11", "", "1", "", "", "", source))))
        // An unknown ballot, a day, a round, votes, a share or an outcome that cannot be read, a source that is not https.
        assertNull(ElectoralRecord.from(record(line("cantonales", "2011-03", "", "", "", "", "", source))))
        assertNull(ElectoralRecord.from(record(line("legislatives", "juin 2017", "", "", "", "", "", source))))
        assertNull(ElectoralRecord.from(record(line("legislatives", "2017-06-11", "", "3", "", "", "", source))))
        assertNull(ElectoralRecord.from(record(line("legislatives", "2017-06-11", "", "1", "douze", "", "", source))))
        assertNull(ElectoralRecord.from(record(line("legislatives", "2017-06-11", "", "1", "", "31,234", "", source))))
        assertNull(ElectoralRecord.from(record(line("legislatives", "2017-06-11", "", "1", "", "", "battu", source))))
        assertNull(ElectoralRecord.from(record(line("legislatives", "2017-06-11", "", "1", "", "", "liste : beaucoup", source))))
        assertNull(ElectoralRecord.from(record(line("legislatives", "2017-06-11", "", "1", "", "", "", "http://example.org/source"))))
        assertNull(ElectoralRecord.from(record(line("legislatives", "2017-06-11", "", "1", "", "", "", ""))))
        assertNull(ElectoralRecord.from(record(line("europeennes", "2019-05-26", "", "", "", "", "", source, "[EXEMPLE] Liste", "quatrième"))))
        // An absence of an unknown ballot or without words; a record with nothing at all.
        assertNull(ElectoralRecord.from(record(listOf(ElectoralRecordTags.NONE, "cantonales", "jamais"))))
        // Every other ballot at once, in a `none` line only (database of the rubric).
        val nothingElse = assertNotNull(ElectoralRecord.from(record(listOf(ElectoralRecordTags.NONE, ElectoralRecordTags.OTHER_BALLOTS, "[EXEMPLE] aucune candidature dans les sources lues"))))
        assertEquals("[EXEMPLE] aucune candidature dans les sources lues", nothingElse.absenceOf(ElectoralRecordTags.OTHER_BALLOTS)?.words)
        assertNull(ElectoralRecord.from(record(listOf(ElectoralRecordTags.NONE, "presidentielle", ""))))
        assertNull(ElectoralRecord.from(record()))
        // The outcome words, accents and case ignored.
        assertEquals(ElectoralOutcome.NOT_ELECTED, ElectoralOutcome.fromTag("Non-élue"))
        assertEquals(ElectoralOutcome.ELECTED, ElectoralOutcome.fromTag("élu"))
        assertNull(ElectoralOutcome.fromTag("victoire"))
    }

    @Test
    fun theCatalogKeepsOneRecordPerCandidateTheOneUpdatedLast() {
        val older = record(line("legislatives", "2017-06-11", "", "1", "", "", "", "https://example.org/exemple/a"), slug = "parcours-a", updatedAt = 1_793_500_000)
        val newer = record(line("legislatives", "2022-06-12", "", "1", "", "", "", "https://example.org/exemple/b"), slug = "parcours-b")
        val catalog = ElectoralRecordCatalog.from(listOf(older, newer))
        assertEquals(1, catalog.all.size)
        assertEquals(PartialDate(2022, 6, 12), catalog.of(address("alex-modele"))?.lines?.single()?.day)
        assertNull(catalog.of(address("camille-exemple")))
        assertEquals(listOf(ArticleType.PARCOURS_ELECTORAL), ElectoralRecordCatalog.TYPES)
        assertTrue(ElectoralRecordCatalog.EMPTY.isEmpty)
    }
}
