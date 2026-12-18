package org.politisationpopulairefrancaise.ui.shell

import org.politisationpopulairefrancaise.ui.components.readingFrame
import org.politisationpopulairefrancaise.ui.feed.VideosScreen
import org.politisationpopulairefrancaise.ui.agir.MyTerritory
import org.politisationpopulairefrancaise.core.text.FrenchText
import org.politisationpopulairefrancaise.ui.comprendre.elus.CommuneChooserDialog
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.resources.live_upcoming_choose
import org.politisationpopulairefrancaise.ui.endirect.LiveBoardTags
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.Dp
import org.politisationpopulairefrancaise.core.voir.VoirAxis
import org.politisationpopulairefrancaise.ui.agir.AgirDeepLink
import org.politisationpopulairefrancaise.ui.agir.map.AgendaView
import org.politisationpopulairefrancaise.ui.agir.map.CarteScreen
import org.politisationpopulairefrancaise.ui.components.PpfTextTab
import org.politisationpopulairefrancaise.ui.components.PpfTextTabs
import org.politisationpopulairefrancaise.ui.components.WordmarkTags
import org.politisationpopulairefrancaise.ui.decider.DeciderSection
import org.politisationpopulairefrancaise.ui.messages.MessagesView
import org.politisationpopulairefrancaise.ui.resources.menu_soon
import org.politisationpopulairefrancaise.ui.resources.rubric_views
import org.politisationpopulairefrancaise.ui.voir.VoirDestination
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import org.politisationpopulairefrancaise.ui.endirect.agirHeadlines
import org.politisationpopulairefrancaise.ui.endirect.ongoingEntries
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
import org.politisationpopulairefrancaise.ui.team.TeamAccessEffects
import org.politisationpopulairefrancaise.ui.team.TeamAdminMenuEntry
import org.politisationpopulairefrancaise.ui.account.rememberMailboxSetting
import org.politisationpopulairefrancaise.ui.agir.AgirRoute
import org.politisationpopulairefrancaise.ui.agir.AgirScreen
import org.politisationpopulairefrancaise.ui.agir.AgirPlugged
import androidx.compose.material3.TextButton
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
import org.politisationpopulairefrancaise.ui.agir.harassment.HarassmentKitPane
import org.politisationpopulairefrancaise.ui.agir.harassment.harassmentKitShown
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
import org.politisationpopulairefrancaise.ui.resources.action_my_space
import org.politisationpopulairefrancaise.ui.resources.action_notifications_soon
import org.politisationpopulairefrancaise.ui.resources.action_open_menu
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
import org.politisationpopulairefrancaise.ui.theme.LocalPpfSpacing
import org.politisationpopulairefrancaise.ui.theme.PpfDimens
import org.politisationpopulairefrancaise.ui.theme.PpfSpacing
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
    /** The search to come, in the bar of wide windows. */
    const val SEARCH = "nav-search"
    const val CONTENT = "content"

    /** The bell of the top bar, which opens the notification centre. */
    const val NOTIFICATIONS = "nav-notifications"

    /** The text tabs of the current rubric, under the top bar. */
    const val VIEW_TABS = "nav-view-tabs"

    /**
     * The entry of a space: the tab of the view that is its home, the avatar for « Mon espace », the
     * entry of the map in the bars.
     */
    fun navItem(space: Space): String = "nav-${space.id}"

    /** The entry of a rubric in the bottom bar, the rail and the side bar (the map keeps the tag of its space). */
    fun rubric(rubric: Rubric): String = if (rubric.views.isEmpty()) navItem(Space.CARTE) else "nav-rubric-${rubric.id}"

    /** The tab of a view of a rubric: the tag of its space when it is the home of one. */
    fun view(rubric: Rubric, view: RubricView): String = view.space?.let(::navItem) ?: "nav-view-${rubric.id}-${view.id}"

    /** A line of the full menu. */
    fun subItem(id: String): String = "nav-sub-$id"
}

/** What the shell asks "Agir" to show: one of its rubrics, and a page over it when a line of the menu asks for one. */
private data class AgirRequest(val route: AgirRoute, val link: AgirDeepLink? = null)

