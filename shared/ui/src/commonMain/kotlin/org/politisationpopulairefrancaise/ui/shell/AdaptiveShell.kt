package org.politisationpopulairefrancaise.ui.shell

import org.politisationpopulairefrancaise.ui.agir.MyTerritory
import org.politisationpopulairefrancaise.core.text.FrenchText
import org.politisationpopulairefrancaise.ui.comprendre.elus.CommuneChooserDialog
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.resources.live_upcoming_choose
import org.politisationpopulairefrancaise.ui.endirect.LiveBoardTags
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.contact.CaseSender
import org.politisationpopulairefrancaise.ui.components.LocalCaseSender
import org.politisationpopulairefrancaise.ui.components.SystemBack
import org.politisationpopulairefrancaise.core.comprendre.ComprendreDeviceData
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.WindowWidthClass
import org.politisationpopulairefrancaise.ui.endirect.EnDirectScreen
import org.politisationpopulairefrancaise.ui.voir.VoirRequestSession
import org.politisationpopulairefrancaise.ui.voir.VoirScreen
import org.politisationpopulairefrancaise.ui.voir.parlement.ParliamentState
import org.politisationpopulairefrancaise.core.voir.parlement.VoteAlertCodes
import org.politisationpopulairefrancaise.ui.voir.parlement.ParliamentWeekSlot
import org.politisationpopulairefrancaise.ui.voir.parlement.rememberParliamentState
import org.politisationpopulairefrancaise.ui.voir.parlement.rememberParliamentWeekState
import org.politisationpopulairefrancaise.ui.voir.rememberVoirRequestSession
import org.politisationpopulairefrancaise.ui.voir.VoirState
import org.politisationpopulairefrancaise.ui.voir.rememberVoirState
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.account.AccountSession
import org.politisationpopulairefrancaise.ui.account.AccountUiState
import org.politisationpopulairefrancaise.ui.account.MailboxSetting
import org.politisationpopulairefrancaise.ui.account.MySpaceScreen
import org.politisationpopulairefrancaise.ui.account.rememberAccountSession
import org.politisationpopulairefrancaise.ui.account.rememberMailboxSetting
import org.politisationpopulairefrancaise.ui.agir.AgirRoute
import org.politisationpopulairefrancaise.ui.agir.AgirScreen
import org.politisationpopulairefrancaise.ui.agir.AgirPlugged
import org.politisationpopulairefrancaise.ui.agir.agenda.AgendaLibrary
import org.politisationpopulairefrancaise.ui.agir.agenda.AgendaScreen
import org.politisationpopulairefrancaise.ui.agir.agenda.OrganisationAgenda
import org.politisationpopulairefrancaise.ui.agir.agenda.UpcomingMobilizations
import org.politisationpopulairefrancaise.ui.agir.agenda.rememberAgendaLibrary
import org.politisationpopulairefrancaise.ui.agir.testimonies.TestimonyLibrary
import org.politisationpopulairefrancaise.ui.agir.testimonies.rememberTestimonyLibrary
import org.politisationpopulairefrancaise.ui.agir.calls.CallsLibrary
import org.politisationpopulairefrancaise.ui.account.ProvidePublishing
import org.politisationpopulairefrancaise.ui.agir.manifestation.HelpButton
import org.politisationpopulairefrancaise.ui.agir.manifestation.HelpSheetHost
import org.politisationpopulairefrancaise.ui.agir.manifestation.ProvideHelp
import org.politisationpopulairefrancaise.ui.agir.manifestation.rememberHelpState
import org.politisationpopulairefrancaise.ui.agir.security.DeviceSecurityGate
import org.politisationpopulairefrancaise.ui.agir.security.LocalPreparePhoneNotifications
import org.politisationpopulairefrancaise.ui.agir.security.ProvideDeviceSecurity
import org.politisationpopulairefrancaise.ui.agir.security.RegisterErasable
import org.politisationpopulairefrancaise.ui.agir.timer.rememberTimerState
import org.politisationpopulairefrancaise.ui.agir.camera.rememberProtectedCameraState
import org.politisationpopulairefrancaise.ui.agir.proches.ProchesState
import org.politisationpopulairefrancaise.ui.agir.proches.rememberProchesState
import org.politisationpopulairefrancaise.ui.agir.harassment.HarassmentKitLayer
import org.politisationpopulairefrancaise.ui.agir.harassment.rememberHarassmentKitState
import org.politisationpopulairefrancaise.core.voir.VoirDeviceData
import org.politisationpopulairefrancaise.ui.agir.security.rememberDeviceSecurity
import org.politisationpopulairefrancaise.ui.agir.calls.CallsScreen
import org.politisationpopulairefrancaise.ui.agir.calls.rememberCallsLibrary
import org.politisationpopulairefrancaise.ui.agir.organisations.OrganisationsLibrary
import org.politisationpopulairefrancaise.ui.agir.organisations.rememberOrganisationsLibrary
import org.politisationpopulairefrancaise.ui.resources.agenda_in_agir_title
import org.politisationpopulairefrancaise.core.WindowHeightClass
import org.politisationpopulairefrancaise.ui.components.Avatar
import org.politisationpopulairefrancaise.ui.components.NavRow
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.Wordmark
import org.politisationpopulairefrancaise.ui.components.AdaptiveWordmark
import org.politisationpopulairefrancaise.ui.components.PpfSymbol
import org.politisationpopulairefrancaise.ui.onboarding.FirstLaunchTutorial
import org.politisationpopulairefrancaise.ui.onboarding.ProvideTutorial
import org.politisationpopulairefrancaise.ui.onboarding.TutorialState
import org.politisationpopulairefrancaise.ui.onboarding.rememberTutorialState
import org.politisationpopulairefrancaise.ui.components.avatarLetters
import org.politisationpopulairefrancaise.ui.comprendre.rememberComprendreLibrary
import org.politisationpopulairefrancaise.ui.content.ComprendreScreen
import org.politisationpopulairefrancaise.ui.content.ComprendreSection
import org.politisationpopulairefrancaise.ui.content.ContentLibrary
import org.politisationpopulairefrancaise.ui.endirect.LatestCapBlock
import org.politisationpopulairefrancaise.ui.endirect.LiveBoardState
import org.politisationpopulairefrancaise.ui.endirect.MyElusBlock
import org.politisationpopulairefrancaise.ui.endirect.RemindersBlock
import org.politisationpopulairefrancaise.ui.endirect.UrgentCallsBlock
import org.politisationpopulairefrancaise.ui.endirect.rememberLiveBoardState
import org.politisationpopulairefrancaise.ui.content.rememberContentLibrary
import org.politisationpopulairefrancaise.ui.feed.FeedScreen
import org.politisationpopulairefrancaise.ui.glossaire.ProvideGlossary
import org.politisationpopulairefrancaise.ui.glossaire.rememberGlossaryState
import org.politisationpopulairefrancaise.ui.groups.GroupsLibrary
import org.politisationpopulairefrancaise.ui.groups.rememberGroupsLibrary
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.messages.MessagesScreen
import org.politisationpopulairefrancaise.ui.messages.MessagingSession
import org.politisationpopulairefrancaise.ui.messages.rememberMessagingSession
import org.politisationpopulairefrancaise.ui.revendications.RevendicationViewsState
import org.politisationpopulairefrancaise.ui.revendications.RevendicationsScreen
import org.politisationpopulairefrancaise.ui.revendications.rememberRevendicationViewsState
import org.politisationpopulairefrancaise.ui.revendications.propose.ProposalComposer
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.action_messages
import org.politisationpopulairefrancaise.ui.resources.action_my_space
import org.politisationpopulairefrancaise.ui.resources.action_notifications_soon
import org.politisationpopulairefrancaise.ui.resources.action_open_menu
import org.politisationpopulairefrancaise.ui.resources.action_search_soon
import org.politisationpopulairefrancaise.ui.resources.nav_disclaimer
import org.politisationpopulairefrancaise.ui.resources.nav_search_soon
import org.politisationpopulairefrancaise.ui.resources.space_mon_espace
import org.politisationpopulairefrancaise.ui.decider.DeciderDestination
import org.politisationpopulairefrancaise.ui.decider.DeciderHighlight
import org.politisationpopulairefrancaise.ui.decider.DeciderHighlightFigures
import org.politisationpopulairefrancaise.ui.decider.DeciderHighlights
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.ui.decider.DeciderScreen
import org.politisationpopulairefrancaise.ui.decider.DeciderState
import org.politisationpopulairefrancaise.ui.decider.DeciderRemindersState
import org.politisationpopulairefrancaise.ui.decider.rememberDeciderReminders
import org.politisationpopulairefrancaise.ui.decider.rememberDeciderState
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.ui.elections.ElectionsDestination
import org.politisationpopulairefrancaise.ui.elections.ElectionsScreen
import org.politisationpopulairefrancaise.ui.elections.ElectionsState
import org.politisationpopulairefrancaise.ui.elections.ballotOfElection
import org.politisationpopulairefrancaise.ui.elections.rememberElectionsState
import org.politisationpopulairefrancaise.ui.theme.LocalPpfDimens
import org.politisationpopulairefrancaise.ui.theme.PpfDimens
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.core.notifications.AccountAlerts
import org.politisationpopulairefrancaise.core.social.CommunauteDeviceData
import org.politisationpopulairefrancaise.core.notifications.NotificationEntry
import org.politisationpopulairefrancaise.core.reminders.ReminderStore
import org.politisationpopulairefrancaise.core.decider.DocumentRequestStore
import org.politisationpopulairefrancaise.core.decider.LetterNoteStore
import org.politisationpopulairefrancaise.core.time.currentEpochSeconds
import org.politisationpopulairefrancaise.ui.notifications.NotificationCenterScreen
import org.politisationpopulairefrancaise.ui.notifications.NotificationsSettingsState
import org.politisationpopulairefrancaise.ui.notifications.rememberNotificationCenter
import org.politisationpopulairefrancaise.ui.notifications.rememberNotificationsSettings
import org.politisationpopulairefrancaise.ui.resources.action_notifications
import org.politisationpopulairefrancaise.ui.resources.notif_bell_unread_many
import org.politisationpopulairefrancaise.ui.resources.notif_bell_unread_one
import org.politisationpopulairefrancaise.ui.urne.LocalVoting
import org.politisationpopulairefrancaise.ui.urne.RunVoting
import org.politisationpopulairefrancaise.ui.urne.VotingState
import org.politisationpopulairefrancaise.ui.urne.rememberVotingState

