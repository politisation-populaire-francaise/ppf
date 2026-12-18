package org.politisationpopulairefrancaise.ui.agir

import org.politisationpopulairefrancaise.ui.components.readingWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.WindowWidthClass
import org.politisationpopulairefrancaise.core.agir.AgirHighlights
import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.agir.kits.KitGoal
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.time.currentEpochSeconds
import org.politisationpopulairefrancaise.ui.agir.engagement.EngagementFeatured
import org.politisationpopulairefrancaise.ui.agir.kits.goalLabel
import org.politisationpopulairefrancaise.ui.agir.timer.TimerHomeBlock
import org.politisationpopulairefrancaise.ui.components.PpfInfoRow
import org.politisationpopulairefrancaise.ui.components.PpfListRow
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** A rubric of the home of "Agir": its route when it opens something, its label, its explanation, its icon. */
data class AgirRubric(val id: String, val title: StringResource, val text: StringResource, val icon: ImageVector)

/** The rubrics of "Agir", in the order of the home (inventory B6, entry "Réorganiser le cahier fonctionnel par espaces"). */
object AgirRubrics {
    val AGENDA = AgirRubric("agenda", Res.string.agir_agenda_title, Res.string.agir_agenda_text, Lucide.Calendar)
    val CALLS = AgirRubric("appels", Res.string.agir_calls_title, Res.string.agir_calls_text, Lucide.Megaphone)
    val ORGANISATIONS = AgirRubric("organisations", Res.string.agir_organisations_title, Res.string.agir_organisations_text, Lucide.Building2)
    val COLLECTIVES = AgirRubric("collectifs", Res.string.agir_collectives_title, Res.string.agir_collectives_text, Lucide.Users)
    val GUIDES = AgirRubric("guides", Res.string.agir_guides_title, Res.string.agir_guides_text, Lucide.BookOpen)
    val TESTIFY = AgirRubric("temoigner", Res.string.agir_testify_title, Res.string.agir_testify_text, Lucide.Camera)

    /** « Témoignages publiés » (AG-07, VO-08): the testimonies the team published after its review. */
    val TESTIMONIES = AgirRubric("temoignages-publies", Res.string.temoignages_publies_title, Res.string.temoignages_publies_rubric_text, Lucide.Eye)

    /** The protest mode (AG-13, M25): prepare a protest, offline. */
    val MANIFESTATION = AgirRubric("mode-manifestation", Res.string.agir_protest_mode_title, Res.string.agir_protest_mode_text, Lucide.HandFist)

    /** Solidarity funds (M35, AG-10): opens the solidarity rubric on its funds. */
    val SOLIDARITY = AgirRubric("solidarite", Res.string.agir_solidarity_title, Res.string.agir_solidarity_text, Lucide.HandHelping)

    /** "Je veux aider" (M35, AG-12): opens the solidarity rubric on the volunteer missions. */
    val HELP = AgirRubric("aider", Res.string.agir_help_title, Res.string.agir_help_text, Lucide.Heart)

    /** « Mes proches à mobiliser » (AG-63): the private list of a few relatives, on the device only. */
    val PROCHES = AgirRubric("proches", Res.string.proches_rubric_title, Res.string.proches_rubric_text, Lucide.UsersRound)

    /** « Fédérer » (D-195): convince one's circle; the list of relatives, the kit and its cards to share. */
    val FEDERER = AgirRubric("federer", Res.string.federer_rubric_title, Res.string.federer_rubric_text, Lucide.MessageCircle)

    /** « S'engager en politique » (D-196, D-213): the steps in the order of the electoral calendar. */
    val ENGAGER = AgirRubric("s-engager", Res.string.engager_rubric_title, Res.string.engager_rubric_text, Lucide.Vote)

    /** « Se réunir » (D-198): collectifs, organisations, « Créer une association », rooms. */
    val GATHER = AgirRubric("se-reunir", Res.string.gather_rubric_title, Res.string.gather_rubric_text, Lucide.Users)

