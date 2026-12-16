package org.politisationpopulairefrancaise.ui.agir.collectives

import org.politisationpopulairefrancaise.ui.components.readingWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.agir.agenda.Mobilization
import org.politisationpopulairefrancaise.core.agir.calls.Call
import org.politisationpopulairefrancaise.core.agir.collectives.Collective
import org.politisationpopulairefrancaise.ui.account.AccountSession
import org.politisationpopulairefrancaise.ui.account.AccountUiState
import org.politisationpopulairefrancaise.ui.account.LocalCanPublish
import org.politisationpopulairefrancaise.ui.account.PublishBlockedNotice
import org.politisationpopulairefrancaise.ui.agir.agenda.AgendaLibrary
import org.politisationpopulairefrancaise.ui.agir.agenda.whenText
import org.politisationpopulairefrancaise.ui.agir.calls.CallsLibrary
import org.politisationpopulairefrancaise.ui.agir.calls.typeLabelResource as callTypeLabel
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfPrimaryButton
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.shortNpub
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.collectifs_back
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_calls_empty
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_charter_hide
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_charter_show
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_charter_title
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_events_empty
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_join
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_joined
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_language
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_launch_call
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_leave
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_membership_note
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_open_room
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_propose_event
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_publish_title
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_roles_admins
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_roles_founder
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_roles_moderators
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_roles_none
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_roles_note
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_roles_title
import org.politisationpopulairefrancaise.ui.resources.collectifs_page_you
import androidx.compose.foundation.background
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.semantics.clearAndSetSemantics
import org.politisationpopulairefrancaise.ui.components.Avatar
import org.politisationpopulairefrancaise.ui.components.PpfKeyFigures
import org.politisationpopulairefrancaise.ui.components.PpfListRow
import org.politisationpopulairefrancaise.ui.components.PpfQuietLink
import org.politisationpopulairefrancaise.ui.components.PpfQuietNote
import org.politisationpopulairefrancaise.ui.components.PpfTabs
import org.politisationpopulairefrancaise.ui.components.PpfTintBlock
import org.politisationpopulairefrancaise.ui.resources.badge_example
import org.politisationpopulairefrancaise.ui.resources.ensemble_collective_figure_events
import org.politisationpopulairefrancaise.ui.resources.ensemble_collective_figure_calls
import org.politisationpopulairefrancaise.ui.resources.ensemble_collective_figure_territory
import org.politisationpopulairefrancaise.ui.resources.ensemble_collective_tab_agenda
import org.politisationpopulairefrancaise.ui.resources.ensemble_collective_tab_calls
import org.politisationpopulairefrancaise.ui.resources.ensemble_collective_tab_about
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** The three views of the page of a collectif, as text tabs. */
internal enum class CollectiveTab(val id: String) { AGENDA("agenda"), CALLS("appels"), ABOUT("a-propos") }

/**
 * The page of a collectif (AG-48), in the style of « Ensemble » (D-247): its avatar and name, a
 * line of presentation, its key figures, one filled button (join, then its salon once joined), and
 * its contents behind three text tabs: agenda, calls, about (charter and public roles). For its
 * founder, administrators and moderators, the two composers of "Agir" in its name stay above the tabs.
 * A collectif has no member count: joining stays on the device and the server knows no member.
 */
