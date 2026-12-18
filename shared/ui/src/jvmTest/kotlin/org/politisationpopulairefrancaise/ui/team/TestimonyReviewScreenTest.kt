package org.politisationpopulairefrancaise.ui.team

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import org.politisationpopulairefrancaise.core.agir.testimonies.PublicTestimony
import org.politisationpopulairefrancaise.core.agir.testimonies.TestimonyComposer
import org.politisationpopulairefrancaise.core.agir.testimonies.TestimonyDraft
import org.politisationpopulairefrancaise.core.agir.testimonies.TestimonyPackage
import org.politisationpopulairefrancaise.core.agir.testimonies.TestimonyRecipients
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.messaging.LocalMessagingSigner
import org.politisationpopulairefrancaise.core.signing.EventSigner
import org.politisationpopulairefrancaise.core.signing.LocalEventSigner
import org.politisationpopulairefrancaise.core.team.TeamPendingTestimony
import org.politisationpopulairefrancaise.core.team.TeamReviewAnswer
import org.politisationpopulairefrancaise.core.team.TeamTestimonyApproval
import org.politisationpopulairefrancaise.core.team.TeamTestimonyDecision
import org.politisationpopulairefrancaise.core.team.TeamTestimonyRemote
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import org.politisationpopulairefrancaise.core.media.PhotoPipeline
import org.politisationpopulairefrancaise.core.media.PhotoResult
import org.politisationpopulairefrancaise.core.media.Provenance
import org.politisationpopulairefrancaise.core.media.CaptureSource
import org.politisationpopulairefrancaise.core.media.MetadataStripper
import org.politisationpopulairefrancaise.core.media.MediaDigest
import org.politisationpopulairefrancaise.ui.media.MediaTags
import org.politisationpopulairefrancaise.ui.media.platformImageCodec
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private const val CALL = "30023:aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa:appel-temoins-exemple"

/** The server of the review, in memory: pending envelopes, their files, the decisions received. */
private class FakeReview(private val packages: List<TestimonyPackage>) : TeamTestimonyRemote {
    var session = true
    val approved = mutableMapOf<String, TeamTestimonyApproval>()
    val rejected = mutableMapOf<String, String>()

    override suspend fun pending(signer: EventSigner): TeamReviewAnswer<List<TeamPendingTestimony>> {
        if (!session) return TeamReviewAnswer.NoSession
        return TeamReviewAnswer.Ok(
            packages.filter { it.id !in approved && it.id !in rejected }.map { built ->
                val outgoing = built.outgoing()
                TeamPendingTestimony(built.id, 1_762_520_400, outgoing.submission.envelope, outgoing.submission.files, originalGiven = false)
            },
        )
    }

    override suspend fun file(signer: EventSigner, id: String): TeamReviewAnswer<ByteArray> =
        packages.firstNotNullOfOrNull { it.outgoing().files[id] }?.let { TeamReviewAnswer.Ok(it) } ?: TeamReviewAnswer.Refused("not_found", null)

    override suspend fun approve(signer: EventSigner, id: String, approval: TeamTestimonyApproval): TeamReviewAnswer<TeamTestimonyDecision> {
        if (!session) return TeamReviewAnswer.NoSession
        approved[id] = approval
        return TeamReviewAnswer.Ok(TeamTestimonyDecision(id, "approved", approval.published.id))
    }

    override suspend fun reject(signer: EventSigner, id: String, reason: String): TeamReviewAnswer<TeamTestimonyDecision> {
        rejected[id] = reason
        return TeamReviewAnswer.Ok(TeamTestimonyDecision(id, "rejected"))
    }
}

@OptIn(ExperimentalTestApi::class)
class TestimonyReviewScreenTest {
    private val witness = LocalMessagingSigner(IdentityKeys.generate())
    private val app = LocalEventSigner(IdentityKeys.generate())
    private val moderationNsec = TestimonyRecipients.exampleModerationKeys().nsec

    private fun testimony(text: String, call: String? = null): TestimonyPackage = runBlocking {
        TestimonyComposer.build(
            TestimonyDraft(text, factDate = "2026-11-05", factTime = "18:10", place = "[EXEMPLE] Place fictive", callAddress = call, charterAccepted = true),
            witness,
            TestimonyRecipients.EXAMPLE,
        )
    }