/** Test tags, also useful for accessibility tooling. */
object ShellTags {
    const val SHELL_COMPACT = "shell-compact"
    const val SHELL_MEDIUM = "shell-medium"
    const val SHELL_EXPANDED = "shell-expanded"
    const val MENU_BUTTON = "nav-menu-button"
    const val BOTTOM_BAR = "nav-bottom-bar"
    const val NAV_RAIL = "nav-rail"
    const val NAV_DRAWER = "nav-side-bar"
    const val CONTENT = "content"

    /** The list that scrolls in the menu of phones and tablets, or in the side bar (one of them at a time). */
    const val MENU_LIST = "nav-menu-list"

    /** The fade over the bottom of that list while something is left below. */
    const val MENU_FADE = "nav-menu-fade"

    /** The bell of the top bar, which opens the notification centre. */
    const val NOTIFICATIONS = "nav-notifications"

    /** The navigation entry of a space, wherever it is shown. */
    fun navItem(space: Space): String = "nav-${space.id}"

    /** A secondary entry under a pillar (for now: the practical guides under "Comprendre"). */
    fun subItem(id: String): String = "nav-sub-$id"
}

/**
 * The application shell, adapted to the window size (cahier fonctionnel, S-05 and M18), after
 * the owner's mock-ups of 2026-11-06:
 *
 * - compact width (phone): a top bar (menu, name, the red AIDE button, messages, notifications,
 *   avatar of the account that opens "Mon espace"), a fixed bottom bar with the daily entries in
 *   the owner's order (D-215: En direct, Actu, Carte, Agir, Appels), the rest in a menu opened over
 *   the screen (Élections, Voir, Comprendre, Décider, Revendications);
 * - medium width and low window (phone in landscape): the same top bar with its menu, and a narrow
 *   rail with the five daily entries only, so that each one is visible without scrolling;
 * - medium width (tablet): the top bar with its menu (the sub-rubrics of every rubric, the pages of
 *   the ballots among them) and a rail on the left with every entry, the AIDE button at its head;
 * - expanded width (desktop): a 64 dp top bar with the search field and the "Mon espace" button,
 *   a 280 dp side bar with the daily entries, then the rest, then the disclaimer.
 *
 * Every format reaches every space (D-210: nothing already built is removed).
 */