/**
 * The application shell, adapted to the window size (cahier fonctionnel, S-05 and M18), after the
 * decisions of the owner of 15 December 2026 (D-242 to D-245):
 *
 * - the same five entries everywhere, in the same order and with the same words ([Rubric]:
 *   S'informer, Agir, Carte, Décider, Ensemble): the bottom bar of phones, the rail of tablets and of
 *   phones in landscape, the side bar of computers;
 * - under the top bar, the views of the current rubric as text tabs ([RubricView]);
 * - the same top bar on every screen, detail pages included: the full menu, the symbol and the name
 *   (whole when it fits, « PPF » otherwise), the notifications, the red AIDE button, the avatar that
 *   opens « Mon espace »; on computers the full menu is in the side bar, so the bar has no menu button;
 * - the full menu ([FullMenu]) lists every feature, each line on its real page.
 *
 * The system's back leads from anywhere to « S'informer », « En direct »; the screens close what
 * they opened first (D-035). Every format reaches every screen (D-210: nothing already built is removed).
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
        // First, before anything that waits: the entry « Administration » belonged to the account that leaves (D-258).
        dependencies.teamAccess?.deactivate()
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
    TeamAccessEffects(dependencies.teamAccess, accountSession, dependencies.erasables)
    // M33: the lock of the application, the content hidden from the system and the quick erase (S-43 to S-45).
    val security = rememberDeviceSecurity(dependencies)
    // The tutorial of the first launch (D-211, D-216), seen again from Mon espace and the AIDE sheet.
    val tutorial = rememberTutorialState(dependencies.tutorial)
    // A rubric of "Agir" asked by the shell (a tab, the menu, the last screen of the tutorial), forgotten once applied.
    var agirRequest by remember { mutableStateOf<AgirRequest?>(null) }
    // The rubric "Agir" shows, told by its screen: the navigation marks the rubric and the tab it belongs to.
    var agirCurrent by remember { mutableStateOf(AgirRoute.HOME) }
    // A tab of "Messages" and the scan of a poster asked by the menu, forgotten once shown.
    var messagesView by remember { mutableStateOf<MessagesView?>(null) }
    var scanRequested by remember { mutableStateOf(false) }
    // The section the home of "Décider" was brought to (« Élections », « Pétitions »): its tab stays marked.
    var deciderTopic by remember { mutableStateOf<DeciderTopic?>(null) }
    // « Vidéos » of « Ensemble »: a view of the space of the feed, left with it.
    var videosOpen by remember { mutableStateOf(false) }
    // Where each rubric was left, to come back to it from the bars (in memory, for the run).
    val lastPlaces = remember { mutableMapOf<Rubric, ShellPlace>() }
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
    // « Enregistrés » (S-07): the publications saved on the device only.
    RegisterErasable(dependencies, "social-saved") { contentLibrary.clearSaved() }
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
    // The system's back leads from any screen to « S'informer », « En direct »; the screens close what they opened first.
    SystemBack(enabled = selected != Space.default) { selected = Space.default }
    val place = ShellPlace(
        space = selected,
        agirRoute = agirCurrent,
        voirAxis = if (parliamentState.isOpen) VoirAxis.POUVOIR else voirState.axis,
        // A section of « Décider » is a page of its own (D-245): its tab stays lit while it is shown, and goes out with it.
        deciderTopic = DeciderTopic.of(deciderState.current) ?: deciderTopic.takeIf { deciderState.current == null && deciderState.anchor != null },
        videos = videosOpen,
    )
    SideEffect { Rubric.of(place)?.let { lastPlaces[it] = place } }

    ProvideTutorial(tutorial) { ProvideGlossary(glossary) { ProvideHelp(help) { ProvidePublishing(accountSession) { CompositionLocalProvider(LocalVoting provides voting, LocalCaseSender provides (dependencies.remote as? CaseSender), LocalPreparePhoneNotifications provides notificationsSettings) { ProvideDeviceSecurity(security) { DeviceSecurityGate(security) {
        // The ink of the theme for every text of the shell, on every format: the scaffold of phones gave it,
        // the rail and the side bar of larger windows did not (black titles on the dark theme).
        BoxWithConstraints(Modifier.fillMaxSize().background(palette.surface1)) { CompositionLocalProvider(LocalContentColor provides palette.ink) {
            val windowClass = WindowClass.of(widthDp = maxWidth.value, heightDp = maxHeight.value)
            // Phones get the compact sizes of the tokens (titles, margins of cards); larger windows the usual ones.
            val compactWidth = windowClass.width == WindowWidthClass.COMPACT
            CompositionLocalProvider(
                LocalPpfDimens provides if (compactWidth) PpfDimens.compact else PpfDimens(),
                LocalPpfSpacing provides if (compactWidth) PpfSpacing.compact else PpfSpacing(),
            ) {
            val account = accountSession.state as? AccountUiState.Ready
            val navigate: (Space) -> Unit = {
                // "Agir" composes again on its home when it comes back on screen.
                if (it == Space.AGIR && selected != Space.AGIR && agirRequest == null) agirCurrent = AgirRoute.HOME
                if (it != Space.DECIDER) deciderTopic = null
                if (it != Space.FIL) videosOpen = false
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
            val askAgir: (AgirRoute, AgirDeepLink?) -> Unit = { route, link ->
                agirRequest = AgirRequest(route, link)
                agirCurrent = route
                navigate(Space.AGIR)
            }
            // A tab, a line of the menu or a link of a page: each opens its real page (D-244). [reset] brings
            // a space back to its home even when it comes from elsewhere (the current rubric touched again).
            val applyTarget: (MenuTarget, Boolean) -> Unit = { target, reset ->
                // Another page chosen while the kit against harassment is open in the shell (tablets, computers) closes it.
                if (target != MenuTarget.HarassmentKit) help.closeHarassmentKit()
                when (target) {
                    is MenuTarget.OpenSpace -> {
                        if (target.space == Space.FIL) videosOpen = false
                        // Like a tab: from elsewhere the space opens where it was left; from inside it, its home.
                        if (reset || selected == target.space) when (target.space) {
                            Space.VOIR -> {
                                voirState.stack.clear()
                                parliamentState.close()
                            }
                            Space.DECIDER -> deciderState.home()
                            Space.ELECTIONS -> electionsState.home()
                            else -> Unit
                        }
                        // "Agir" opens on its home from the navigation: its rubrics have their own entries.
                        if (target.space == Space.AGIR) askAgir(AgirRoute.HOME, null) else navigate(target.space)
                        deciderTopic = null
                    }
                    is MenuTarget.Agir -> askAgir(target.route, null)
                    is MenuTarget.AgirLink -> askAgir(target.link.route, target.link)
                    MenuTarget.ProposeMobilization -> {
                        agendaLibrary.composer.open = true
                        askAgir(AgirRoute.AGENDA, null)
                    }
                    MenuTarget.ScanPoster -> {
                        scanRequested = true
                        navigate(Space.CARTE)
                    }
                    is MenuTarget.VoirAxisHome -> {
                        parliamentState.close()
                        voirState.home(target.axis)
                        navigate(Space.VOIR)
                    }
                    is MenuTarget.Voir -> {
                        parliamentState.close()
                        voirState.home(axisOf(target.destination))
                        voirState.open(target.destination)
                        navigate(Space.VOIR)
                    }
                    is MenuTarget.Parliament -> {
                        voirState.home(VoirAxis.POUVOIR)
                        parliamentState.open()
                        target.page?.let(parliamentState::show)
                        navigate(Space.VOIR)
                    }
                    is MenuTarget.Comprendre -> {
                        comprendreSection = target.section
                        navigate(Space.COMPRENDRE)
                    }
                    is MenuTarget.Decider -> {
                        if (target.section == null) deciderState.home() else deciderState.showSection(target.section)
                        navigate(Space.DECIDER)
                        deciderTopic = DeciderTopic.of(target.section)
                    }
                    is MenuTarget.DeciderPage -> {
                        deciderState.home()
                        deciderState.open(target.destination)
                        navigate(Space.DECIDER)
                    }
                    MenuTarget.DeciderPacte -> {
                        deciderState.home()
                        val catalog = contentLibrary.decider
                        (catalog.currentPacte() ?: catalog.pactes.firstOrNull())?.let { deciderState.open(DeciderDestination.Pacte(it.address)) }
                        navigate(Space.DECIDER)
                    }
                    MenuTarget.DeciderComparator -> {
                        // The comparator of the next election on its page; without one, the home of "Décider".
                        val sheet = contentLibrary.decider.currentComparator()
                        if (sheet != null) {
                            deciderState.home()
                            deciderState.open(DeciderDestination.Comparator(sheet.address))
                        } else {
                            deciderState.showSection(DeciderSection.COMPARATOR)
                        }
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
                    is MenuTarget.Messages -> {
                        messagesView = target.view
                        navigate(Space.MESSAGES)
                    }
                    MenuTarget.HelpSheet -> help.open()
                    MenuTarget.HarassmentKit -> help.openHarassmentKit()
                    MenuTarget.Videos -> {
                        videosOpen = true
                        navigate(Space.FIL)
                    }
                    MenuTarget.Soon -> Unit
                }
            }
            val openMenuTarget: (MenuTarget) -> Unit = { applyTarget(it, false) }
            // The entry of a rubric in the bars: the rubric where it was left; touched again, its first view.
            val shownRubric = if (centerOpen) null else Rubric.of(place)
            val openRubric: (Rubric) -> Unit = { rubric ->
                val last = lastPlaces[rubric]
                when {
                    rubric == shownRubric -> applyTarget(rubric.home, true)
                    last == null -> applyTarget(rubric.home, false)
                    last.space == Space.AGIR -> askAgir(last.agirRoute, null)
                    else -> navigate(last.space)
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
                    videosOpen = videosOpen,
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
                    onOpenPartyFromElections = openPartyFromElections,
                    onOpenFromDecider = openFromDecider,
                    deciderReminders = deciderReminders,
                    groupsLibrary = groupsLibrary,
                    organisationsLibrary = organisationsLibrary,
                    agendaLibrary = agendaLibrary,
                    callsLibrary = callsLibrary,
                    testimonyLibrary = testimonyLibrary,
                    proches = proches,
                    agirRequest = agirRequest,
                    onAgirRequestHandled = { agirRequest = null },
                    onAgirRouteChanged = { agirCurrent = it },
                    messagesView = messagesView,
                    onMessagesViewHandled = { messagesView = null },
                    scanRequested = scanRequested,
                    onScanHandled = { scanRequested = false },
                    comprendreSection = comprendreSection,
                    onComprendreSectionHandled = { comprendreSection = null },
                    mailboxSetting = mailboxSetting,
                    notificationsSettings = notificationsSettings,
                    windowClass = windowClass,
                    modifier = modifier.testTag(ShellTags.CONTENT),
                    liveBoard = liveBoard,
                    reminderStore = reminderStore,
                    openTarget = openTarget,
                )
            }
            // AG-59: the kit against harassment, opened from the AIDE sheet, is drawn over the shell.
            CompositionLocalProvider(LocalMenuTargetHandler provides openMenuTarget) {
            // On tablets and computers the kit opens inside the shell, its side menu and top bar kept.
            val kitInShell = windowClass.width != WindowWidthClass.COMPACT
            HarassmentKitLayer(help, windowClass, overlay = !kitInShell) {
                when {
                    // The tutorial takes the whole window; « Passer » or the end lead to « En direct » or to the chosen space.
                    tutorial.isOpen -> FirstLaunchTutorial(
                        onFinish = { choice ->
                            tutorial.finish()
                            // A rubric of "Agir" (Témoigner, Se réunir, S'engager, Solidarité) is opened by Agir itself.
                            choice?.agirRoute?.let {
                                agirRequest = AgirRequest(it)
                                agirCurrent = it
                            }
                            navigate(choice?.space ?: Space.default)
                            // « Recevoir de l'aide »: the AIDE sheet, over « En direct ».
                            if (choice?.opensHelp == true) help.open()
                        },
                        modifier = Modifier.fullWindowSafeArea(),
                    )
                    else -> {
                        val nav = ShellNav(
                            place = place,
                            rubric = shownRubric,
                            view = if (centerOpen) null else Rubric.viewOf(place),
                            mySpace = selected == Space.MON_ESPACE && !centerOpen,
                            // A rubric, a tab or « Mon espace » chosen while the kit is open in the shell closes it.
                            onRubric = { help.closeHarassmentKit(); openRubric(it) },
                            onView = { applyTarget(it.target, false) },
                            onMySpace = { help.closeHarassmentKit(); navigate(Space.MON_ESPACE) },
                            account = account,
                            bell = bell,
                        )
                        when {
                            // On phones the centre takes the whole screen, with its back button.
                            windowClass.width == WindowWidthClass.COMPACT && centerScreen != null -> centerScreen(Modifier.fullWindowSafeArea())
                            windowClass.width == WindowWidthClass.COMPACT -> CompactShell(nav, content)
                            // A phone in landscape or a tablet: the same top bar with its menu, and the rail.
                            else -> {
                                val shown = centerScreen ?: content
                                val inShell: @Composable (Modifier) -> Unit = if (help.harassmentKitShown()) {
                                    { slot -> HarassmentKitPane(help, windowClass, slot, shown) }
                                } else {
                                    shown
                                }
                                if (windowClass.width == WindowWidthClass.MEDIUM) {
                                    MediumShell(nav, low = windowClass.height == WindowHeightClass.COMPACT, content = inShell)
                                } else {
                                    ExpandedShell(nav, inShell)
                                }
                            }
                        }
                    }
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
    /** « Vidéos » shown in the space of the feed. */
    videosOpen: Boolean,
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
    /** A party touched in « Élections » (its sheet is in "Voir"). */
    onOpenPartyFromElections: (ContentAddress) -> Unit,
    /** A person, a bill or a fact touched in "Décider". */
    onOpenFromDecider: (ContentAddress) -> Unit,
    deciderReminders: DeciderRemindersState?,
    groupsLibrary: GroupsLibrary,
    organisationsLibrary: OrganisationsLibrary,
    agendaLibrary: AgendaLibrary,
    callsLibrary: CallsLibrary,
    testimonyLibrary: TestimonyLibrary,
    proches: ProchesState,
    agirRequest: AgirRequest?,
    onAgirRequestHandled: () -> Unit,
    onAgirRouteChanged: (AgirRoute) -> Unit,
    messagesView: MessagesView?,
    onMessagesViewHandled: () -> Unit,
    scanRequested: Boolean,
    onScanHandled: () -> Unit,
    comprendreSection: ComprendreSection?,
    onComprendreSectionHandled: () -> Unit,
    mailboxSetting: MailboxSetting,
    notificationsSettings: NotificationsSettingsState?,
    windowClass: WindowClass,
    modifier: Modifier,
    liveBoard: LiveBoardState? = null,
    reminderStore: ReminderStore? = null,
    openTarget: (String?) -> Unit = {},
) {
    // One library of « Comprendre » for its space and the blocks of « En direct » (the cap, my elected officials).
    val comprendreLibrary = rememberComprendreLibrary(dependencies)
    // The organisers of the agenda are named after the directory when they are verified organisations.
    val organisationName: (String) -> String? = { key -> organisationsLibrary.verified.organisationFor(key)?.name }
    when (selected) {
        Space.FIL -> if (videosOpen) VideosScreen(windowClass, modifier, contentLibrary) else FeedScreen(contentLibrary, accountSession, windowClass, onNavigate, modifier)
        Space.EN_DIRECT -> {
          // « Mon territoire »: the commune of « Mes élus » (on the device), chosen here with the same dialog.
          val elusLibrary = comprendreLibrary.elus
          var territory by remember { mutableStateOf<MyTerritory?>(null) }
          LaunchedEffect(elusLibrary) { elusLibrary?.load() }
          LaunchedEffect(elusLibrary?.mine) { territory = MyTerritory.of(dependencies) }
          elusLibrary?.let { CommuneChooserDialog(it) }
          // The landing screen shows what the other rubrics know: what is happening now, the next mobilisation, the pressing call.
          LaunchedEffect(agendaLibrary) { agendaLibrary.start() }
          LaunchedEffect(callsLibrary) { callsLibrary.start() }
          val liveNow = currentEpochSeconds()
          EnDirectScreen(
            contentLibrary, voirState, modifier, onNavigate,
            happening = ongoingEntries(agendaLibrary.known, liveNow) { mobilization ->
                agendaLibrary.open(mobilization)
                onNavigate(Space.CARTE)
            },
            headlines = agirHeadlines(
                agendaLibrary.known, callsLibrary.calls, liveNow,
                openMobilization = { mobilization ->
                    agendaLibrary.open(mobilization)
                    onNavigate(Space.CARTE)
                },
                openCall = { call ->
                    callsLibrary.open(call)
                    onNavigate(Space.APPELS)
                },
            ),
            territory = territory?.commune,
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
        Space.VOIR -> VoirScreen(contentLibrary, voirState, windowClass, modifier, onNavigate, requests = voirRequests, parliament = parliamentState, real = org.politisationpopulairefrancaise.ui.elections.reel.rememberRealDeciderSheets(dependencies))
        Space.COMPRENDRE -> ComprendreScreen(contentLibrary, comprendreLibrary, windowClass, modifier, onNavigate, requestedSection = comprendreSection, onSectionHandled = onComprendreSectionHandled)
        Space.AGIR -> {
            // The verified organisations name the organisers of the agenda and may call for donations.
            LaunchedEffect(organisationsLibrary) { organisationsLibrary.ensureStarted() }
            AgirScreen(
                dependencies, contentLibrary, accountSession, windowClass, modifier, onNavigate,
                organisations = organisationsLibrary,
                groups = groupsLibrary,
                requestedRoute = agirRequest?.route,
                onRouteRequestHandled = onAgirRequestHandled,
                requestedLink = agirRequest?.link,
                onRouteChanged = onAgirRouteChanged,
                // « Agenda » and « Appels » are tabs of « Agir »: the tab row names them, no way back above them.
                agenda = { slotModifier, _ ->
                    AgirPlugged(stringResource(Res.string.agenda_in_agir_title), onBack = null, slotModifier) { inner ->
                        AgendaScreen(
                            dependencies, accountSession, windowClass, inner, onNavigate, agenda = agendaLibrary, organisationName = organisationName,
                            // A call read on a poster (AG-61, D-190): "Agir" sees it selected and opens its calls.
                            onOpenCall = { address -> callsLibrary.openAddress(address) },
                            embedded = true,
                        )
                    }
                },
                calls = { slotModifier, _ ->
                    CallsScreen(
                        callsLibrary, accountSession, windowClass, onBack = null, modifier = slotModifier,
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
        Space.MON_ESPACE -> {
            // « Mon profil » and « Enregistrés » (S-13, S-07) open above « Mon espace », with every action of the feed.
            val pages = androidx.compose.runtime.remember { org.politisationpopulairefrancaise.ui.feed.SocialPages() }
            val actions = org.politisationpopulairefrancaise.ui.feed.rememberFeedActions(contentLibrary, accountSession, windowClass.width == org.politisationpopulairefrancaise.core.WindowWidthClass.COMPACT, pages)
            val myKey = (accountSession.state as? AccountUiState.Ready)?.publicKey?.hex
            MySpaceScreen(
                accountSession, windowClass, modifier, mailbox = mailboxSetting, notifications = notificationsSettings, dashboard = true,
                onOpenProfile = myKey?.let { key -> { pages.profile = key } },
                onOpenSaved = { pages.savedOpen = true },
            )
            androidx.compose.runtime.CompositionLocalProvider(org.politisationpopulairefrancaise.ui.feed.LocalMediaLoader provides contentLibrary::fetchMedia) {
                org.politisationpopulairefrancaise.ui.feed.SocialPagesHost(pages, actions, accountSession, windowClass, onCreateAccount = { pages.profile = null; pages.savedOpen = false })
            }
        }
        Space.MESSAGES -> MessagesScreen(
            dependencies, accountSession, contentLibrary, messaging, windowClass, modifier, onNavigate, groups = groupsLibrary,
            requestedView = messagesView,
            onViewRequestHandled = onMessagesViewHandled,
        )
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
            CarteScreen(
                dependencies, accountSession, windowClass, modifier, onNavigate, agenda = agendaLibrary, organisationName = organisationName,
                // A call read on a poster (AG-61, D-190) opens on the wall of calls (D-215).
                onOpenCall = { address ->
                    callsLibrary.openAddress(address)
                    onNavigate(Space.APPELS)
                },
                requestScan = scanRequested,
                onScanRequestHandled = onScanHandled,
            )
        }
    }
}

/** The axis of "Voir" a page belongs to, so that its tab is the one marked; null keeps the current one. */
private fun axisOf(destination: VoirDestination): VoirAxis? = when (destination) {
    VoirDestination.Chronology, VoirDestination.World, VoirDestination.Victories -> VoirAxis.MOUVEMENT
    VoirDestination.People, VoirDestination.Parties, VoirDestination.Bills, VoirDestination.Transparency, VoirDestination.Press -> VoirAxis.POUVOIR
    is VoirDestination.RealPerson, is VoirDestination.RealParty -> VoirAxis.POUVOIR
    VoirDestination.Liberties -> VoirAxis.LIBERTES
    is VoirDestination.KeyFigures -> destination.axis
    else -> null
}

/** What the bars of every format show and do: the current rubric and view, the account, the bell. */
private class ShellNav(
    val place: ShellPlace,
    /** The rubric to mark in the bars; null outside the rubrics (« Mon espace », the notification centre). */
    val rubric: Rubric?,
    /** The tab to mark; null when the screen belongs to no view of its rubric. */
    val view: RubricView?,
    /** Whether « Mon espace » is on screen: its avatar is then marked. */
    val mySpace: Boolean,
    val onRubric: (Rubric) -> Unit,
    val onView: (RubricView) -> Unit,
    val onMySpace: () -> Unit,
    val account: AccountUiState.Ready?,
    val bell: Bell?,
)

@Composable
private fun CompactShell(nav: ShellNav, content: @Composable (Modifier) -> Unit) {
    val palette = PpfTheme.palette
    MenuDrawer(nav.place, Modifier.testTag(ShellTags.SHELL_COMPACT)) { openMenu ->
        Scaffold(
            containerColor = palette.surface1,
            contentColor = palette.ink,
            topBar = {
                Column {
                    TopBar(openMenu, nav)
                    ViewTabs(nav)
                }
            },
            bottomBar = { BottomBar(nav) },
            contentWindowInsets = phoneContentInsets,
        ) { padding ->
            content(Modifier.betweenBarsSafeArea(padding))
        }
    }
}

/**
 * The full menu of phones and tablets (D-244), opened over the screen from the start edge by the
 * button of the top bar. [content] receives the action that opens it.
 */
@Composable
private fun MenuDrawer(place: ShellPlace, modifier: Modifier, content: @Composable (openMenu: () -> Unit) -> Unit) {
    val palette = PpfTheme.palette
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    ModalNavigationDrawer(
        drawerState = drawerState,
        modifier = modifier,
        scrimColor = palette.scrim,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = palette.surface0, drawerContentColor = palette.ink, windowInsets = menuInsets) {
                MoreMenu(place, onPicked = { scope.launch { drawerState.close() } })
            }
        },
    ) {
        content { scope.launch { drawerState.open() } }
    }
}

/**
 * The views of the current rubric as text tabs, under the top bar (D-242, D-245). Nothing for a
 * rubric with one screen (the map) and outside the rubrics (« Mon espace »).
 */
@Composable
private fun ViewTabs(nav: ShellNav, modifier: Modifier = Modifier) {
    val rubric = nav.rubric ?: return
    val views = rubric.views
    if (views.isEmpty()) return
    val palette = PpfTheme.palette
    val soon = stringResource(Res.string.menu_soon)
    val label = stringResource(Res.string.rubric_views, stringResource(rubric.title))
    Column(modifier.fillMaxWidth().background(palette.surface0)) {
        PpfTextTabs(
            tabs = views.map { view -> PpfTextTab(stringResource(view.label), ShellTags.view(rubric, view), soon.takeIf { view.isSoon }) },
            selected = views.indexOf(nav.view).takeIf { it >= 0 },
            onSelect = { nav.onView(views[it]) },
            // On a wide window the tabs line up with the centred reading column of the page below.
            modifier = Modifier.readingFrame().semantics { contentDescription = label }.testTag(ShellTags.VIEW_TABS),
        )
        HorizontalDivider(color = palette.border)
    }
}

@Composable
private fun BottomBar(nav: ShellNav) {
    val palette = PpfTheme.palette
    val dimens = PpfTheme.dimens
    Column(Modifier.background(palette.surface0)) {
        HorizontalDivider(color = palette.border)
        // At least the height of the token; more when a large font puts a label on two lines.
        Row(
            Modifier.fillMaxWidth().bottomBarSafeArea().height(IntrinsicSize.Min).heightIn(min = dimens.bottomBarHeight)
                .selectableGroup().testTag(ShellTags.BOTTOM_BAR),
        ) {
            Rubric.entries.forEach { rubric ->
                RubricBarItem(rubric, rubric == nav.rubric, { nav.onRubric(rubric) }, Modifier.weight(1f).fillMaxHeight().padding(top = 8.dp, bottom = 6.dp), gap = 4.dp)
            }
        }
    }
}

/** One rubric in the bottom bar or the rail: a pill behind the icon when it is the current one, its name under it. */
@Composable
private fun RubricBarItem(rubric: Rubric, active: Boolean, onClick: () -> Unit, modifier: Modifier, gap: Dp = 0.dp) {
    val palette = PpfTheme.palette
    val dimens = PpfTheme.dimens
    val color = if (active) palette.brand else palette.inkMuted
    Column(
        // The tag and the selection first, so that the whole cell is the touch target; the inner margins come with [modifier].
        modifier = Modifier.selectable(selected = active, role = Role.Tab, onClick = onClick).testTag(ShellTags.rubric(rubric)).then(modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(width = dimens.bottomBarPillWidth, height = dimens.bottomBarPillHeight).clip(CircleShape)
                .background(if (active) palette.brandTint else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(rubric.icon, contentDescription = null, tint = color, modifier = Modifier.size(dimens.barIcon))
        }
        Spacer(Modifier.height(gap))
        Text(
            text = stringResource(rubric.title),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = dimens.bottomBarLabelSize, lineHeight = dimens.bottomBarLabelLineHeight, letterSpacing = 0.sp),
            color = color,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

/**
 * Medium width: a tablet, or a phone in landscape ([low]: less than 480 dp high). The top bar of
 * phones with its full menu, and a rail with the five rubrics, all visible without scrolling.
 */
@Composable
private fun MediumShell(nav: ShellNav, low: Boolean, content: @Composable (Modifier) -> Unit) {
    val palette = PpfTheme.palette
    val dimens = PpfTheme.dimens
    MenuDrawer(nav.place, Modifier.testTag(ShellTags.SHELL_MEDIUM)) { openMenu ->
        Column(Modifier.fillMaxSize()) {
            TopBar(openMenu, nav)
            Row(Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    // The tag first: the rail is its background, from the edge of the screen, camera hole included.
                    Modifier.testTag(ShellTags.NAV_RAIL).fillMaxHeight().background(palette.surface0).sideNavigationSafeArea()
                        .verticalScroll(rememberScrollState()).width(80.dp).padding(vertical = if (low) 0.dp else 8.dp)
                        .selectableGroup(),
                    verticalArrangement = if (low) Arrangement.SpaceEvenly else Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Rubric.entries.forEach { rubric ->
                        RubricBarItem(
                            rubric, rubric == nav.rubric, { nav.onRubric(rubric) },
                            Modifier.fillMaxWidth().heightIn(min = if (low) dimens.compactRailItemHeight else dimens.bottomBarHeight).padding(vertical = 2.dp),
                            gap = if (low) 0.dp else 4.dp,
                        )
                    }
                }
                VerticalDivider(color = palette.border)
                Column(Modifier.weight(1f).fillMaxHeight().besideNavigationSafeArea()) {
                    ViewTabs(nav)
                    content(Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun ExpandedShell(nav: ShellNav, content: @Composable (Modifier) -> Unit) {
    val palette = PpfTheme.palette
    Column(Modifier.fillMaxSize().testTag(ShellTags.SHELL_EXPANDED)) {
        DesktopTopBar(nav)
        Row(Modifier.weight(1f).fillMaxWidth()) {
            SideBar(nav, Modifier.width(PpfTheme.dimens.sideBarWidth).fillMaxHeight().testTag(ShellTags.NAV_DRAWER))
            VerticalDivider(color = palette.border)
            Column(Modifier.weight(1f).fillMaxHeight().besideNavigationSafeArea()) {
                ViewTabs(nav)
                content(Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

/**
 * The side bar of wide windows: one list of the rubrics, each unfolding its lines (one at a time),
 * then the disclaimer at the bottom. It no longer lists the five rubrics above a full menu that
 * repeated them (owner, 16 December 2026: the desktop was « trop surchargé »).
 */
@Composable
private fun SideBar(nav: ShellNav, modifier: Modifier) {
    val palette = PpfTheme.palette
    val spacing = PpfTheme.spacing
    Column(modifier.background(palette.surface0).sideNavigationSafeArea()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = spacing.sm, vertical = spacing.md).selectableGroup()) {
            SideBarMenu(nav.place, nav.rubric, nav.onRubric)
            // Last of all, and only on the application of a member of the team (D-258).
            TeamAdminMenuEntry()
        }
        Disclaimer()
    }
}

/** The full menu of phones and tablets: the symbol and the full name, the search to come, every feature, the disclaimer. */
@Composable
private fun MoreMenu(place: ShellPlace, onPicked: () -> Unit) {
    Column(Modifier.fillMaxHeight()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 16.dp)) {
            // The symbol of PPF and its full name, at the head of the menu (D-185).
            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                PpfSymbol(40.dp, decorative = true)
                Spacer(Modifier.width(10.dp))
                Wordmark(large = true)
            }
            Spacer(Modifier.height(8.dp))
            SearchSoonRow()
            Spacer(Modifier.height(8.dp))
            // A line chosen closes the menu (its page is then on screen).
            RubricMenu(place, onPicked = onPicked)
            // Last of all, and only on the application of a member of the team (D-258).
            TeamAdminMenuEntry(onPicked = onPicked)
        }
        Disclaimer()
    }
}

/** The search waits for its module: on phones it is announced in the menu, not in the crowded top bar. */
@Composable
private fun SearchSoonRow() {
    val palette = PpfTheme.palette
    Row(Modifier.fillMaxWidth().heightIn(min = PpfTheme.dimens.touchTarget).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Lucide.Search, contentDescription = null, tint = palette.inkSubtle, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(stringResource(Res.string.nav_search_soon), style = MaterialTheme.typography.bodyMedium, color = palette.inkSubtle)
    }
}

@Composable
private fun Disclaimer() {
    Text(
        text = stringResource(Res.string.nav_disclaimer),
        style = MaterialTheme.typography.bodySmall,
        color = PpfTheme.palette.inkSubtle,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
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
 * The top bar of phones and tablets, the same on every screen, detail pages included (decision of
 * the owner, 15 December 2026, D-244): the full menu, the symbol and the name (whole when it fits,
 * « PPF » otherwise), the notifications, the red AIDE button and the avatar that opens « Mon espace ».
 * The messages left it for the rubric « Ensemble ».
 */
@Composable
private fun TopBar(onMenu: () -> Unit, nav: ShellNav) {
    val palette = PpfTheme.palette
    Column(Modifier.background(palette.surface0)) {
        Row(
            // No outer margin: the 48 dp buttons already leave space around their icons, the name gets the room.
            modifier = Modifier.fillMaxWidth().topBarSafeArea().height(PpfTheme.dimens.topBarHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PpfIconButton(Lucide.Menu, stringResource(Res.string.action_open_menu), onMenu, Modifier.testTag(ShellTags.MENU_BUTTON), tint = palette.ink)
            AdaptiveWordmark(Modifier.weight(1f).padding(end = PpfTheme.spacing.xs))
            BellButton(nav.bell)
            // In the top bar it never covers a list, a composer or its send button.
            HelpButton(Modifier.padding(horizontal = PpfTheme.spacing.xxs), compact = true)
            AvatarButton(nav.account, nav.mySpace, nav.onMySpace)
        }
        HorizontalDivider(color = palette.border)
    }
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

/**
 * The bar of wide windows (D-244): the symbol and the full name, the search to come, the
 * notifications, the red AIDE button and « Mon espace ». The full menu is in the side bar.
 */
@Composable
private fun DesktopTopBar(nav: ShellNav) {
    val palette = PpfTheme.palette
    val account = nav.account
    Column(Modifier.background(palette.surface0)) {
        Row(
            modifier = Modifier.fillMaxWidth().topBarSafeArea().height(PpfTheme.dimens.desktopTopBarHeight).padding(start = 24.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.width(PpfTheme.dimens.sideBarWidth - 32.dp), verticalAlignment = Alignment.CenterVertically) {
                PpfSymbol(36.dp, decorative = true)
                Spacer(Modifier.width(10.dp))
                Wordmark(Modifier.testTag(WordmarkTags.WORDMARK), large = true)
            }
            Spacer(Modifier.weight(1f))
            // The search waits for its module: a quiet disabled icon that says so to screen readers, not a wide
            // empty field (owner, 16 December 2026: the desktop was « trop surchargé »).
            PpfIconButton(Lucide.Search, stringResource(Res.string.nav_search_soon), onClick = { }, enabled = false, modifier = Modifier.testTag(ShellTags.SEARCH))
            Spacer(Modifier.width(4.dp))
            BellButton(nav.bell)
            Spacer(Modifier.width(12.dp))
            HelpButton()
            Spacer(Modifier.width(12.dp))
            TextButton(
                onClick = nav.onMySpace,
                shape = CircleShape,
                colors = ButtonDefaults.textButtonColors(containerColor = if (nav.mySpace) palette.brandTint else Color.Transparent, contentColor = if (nav.mySpace) palette.brand else palette.ink),
                contentPadding = PaddingValues(start = 6.dp, end = 12.dp),
                modifier = Modifier.heightIn(min = PpfTheme.dimens.touchTarget).testTag(ShellTags.navItem(Space.MON_ESPACE)),
            ) {
                if (account != null) {
                    Avatar(seed = account.publicKey.hex, letters = avatarLetters(account.publicKey.hex), size = 32.dp)
                } else {
                    Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                        Icon(Lucide.CircleUserRound, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(24.dp))
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.space_mon_espace), style = MaterialTheme.typography.labelLarge)
            }
        }
        HorizontalDivider(color = palette.border)
    }
}