    /** « Kit contre le harcèlement » (AG-59, D-230): opens the kit the shell draws over the window. */
    val HARASSMENT = AgirRubric("harcelement", Res.string.harcelement_help_title, Res.string.harcelement_help_text, Lucide.ShieldCheck)

    /** The strike simulator (AG-60) in « Tenir » (D-190); it is also reached from the strike funds. */
    val STRIKE = AgirRubric("simulateur-greve", Res.string.greve_entry_title, Res.string.greve_entry_text, Lucide.ListChecks)

    /**
     * The sections of the home, in the order of the roadmap of the MVP 1 (jalon 2, D-231): one heading each,
     * so that a phone shows a few cards at a time instead of one long list. « S'engager en politique » is put
     * forward above them (D-213); nothing is hidden (D-211).
     */
    val sections: List<AgirSection> = listOf(
        AgirSection("se-mobiliser", Res.string.agir_section_mobilize, listOf(AGENDA, CALLS, GATHER, COLLECTIVES, ORGANISATIONS)),
        AgirSection("tenir", Res.string.agir_section_hold, listOf(SOLIDARITY, HELP, STRIKE, GUIDES)),
        AgirSection("federer", Res.string.agir_section_federate, listOf(FEDERER, PROCHES)),
        AgirSection("se-proteger", Res.string.agir_section_protect, listOf(MANIFESTATION, HARASSMENT, TESTIFY, TESTIMONIES)),
    )

    /** « Kits d'action citoyenne » (D-232): a card of its own under the highlight, above the sections. */
    val KITS = AgirRubric("kits", Res.string.kits_rubric_title, Res.string.kits_rubric_text, Lucide.ListChecks)

    /** What can be opened today: the kits, the cards of the sections, then the highlight of « S'engager en politique ». */
    val available: List<AgirRubric> = listOf(KITS) + sections.flatMap { it.rubrics } + ENGAGER

    /** Planned but not ready: shown honestly, disabled, without any date. */
    val inPreparation: List<AgirRubric> = listOf(
        AgirRubric("secours", Res.string.agir_safety_title, Res.string.agir_safety_text, Lucide.LifeBuoy),
        AgirRubric("materiel", Res.string.agir_material_title, Res.string.agir_material_text, Lucide.Printer),
        AgirRubric("sans-internet", Res.string.agir_offline_title, Res.string.agir_offline_text, Lucide.Bluetooth),
    )
}

/** A heading of the home of "Agir" and its cards. */
data class AgirSection(val id: String, val title: StringResource, val rubrics: List<AgirRubric>)

/** Test tags of the home of "Agir". */
object AgirTags {
    const val HOME = "agir-home"
    const val RUBRIC = "agir-rubric-" // followed by the rubric id
    const val SOON = "agir-soon-" // followed by the rubric id
    const val SOON_TITLE = "agir-soon-title"
    const val SECTION = "agir-section-" // followed by the section id
    const val BACK = "agir-back"
    const val PENDING = "agir-pending"
    const val COLLECTIVES = "agir-collectives"

    /** The plain rooms (salons) reached from the directory of the collectifs. */
    const val ROOMS = "agir-rooms"

    /** « Que voulez-vous faire ? »: the block of the rows of the home. */
    const val WANTS = "agir-wants"

    /** « Tout voir »: unfolds every tool of « Agir » under the home. */
    const val ALL = "agir-all"
    const val ALL_TOOLS = "agir-all-tools"
}

/** How many cards a row of the home holds for a given width: 1 on phones, 2 on tablets, 3 on wide windows. */
fun agirColumns(width: Dp): Int = when {
    width < 560.dp -> 1
    width < 900.dp -> 2
    else -> 3
}

