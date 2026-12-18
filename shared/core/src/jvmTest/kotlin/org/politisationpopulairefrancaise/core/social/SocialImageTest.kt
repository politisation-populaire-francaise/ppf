package org.politisationpopulairefrancaise.core.social

import org.politisationpopulairefrancaise.core.media.ArgbImage
import org.politisationpopulairefrancaise.core.media.ImageCodec
import org.politisationpopulairefrancaise.core.media.MediaDigest
import org.politisationpopulairefrancaise.core.media.MediaSamples
import org.politisationpopulairefrancaise.core.media.MetadataStripper
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Photos of the feed (D-280): encoded again on the device, nothing of the original file left. */
class SocialImageTest {
    private object ImageIoCodec : ImageCodec {
        override fun decode(bytes: ByteArray, maxSide: Int): ArgbImage? {
            val image = runCatching { ImageIO.read(ByteArrayInputStream(bytes)) }.getOrNull() ?: return null
            return ArgbImage(image.width, image.height, image.getRGB(0, 0, image.width, image.height, null, 0, image.width))
        }

        override fun encodeJpeg(image: ArgbImage, quality: Int): ByteArray? {
            val buffered = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_RGB)
            buffered.setRGB(0, 0, image.width, image.height, image.pixels, 0, image.width)
            return ByteArrayOutputStream().also { ImageIO.write(buffered, "jpg", it) }.toByteArray()
        }
    }

    private fun phonePhoto(): ByteArray {
        val image = BufferedImage(80, 40, BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        g.color = Color.RED
        g.fillRect(0, 0, 80, 40)
        g.dispose()
        val jpeg = ByteArrayOutputStream().also { ImageIO.write(image, "jpg", it) }.toByteArray()
        return MediaSamples.withMetadata(jpeg, orientation = 6)
    }

    @Test
    fun aPhotoIsEncodedAgainCleanAndNamedByWhatIsSent() {
        val original = phonePhoto()
        assertTrue(!MetadataStripper.isClean(original))
        val ready = assertIs<SocialVideos.Preparation.Ready>(SocialVideos.prepareImage(original, ImageIoCodec)).video
        assertTrue(MetadataStripper.isClean(ready.bytes))
        assertEquals(SocialVideos.IMAGE_MIME, ready.attachment.mimeType)
        assertTrue(ready.attachment.isImage)
        assertEquals(MediaDigest.sha256Hex(ready.bytes), ready.attachment.sha256)
        // Turned upright (stored sideways with orientation 6).
        val decoded = ImageIoCodec.decode(ready.bytes, 2000)!!
        assertEquals(40, decoded.width)
        assertEquals(80, decoded.height)
    }

    @Test
    fun withoutACodecOrWithSomethingElseThePhotoIsRefused() {
        assertEquals(SocialVideos.Preparation.Refused(SocialVideos.Refusal.NOT_IMAGE), SocialVideos.prepareImage(phonePhoto(), null))
        assertEquals(SocialVideos.Preparation.Refused(SocialVideos.Refusal.NOT_IMAGE), SocialVideos.prepareImage(ByteArray(50) { 3 }, ImageIoCodec))
    }
}