@Composable
internal fun CollectivePage(
    library: CollectivesLibrary,
    collective: Collective,
    session: AccountSession,
    agenda: AgendaLibrary,
    calls: CallsLibrary,
    compact: Boolean,
    onOpenMobilization: (Mobilization) -> Unit,
    onOpenCall: (Call) -> Unit,
) {
    val palette = PpfTheme.palette
    // The events and calls of the collectif are those of the agenda and of the wall: started if they were not.
    LaunchedEffect(agenda) { agenda.start() }
    LaunchedEffect(calls) { calls.start() }
    val me = (session.state as? AccountUiState.Ready)?.publicKey?.hex
    val canPublish = LocalCanPublish.current
    val joined = library.isMember(collective)
    val organiser = library.canPublishFor(collective, me)
    val events = library.eventsOf(collective, agenda.mobilizations, agenda.now)
    val openCalls = library.callsOf(collective, calls.calls)
    var charterShown by rememberSaveable(collective.id) { mutableStateOf(false) }
    var tab by rememberSaveable(collective.id) { mutableStateOf(CollectiveTab.AGENDA) }
    val link = CollectiveLink(collective.id, collective.displayName)
    val example = stringResource(Res.string.badge_example)

    Column(
        Modifier.fillMaxSize().background(palette.surface0).verticalScroll(rememberScrollState()).testTag(CollectivesTags.PAGE),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.readingWidth().padding(horizontal = if (compact) 20.dp else 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PpfIconButton(Lucide.ArrowLeft, stringResource(Res.string.collectifs_back), library::back, Modifier.testTag(CollectivesTags.PAGE_BACK), tint = palette.ink)
                Spacer(Modifier.width(4.dp))
                Text(stringResource(typeLabel(collective.type)), style = MaterialTheme.typography.titleMedium, color = palette.ink)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(
                    seed = collective.id,
                    letters = collective.displayName.trim().take(1).uppercase(),
                    size = 76.dp,
                    rounded = true,
                    modifier = Modifier.clearAndSetSemantics { },
                )
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(collective.displayName, style = MaterialTheme.typography.headlineSmall, color = palette.ink, modifier = Modifier.semantics { heading() })
                    Text(
                        text = listOfNotNull(collective.territory, stringResource(scopeLabel(collective.scope)), example.takeIf { collective.example }).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                    )
                }
            }
            collective.about?.let {
                Spacer(Modifier.height(14.dp))
                Text(it, style = MaterialTheme.typography.bodyLarge, color = palette.ink)
            }
            Spacer(Modifier.height(16.dp))
            PpfKeyFigures(
                listOfNotNull(
                    events.size.toString() to stringResource(Res.string.ensemble_collective_figure_events),
                    openCalls.size.toString() to stringResource(Res.string.ensemble_collective_figure_calls),
                    collective.territory?.let { it to stringResource(Res.string.ensemble_collective_figure_territory) },
                ),
            )

            // Joining stays on the device: nothing is published, the server knows no member.
            Spacer(Modifier.height(16.dp))
            // The one filled button takes the width; the other way in is a quiet word under it.
            Column {
                if (joined) {
                    PpfPrimaryButton(
                        onClick = { library.openRoom(collective) },
                        text = stringResource(Res.string.collectifs_page_open_room),
                        icon = Lucide.MessagesSquare,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag(CollectivesTags.OPEN_ROOM),
                    )
                    PpfQuietLink(
                        text = stringResource(Res.string.collectifs_page_leave),
                        onClick = { library.leave(collective) },
                        color = palette.inkMuted,
                        modifier = Modifier.testTag(CollectivesTags.LEAVE),
                    )
                } else {
                    PpfPrimaryButton(
                        onClick = { library.join(collective) },
                        text = stringResource(Res.string.collectifs_page_join),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag(CollectivesTags.JOIN),
                    )
                    PpfQuietLink(
                        text = stringResource(Res.string.collectifs_page_open_room),
                        onClick = { library.openRoom(collective) },
                        icon = Lucide.MessagesSquare,
                        modifier = Modifier.testTag(CollectivesTags.OPEN_ROOM),
                    )
                }
            }
            PpfQuietNote(
                text = stringResource(if (joined) Res.string.collectifs_page_joined else Res.string.collectifs_page_membership_note),
                modifier = Modifier.padding(top = 8.dp),
                icon = Lucide.Lock,
            )

            if (organiser) {
                // The two composers of "Agir" in the name of the collectif, as quiet words.
                Spacer(Modifier.height(12.dp))
                Text(stringResource(Res.string.collectifs_page_publish_title), style = MaterialTheme.typography.titleSmall, color = palette.ink, modifier = Modifier.semantics { heading() })
                // A compromised account no longer publishes (S-146): the buttons are greyed out and say why.
                PublishBlockedNotice()
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    PpfTextButton(
                        onClick = {
                            val composer = agenda.composer
                            if (composer.draft.territory.isBlank()) composer.draft = composer.draft.copy(territory = collective.territory.orEmpty())
                            composer.collective = link
                            composer.open = true
                            library.proposeEvent(collective)
                        },
                        text = stringResource(Res.string.collectifs_page_propose_event),
                        enabled = canPublish,
                        modifier = Modifier.heightIn(min = 48.dp).testTag(CollectivesTags.PROPOSE_EVENT),
                    )
                    PpfTextButton(
                        onClick = {
                            val composer = calls.composer
                            if (composer.draft.territory.isBlank()) composer.draft = composer.draft.copy(territory = collective.territory.orEmpty())
                            composer.collective = link
                            composer.open = true
                            library.launchCall(collective)
                        },
                        text = stringResource(Res.string.collectifs_page_launch_call),
                        enabled = canPublish,
                        modifier = Modifier.heightIn(min = 48.dp).testTag(CollectivesTags.LAUNCH_CALL),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            PpfTabs(
                labels = listOf(
                    stringResource(Res.string.ensemble_collective_tab_agenda),
                    stringResource(Res.string.ensemble_collective_tab_calls),
                    stringResource(Res.string.ensemble_collective_tab_about),
                ),
                selected = tab.ordinal,
                onSelect = { tab = CollectiveTab.entries[it] },
                tagFor = { CollectivesTags.PAGE_TAB + CollectiveTab.entries[it].id },
            )
            HorizontalDivider(color = palette.border)

            when (tab) {
                CollectiveTab.AGENDA -> Column(Modifier.testTag(CollectivesTags.EVENTS)) {
                    if (events.isEmpty()) Empty(stringResource(Res.string.collectifs_page_events_empty))
                    events.forEachIndexed { index, mobilization ->
                        PpfListRow(
                            title = mobilization.displayTitle,
                            detail = listOfNotNull(whenText(mobilization, full = false), mobilization.location, example.takeIf { mobilization.example }).joinToString(" · "),
                            icon = Lucide.Calendar,
                            onClick = { onOpenMobilization(mobilization) },
                            divider = index < events.lastIndex,
                            modifier = Modifier.testTag(CollectivesTags.EVENT + mobilization.identifier),
                        )
                    }
                }
                CollectiveTab.CALLS -> Column(Modifier.testTag(CollectivesTags.CALLS)) {
                    if (openCalls.isEmpty()) Empty(stringResource(Res.string.collectifs_page_calls_empty))
                    openCalls.forEachIndexed { index, call ->
                        PpfListRow(
                            title = call.displayTitle,
                            detail = listOfNotNull(stringResource(callTypeLabel(call.type)), example.takeIf { call.isExample }).joinToString(" · "),
                            icon = Lucide.Megaphone,
                            onClick = { onOpenCall(call) },
                            divider = index < openCalls.lastIndex,
                            modifier = Modifier.testTag(CollectivesTags.CALL + call.slug),
                        )
                    }
                }
                CollectiveTab.ABOUT -> Column(Modifier.padding(top = 14.dp)) {
                    Text(
                        text = listOfNotNull(
                            stringResource(typeLabel(collective.type)),
                            stringResource(scopeLabel(collective.scope)),
                            collective.territory,
                            stringResource(Res.string.collectifs_page_language, languageLabel(collective.language)),
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkMuted,
                    )
                    if (collective.themes.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(collective.themes.joinToString("  ") { "#$it" }, style = MaterialTheme.typography.bodyMedium, color = palette.brand)
                    }
                    collective.internalCharter?.let { charter ->
                        PpfQuietLink(
                            text = stringResource(if (charterShown) Res.string.collectifs_page_charter_hide else Res.string.collectifs_page_charter_show),
                            onClick = { charterShown = !charterShown },
                            modifier = Modifier.testTag(CollectivesTags.CHARTER_TOGGLE),
                        )
                        if (charterShown) {
                            PpfTintBlock(Modifier.testTag(CollectivesTags.CHARTER_TEXT)) {
                                Text(stringResource(Res.string.collectifs_page_charter_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
                                Spacer(Modifier.height(4.dp))
                                Text(charter, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(stringResource(Res.string.collectifs_page_roles_title), style = MaterialTheme.typography.titleSmall, color = palette.ink, modifier = Modifier.semantics { heading() })
                    Spacer(Modifier.height(6.dp))
                    Roles(library, collective, me)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Empty(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.inkMuted, modifier = Modifier.padding(vertical = 20.dp))
}

/** The public roles of the collectif's room (D-131): its founder, its administrators, its moderators; never its members. */
@Composable
private fun Roles(library: CollectivesLibrary, collective: Collective, me: String?) {
    val palette = PpfTheme.palette
    val moderation = library.rolesOf(collective)
    val admins = (moderation?.admins ?: listOf(collective.founder)).filter { it != collective.founder }
    val moderators = moderation?.moderators.orEmpty()
    val none = stringResource(Res.string.collectifs_page_roles_none)
    val myName = me?.let { stringResource(Res.string.collectifs_page_you, shortNpub(it)) }
    fun name(key: String): String = if (key == me && myName != null) myName else shortNpub(key)
    Column(Modifier.fillMaxWidth().testTag(CollectivesTags.ROLES), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(Res.string.collectifs_page_roles_founder, name(collective.founder)), style = MaterialTheme.typography.bodyMedium, color = palette.ink)
        Text(stringResource(Res.string.collectifs_page_roles_admins, admins.joinToString { name(it) }.ifEmpty { none }), style = MaterialTheme.typography.bodyMedium, color = palette.ink)
        Text(stringResource(Res.string.collectifs_page_roles_moderators, moderators.joinToString { name(it) }.ifEmpty { none }), style = MaterialTheme.typography.bodyMedium, color = palette.ink)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(Res.string.collectifs_page_roles_note), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
    }
}