/** One answer to « Que voulez-vous faire ? »: a goal of the kits (D-232) or a rubric of « Agir ». */
internal class AgirWant(val label: StringResource, val icon: ImageVector, val goal: KitGoal? = null, val rubric: AgirRubric? = null) {
    val tag: String get() = goal?.let { AgirNowTags.GOAL + it.id } ?: (AgirTags.RUBRIC + requireNotNull(rubric).id)
}

/** The six rows of the home, in the order of the validated mockup (15 December 2026). */
internal val agirWants: List<AgirWant> = listOf(
    AgirWant(Res.string.agir_want_protest, Lucide.Flag, goal = KitGoal.MANIFESTER),
    AgirWant(Res.string.agir_want_strike, Lucide.HandFist, goal = KitGoal.GREVE),
    AgirWant(Res.string.agir_want_help, Lucide.HandHelping, rubric = AgirRubrics.HELP),
    AgirWant(Res.string.agir_want_convince, Lucide.MessagesSquare, rubric = AgirRubrics.FEDERER),
    AgirWant(Res.string.agir_want_testify, Lucide.Camera, rubric = AgirRubrics.TESTIFY),
    AgirWant(Res.string.agir_want_protect, Lucide.ShieldCheck, goal = KitGoal.SE_PROTEGER),
)

/**
 * The home of "Agir", decluttered (D-245): three blocks at most. « Que voulez-vous faire ? » as six simple
 * rows; what is happening now, near the person first, as tinted cards (with the next milestone of the
 * electoral calendar, D-213); then « Tout voir », which unfolds every tool of the space as rows, by
 * section, with the rubrics in preparation: nothing that opened from the old home has disappeared (D-210).
 * The alerts of « Sans nouvelles de moi » (AG-55) stay above everything when there is one.
 */