@Composable
fun AdaptiveShell(dependencies: AppDependencies) {
    var selected by rememberSaveable { mutableStateOf(Space.default) }
    val contentLibrary = rememberContentLibrary(dependencies)
    // The private conversations, kept for the whole run like the library (the open one survives a visit elsewhere).
    val messaging = rememberMessagingSession(dependencies)
    // The rooms of collectives, kept for the whole run (nothing is fetched before the view is shown).
    val groupsLibrary = rememberGroupsLibrary(dependencies)
    // "Agir": the directory of organisations and the agenda, kept for the whole run; the agenda is
    // shown behind "Carte" and inside "Agir", the directory names the organisers of its events.
    val organisationsLibrary = rememberOrganisationsLibrary(dependencies)
    // Started when their screens are first shown, as the rooms are: nothing is loaded before.
    val agendaLibrary = rememberAgendaLibrary(dependencies, start = false)
    val callsLibrary = rememberCallsLibrary(dependencies, start = false)
    // The notification centre (M31), filled while the application is open: a round at start, then every minute.
    val notificationCenter = rememberNotificationCenter(dependencies)
    var centerOpen by rememberSaveable { mutableStateOf(false) }
    val shellScope = rememberCoroutineScope()
    // Anonymous voting (D-110): the boxes, the tokens and the choices of the device, kept for the whole run.
    val voting = rememberVotingState(dependencies)
    val testimonyLibrary = rememberTestimonyLibrary(dependencies, start = false)
    // The AIDE button (M25, AG-27): its emergency sheet over every screen, its rally point on the device.
    val help = rememberHelpState(dependencies, organisationsLibrary, contentLibrary)
    // Erasing the keys also forgets the followed accounts, the conversations and the joined rooms (protection by default).
    val accountSession = rememberAccountSession(dependencies.identityStore, remote = dependencies.remote, onSignOut = {
        voting.forget()
        contentLibrary.clearFollowed()
        // Awaited to the end: the conversations and the joined rooms are really gone when the keys are.
        messaging.forgetAllAndWait()
        groupsLibrary.clearMembershipsAndWait()
        agendaLibrary.forgetUser()
        callsLibrary.clearResponses()
        // The notifications go back to the most protective settings and the server forgets the wake-ups.
        dependencies.notifications?.forget()
        notificationCenter?.reload()
        dependencies.push?.let { push -> shellScope.launch { runCatching { push.clear() } } }
        testimonyLibrary.forgetAll()
    })
    // M33: the lock of the application, the content hidden from the system and the quick erase (S-43 to S-45).
    val security = rememberDeviceSecurity(dependencies)
    // The tutorial of the first launch (D-211, D-216), seen again from Mon espace and the AIDE sheet.
    val tutorial = rememberTutorialState(dependencies.tutorial)
    // A rubric of "Agir" asked by the shell (the last screen of the tutorial), forgotten once applied.
    var agirRoute by remember { mutableStateOf<AgirRoute?>(null) }
    // A section of "Comprendre" asked by the menu (D-240), forgotten once shown.
    var comprendreSection by remember { mutableStateOf<ComprendreSection?>(null) }
    RegisterErasable(dependencies, TutorialState.ERASABLE_ID) { dependencies.tutorial?.forget() }
    // How the person composed « En direct » (views, blocks), kept on the device only.
    val liveBoard = rememberLiveBoardState(dependencies.liveBoard)
    RegisterErasable(dependencies, LiveBoardState.ERASABLE_ID) { liveBoard.forget() }
    // The quick erase (S-44): the keys, with what « Effacer mes clés » already forgets (D-032, D-039), and the rally point.
    RegisterErasable(dependencies, "core-identity") {
        dependencies.identityStore.clear()
        accountSession.signOut()
    }
    RegisterErasable(dependencies, "agir-rally-point") { help.clearRallyPoint() }
    // AG-55 « Sans nouvelles de moi » (D-088): the timer armed here and the deposits received; erasing never cancels a deposit.
    val timer = rememberTimerState(dependencies, help, accountSession, messaging)
    RegisterErasable(dependencies, "agir-minuteur") { timer.eraseFromDevice() }
    // AG-58 « Caméra protégée » (D-089): the photos of the vault; erasing destroys the Keystore key, then the files.
    val protectedCamera = rememberProtectedCameraState()
    help.camera = protectedCamera
    RegisterErasable(dependencies, "agir-camera") { protectedCamera.eraseFromDevice() }
    // AG-63 « Mes proches à mobiliser »: the private list of relatives, on the device only; « Effacer mes clés » erases it too.
    val proches = rememberProchesState(dependencies, accountSession)
    RegisterErasable(dependencies, ProchesState.ERASABLE_ID) { proches.eraseFromDevice() }
    // Communauté (S-44): the messages and checked contacts, the joined rooms, the notifications and push registrations.
    dependencies.database?.let { database ->
        val communaute = remember(database) { CommunauteDeviceData(database) }
        RegisterErasable(dependencies, communaute.messaging)
        RegisterErasable(dependencies, communaute.groups)
        RegisterErasable(dependencies, communaute.notifications)
    }
    // AG-59 « Kit contre le harcèlement »: the evidence of its own vault (own directory, own Keystore key); erasing destroys that key, then the files.
    val harassmentKit = rememberHarassmentKitState()
    help.harassment = harassmentKit
    RegisterErasable(dependencies, "agir-harcelement") { harassmentKit.eraseFromDevice() }
    // « Comprendre » (S-44): progress of the courses, chosen commune and directory packages, department packages of the territories.
    dependencies.database?.let { database -> remember(database) { ComprendreDeviceData.erasables(database) }.forEach { RegisterErasable(dependencies, it) } }
    // Décider: the voting tokens, pending requests and choices of the device (S-44).
    RegisterErasable(dependencies, VotingState.ERASABLE_ID) { voting.eraseFromDevice() }
    // The personal reminders of the device (DE-28, S-98): every reminder and what it was asked for.
    val reminderStore = dependencies.database?.let { database -> remember(database) { ReminderStore(database) } }
    reminderStore?.let { RegisterErasable(dependencies, it) }
    // Décider: the private notes of the letters sent to one's elected officials (DE-09, D-119).
    dependencies.database?.let { database -> RegisterErasable(dependencies, remember(database) { LetterNoteStore(database) }) }
    dependencies.database?.let { database -> RegisterErasable(dependencies, remember(database) { DocumentRequestStore(database) }) }
    // The views of the demands wall, kept for the whole run so that their filters survive a visit elsewhere.
    val revendicationViews = rememberRevendicationViewsState(dependencies.database, accountSession)
    // "Voir": the open page, the axis and the follows survive a visit to another space.
    val voirState = rememberVoirState(dependencies)
    // Its parliamentary open data (D-065): the open page and the filters survive a visit elsewhere too.
    val parliamentState = rememberParliamentState(dependencies)
    // « Cette semaine au Parlement » (VO-31), attached to it: shown in its screen and in « En direct ».
    rememberParliamentWeekState(dependencies, parliamentState, contentLibrary, voirState) { selected = it }
    // Its requests to the editorial team: drafts and anonymous reports waiting for a server.
    val voirRequests = rememberVoirRequestSession(dependencies, messaging)
    // The quick erase (S-44): what « Voir » keeps on the device (follows, views of the demands wall, parliamentary
    // open data) and in memory (drafts, anonymous reports waiting with their single-use keys).
    RegisterErasable(dependencies, VoirDeviceData.ID) {
        dependencies.database?.let { VoirDeviceData(it).eraseFromDevice() }
        voirState.forgetFollows()
        revendicationViews.reset()
        voirRequests.forget()
        parliamentState.myVotes.forgetOnScreen()
        parliamentState.sponsorships.forgetOnScreen()
        parliamentState.application.forgetOnScreen()
    }
    // "Décider": the open page and the follows survive a visit to another space.
    val deciderState = rememberDeciderState(dependencies)
    // « Élections »: the open page (comparator, ballot, candidate) and the comparison survive a visit to another
    // space; nothing of it is stored, and the quick erase (S-44) forgets it, since it can reveal an opinion.
    val electionsState = rememberElectionsState()
    RegisterErasable(dependencies, ElectionsState.ERASABLE_ID) { electionsState.forget() }
    // The line of the menu of the page on screen in « Élections », read by the menu itself (« you are here »).
    val menuLineOf: (Space) -> String? = remember(electionsState) { { space: Space -> if (space == Space.ELECTIONS) electionsState.menuLine else null } }
    // A link to another space (a party touched in « Élections », a candidate touched in "Décider") opens its page
    // there; closing that page (the back button, the arrow of the page) comes back to the space of the link. Any
    // other way elsewhere (bars, menu, a link of the screen) forgets it ([navigate] below).
    var crossLink by remember { mutableStateOf<CrossLink?>(null) }
    // Watched outside the composition: a page opened or closed does not recompose the whole shell.
    LaunchedEffect(voirState, electionsState) {
        snapshotFlow { Triple(selected, voirState.stack.size, electionsState.stack.size) }.collect { now ->
            val link = crossLink
            val size = when (link?.to) {
                Space.VOIR -> now.second
                Space.ELECTIONS -> now.third
                else -> null
            }
            if (link != null && size != null) {
                if (now.first != link.to) {
                    crossLink = null
                } else if (size < link.depth) {
                    crossLink = null
                    selected = link.from
                    centerOpen = false
                }
            }
        }
    }
    // The form to propose a demand: its draft survives a visit to another space (to create an account, for example).
    val proposalComposer = remember(dependencies) { ProposalComposer(dependencies.contentStore, dependencies.remote) }
    val accountKey = (accountSession.state as? AccountUiState.Ready)?.publicKey?.hex
    // Its two tasks, apart from each other: tokens with the account, ballots without it.
    RunVoting(voting, accountSession, dependencies.dataSaver)
    LaunchedEffect(accountKey) {
        contentLibrary.setAccount(accountKey)
        callsLibrary.setAccount(accountKey)
        messaging.setAccount(accountSession.messagingSigner)
    }
    // A compromised account no longer writes (S-146): the conversations say why, and the alert joins
    // the notification centre even while the category « Mon compte » is off.
    LaunchedEffect(accountSession.compromise) {
        val compromised = accountSession.compromise
        messaging.markOwnCompromised(compromised != null)
        val key = accountSession.accountKey
        if (compromised != null && key != null) notificationCenter?.accountCompromised(key, currentEpochSeconds())
    }
    // How long the server keeps the account's private messages (Mon espace, D-028).
    val mailboxSetting = rememberMailboxSetting(dependencies, accountKey)
    // The notification settings (Mon espace, M31); null without notifications.
    val notificationsSettings = rememberNotificationsSettings(dependencies, accountKey)
    // The reminders of "Décider" (elections DE-28, consultations DE-27), planned again after each reading of its contents.
    val deciderReminders = rememberDeciderReminders(dependencies, notificationsSettings, contentLibrary.decider)
    // A change of settings (details shown, a category enabled) is reflected at once in the centre.
    LaunchedEffect(notificationsSettings?.settings) { notificationCenter?.reload() }
    // The glossary (D-048): read once the bundled contents are imported and after each synchronization,
    // provided to every screen so that the terms of every content open their definition.
    val glossary = rememberGlossaryState(dependencies)
    LaunchedEffect(contentLibrary.status) { glossary.reload() }
    // « Ouvrir le glossaire complet » and the related contents of an entry live in "Comprendre".
    LaunchedEffect(glossary.wantsComprendre) {
        if (glossary.wantsComprendre) {
            selected = Space.COMPRENDRE
            glossary.navigationDone()
        }
    }
    val palette = PpfTheme.palette
    // The system's back leads from any space to « En direct »; the screens close what they opened first.
    SystemBack(enabled = selected != Space.default) { selected = Space.default }

    ProvideTutorial(tutorial) { ProvideGlossary(glossary) { ProvideHelp(help) { ProvidePublishing(accountSession) { CompositionLocalProvider(LocalVoting provides voting, LocalCaseSender provides (dependencies.remote as? CaseSender), LocalPreparePhoneNotifications provides notificationsSettings) { ProvideDeviceSecurity(security) { DeviceSecurityGate(security) {
        // The ink of the theme for every text of the shell, on every format: the scaffold of phones gave it,
        // the rail and the side bar of larger windows did not (black titles on the dark theme).
        BoxWithConstraints(Modifier.fillMaxSize().background(palette.surface1)) { CompositionLocalProvider(LocalContentColor provides palette.ink) {
            val windowClass = WindowClass.of(widthDp = maxWidth.value, heightDp = maxHeight.value)
            // Phones get the compact sizes of the tokens (titles, margins of cards); larger windows the usual ones.
            CompositionLocalProvider(LocalPpfDimens provides if (windowClass.width == WindowWidthClass.COMPACT) PpfDimens.compact else PpfDimens()) {
            val account = accountSession.state as? AccountUiState.Ready
            val navigate: (Space) -> Unit = {
                selected = it
                centerOpen = false
                crossLink = null
            }
            // A party touched in « Élections »: its sheet in "Voir", where it has one; closing it comes back to « Élections ».
            val openPartyFromElections: (ContentAddress) -> Unit = { address ->
                voirState.open(address)
                navigate(Space.VOIR)
                crossLink = CrossLink(from = Space.ELECTIONS, to = Space.VOIR, depth = voirState.stack.size)
            }
            // A person touched in "Décider": a candidate of a sheet of the comparator opens her sheet in « Élections »
            // (one sheet per candidate), and closing it comes back to "Décider"; the other persons, the texts and the
            // facts open in "Voir", where each has one.
            val openFromDecider: (ContentAddress) -> Unit = { address ->
                if (contentLibrary.decider.comparators.any { address in it.candidates }) {
                    electionsState.openCandidate(address)
                    navigate(Space.ELECTIONS)
                    crossLink = CrossLink(from = Space.DECIDER, to = Space.ELECTIONS, depth = electionsState.stack.size)
                } else {
                    voirState.open(address)
                    navigate(Space.VOIR)
                }
            }
            // The menu in seven rubrics (D-240): each sub-rubric opens its space on the right page.
            val openMenuTarget: (MenuTarget) -> Unit = { target ->
                when (target) {
                    is MenuTarget.OpenSpace -> {
                        // Like a tab: from elsewhere the space opens where it was left; from inside it, its home.
                        if (selected == target.space) when (target.space) {
                            Space.VOIR -> voirState.stack.clear()
                            Space.DECIDER -> deciderState.home()
                            Space.ELECTIONS -> electionsState.home()
                            Space.AGIR -> agirRoute = AgirRoute.HOME
                            else -> Unit
                        }
                        navigate(target.space)
                    }
                    is MenuTarget.Agir -> {
                        agirRoute = target.route
                        navigate(Space.AGIR)
                    }
                    is MenuTarget.VoirAxisHome -> {
                        voirState.stack.clear()
                        voirState.axis = target.axis
                        navigate(Space.VOIR)
                    }
                    is MenuTarget.Voir -> {
                        voirState.stack.clear()
                        voirState.open(target.destination)
                        navigate(Space.VOIR)
                    }
                    is MenuTarget.Comprendre -> {
                        comprendreSection = target.section
                        navigate(Space.COMPRENDRE)
                    }
                    is MenuTarget.Decider -> {
                        when (target.highlight) {
                            null -> deciderState.home()
                            DeciderHighlight.PACTE -> {
                                deciderState.home()
                                val catalog = contentLibrary.decider
                                (catalog.currentPacte() ?: catalog.pactes.firstOrNull())?.let { deciderState.open(DeciderDestination.Pacte(it.address)) }
                            }
                            else -> deciderState.showSection(target.highlight)
                        }
                        navigate(Space.DECIDER)
                    }
                    MenuTarget.DeciderDocuments -> {
                        deciderState.home()
                        deciderState.open(DeciderDestination.Documents)
                        navigate(Space.DECIDER)
                    }
                    // « Élections »: the comparator (its home), or the page of a ballot above it.
                    is MenuTarget.Elections -> {
                        electionsState.show(target.destination)
                        navigate(Space.ELECTIONS)
                    }
                    is MenuTarget.Revendications -> {
                        proposalComposer.open = false
                        revendicationViews.select(target.viewId)
                        navigate(Space.REVENDICATIONS)
                    }
                    MenuTarget.ProposeRevendication -> {
                        proposalComposer.open = true
                        navigate(Space.REVENDICATIONS)
                    }
                    is MenuTarget.Messages -> navigate(Space.MESSAGES)
                    MenuTarget.HelpSheet -> help.open()
                    MenuTarget.HarassmentKit -> help.openHarassmentKit()
                    MenuTarget.Soon -> Unit
                }
            }
            // An entry of the centre opens what it points to when the shell knows the way; otherwise it is only marked read.
            val openTarget: (String?) -> Unit = { target ->
                val conversation = target?.takeIf { it.startsWith(MESSAGES_TARGET) }?.removePrefix(MESSAGES_TARGET)
                if (conversation != null) {
                    messaging.conversations.firstOrNull { it.id == conversation }?.conversation?.let(messaging::open)
                    navigate(Space.MESSAGES)
                } else if (target == AccountAlerts.MY_SPACE_TARGET) {
                    navigate(Space.MON_ESPACE)
                } else if (target == VoteAlertCodes.TARGET) {
                    // « Mes élus ont voté » (VO-34), in the Parliament of « Voir ».
                    parliamentState.openMyVotes()
                    navigate(Space.VOIR)
                } else if (target?.startsWith(DeciderRemindersState.ELECTION_TARGET) == true) {
                    val id = target.orEmpty().removePrefix(DeciderRemindersState.ELECTION_TARGET)
                    // The reminder of a ballot of « Élections » opens the page of that ballot, where it can be set; any
                    // other election (a by-election, a past one) keeps its page in "Décider", whose dates are its own.
                    shellScope.launch {
                        val kind = ballotOfElection(dependencies, id)
                        if (kind != null) {
                            electionsState.show(ElectionsDestination.Scrutin(kind.id))
                            navigate(Space.ELECTIONS)
                        } else {
                            contentLibrary.decider.elections.firstOrNull { it.election.id == id }?.let { deciderState.open(DeciderDestination.Election(it.address)) }
                            navigate(Space.DECIDER)
                        }
                    }
                } else if (target == DeciderRemindersState.DOCUMENT_TARGET) {
                    deciderState.open(DeciderDestination.Documents)
                    navigate(Space.DECIDER)
                } else if (target?.startsWith(DeciderRemindersState.CONSULTATION_TARGET) == true) {
                    val slug = target.orEmpty().removePrefix(DeciderRemindersState.CONSULTATION_TARGET)
                    contentLibrary.decider.consultations.firstOrNull { it.article.slug == slug }?.let { deciderState.open(DeciderDestination.Consultation(it.address)) }
                    navigate(Space.DECIDER)
                } else if (target?.startsWith(DeciderRemindersState.PETITION_TARGET) == true) {
                    val slug = target.orEmpty().removePrefix(DeciderRemindersState.PETITION_TARGET)
                    contentLibrary.decider.petitions.firstOrNull { it.article.slug == slug }?.let { deciderState.open(DeciderDestination.Petition(it.address)) }
                    navigate(Space.DECIDER)
                }
            }
            val openEntry: (NotificationEntry) -> Unit = { entry ->
                notificationCenter?.markRead(entry.id)
                openTarget(entry.target)
            }
            val bell = notificationCenter?.let { center -> Bell(center.unreadCount) { centerOpen = true } }
            val center = notificationCenter
            val centerScreen: (@Composable (Modifier) -> Unit)? = if (center != null && centerOpen) {
                { modifier ->
                    NotificationCenterScreen(
                        center = center,
                        windowClass = windowClass,
                        onBack = { centerOpen = false },
                        onOpen = openEntry,
                        onSettings = { navigate(Space.MON_ESPACE) },
                        modifier = modifier.testTag(ShellTags.CONTENT),
                    )
                }
            } else {
                null
            }
            val content: @Composable (Modifier) -> Unit = { modifier ->
                SpaceContent(
                    dependencies = dependencies,
                    selected = selected,
                    onNavigate = navigate,
                    accountSession = accountSession,
                    contentLibrary = contentLibrary,
                    messaging = messaging,
                    revendicationViews = revendicationViews,
                    proposalComposer = proposalComposer,
                    voirState = voirState,
                    parliamentState = parliamentState,
                    voirRequests = voirRequests,
                    deciderState = deciderState,
                    electionsState = electionsState,
                    deciderReminders = deciderReminders,
                    groupsLibrary = groupsLibrary,
                    organisationsLibrary = organisationsLibrary,
                    agendaLibrary = agendaLibrary,
                    callsLibrary = callsLibrary,
                    testimonyLibrary = testimonyLibrary,
                    proches = proches,
                    agirRoute = agirRoute,
                    onAgirRouteHandled = { agirRoute = null },
                    comprendreSection = comprendreSection,
                    onComprendreSectionHandled = { comprendreSection = null },
                    mailboxSetting = mailboxSetting,
                    notificationsSettings = notificationsSettings,
                    windowClass = windowClass,
                    modifier = modifier.testTag(ShellTags.CONTENT),
                    liveBoard = liveBoard,
                    reminderStore = reminderStore,
                    openTarget = openTarget,
                    onOpenPartyFromElections = openPartyFromElections,
                    onOpenFromDecider = openFromDecider,
                )
            }
            // AG-59: the kit against harassment, opened from the AIDE sheet, is drawn over the shell.
            // « Élections » says which line of the menu its page on screen is (the menu, the back button, a shortcut).
            CompositionLocalProvider(
                LocalMenuTargetHandler provides openMenuTarget,
                LocalMenuCurrentLine provides menuLineOf,
            ) {
            HarassmentKitLayer(help, windowClass) {
                when {
                    // The tutorial takes the whole window; « Passer » or the end lead to « En direct » or to the chosen space.
                    tutorial.isOpen -> FirstLaunchTutorial(
                        onFinish = { choice ->
                            tutorial.finish()
                            // A rubric of "Agir" (Témoigner, Se réunir, S'engager, Solidarité) is opened by Agir itself.
                            choice?.agirRoute?.let { agirRoute = it }
                            navigate(choice?.space ?: Space.default)
                            // « Recevoir de l'aide »: the AIDE sheet, over « En direct ».
                            if (choice?.opensHelp == true) help.open()
                        },
                        modifier = Modifier.fullWindowSafeArea(),
                    )
                    // On phones the centre takes the whole screen, with its back button.
                    windowClass.width == WindowWidthClass.COMPACT && centerScreen != null -> centerScreen(Modifier.fullWindowSafeArea())
                    windowClass.width == WindowWidthClass.COMPACT -> CompactShell(selected, navigate, account, bell, content)
                    // A phone in landscape: little height, so the phone's bar with its menu and a short rail.
                    windowClass.width == WindowWidthClass.MEDIUM && windowClass.height == WindowHeightClass.COMPACT ->
                        LowShell(selected, navigate, account, bell, centerScreen ?: content)
                    windowClass.width == WindowWidthClass.MEDIUM -> MediumShell(selected, navigate, account, bell, centerScreen ?: content)
                    else -> ExpandedShell(selected, navigate, account, bell, centerScreen ?: content)
                }
            }
            }
            HelpSheetHost(help)
            }
        } }
    } } } } } } }
}

