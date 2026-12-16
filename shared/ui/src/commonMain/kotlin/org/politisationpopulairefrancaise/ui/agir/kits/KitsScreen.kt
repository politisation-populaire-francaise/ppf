package org.politisationpopulairefrancaise.ui.agir.kits

import org.politisationpopulairefrancaise.ui.components.readingWidth
import org.politisationpopulairefrancaise.ui.resources.kits_group_tools
import org.politisationpopulairefrancaise.ui.resources.kits_group_guides
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.WindowWidthClass
import org.politisationpopulairefrancaise.core.agir.kits.CitizenKit
import org.politisationpopulairefrancaise.core.agir.kits.CitizenKits
import org.politisationpopulairefrancaise.core.agir.kits.KitGoal
import org.politisationpopulairefrancaise.core.agir.kits.KitTarget
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.ui.agir.AgirRubrics
import org.politisationpopulairefrancaise.ui.agir.manifestation.GuideReader
import org.politisationpopulairefrancaise.ui.components.PpfCheckRow
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfListRow
import org.politisationpopulairefrancaise.ui.components.PpfSectionHeader
import org.politisationpopulairefrancaise.ui.components.PpfTabs
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.SystemBack
import org.politisationpopulairefrancaise.ui.content.ContentLibrary
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.kits_back
import org.politisationpopulairefrancaise.ui.resources.kits_count
import org.politisationpopulairefrancaise.ui.resources.kits_empty
import org.politisationpopulairefrancaise.ui.resources.kits_filter_clear
import org.politisationpopulairefrancaise.ui.resources.kits_filter_offline
import org.politisationpopulairefrancaise.ui.resources.kits_goal_all
import org.politisationpopulairefrancaise.ui.resources.kits_goal_convaincre
import org.politisationpopulairefrancaise.ui.resources.kits_goal_greve
import org.politisationpopulairefrancaise.ui.resources.kits_goal_manifester
import org.politisationpopulairefrancaise.ui.resources.kits_goal_s_organiser
import org.politisationpopulairefrancaise.ui.resources.kits_goal_se_presenter
import org.politisationpopulairefrancaise.ui.resources.kits_goal_se_proteger
import org.politisationpopulairefrancaise.ui.resources.kits_offline_badge
import org.politisationpopulairefrancaise.ui.resources.kits_offline_detail
import org.politisationpopulairefrancaise.ui.resources.kits_poster_text
import org.politisationpopulairefrancaise.ui.resources.kits_poster_title
import org.politisationpopulairefrancaise.ui.resources.kits_title
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** Test tags of « Kits d'action citoyenne ». */
object KitsTags {
    const val GROUP = "kits-group-"
    const val SCREEN = "kits-screen"
    const val BACK = "kits-back"
    const val GOAL = "kits-goal-" // followed by the goal id
    const val GOAL_ALL = "kits-goal-tout"
    const val OFFLINE = "kits-offline"
    const val CLEAR = "kits-clear"
    const val COUNT = "kits-count"
    const val EMPTY = "kits-empty"
    const val KIT = "kits-kit-" // followed by the kit id
}

/** The label of a goal, for its filter. */
internal fun goalLabel(goal: KitGoal): StringResource = when (goal) {
    KitGoal.MANIFESTER -> Res.string.kits_goal_manifester
    KitGoal.GREVE -> Res.string.kits_goal_greve
    KitGoal.ORGANISER -> Res.string.kits_goal_s_organiser
    KitGoal.CONVAINCRE -> Res.string.kits_goal_convaincre
    KitGoal.SE_PRESENTER -> Res.string.kits_goal_se_presenter
    KitGoal.SE_PROTEGER -> Res.string.kits_goal_se_proteger
}

/**
 * The filters of the kits, kept by « Agir » while the person opens a kit and comes back (D-233): the same goal and
 * the same use without network are still chosen.
 */
class KitsFilters(goalId: String? = null, offlineOnly: Boolean = false) {
    var goalId: String? by mutableStateOf(goalId)
    var offlineOnly: Boolean by mutableStateOf(offlineOnly)

    companion object {
        val Saver: androidx.compose.runtime.saveable.Saver<KitsFilters, Any> = androidx.compose.runtime.saveable.listSaver(
            save = { listOf(it.goalId.orEmpty(), it.offlineOnly) },
            restore = { KitsFilters((it[0] as String).ifEmpty { null }, it[1] as Boolean) },
        )
    }
}

/** The filters of the kits for as long as « Agir » is shown, restored after a rotation. */
@Composable
fun rememberKitsFilters(): KitsFilters = rememberSaveable(saver = KitsFilters.Saver) { KitsFilters() }

/** A kit as the screen shows it: its title, its sentence, its icon; null for a guide not on the device yet. */
private data class ShownKit(val kit: CitizenKit, val title: String, val text: String, val icon: ImageVector, val tool: Boolean)

/**
 * « Kits d'action citoyenne » (D-232, demand of the owner): the tools of « Agir » and the practical guides gathered
 * in one place and filtered by goal (« Je veux… ») and by use without network. A tool opens its rubric
 * ([onOpenRubric] with its id), a guide opens inside « Agir » with its sources. A guide not on the device yet is
 * not listed. Filters and reading stay in memory: nothing is sent.
 */
