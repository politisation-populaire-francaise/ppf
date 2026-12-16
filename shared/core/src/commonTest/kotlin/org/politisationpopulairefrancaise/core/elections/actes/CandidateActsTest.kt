package org.politisationpopulairefrancaise.core.elections.actes

import org.politisationpopulairefrancaise.core.time.CivilDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The acts of the candidates measure by measure (D-246): the verdict in words, the contradictions, the filters. */
class CandidateActsTest {
    private fun act(id: String, candidate: String, kind: String, date: String, position: String, contradicts: String? = null, measure: String = "m1", url: String = "https://example.org/$id") = """
        {"id":"$id","candidat":"$candidate","mesure":"$measure","type":"$kind","date":"$date","position":"$position",
         "description":"[EXEMPLE] acte $id"${contradicts?.let { ""","contredit":"$it"""" } ?: ""},
         "source":{"titre":"[EXEMPLE] Source","url":"$url","consulte":"2026-12-15"}}
    """.trimIndent()

    private fun file(vararg acts: String, extra: String = "") = """
        {"format":"ppf-actes/1","election":"election-exemple","origine":"exemple",
         "themes":[{"id":"t1","titre":"Démocratie"}],
         "mesures":[{"id":"m1","theme":"t1","titre":"Mesure une"},{"id":"m2","theme":"t1","titre":"Mesure deux"},{"id":"perdue","theme":"inconnu","titre":"Sans thème"}],
         "actes":[${acts.joinToString(",")}]$extra}
    """.trimIndent()

    private val catalog = assertNotNull(
        ActsCatalog.parse(
            file(
                act("a1", "alex", "programme", "2027", "pour"),
                act("a2", "alex", "vote", "2025-03-03", "pour"),
                act("b1", "camille", "programme", "2022-04", "pour"),
                act("b2", "camille", "vote", "2025-03-03", "contre"),
                act("b3", "camille", "interview", "2026-11-12", "pour", contradicts = "b2"),
                act("c1", "dominique", "discours", "2024-01-10", "contre"),
                act("d1", "sacha", "vote", "2025-03-03", "abstention"),
                // Left out: no web address for the source; a measure that is not in the file.
                act("x1", "alex", "vote", "2024-01-01", "contre", url = "sans-adresse"),
                act("x2", "alex", "vote", "2024-01-01", "contre", measure = "ailleurs"),
                // The mark is dropped: the act named is of another candidate.
                act("e1", "dominique", "interview", "2025-02-02", "contre", contradicts = "a2"),
            ),
        ),
    )
    private val measure = assertNotNull(catalog.measure("m1"))

    @Test
    fun aFileOfAnotherFormatIsNotRead() {
        assertNull(ActsCatalog.parse("""{"format":"autre"}"""))
        assertNull(ActsCatalog.parse("pas du json"))
    }

    @Test
    fun whatIsNotWellFormedIsLeftOut() {
        assertEquals(listOf("m1", "m2"), catalog.measures.map { it.id })
        assertTrue(catalog.acts.none { it.id == "x1" || it.id == "x2" })
        assertTrue(catalog.isExample)
        assertNull(catalog.acts.first { it.id == "e1" }.contradicts)
    }

    @Test
    fun theVerdictIsOneOfFourWords() {
        assertEquals(MeasureVerdict.FOR, catalog.record("alex", measure).verdict)
        assertEquals(MeasureVerdict.CONTRADICTED, catalog.record("camille", measure).verdict)
        assertEquals(MeasureVerdict.AGAINST, catalog.record("dominique", measure).verdict)
        // An abstention alone is not a position; a candidate without any act has none either.
        assertEquals(MeasureVerdict.NONE, catalog.record("sacha", measure).verdict)
        assertEquals(MeasureVerdict.NONE, catalog.record("inconnu", measure).verdict)
        assertEquals(MeasureVerdict.NONE, catalog.record("alex", assertNotNull(catalog.measure("m2"))).verdict)
    }

    @Test
    fun theContradictionIsFlaggedOnTheActThatContradictsAnother() {
        val record = catalog.record("camille", measure)
        // The latest first.
        assertEquals(listOf("b3", "b2", "b1"), record.acts.map { it.id })
        assertEquals("b2", record.contradicted(record.acts[0])?.id)
        assertNull(record.contradicted(record.acts[1]))
        assertEquals(1, catalog.contradictionsOf("camille"))
        assertEquals(0, catalog.contradictionsOf("alex"))
        assertEquals(0, catalog.contradictionsOf("dominique"))
    }

    @Test
    fun theFiltersOfThePageOfActsKeepTheirKinds() {
        val record = catalog.record("camille", measure)
        assertEquals(3, record.filtered(ActFilter.ALL).size)
        assertEquals(listOf("b1"), record.filtered(ActFilter.PROGRAMMES).map { it.id })
        assertEquals(listOf("b2"), record.filtered(ActFilter.VOTES).map { it.id })
        assertEquals(listOf("b3"), record.filtered(ActFilter.WORDS).map { it.id })
        assertTrue(catalog.record("alex", measure).filtered(ActFilter.WORDS).isEmpty())
    }

    @Test
    fun theStatusOfTheConstitutionFollowsWhatTheTeamNoted() {
        val read = assertNotNull(
            ActsCatalog.parse(
                file(
                    extra = ""","constitution":[
                        {"candidat":"alex","contacte":"2026-10-15","signe":"2026-11-12"},
                        {"candidat":"camille","contacte":"2026-10-15","refuse":"2026-11-20"},
                        {"candidat":"sacha","contacte":"2026-10-15","relances":["2026-11-20","2026-11-05"]}],
                      "programmes":[{"candidat":"alex","source":{"titre":"[EXEMPLE] Programme","url":"https://example.org/p"},
                        "points":[{"titre":"Un"},{"titre":"Deux","detail":"Détail"},{"detail":"sans titre"}]}]""",
                ),
            ),
        )
        assertEquals(ConstitutionStatus.Signed(CivilDate(2026, 11, 12), 0, 0), constitutionStatus(null, read.outreach["alex"]))
        assertEquals(ConstitutionStatus.Refused(CivilDate(2026, 11, 20)), constitutionStatus(null, read.outreach["camille"]))
        assertEquals(
            ConstitutionStatus.NoAnswer(CivilDate(2026, 10, 15), listOf(CivilDate(2026, 11, 5), CivilDate(2026, 11, 20))),
            constitutionStatus(null, read.outreach["sacha"]),
        )
        assertEquals(ConstitutionStatus.NotContacted, constitutionStatus(null, read.outreach["dominique"]))
        assertEquals(listOf("Un", "Deux"), read.programmes.getValue("alex").map { it.title })
    }
}