@Composable
private fun SpaceContent(
    dependencies: AppDependencies,
    selected: Space,
    onNavigate: (Space) -> Unit,
    accountSession: AccountSession,
    contentLibrary: ContentLibrary,
    messaging: MessagingSession,
    revendicationViews: RevendicationViewsState,
    proposalComposer: ProposalComposer,
    voirState: VoirState,
    parliamentState: ParliamentState,
    voirRequests: VoirRequestSession,
    deciderState: DeciderState,
    electionsState: ElectionsState,
    deciderReminders: DeciderRemindersState?,
    groupsLibrary: GroupsLibrary,
    organisationsLibrary: OrganisationsLibrary,
    agendaLibrary: AgendaLibrary,
    callsLibrary: CallsLibrary,
    testimonyLibrary: TestimonyLibrary,
    proches: ProchesState,
    agirRoute: AgirRoute?,
    onAgirRouteHandled: () -> Unit,
    comprendreSection: ComprendreSection?,
    onComprendreSectionHandled: () -> Unit,
    mailboxSetting: MailboxSetting,
    notificationsSettings: NotificationsSettingsState?,
    windowClass: WindowClass,
    modifier: Modifier,
    liveBoard: LiveBoardState? = null,
    reminderStore: ReminderStore? = null,
    openTarget: (String?) -> Unit = {},
    /** A party touched in « Élections » (its sheet is in "Voir"). */
    onOpenPartyFromElections: (ContentAddress) -> Unit,
    /** A person, a bill or a fact touched in "Décider". */
    onOpenFromDecider: (ContentAddress) -> Unit,
) {
    // One library of « Comprendre » for its space and the blocks of « En direct » (the cap, my elected officials).
    val comprendreLibrary = rememberComprendreLibrary(dependencies)
    // The organisers of the agenda are named after the directory when they are verified organisations.
    val organisationName: (String) -> String? = { key -> organisationsLibrary.verified.organisationFor(key)?.name }
    when (selected) {
        Space.FIL -> FeedScreen(contentLibrary, accountSession, windowClass, onNavigate, modifier)
        Space.EN_DIRECT -> {
          // « Mon territoire »: the commune of « Mes élus » (on the device), chosen here with the same dialog.
          val elusLibrary = comprendreLibrary.elus
          var territory by remember { mutableStateOf<MyTerritory?>(null) }
          LaunchedEffect(elusLibrary) { elusLibrary?.load() }
          LaunchedEffect(elusLibrary?.mine) { territory = MyTerritory.of(dependencies) }
          elusLibrary?.let { CommuneChooserDialog(it) }
          EnDirectScreen(
            contentLibrary, voirState, modifier, onNavigate,
            upcoming = { slotModifier ->
                Column(slotModifier) {
                    // Those of the commune come first; when none names it, those of the department.
                    val near = territory?.let { t ->
                        val commune = FrenchText.fold(t.commune)
                        if (agendaLibrary.known.any { FrenchText.fold(it.territory) == commune }) t.commune else t.department ?: t.commune
                    }
                    UpcomingMobilizations(agendaLibrary, Modifier.fillMaxWidth(), territory = near) { mobilization ->
                        agendaLibrary.open(mobilization)
                        onNavigate(Space.CARTE)
                    }
                    if (territory == null && elusLibrary != null) {
                        PpfTextButton(elusLibrary::startChoosing, stringResource(Res.string.live_upcoming_choose), Modifier.testTag(LiveBoardTags.CHOOSE_COMMUNE))
                    }
                }
            },
            parliamentWeek = { slotModifier -> ParliamentWeekSlot(parliamentState, slotModifier) },
            board = liveBoard,
            calls = { slotModifier ->
                UrgentCallsBlock(callsLibrary, slotModifier) { call ->
                    callsLibrary.open(call)
                    onNavigate(Space.APPELS)
                }
            },
            reminders = reminderStore?.let { store -> { slotModifier: Modifier -> RemindersBlock(store, slotModifier) { openTarget(it.target) } } },
            cap = { slotModifier ->
                LatestCapBlock(comprendreLibrary, slotModifier) { text ->
                    comprendreLibrary.openArticle(text.article)
                    onNavigate(Space.COMPRENDRE)
                }
            },
            elus = comprendreLibrary.elus?.let { library ->
                { slotModifier: Modifier ->
                    MyElusBlock(library, slotModifier) {
                        // No commune yet: it is chosen right here; then the officials open in Comprendre.
                        if (library.mine == null) library.startChoosing() else {
                            library.openPage()
                            onNavigate(Space.COMPRENDRE)
                        }
                    }
                }
            },
            onRefresh = {
                contentLibrary.refresh()
                agendaLibrary.refresh()
                callsLibrary.refresh()
            },
            dataSaver = dependencies.dataSaver,
            // MVP 1 (jalon 3): demands, official petitions and Pacte one touch away from "En direct".
            decider = { slotModifier ->
                val catalog = contentLibrary.decider
                DeciderHighlights(
                    figures = DeciderHighlightFigures.of(contentLibrary.revendications.size, catalog, CivilDate.fromEpochSeconds(currentEpochSeconds())),
                    onOpen = { highlight ->
                        when (highlight) {
                            DeciderHighlight.REVENDICATIONS -> onNavigate(Space.REVENDICATIONS)
                            DeciderHighlight.PETITIONS -> {
                                deciderState.showSection(DeciderHighlight.PETITIONS)
                                onNavigate(Space.DECIDER)
                            }
                            DeciderHighlight.PACTE -> {
                                deciderState.home()
                                (catalog.currentPacte() ?: catalog.pactes.firstOrNull())?.let { deciderState.open(DeciderDestination.Pacte(it.address)) }
                                onNavigate(Space.DECIDER)
                            }
                        }
                    },
                    modifier = slotModifier,
                    withTitle = true,
                )
            },
        )
        }
        Space.VOIR -> VoirScreen(contentLibrary, voirState, windowClass, modifier, onNavigate, requests = voirRequests, parliament = parliamentState)
        Space.COMPRENDRE -> ComprendreScreen(contentLibrary, comprendreLibrary, windowClass, modifier, onNavigate, requestedSection = comprendreSection, onSectionHandled = onComprendreSectionHandled)
        Space.AGIR -> {
            // The verified organisations name the organisers of the agenda and may call for donations.
            LaunchedEffect(organisationsLibrary) { organisationsLibrary.ensureStarted() }
            AgirScreen(
                dependencies, contentLibrary, accountSession, windowClass, modifier, onNavigate,
                organisations = organisationsLibrary,
                groups = groupsLibrary,
                requestedRoute = agirRoute,
                onRouteRequestHandled = onAgirRouteHandled,
                agenda = { slotModifier, onBack ->
                    AgirPlugged(stringResource(Res.string.agenda_in_agir_title), onBack, slotModifier) { inner ->
                        AgendaScreen(
                            dependencies, accountSession, windowClass, inner, onNavigate, agenda = agendaLibrary, organisationName = organisationName,
                            // A call read on a poster (AG-61, D-190): "Agir" sees it selected and opens its calls.
                            onOpenCall = { address -> callsLibrary.openAddress(address) },
                            embedded = true,
                        )
                    }
                },
                calls = { slotModifier, onBack ->
                    CallsScreen(
                        callsLibrary, accountSession, windowClass, onBack, slotModifier,
                        // Verified organisations and PPF itself may call for donations (decision of the owner, 7 November 2026).
                        isVerifiedOrganisation = { key -> organisationsLibrary.verified.isVerified(key) || dependencies.editorialTrust.isTrusted(key) },
                        onCreateAccount = { onNavigate(Space.MON_ESPACE) },
                    )
                },
                testimonies = testimonyLibrary,
                proches = proches,
                // The events and calls of the collectifs (M24) are those of the agenda and of the calls.
                agendaLibrary = agendaLibrary,
                callsLibrary = callsLibrary,
                organisationAgenda = { key, slotModifier ->
                    OrganisationAgenda(agendaLibrary, key, slotModifier) { mobilization ->
                        agendaLibrary.open(mobilization)
                        onNavigate(Space.CARTE)
                    }
                },
            )
        }
        Space.DECIDER -> DeciderScreen(
            contentLibrary, deciderState, windowClass, modifier, onNavigate,
            // A bill, a fact or a person opens in "Voir", where each has one sheet; a candidate of the comparator in « Élections ».
            onOpenVoir = onOpenFromDecider,
            dependencies = dependencies,
            reminders = deciderReminders,
            signer = accountSession.signer,
        )
        // « Élections »: the comparator, the ballots and the candidates; a party opens in "Voir", where it has its sheet.
        Space.ELECTIONS -> ElectionsScreen(
            dependencies, electionsState, windowClass, modifier,
            onOpenParty = onOpenPartyFromElections,
            onNavigate = onNavigate,
        )
        Space.MON_ESPACE -> MySpaceScreen(accountSession, windowClass, modifier, mailbox = mailboxSetting, notifications = notificationsSettings, dashboard = true)
        Space.MESSAGES -> MessagesScreen(dependencies, accountSession, contentLibrary, messaging, windowClass, modifier, onNavigate, groups = groupsLibrary)
        Space.REVENDICATIONS -> RevendicationsScreen(
            contentLibrary,
            accountSession,
            windowClass,
            modifier,
            views = revendicationViews,
            proposal = proposalComposer,
            onNavigate = onNavigate,
        )
        // The wall of calls of "Agir" on its own (D-215): the same screen as inside "Agir", without the way back.
        Space.APPELS -> CallsScreen(
            callsLibrary, accountSession, windowClass, onBack = null, modifier = modifier,
            isVerifiedOrganisation = { key -> organisationsLibrary.verified.isVerified(key) || dependencies.editorialTrust.isTrusted(key) },
            onCreateAccount = { onNavigate(Space.MON_ESPACE) },
        )
        Space.CARTE -> {
            // The directory names the verified organisers of the agenda.
            LaunchedEffect(organisationsLibrary) { organisationsLibrary.ensureStarted() }
            AgendaScreen(
                dependencies, accountSession, windowClass, modifier, onNavigate, agenda = agendaLibrary, organisationName = organisationName,
                // A call read on a poster (AG-61, D-190) opens on the wall of calls (D-215).
                onOpenCall = { address ->
                    callsLibrary.openAddress(address)
                    onNavigate(Space.APPELS)
                },
            )
        }
    }
}

