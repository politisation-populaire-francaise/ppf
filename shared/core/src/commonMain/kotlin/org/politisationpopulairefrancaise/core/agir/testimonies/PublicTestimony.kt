package org.politisationpopulairefrancaise.core.agir.testimonies

import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.media.MediaDigest
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.signing.SignedEvent

/**
 * A published testimony as the application and the site read it (VO-08, AG-07): the content of kind
 * 30023, `ppf-type` = `temoignage`, written by the team after its review ([PublishedTestimony]).
 * Whether its signer is an editorial key is for the caller to check (the device's editorial trust,
 * the server's publication policy): this class only reads the form.
 */
data class PublicTestimony(
    val event: SignedEvent,
    val address: ContentAddress,
    val title: String,
    val text: String,
    val publishedAt: Long,
    val factDate: String?,
    val factTime: String?,
    val place: String?,
    /** The call for witnesses it answers (`a` tag), as `30023:<key>:<d>`. */
    val callAddress: String?,
    val photos: List<Photo>,
) {
    /** A published photo: served by the server at [path], SHA-256 [sha256], [mime] type, size when known. */
    data class Photo(val sha256: String, val mime: String, val width: Int?, val height: Int?) {
        val path: String get() = TestimonyFormats.MEDIA_PATH + sha256
    }

    val slug: String get() = address.identifier

    companion object {
        fun isPublicTestimony(event: SignedEvent): Boolean =
            event.kind == Article.KIND && event.firstTagValue(Article.TAG_TYPE) == TestimonyFormats.PUBLISHED_TYPE

        /** Reads [event]; null when it is not a well-formed published testimony. */
        fun from(event: SignedEvent): PublicTestimony? {
            if (!isPublicTestimony(event)) return null
            val address = ContentAddress.of(event) ?: return null
            val title = event.firstTagValue("title")?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val text = event.content.trim().takeIf { it.isNotEmpty() } ?: return null
            val photos = event.tags.filter { it.firstOrNull() == TestimonyFormats.TAG_MEDIA }.mapNotNull { tag ->
                val fields = TestimonyFormats.fields(tag)
                val sha = fields[TestimonyFormats.MEDIA_SHA256]?.takeIf(MediaDigest::isHex) ?: return@mapNotNull null
                val mime = fields[TestimonyFormats.MEDIA_MIME]?.takeIf { it.startsWith("image/") } ?: return@mapNotNull null
                val dims = fields[TestimonyFormats.MEDIA_DIMENSIONS]?.split('x')?.mapNotNull { it.toIntOrNull()?.takeIf { n -> n in 1..20_000 } }
                Photo(sha, mime, dims?.getOrNull(0)?.takeIf { dims.size == 2 }, dims?.getOrNull(1)?.takeIf { dims.size == 2 })
            }
            return PublicTestimony(
                event = event,
                address = address,
                title = title,
                text = text,
                publishedAt = event.firstTagValue("published_at")?.toLongOrNull() ?: event.createdAt,
                factDate = event.firstTagValue(TestimonyFormats.TAG_FACT_DATE)?.trim()?.takeIf { it.isNotEmpty() },
                factTime = event.firstTagValue(TestimonyFormats.TAG_FACT_TIME)?.trim()?.takeIf { it.isNotEmpty() },
                place = event.firstTagValue(TestimonyFormats.TAG_PLACE)?.trim()?.takeIf { it.isNotEmpty() },
                callAddress = event.firstTagValue(TestimonyFormats.TAG_CALL)?.trim()?.takeIf { it.isNotEmpty() },
                photos = photos,
            )
        }

        /** The testimonies answering the call at [callAddress], newest first. */
        fun answering(callAddress: String, all: Collection<PublicTestimony>): List<PublicTestimony> =
            all.filter { it.callAddress == callAddress }.sortedByDescending { it.publishedAt }
    }
}