    private fun ComposeUiTest.show(remote: FakeReview, width: Int = 420, height: Int = 900, dark: Boolean = false): TestimonyReviewState {
        val state = TestimonyReviewState(remote)
        setContent {
            PpfTheme(darkTheme = dark) {
                Box(Modifier.requiredSize(width.dp, height.dp)) { TestimonyReviewScreen(state, app, onClose = {}) }
            }
        }
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(TestimonyReviewTags.SCREEN).fetchSemanticsNodes().isNotEmpty() }
        return state
    }

    private fun ComposeUiTest.awaitTag(tag: String) =
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun aWrongKeyIsRefusedThenTheModeratorPublishesAnAnonymisedVersionAndRefusesAnother() = runComposeUiTest {
        val first = testimony("[EXEMPLE] Vers 18 h, Dominique Exemple a vu la sortie de la rue fictive fermée par un cordon.", CALL)
        val second = testimony("[EXEMPLE] Un récit sans date ni lieu que l’équipe refusera.")
        val remote = FakeReview(listOf(first, second))
        val state = show(remote)

        // A key that is not the moderation one is refused, and nothing is listed.
        onNodeWithTag(TestimonyReviewTags.KEY).performTextInput(IdentityKeys.generate().nsec)
        onNodeWithTag(TestimonyReviewTags.UNLOCK).performClick()
        awaitTag(TestimonyReviewTags.KEY_PROBLEM)
        assertEquals(KeyProblem.NOT_MODERATION, state.keyProblem)

        onNodeWithTag(TestimonyReviewTags.KEY).performTextClearance()
        onNodeWithTag(TestimonyReviewTags.KEY).performTextInput(moderationNsec)
        onNodeWithTag(TestimonyReviewTags.UNLOCK).performClick()
        awaitTag(TestimonyReviewTags.ITEM + first.id)
        assertEquals(2, state.items.size)
        assertTrue(state.items.all { it.opened != null })

        onNodeWithTag(TestimonyReviewTags.ITEM + first.id).performClick()
        awaitTag(TestimonyReviewTags.PUBLISH)
        // Without a title, nothing goes.
        onNodeWithTag(TestimonyReviewTags.PUBLISH).performScrollTo().performClick()
        waitUntil(timeoutMillis = 5_000) { state.message == DecisionMessage.TITLE_NEEDED }
        // The moderator removes the name and publishes.
        onNodeWithTag(TestimonyReviewTags.TITLE).performScrollTo().performTextInput("[EXEMPLE] Sortie fermée par un cordon")
        onNodeWithTag(TestimonyReviewTags.TEXT).performScrollTo().performTextClearance()
        onNodeWithTag(TestimonyReviewTags.TEXT).performTextInput("[EXEMPLE] Vers 18 h, une personne a vu la sortie de la rue fictive fermée par un cordon.")
        onNodeWithTag(TestimonyReviewTags.PUBLISH).performScrollTo().performClick()
        waitUntil(timeoutMillis = 10_000) { first.id in remote.approved }
        val published = assertNotNull(PublicTestimony.from(remote.approved.getValue(first.id).published))
        assertEquals("[EXEMPLE] Sortie fermée par un cordon", published.title)
        assertTrue("Dominique" !in published.text)
        assertEquals(CALL, published.callAddress)
        assertEquals("2026-11-05", published.factDate)
        assertEquals(app.publicKey.hex, published.event.pubkey)
        assertTrue(published.event.verify())
        waitUntil(timeoutMillis = 5_000) { state.message == DecisionMessage.PUBLISHED && state.selected == null }

        // The second one is refused, with a reason.
        onNodeWithTag(TestimonyReviewTags.ITEM + second.id).performClick()
        awaitTag(TestimonyReviewTags.REJECT)
        onNodeWithTag(TestimonyReviewTags.REJECT).performScrollTo().performClick()
        waitUntil(timeoutMillis = 5_000) { state.message == DecisionMessage.REASON_NEEDED }
        onNodeWithTag(TestimonyReviewTags.REASON).performScrollTo().performTextInput("[EXEMPLE] Ni date ni lieu vérifiables.")
        onNodeWithTag(TestimonyReviewTags.REJECT).performScrollTo().performClick()
        waitUntil(timeoutMillis = 5_000) { remote.rejected[second.id] == "[EXEMPLE] Ni date ni lieu vérifiables." }
        waitUntil(timeoutMillis = 5_000) { state.items.isEmpty() }

        // Forgetting the key forgets everything opened with it.
        onNodeWithTag(TestimonyReviewTags.LOCK).performClick()
        awaitTag(TestimonyReviewTags.KEY)
        assertTrue(!state.unlocked && state.items.isEmpty())
    }

    /** A testimony with a detailed photo (stripes), cleaned on the witness's device as the application does. */
    private fun testimonyWithPhoto(text: String): Pair<TestimonyPackage, ByteArray> = runBlocking {
        val image = java.awt.image.BufferedImage(96, 64, java.awt.image.BufferedImage.TYPE_INT_RGB)
        for (y in 0 until 64) for (x in 0 until 96) image.setRGB(x, y, if ((x / 2 + y / 2) % 2 == 0) 0x101010 else 0xF0F0F0)
        val jpeg = java.io.ByteArrayOutputStream().also { javax.imageio.ImageIO.write(image, "jpg", it) }.toByteArray()
        val photo = (PhotoPipeline.prepare(jpeg, Provenance.signWithOneTimeKey(jpeg, "image/jpeg", CaptureSource.IMPORT), platformImageCodec()) as PhotoResult.Ready).photo
        TestimonyComposer.build(TestimonyDraft(text, photo = photo, charterAccepted = true), witness, TestimonyRecipients.EXAMPLE) to photo.published
    }

    @Test
    fun theModeratorBlursAZoneOfThePhotoBeforePublishing() = runComposeUiTest {
        val (built, witnessCopy) = testimonyWithPhoto("[EXEMPLE] Une photo où un passant reste reconnaissable.")
        val remote = FakeReview(listOf(built))
        val state = show(remote, height = 1400)
        onNodeWithTag(TestimonyReviewTags.KEY).performTextInput(moderationNsec)
        onNodeWithTag(TestimonyReviewTags.UNLOCK).performClick()
        awaitTag(TestimonyReviewTags.ITEM + built.id)
        onNodeWithTag(TestimonyReviewTags.ITEM + built.id).performClick()
        awaitTag(MediaTags.ADD_ZONE)
        // The witness's tool: one zone placed without pointing, then made bigger.
        onNodeWithTag(MediaTags.ADD_ZONE).performScrollTo().performClick()
        onNodeWithTag(MediaTags.BIGGER).performScrollTo().performClick()
        assertEquals(1, state.zonesOf(0).size)
        onNodeWithTag(TestimonyReviewTags.TITLE).performScrollTo().performTextInput("[EXEMPLE] Photo floutée")
        onNodeWithTag(TestimonyReviewTags.PUBLISH).performScrollTo().performClick()
        waitUntil(timeoutMillis = 15_000) { built.id in remote.approved }
        val approval = remote.approved.getValue(built.id)
        // The audit journal receives a count, the server a new file: the blurred pixels, without metadata.
        assertEquals(1, approval.blurredZones)
        val sent = approval.photoBytes()!!.single()
        assertTrue(!sent.contentEquals(witnessCopy))
        assertTrue(MetadataStripper.isClean(sent))
        val published = assertNotNull(PublicTestimony.from(approval.published))
        assertEquals(MediaDigest.sha256Hex(sent), published.photos.single().sha256)
    }

    @Test
    fun withoutAReviewSessionTheScreenSaysWhereToOpenOne() = runComposeUiTest {
        val remote = FakeReview(listOf(testimony("[EXEMPLE] Un récit qui attendra l’ouverture d’une séance."))).apply { session = false }
        val state = show(remote)
        onNodeWithTag(TestimonyReviewTags.KEY).performTextInput(moderationNsec)
        onNodeWithTag(TestimonyReviewTags.UNLOCK).performClick()
        awaitTag(TestimonyReviewTags.STATUS)
        waitUntil(timeoutMillis = 5_000) { state.status == ReviewStatus.NO_SESSION }
        remote.session = true
        onNodeWithTag(TestimonyReviewTags.REFRESH).performClick()
        waitUntil(timeoutMillis = 5_000) { state.items.size == 1 }
    }

    /** Not a check: when PPF_SCREENSHOTS_DIR is set, the review on phone, tablet and computer. */
    @Test
    fun screenshots() {
        val dir = System.getenv("PPF_SCREENSHOTS_DIR")?.takeIf { it.isNotBlank() }?.let(::File) ?: return
        for ((name, size) in listOf("telephone" to (390 to 844), "tablette" to (820 to 1180), "ordinateur" to (1280 to 860))) {
            runComposeUiTest {
                val first = testimony("[EXEMPLE] Vers 18 h, la sortie de la rue fictive était fermée par un cordon ; les personnes ont attendu une heure avant de pouvoir partir.", CALL)
                val remote = FakeReview(listOf(first, testimony("[EXEMPLE] Un second récit en attente de relecture.")))
                show(remote, size.first, size.second)
                fun save(suffix: String) {
                    dir.mkdirs()
                    waitForIdle()
                    ImageIO.write(onAllNodes(isRoot()).onLast().captureToImage().toAwtImage(), "png", File(dir, "$name-relecture-$suffix.png"))
                }
                save("1-cle")
                onNodeWithTag(TestimonyReviewTags.KEY).performTextInput(moderationNsec)
                onNodeWithTag(TestimonyReviewTags.UNLOCK).performClick()
                awaitTag(TestimonyReviewTags.ITEM + first.id)
                save("2-liste")
                onNodeWithTag(TestimonyReviewTags.ITEM + first.id).performClick()
                awaitTag(TestimonyReviewTags.PUBLISH)
                onNodeWithTag(TestimonyReviewTags.TITLE).performTextInput("[EXEMPLE] Sortie fermée par un cordon")
                save("3-temoignage")
            }
        }
    }
}