@Composable
private fun CompactShell(
    selected: Space,
    onSelect: (Space) -> Unit,
    account: AccountUiState.Ready?,
    bell: Bell?,
    content: @Composable (Modifier) -> Unit,
) {
    val palette = PpfTheme.palette
    MenuDrawer(selected, onSelect, Modifier.testTag(ShellTags.SHELL_COMPACT)) { openMenu ->
        Scaffold(
            containerColor = palette.surface1,
            contentColor = palette.ink,
            topBar = { TopBar(onMenu = openMenu, account = account, bell = bell, selected = selected, onSelect = onSelect) },
            bottomBar = { BottomBar(selected, onSelect) },
            contentWindowInsets = phoneContentInsets,
        ) { padding ->
            content(Modifier.betweenBarsSafeArea(padding))
        }
    }
}

/**
 * The menu of phones and tablets, opened over the screen from the start edge: what is not in the bottom bar
 * (D-215), and on tablets the sub-rubrics of every rubric, which the rail cannot show. [content] receives the
 * action that opens it, for the button of the top bar. [spaceTags]: false when a rail already carries the tags
 * of the spaces (tablets), so that each tag stays on one entry.
 */
@Composable
private fun MenuDrawer(
    selected: Space,
    onSelect: (Space) -> Unit,
    modifier: Modifier,
    spaceTags: Boolean = true,
    content: @Composable (openMenu: () -> Unit) -> Unit,
) {
    val palette = PpfTheme.palette
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    ModalNavigationDrawer(
        drawerState = drawerState,
        modifier = modifier,
        scrimColor = palette.scrim,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = palette.surface0, drawerContentColor = palette.ink, windowInsets = menuInsets) {
                MoreMenu(selected = selected, onPicked = { scope.launch { drawerState.close() } }, spaceTags = spaceTags)
            }
        },
    ) {
        content { scope.launch { drawerState.open() } }
    }
}

