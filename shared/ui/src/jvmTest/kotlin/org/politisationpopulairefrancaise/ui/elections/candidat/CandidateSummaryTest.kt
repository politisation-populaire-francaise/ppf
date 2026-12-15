package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.core.elections.actes.ConstitutionStatus
import org.politisationpopulairefrancaise.core.elections.justice.JusticeCount
import org.politisationpopulairefrancaise.core.time.CivilDate
import kotlin.test.Test
import kotlin.test.assertEquals

/** The block at the top of a candidate's sheet (D-246): the four statuses of the Constitution, in words, with their dates. */
@OptIn(ExperimentalTestApi::class)
class CandidateSummaryTest {
    private fun ComposeUiTest.block(status: ConstitutionStatus, onOpen: () -> Unit = {}) {
        setContent { Box(Modifier.requiredSize(360.dp, 400.dp)) { ConstitutionBlock(status, onOpen) } }
        waitForIdle()
    }

    @Test
    fun signedSaysTheDay() = runComposeUiTest {
        block(ConstitutionStatus.Signed(CivilDate(2026, 11, 12), 6, 6))
        onNodeWithTag(SummaryTags.CONSTITUTION_STATUS).assertTextEquals("A signé le 12 novembre 2026")
        onNodeWithTag(SummaryTags.CONSTITUTION_DETAIL).assertDoesNotExist()
    }

    @Test
    fun signedInPartSaysHowManyMeasures() = runComposeUiTest {
        block(ConstitutionStatus.Signed(CivilDate(2026, 11, 12), 4, 6))
        onNodeWithTag(SummaryTags.CONSTITUTION_STATUS).assertTextEquals("A signé en partie")
        onNodeWithTag(SummaryTags.CONSTITUTION_DETAIL).assertTextEquals("4 mesures signées sur 6. Réponse reçue le 12 novembre 2026.")
    }

    @Test
    fun refusedSaysTheDay() = runComposeUiTest {
        block(ConstitutionStatus.Refused(CivilDate(2026, 11, 20)))
        onNodeWithTag(SummaryTags.CONSTITUTION_STATUS).assertTextEquals("A refusé de signer le 20 novembre 2026")
    }

    @Test
    fun contactedWithoutAnswerSaysTheContactAndEveryReminder() = runComposeUiTest {
        block(ConstitutionStatus.NoAnswer(CivilDate(2026, 10, 15), listOf(CivilDate(2026, 11, 5), CivilDate(2026, 11, 20))))
        onNodeWithTag(SummaryTags.CONSTITUTION_STATUS).assertTextEquals("N’a pas signé")
        onNodeWithTag(SummaryTags.CONSTITUTION_DETAIL)
            .assertTextEquals("Premier contact le 15 octobre 2026. Relances le 5 novembre 2026 et le 20 novembre 2026. Sans réponse à ce jour.")
    }

    @Test
    fun notContactedSaysSoAndTheLinkOpensTheDetail() = runComposeUiTest {
        var opened = 0
        block(ConstitutionStatus.NotContacted) { opened++ }
        onNodeWithTag(SummaryTags.CONSTITUTION_STATUS).assertTextEquals("Pas encore de contact")
        onNodeWithTag(SummaryTags.CONSTITUTION_DETAIL).assertTextEquals("PPF ne lui a pas encore envoyé le texte.")
        onNodeWithTag(SummaryTags.CONSTITUTION_OPEN).performClick()
        assertEquals(1, opened)
    }

    @Test
    fun justiceSaysTheProcedureAndThePresumptionOfInnocence() = runComposeUiTest {
        var line = ""
        var none = ""
        setContent {
            line = justiceLine(JusticeCount(finalConvictions = 2, ongoingProcedures = 1))
            none = justiceLine(JusticeCount())
        }
        waitForIdle()
        assertEquals("1 procédure en cours · présomption d’innocence · 2 condamnations définitives", line)
        assertEquals("Aucune procédure connue de PPF", none)
    }
}