@Composable
internal fun AgirHome(
    windowClass: WindowClass,
    onOpen: (AgirRubric) -> Unit,
    modifier: Modifier = Modifier,
    today: CivilDate = ParisTime.dateOf(ParisTime.epochDay(currentEpochSeconds())),
    highlights: AgirHighlights? = null,
    now: Long = currentEpochSeconds(),
    nowActions: AgirNowActions? = null,
    onGoal: ((KitGoal) -> Unit)? = null,
    territory: MyTerritory? = null,
    onChooseTerritory: (() -> Unit)? = null,
    isMine: (org.politisationpopulairefrancaise.core.agir.agenda.Mobilization) -> Boolean = { false },
) {
    var allOpen by rememberSaveable { mutableStateOf(false) }
    var soonOpen by rememberSaveable { mutableStateOf(false) }
    val palette = PpfTheme.palette
    val compact = windowClass.width == WindowWidthClass.COMPACT
    // A goal opens the kits that serve it; without the kits (a screen shown alone), its rubric.
    val shownWants = agirWants.filter { it.rubric != null || onGoal != null }
    val onHome = shownWants.mapNotNull { it.rubric?.id }.toSet()
    Column(modifier.fillMaxSize().background(palette.surface0).verticalScroll(rememberScrollState()).padding(if (compact) 20.dp else 24.dp)) {
        Column(Modifier.readingWidth().testTag(AgirTags.HOME)) {
            // AG-55 « Sans nouvelles de moi »: the alerts of relatives first, then the person's own timer and the discreet lines.
            TimerHomeBlock(onOpenOwn = { onOpen(AgirRubrics.MANIFESTATION) }, modifier = Modifier.padding(bottom = 12.dp))

            // Block 1: « Que voulez-vous faire ? »
            Text(stringResource(Res.string.agir_home_question), style = MaterialTheme.typography.headlineSmall, color = palette.ink, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(6.dp))
            Column(Modifier.testTag(AgirTags.WANTS)) {
                shownWants.forEachIndexed { index, want ->
                    PpfListRow(
                        title = stringResource(want.label),
                        icon = want.icon,
                        onClick = { want.goal?.let { goal -> onGoal?.invoke(goal) } ?: want.rubric?.let(onOpen) },
                        divider = index < shownWants.lastIndex,
                        modifier = Modifier.testTag(want.tag),
                    )
                }
            }

            // Block 2: what is happening now, near the person first, and the next milestone of the calendar (D-213).
            Spacer(Modifier.height(20.dp))
            if (highlights != null && nowActions != null) {
                AgirNowCard(highlights, now, nowActions, Modifier, territory, onChooseTerritory, isMine)
                Spacer(Modifier.height(10.dp))
            }
            EngagementFeatured(today, onOpen = { onOpen(AgirRubrics.ENGAGER) })

            // Block 3: « Tout voir », every tool of the space.
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.agir_home_all_title), style = MaterialTheme.typography.titleMedium, color = palette.ink, modifier = Modifier.weight(1f).semantics { heading() })
                Text(
                    text = stringResource(if (allOpen) Res.string.agir_home_all_hide else Res.string.agir_home_all),
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.brand,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(role = Role.Button) { allOpen = !allOpen }
                        .heightIn(min = 48.dp)
                        .padding(start = 12.dp, top = 14.dp, bottom = 14.dp)
                        .testTag(AgirTags.ALL),
                )
            }
            if (allOpen) {
                Column(Modifier.testTag(AgirTags.ALL_TOOLS)) {
                    // D-232: every kit and guide in one place, then the goals that are not on the home.
                    RubricRow(AgirRubrics.KITS, onOpen)
                    if (onGoal != null) {
                        KitGoal.entries.filter { goal -> shownWants.none { it.goal == goal } }.forEach { goal ->
                            PpfListRow(
                                title = stringResource(Res.string.kits_filter_title) + " " + stringResource(goalLabel(goal)).replaceFirstChar { it.lowercase() },
                                icon = Lucide.ListChecks,
                                onClick = { onGoal(goal) },
                                modifier = Modifier.testTag(AgirNowTags.GOAL + goal.id),
                            )
                        }
                    }
                    AgirRubrics.sections.forEach { section ->
                        val rubrics = section.rubrics.filter { it.id !in onHome }
                        if (rubrics.isNotEmpty()) {
                            SectionTitle(stringResource(section.title), Modifier.testTag(AgirTags.SECTION + section.id))
                            rubrics.forEach { rubric -> RubricRow(rubric, onOpen) }
                        }
                    }
                    // The rubrics in preparation stay listed (« tout reste visible »), folded under one line.
                    PpfTextButton(
                        onClick = { soonOpen = !soonOpen },
                        text = if (soonOpen) stringResource(Res.string.agir_soon_hide) else stringResource(Res.string.agir_soon_show, AgirRubrics.inPreparation.size),
                        modifier = Modifier.padding(top = 8.dp).testTag(AgirNowTags.SOON_TOGGLE),
                    )
                    if (soonOpen) {
                        SectionTitle(stringResource(Res.string.agir_soon_title), Modifier.testTag(AgirTags.SOON_TITLE))
                        Text(stringResource(Res.string.agir_soon_text), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                        AgirRubrics.inPreparation.forEach { rubric ->
                            PpfInfoRow(
                                title = stringResource(rubric.title),
                                detail = stringResource(rubric.text),
                                icon = rubric.icon,
                                unavailable = true,
                                modifier = Modifier.testTag(AgirTags.SOON + rubric.id),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = PpfTheme.palette.inkMuted, modifier = modifier.padding(top = 20.dp, bottom = 2.dp).semantics { heading() })
}

/** One tool of « Agir » as a row: its icon, its name, one line of explanation. */
@Composable
private fun RubricRow(rubric: AgirRubric, onOpen: (AgirRubric) -> Unit) {
    PpfListRow(
        title = stringResource(rubric.title),
        detail = stringResource(rubric.text),
        icon = rubric.icon,
        onClick = { onOpen(rubric) },
        modifier = Modifier.testTag(AgirTags.RUBRIC + rubric.id),
    )
}