@Composable
private fun BottomBar(selected: Space, onSelect: (Space) -> Unit) {
    val palette = PpfTheme.palette
    val dimens = PpfTheme.dimens
    Column(Modifier.background(palette.surface0)) {
        HorizontalDivider(color = palette.border)
        // At least the height of the token; more when a large font puts a label on two lines.
        Row(
            Modifier.fillMaxWidth().bottomBarSafeArea().height(IntrinsicSize.Min).heightIn(min = dimens.bottomBarHeight)
                .selectableGroup().testTag(ShellTags.BOTTOM_BAR),
        ) {
            quickAccessSections.forEach { section ->
                BottomBarItem(section, section.space == selected, { onSelect(section.space) }, Modifier.weight(1f))
            }
        }
    }
}

/** One entry of the bottom bar: a pill behind the icon when selected, the label under it. */
@Composable
private fun BottomBarItem(section: SectionSpec, active: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val palette = PpfTheme.palette
    val dimens = PpfTheme.dimens
    val color = if (active) palette.brand else palette.inkMuted
    Column(
        modifier = modifier
            .fillMaxHeight()
            .selectable(selected = active, role = Role.Tab, onClick = onClick)
            .testTag(ShellTags.navItem(section.space))
            .padding(top = 8.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(width = dimens.bottomBarPillWidth, height = dimens.bottomBarPillHeight).clip(CircleShape)
                .background(if (active) palette.brandTint else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(section.icon, contentDescription = null, tint = color, modifier = Modifier.size(dimens.barIcon))
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(section.barLabel),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = dimens.bottomBarLabelSize, lineHeight = dimens.bottomBarLabelLineHeight, letterSpacing = 0.sp),
            color = color,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

/**
 * A tablet: the top bar with the menu, whose rubrics hold the sub-rubrics (the pages of the ballots of
 * « Élections », among others), and a rail on the left with every space, the AIDE button at its head.
 */
@Composable
private fun MediumShell(
    selected: Space,
    onSelect: (Space) -> Unit,
    account: AccountUiState.Ready?,
    bell: Bell?,
    content: @Composable (Modifier) -> Unit,
) {
    val palette = PpfTheme.palette
    MenuDrawer(selected, onSelect, Modifier.testTag(ShellTags.SHELL_MEDIUM), spaceTags = false) { openMenu ->
        Column(Modifier.fillMaxSize()) {
            // The AIDE button stays at the head of the rail, not in the bar.
            TopBar(onMenu = openMenu, account = account, bell = bell, selected = selected, onSelect = onSelect, helpInBar = false)
            Row(Modifier.weight(1f).fillMaxWidth()) {
                NavigationRail(
                    containerColor = palette.surface0,
                    contentColor = palette.inkMuted,
                    modifier = Modifier.testTag(ShellTags.NAV_RAIL).verticalScroll(rememberScrollState()),
                    header = { HelpButton(Modifier.padding(top = 8.dp).width(68.dp), stacked = true) },
                    windowInsets = sideNavigationInsets,
                ) {
                    Spacer(Modifier.height(8.dp))
                    quickAccessSections.forEach { section -> RailItem(section, selected, onSelect) }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).width(40.dp), color = palette.border)
                    moreSections.forEach { section -> RailItem(section, selected, onSelect) }
                }
                VerticalDivider(color = palette.border)
                content(Modifier.weight(1f).fillMaxHeight().besideNavigationSafeArea())
            }
        }
    }
}

/**
 * A phone in landscape (wide but less than 480 dp high): the top bar of phones, with its menu and
 * the AIDE button, and a short rail with the five daily entries, all visible without scrolling.
 */
@Composable
private fun LowShell(
    selected: Space,
    onSelect: (Space) -> Unit,
    account: AccountUiState.Ready?,
    bell: Bell?,
    content: @Composable (Modifier) -> Unit,
) {
    val palette = PpfTheme.palette
    MenuDrawer(selected, onSelect, Modifier.testTag(ShellTags.SHELL_MEDIUM)) { openMenu ->
        Column(Modifier.fillMaxSize()) {
            TopBar(onMenu = openMenu, account = account, bell = bell, selected = selected, onSelect = onSelect)
            Row(Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    // The tag first: the rail is its background, from the edge of the screen, camera hole included.
                    Modifier.testTag(ShellTags.NAV_RAIL).fillMaxHeight().background(palette.surface0).sideNavigationSafeArea()
                        .verticalScroll(rememberScrollState()).width(80.dp)
                        .selectableGroup(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    quickAccessSections.forEach { section -> CompactRailItem(section, section.space == selected) { onSelect(section.space) } }
                }
                VerticalDivider(color = palette.border)
                content(Modifier.weight(1f).fillMaxHeight().besideNavigationSafeArea())
            }
        }
    }
}

/** One entry of the short rail: the entry of the bottom bar, at the height of a touch target and a label. */
@Composable
private fun CompactRailItem(section: SectionSpec, active: Boolean, onClick: () -> Unit) {
    val palette = PpfTheme.palette
    val dimens = PpfTheme.dimens
    val color = if (active) palette.brand else palette.inkMuted
    Column(
        modifier = Modifier.fillMaxWidth().heightIn(min = dimens.compactRailItemHeight)
            .selectable(selected = active, role = Role.Tab, onClick = onClick)
            .testTag(ShellTags.navItem(section.space))
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(width = dimens.bottomBarPillWidth, height = dimens.bottomBarPillHeight).clip(CircleShape)
                .background(if (active) palette.brandTint else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(section.icon, contentDescription = null, tint = color, modifier = Modifier.size(dimens.barIcon))
        }
        Text(
            text = stringResource(section.barLabel),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = dimens.bottomBarLabelSize, lineHeight = dimens.bottomBarLabelLineHeight, letterSpacing = 0.sp),
            color = color,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
private fun RailItem(section: SectionSpec, selected: Space, onSelect: (Space) -> Unit) {
    val palette = PpfTheme.palette
    NavigationRailItem(
        selected = section.space == selected,
        onClick = { onSelect(section.space) },
        icon = { Icon(section.icon, contentDescription = null, modifier = Modifier.size(PpfTheme.dimens.barIcon)) },
        label = { Text(stringResource(section.barLabel), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center) },
        colors = NavigationRailItemDefaults.colors(
            selectedIconColor = palette.brand,
            selectedTextColor = palette.brand,
            indicatorColor = palette.brandTint,
            unselectedIconColor = palette.inkMuted,
            unselectedTextColor = palette.inkMuted,
        ),
        modifier = Modifier.testTag(ShellTags.navItem(section.space)),
    )
}

@Composable
private fun ExpandedShell(
    selected: Space,
    onSelect: (Space) -> Unit,
    account: AccountUiState.Ready?,
    bell: Bell?,
    content: @Composable (Modifier) -> Unit,
) {
    val palette = PpfTheme.palette
    Column(Modifier.fillMaxSize().testTag(ShellTags.SHELL_EXPANDED)) {
        DesktopTopBar(account = account, bell = bell, selected = selected, onSelect = onSelect)
        Row(Modifier.weight(1f).fillMaxWidth()) {
            SideBar(selected, onSelect, Modifier.width(PpfTheme.dimens.sideBarWidth).fillMaxHeight().testTag(ShellTags.NAV_DRAWER))
            VerticalDivider(color = palette.border)
            content(Modifier.weight(1f).fillMaxHeight().besideNavigationSafeArea())
        }
    }
}

/** The side bar of wide windows: the daily entries, the rest, then the disclaimer, in one list that scrolls. */
@Composable
private fun SideBar(selected: Space, onSelect: (Space) -> Unit, modifier: Modifier) {
    val palette = PpfTheme.palette
    MenuList(modifier.background(palette.surface0).sideNavigationSafeArea()) {
        HelpButton(Modifier.padding(bottom = 12.dp), fullWidth = true)
        quickAccessSections.forEach { section ->
            NavRow(section.icon, stringResource(section.title), section.space == selected, { onSelect(section.space) }, Modifier.testTag(ShellTags.navItem(section.space)))
            Spacer(Modifier.height(4.dp))
        }
        HorizontalDivider(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = palette.border)
        RubricMenu(selected)
        Disclaimer()
    }
}

/** The menu of phones and tablets: the full name, the search to come, what is not in the bottom bar, then the disclaimer. */
@Composable
private fun MoreMenu(selected: Space, onPicked: () -> Unit, spaceTags: Boolean = true) {
    MenuList(Modifier.fillMaxHeight()) {
        // The symbol of PPF and its full name, at the head of the menu (D-185).
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            PpfSymbol(40.dp, decorative = true)
            Spacer(Modifier.width(10.dp))
            Wordmark(large = true)
        }
        Spacer(Modifier.height(8.dp))
        SearchSoonRow()
        Spacer(Modifier.height(8.dp))
        // A sub-rubric chosen closes the menu of phones (its page is then on screen).
        RubricMenu(selected, onPicked = onPicked, spaceTags = spaceTags)
        Disclaimer()
    }
}

/**
 * The list of the menu and of the side bar, which scrolls, with a fade over its bottom while something is left below:
 * on a phone, « Élections » unfolded pushes the last rubrics under the fold, and without the fade the menu seemed to
 * stop there. The disclaimer ends the list, as on the owner's mock-up, instead of keeping a fixed strip at the bottom.
 */
@Composable
private fun MenuList(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    val scroll = rememberScrollState()
    Box(modifier) {
        Column(
            Modifier.fillMaxSize().testTag(ShellTags.MENU_LIST).verticalScroll(scroll).padding(horizontal = 12.dp, vertical = 16.dp),
            content = content,
        )
        MenuFade(scroll, Modifier.align(Alignment.BottomCenter))
    }
}

/** The height of the fade over the bottom of the list of the menu. */
private val MenuFadeHeight = 28.dp

/**
 * The fade over the bottom of [MenuList] while the list can scroll further, from the background of the menu made
 * transparent to that background. It reads the scroll itself, so that scrolling redraws the fade alone. It takes no
 * touch: the list under it scrolls and its entries stay touchable.
 */
@Composable
private fun MenuFade(scroll: ScrollState, modifier: Modifier) {
    if (scroll.value >= scroll.maxValue) return
    val surface = PpfTheme.palette.surface0
    Box(
        modifier
            .fillMaxWidth()
            .height(MenuFadeHeight)
            .background(Brush.verticalGradient(listOf(surface.copy(alpha = 0f), surface)))
            .testTag(ShellTags.MENU_FADE),
    )
}

/** The search waits for its module: on phones it is announced in the menu, not in the crowded top bar. */
@Composable
private fun SearchSoonRow() {
    val palette = PpfTheme.palette
    // Nothing to touch on this line: 40 dp are enough, the room goes to the rubrics.
    Row(Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Lucide.Search, contentDescription = null, tint = palette.inkSubtle, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(stringResource(Res.string.nav_search_soon), style = MaterialTheme.typography.bodyMedium, color = palette.inkSubtle)
    }
}

/** The disclaimer, at the end of the list of the menu, its text aligned with the icons of the entries above it. */
@Composable
private fun Disclaimer() {
    Text(
        text = stringResource(Res.string.nav_disclaimer),
        style = MaterialTheme.typography.bodySmall,
        color = PpfTheme.palette.inkSubtle,
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
    )
}

/** The target of a notification that opens a private conversation: `ppf:messages/<conversation id>`. */
private const val MESSAGES_TARGET = "ppf:messages/"

/**
 * A page opened in the space [to] by a link of the space [from]: when the stack of [to] falls under [depth]
 * (its size right after the page opened), the page is closed and the shell comes back to [from].
 */
private class CrossLink(val from: Space, val to: Space, val depth: Int)

/** The bell of the top bars: how many entries of the centre are unread, and how to open it. */
private class Bell(val unread: Long, val onOpen: () -> Unit)

/**
 * The bell: it opens the notification centre, with a small dot when something is unread and the
 * number in words for screen readers. Disabled without notifications (tests, previews).
 */
@Composable
private fun BellButton(bell: Bell?) {
    if (bell == null) {
        PpfIconButton(Lucide.Bell, stringResource(Res.string.action_notifications_soon), onClick = { }, modifier = Modifier.testTag(ShellTags.NOTIFICATIONS), enabled = false)
        return
    }
    val label = when {
        bell.unread <= 0 -> stringResource(Res.string.action_notifications)
        bell.unread == 1L -> stringResource(Res.string.notif_bell_unread_one)
        else -> stringResource(Res.string.notif_bell_unread_many, bell.unread.toInt())
    }
    PpfIconButton(Lucide.Bell, label, onClick = bell.onOpen, modifier = Modifier.testTag(ShellTags.NOTIFICATIONS), badge = bell.unread > 0)
}

/**
 * The top bar of phones and tablets (D-215): the menu, then the name (whole, or « PPF » when it does not
 * fit). On phones ([helpInBar]), the red AIDE button, which dominates the bar; on tablets, whose rail carries
 * the AIDE button, the search to come. Then the messages, the notifications and the avatar.
 */
@Composable
private fun TopBar(
    onMenu: (() -> Unit)?,
    account: AccountUiState.Ready?,
    bell: Bell?,
    selected: Space,
    onSelect: (Space) -> Unit,
    helpInBar: Boolean = onMenu != null,
) {
    val palette = PpfTheme.palette
    Column(Modifier.background(palette.surface0)) {
        Row(
            // No outer margin: the 48 dp buttons already leave space around their icons, the name gets the room.
            modifier = Modifier.fillMaxWidth().topBarSafeArea().height(PpfTheme.dimens.topBarHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onMenu != null) {
                PpfIconButton(Lucide.Menu, stringResource(Res.string.action_open_menu), onMenu, Modifier.testTag(ShellTags.MENU_BUTTON), tint = palette.ink)
            }
            AdaptiveWordmark(Modifier.weight(1f).padding(start = if (onMenu != null) 0.dp else 16.dp, end = 8.dp))
            // Phones: the AIDE button sits in the top bar, where it never covers a list, a composer or
            // its send button; tablets and computers have it at the head of the rail and of the side bar.
            if (helpInBar) {
                HelpButton(compact = true)
            } else {
                PpfIconButton(Lucide.Search, stringResource(Res.string.action_search_soon), onClick = { }, enabled = false)
            }
            MessagesButton(selected == Space.MESSAGES) { onSelect(Space.MESSAGES) }
            BellButton(bell)
            AvatarButton(account, selected == Space.MON_ESPACE) { onSelect(Space.MON_ESPACE) }
        }
        HorizontalDivider(color = palette.border)
    }
}

/** The private messages and the rooms, in the top bar of every format (D-215). */
@Composable
private fun MessagesButton(selected: Boolean, onClick: () -> Unit) {
    val palette = PpfTheme.palette
    PpfIconButton(
        Lucide.MessageSquare,
        stringResource(Res.string.action_messages),
        onClick,
        // Announced as the current place, like the entries of the bars.
        Modifier.semantics { this.selected = selected }.testTag(ShellTags.navItem(Space.MESSAGES)),
        tint = if (selected) palette.brand else palette.inkMuted,
        selected = selected,
    )
}

/** The avatar of the top bar: it opens "Mon espace" (a generic silhouette without an account). */
@Composable
private fun AvatarButton(account: AccountUiState.Ready?, selected: Boolean, onClick: () -> Unit) {
    val palette = PpfTheme.palette
    IconButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        colors = IconButtonDefaults.iconButtonColors(contentColor = if (selected) palette.brand else palette.inkMuted),
        modifier = Modifier.size(PpfTheme.dimens.iconButton).testTag(ShellTags.navItem(Space.MON_ESPACE)),
    ) {
        if (account != null) {
            Avatar(
                seed = account.publicKey.hex,
                letters = avatarLetters(account.publicKey.hex),
                size = 32.dp,
                modifier = if (selected) Modifier.border(2.dp, palette.brand, CircleShape) else Modifier,
            )
        } else {
            Icon(Lucide.CircleUserRound, contentDescription = stringResource(Res.string.action_my_space), modifier = Modifier.size(24.dp))
        }
    }
}

/** The bar of wide windows: wordmark, search field, messages, notifications, "Mon espace". */
@Composable
private fun DesktopTopBar(account: AccountUiState.Ready?, bell: Bell?, selected: Space, onSelect: (Space) -> Unit) {
    val palette = PpfTheme.palette
    val mySpaceSelected = selected == Space.MON_ESPACE
    Column(Modifier.background(palette.surface0)) {
        Row(
            modifier = Modifier.fillMaxWidth().topBarSafeArea().height(PpfTheme.dimens.desktopTopBarHeight).padding(start = 24.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.width(PpfTheme.dimens.sideBarWidth - 32.dp), verticalAlignment = Alignment.CenterVertically) {
                PpfSymbol(36.dp, decorative = true)
                Spacer(Modifier.width(10.dp))
                Wordmark(large = true)
            }
            Spacer(Modifier.width(16.dp))
            Row(
                modifier = Modifier.weight(1f).widthIn(max = 560.dp).heightIn(min = PpfTheme.dimens.touchTarget)
                    .background(palette.surface1, CircleShape)
                    .border(1.dp, palette.border, CircleShape)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Lucide.Search, contentDescription = null, tint = palette.inkSubtle, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.nav_search_soon), style = MaterialTheme.typography.bodyLarge, color = palette.inkSubtle, maxLines = 1)
            }
            Spacer(Modifier.width(16.dp))
            MessagesButton(selected == Space.MESSAGES) { onSelect(Space.MESSAGES) }
            BellButton(bell)
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = { onSelect(Space.MON_ESPACE) },
                shape = CircleShape,
                border = BorderStroke(1.dp, if (mySpaceSelected) palette.brand else palette.borderStrong),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = if (mySpaceSelected) palette.brandTint else palette.surface2, contentColor = palette.ink),
                contentPadding = PaddingValues(start = 6.dp, end = 16.dp),
                modifier = Modifier.heightIn(min = PpfTheme.dimens.touchTarget).testTag(ShellTags.navItem(Space.MON_ESPACE)),
            ) {
                if (account != null) {
                    Avatar(seed = account.publicKey.hex, letters = avatarLetters(account.publicKey.hex), size = 32.dp)
                } else {
                    Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                        Icon(Lucide.CircleUserRound, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(24.dp))
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(stringResource(Res.string.space_mon_espace), style = MaterialTheme.typography.labelLarge)
            }
        }
        HorizontalDivider(color = palette.border)
    }
}