@Composable
fun KitsScreen(
    library: ContentLibrary,
    windowClass: WindowClass,
    onOpenRubric: (String) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    filters: KitsFilters = rememberKitsFilters(),
) {
    val palette = PpfTheme.palette
    val compact = windowClass.width == WindowWidthClass.COMPACT
    var goalId by filters::goalId
    var offlineOnly by filters::offlineOnly
    var readingSlug by rememberSaveable { mutableStateOf<String?>(null) }
    val scroll = rememberScrollState()
    LaunchedEffect(readingSlug) { scroll.scrollTo(0) }
    SystemBack(enabled = readingSlug != null) { readingSlug = null }
    val guideOf: (String) -> Article? = { slug -> library.guides.firstOrNull { it.slug == slug } }
    val goal = KitGoal.entries.firstOrNull { it.id == goalId }

    Column(
        modifier.fillMaxSize().background(palette.surface0).verticalScroll(scroll)
            .padding(if (compact) 16.dp else 24.dp).testTag(KitsTags.SCREEN),
    ) {
        readingSlug?.let { slug ->
            GuideReader(guideOf(slug), onBack = { readingSlug = null })
            return@Column
        }
        Column(Modifier.readingWidth()) {
            // As the tab « Kits » of « Agir », the tab row of the shell names the page: no way back, no title repeated.
            if (onBack != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PpfIconButton(Lucide.ArrowLeft, stringResource(Res.string.kits_back), onBack, Modifier.testTag(KitsTags.BACK), tint = palette.ink)
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(Res.string.kits_title), style = MaterialTheme.typography.headlineSmall, color = palette.ink, modifier = Modifier.weight(1f).semantics { heading() })
                }
            }

            // « Je veux… » as text tabs (D-245): one goal at a time, « Tout » first; they scroll on a narrow phone.
            val goals = KitGoal.entries
            PpfTabs(
                labels = listOf(stringResource(Res.string.kits_goal_all)) + goals.map { stringResource(goalLabel(it)) },
                selected = goal?.let { goals.indexOf(it) + 1 } ?: 0,
                onSelect = { index -> goalId = goals.getOrNull(index - 1)?.id },
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp),
                tagFor = { index -> if (index == 0) KitsTags.GOAL_ALL else KitsTags.GOAL + goals[index - 1].id },
            )
            HorizontalDivider(color = palette.border)
            PpfCheckRow(stringResource(Res.string.kits_filter_offline), offlineOnly, { offlineOnly = !offlineOnly }, Modifier.testTag(KitsTags.OFFLINE))

            val shown = CitizenKits.filter(goal, offlineOnly).mapNotNull { kit -> shownKit(kit, guideOf) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    pluralStringResource(Res.plurals.kits_count, shown.size, shown.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                    modifier = Modifier.weight(1f).testTag(KitsTags.COUNT).semantics { liveRegion = LiveRegionMode.Polite },
                )
                if (goal != null || offlineOnly) {
                    PpfTextButton(onClick = { goalId = null; offlineOnly = false }, text = stringResource(Res.string.kits_filter_clear), modifier = Modifier.testTag(KitsTags.CLEAR))
                }
            }
            if (shown.isEmpty()) {
                Text(stringResource(Res.string.kits_empty), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted, modifier = Modifier.padding(top = 8.dp).testTag(KitsTags.EMPTY))
            }
            // Tools first, then guides, each under its own heading: two short lists of rows read better than one long one.
            listOf(true to Res.string.kits_group_tools, false to Res.string.kits_group_guides).forEach { (tools, groupTitle) ->
                val group = shown.filter { it.tool == tools }
                if (group.isEmpty()) return@forEach
                Spacer(Modifier.height(12.dp))
                PpfSectionHeader(stringResource(groupTitle, group.size), Modifier.testTag(KitsTags.GROUP + if (tools) "outils" else "guides"))
                group.forEachIndexed { index, item ->
                    KitRow(item, divider = index < group.lastIndex) {
                        when (val target = item.kit.target) {
                            is KitTarget.Rubric -> onOpenRubric(target.id)
                            is KitTarget.Guide -> readingSlug = target.slug
                        }
                    }
                }
            }
        }
    }
}

/** The title and sentence of a kit: its rubric's for a tool, the guide's for a guide (null when not on the device). */
@Composable
private fun shownKit(kit: CitizenKit, guideOf: (String) -> Article?): ShownKit? = when (val target = kit.target) {
    is KitTarget.Guide -> guideOf(target.slug)?.let { article ->
        ShownKit(kit, article.title.removePrefix("[EXEMPLE]").trim(), article.summary.orEmpty(), Lucide.BookOpen, tool = false)
    }
    is KitTarget.Rubric -> if (kit.id == CitizenKits.POSTER) {
        ShownKit(kit, stringResource(Res.string.kits_poster_title), stringResource(Res.string.kits_poster_text), Lucide.Printer, tool = true)
    } else {
        AgirRubrics.available.firstOrNull { it.id == target.id }?.let { rubric ->
            ShownKit(kit, stringResource(rubric.title), stringResource(rubric.text), rubric.icon, tool = true)
        }
    }
}

/** A kit as a simple row: its icon, its name, one line that says what it is for, and whether it works without network. */
@Composable
private fun KitRow(item: ShownKit, divider: Boolean, onOpen: () -> Unit) {
    val offline = stringResource(Res.string.kits_offline_badge)
    val detail = when {
        item.kit.offline && item.text.isNotBlank() -> stringResource(Res.string.kits_offline_detail, offline, item.text)
        item.kit.offline -> offline
        else -> item.text.takeIf { it.isNotBlank() }
    }
    PpfListRow(title = item.title, onClick = onOpen, modifier = Modifier.testTag(KitsTags.KIT + item.kit.id), icon = item.icon, detail = detail, divider = divider)
}
