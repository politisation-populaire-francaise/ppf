package org.politisationpopulairefrancaise.core.endirect

/**
 * The kinds of things the red frame « En ce moment » of « En direct » can show (decision of the
 * owner, 15 December 2026): only what is happening right now, with a start and an end. [id] is
 * stable: it is what the device keeps.
 */
enum class LiveNowKind(val id: String) {
    /** Demonstrations, gatherings and blockades. */
    MOBILISATION("manifestations"),

    /** Strikes. */
    STRIKE("greves"),

    /** Parliament: the votes and debates of the day. */
    PARLIAMENT("parlement"),

    /** Justice: the decisions of the day. */
    JUSTICE("justice"),
    ;

    companion object {
        fun fromId(id: String): LiveNowKind? = entries.firstOrNull { it.id == id }
    }
}

/**
 * One thing happening now: it started at [start] and is over at [end] (epoch seconds, [end]
 * excluded). [place] is where, when it happens somewhere; [detail] one short line under the title.
 */
data class LiveNowItem(
    val id: String,
    val kind: LiveNowKind,
    val title: String,
    val start: Long,
    val end: Long,
    val place: String? = null,
    val detail: String? = null,
    val example: Boolean = false,
) {
    fun isHappening(now: Long): Boolean = now in start until end
}

/**
 * What the person chose to see in « En ce moment »: the [kinds] shown (all of them on a new
 * device) and whether only what happens near them is kept. Kept on the device with the board.
 */
data class LiveNowFilter(val kinds: Set<LiveNowKind> = LiveNowKind.entries.toSet(), val nearOnly: Boolean = false) {
    /** Nothing is filtered out: the quiet word of the frame then reads « Tout ». */
    val isAll: Boolean get() = !nearOnly && kinds.size == LiveNowKind.entries.size

    fun toggle(kind: LiveNowKind): LiveNowFilter = copy(kinds = if (kind in kinds) kinds - kind else kinds + kind)

    fun encode(): String = kinds.sortedBy { it.ordinal }.joinToString(",") { it.id } + "|" + (if (nearOnly) "1" else "0")

    companion object {
        val ALL: LiveNowFilter = LiveNowFilter()

        /** Reads [text] (from [encode]); anything it does not understand gives [ALL], never an error. */
        fun decode(text: String?): LiveNowFilter {
            val parts = text?.split('|') ?: return ALL
            if (parts.size != 2) return ALL
            val kinds = parts[0].split(',').mapNotNull { LiveNowKind.fromId(it.trim()) }.toSet()
            return LiveNowFilter(kinds, parts[1].trim() == "1")
        }
    }
}

/** The rules of the frame « En ce moment ». */
object LiveNow {
    /** The frame never shows more than five things (decision of the owner, 15 December 2026). */
    const val MAX_ITEMS: Int = 5

    /**
     * What the frame shows at [now]: among [items], those happening right now, of a kind the
     * person kept, near [territory] when they asked for it (an item without a place is national
     * and is then left out); the latest started first, [MAX_ITEMS] at most. An empty result means
     * the frame is not drawn at all.
     */
    fun shown(items: List<LiveNowItem>, now: Long, filter: LiveNowFilter = LiveNowFilter.ALL, territory: String? = null): List<LiveNowItem> =
        items.asSequence()
            .filter { it.isHappening(now) && it.kind in filter.kinds }
            .filter { item -> !filter.nearOnly || territory == null || near(item.place, territory) }
            .distinctBy { it.id }
            .sortedWith(compareByDescending<LiveNowItem> { it.start }.thenBy { it.title })
            .take(MAX_ITEMS)
            .toList()

    private fun near(place: String?, territory: String): Boolean =
        place != null && place.lowercase().contains(territory.trim().lowercase())
}
