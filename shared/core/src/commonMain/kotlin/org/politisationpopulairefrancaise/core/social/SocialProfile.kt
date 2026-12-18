package org.politisationpopulairefrancaise.core.social

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import org.politisationpopulairefrancaise.core.identity.AccountType
import org.politisationpopulairefrancaise.core.signing.EventKinds
import org.politisationpopulairefrancaise.core.signing.SignedEvent

/**
 * The public profile of an account (S-13, S-123): a pseudonym and a short presentation, published by
 * the account itself as a signed profile (NIP-01, kind 0, replaceable: the newest one counts).
 *
 * Protected by default (principle 10): an account publishes no profile at all, and the others see
 * only its generated avatar and the short form of its key. Publishing one is the user's choice, made
 * after a warning; publishing an empty one takes it back. Nothing else is ever in it: no list of
 * followed accounts, no saved publications, no votes (they stay on the devices).
 */
data class SocialProfile(val name: String, val about: String) {
    val isEmpty: Boolean get() = name.isBlank() && about.isBlank()

    companion object {
        const val MAX_NAME_LENGTH: Int = 50
        const val MAX_ABOUT_LENGTH: Int = 300

        val EMPTY: SocialProfile = SocialProfile("", "")

        private val json = Json { ignoreUnknownKeys = true }

        /**
         * The profile a kind 0 event declares, bounded and trimmed; null for anything else or a content
         * that is not a JSON object. `display_name` stands in for a missing `name` (other Nostr clients).
         */
        fun parse(event: SignedEvent): SocialProfile? {
            if (event.kind != EventKinds.METADATA) return null
            val fields = runCatching { json.parseToJsonElement(event.content).jsonObject }.getOrNull() ?: return null
            val name = fields.text("name").ifBlank { fields.text("display_name") }
            return SocialProfile(clean(name, MAX_NAME_LENGTH), clean(fields.text("about"), MAX_ABOUT_LENGTH))
        }

        /** The newest profile of each author among [events] (signature checks are the caller's). */
        fun latest(events: List<SignedEvent>): Map<String, SocialProfile> =
            events.filter { it.kind == EventKinds.METADATA }
                .sortedWith(compareByDescending<SignedEvent> { it.createdAt }.thenBy { it.id })
                .distinctBy { it.pubkey }
                .mapNotNull { event -> parse(event)?.let { event.pubkey to it } }
                .toMap()

        /** True when the two fields fit: a pseudonym of at most [MAX_NAME_LENGTH] characters, a presentation of at most [MAX_ABOUT_LENGTH]. */
        fun fits(name: String, about: String): Boolean = name.trim().length <= MAX_NAME_LENGTH && about.trim().length <= MAX_ABOUT_LENGTH

        /** The content of the profile event: only the two fields, empty ones left out. */
        fun content(name: String, about: String): String = buildJsonObject {
            name.trim().takeIf { it.isNotEmpty() }?.let { put("name", it) }
            about.trim().takeIf { it.isNotEmpty() }?.let { put("about", it) }
        }.toString()

        /**
         * The tags of a new profile: those of the [previous] one that PPF reads are kept (the type of a
         * collective account, which the server refuses to see dropped, D-133); nothing else is added.
         */
        fun tags(previous: SignedEvent?): List<List<String>> =
            previous?.tags.orEmpty().filter { it.firstOrNull() == AccountType.TAG }

        private fun JsonObject.text(key: String): String = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull.orEmpty()

        /** One line for the pseudonym, the presentation's own line breaks kept; control characters removed; bounded. */
        private fun clean(value: String, max: Int): String =
            value.filter { it == '\n' || !it.isISOControl() }.trim().take(max).trim()
    }
}
