package org.politisationpopulairefrancaise.ui.account

import org.politisationpopulairefrancaise.ui.components.readingWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.AppInfo
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.WindowWidthClass
import org.politisationpopulairefrancaise.core.currentPlatform
import org.politisationpopulairefrancaise.core.identity.PhraseLanguage
import org.politisationpopulairefrancaise.core.identity.RecoveryPhrase
import org.politisationpopulairefrancaise.ui.agir.security.AppLockSetupStep
import org.politisationpopulairefrancaise.ui.agir.security.DeviceSecurityCard
import org.politisationpopulairefrancaise.ui.components.Avatar
import org.politisationpopulairefrancaise.ui.components.PpfFlatBlock
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfIconDisc
import org.politisationpopulairefrancaise.ui.components.PpfLinkWord
import org.politisationpopulairefrancaise.ui.components.PpfListRow
import org.politisationpopulairefrancaise.ui.components.PpfMeaning
import org.politisationpopulairefrancaise.ui.components.PpfPrimaryButton
import org.politisationpopulairefrancaise.ui.components.PpfSecondaryButton
import org.politisationpopulairefrancaise.ui.components.PpfSectionHeader
import org.politisationpopulairefrancaise.ui.components.PpfStateMessage
import org.politisationpopulairefrancaise.ui.components.PpfSymbol
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.PpfTintBlock
import org.politisationpopulairefrancaise.ui.components.SettingRow
import org.politisationpopulairefrancaise.ui.components.avatarLetters
import org.politisationpopulairefrancaise.ui.components.shortNpub
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.notifications.NotificationsCard
import org.politisationpopulairefrancaise.ui.notifications.NotificationsSettingsState
import org.politisationpopulairefrancaise.ui.onboarding.LocalTutorial
import org.politisationpopulairefrancaise.ui.onboarding.TutorialTags
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.team.TeamAccessCard
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.urne.VoteCheckLine
import org.politisationpopulairefrancaise.ui.urne.VoterLevelCard

/** Test tags of the account screens. */
object AccountTags {
    const val CREATE = "account-create"
    const val RESTORE = "account-restore"
    const val PHRASE_WORD = "phrase-word-" // followed by the zero-based index
    const val PHRASE_NOTED = "account-phrase-noted"
    const val VERIFY_INSTRUCTION = "account-verify-instruction"
    const val VERIFY_FIELD = "verify-word-" // followed by 0, 1 or 2
    const val VERIFY_SUBMIT = "account-verify-submit"
    const val VERIFY_ERROR = "account-verify-error"
    const val RESTORE_INPUT = "restore-input"
    const val RESTORE_SUBMIT = "account-restore-submit"
    const val RESTORE_ERROR = "account-restore-error"
    const val PUBLIC_KEY = "account-public-key"
    const val SHOW_PHRASE = "account-show-phrase"
    const val SHOW_SECRET = "account-show-secret"
    const val SECRET_KEY = "account-secret-key"
    const val SIGN_OUT = "account-sign-out"
    const val DIALOG_CONFIRM = "account-dialog-confirm"
    const val CANCEL = "account-cancel"
}

/** Test tags of the page « Mon espace » itself. */
object MySpaceTags {
    const val TITLE = "my-space-title"
    const val HEADER = "my-space-header"
    const val PSEUDONYM = "my-space-pseudonym"
    const val PROFILE = "my-space-profile"
    const val SAVED = "my-space-saved"
    const val TO_SETTINGS = "my-space-to-settings"
    const val SETTINGS = "my-space-settings"
    const val REVEALED = "my-space-revealed"
    const val STATE = "my-space-state"

    /** The row of a section of the settings; a touch unfolds it. */
    fun section(section: MySpaceSection) = "my-space-section-" + section.id
}

/**
 * Whether every row of the settings is shown unfolded. False in the application: the person unfolds
 * what they need. The tests that exercise the settings themselves provide true, so that they read
 * the page as it is once its rows are open.
 */
val LocalMySpaceSectionsUnfolded = staticCompositionLocalOf { false }

/** The rows under the dashboard, each unfolding its settings in place (D-245). */
enum class MySpaceSection(val id: String) {
    NOTIFICATIONS("notifications"),
    ACCOUNT("compte"),
    SECURITY("securite"),
    PRIVACY("confidentialite"),
    RECOVERY("phrase"),
    HELP("aide"),
}

/**
 * "Mon espace" (D-245): the avatar and the pseudonym, the journey of the citizen as one tinted
 * block, the widgets as simple rows, then one row per family of settings (notifications, account,
 * security, privacy, recovery phrase, help) that unfolds in place. Every setting that existed is
 * still there, behind its row; every warning before a protection is loosened is unchanged.
 * Everything stays on the device.
 */
@Composable
fun MySpaceScreen(
    session: AccountSession,
    windowClass: WindowClass,
    modifier: Modifier = Modifier,
    /** How long the server keeps the account's private messages; hidden when null. */
    mailbox: MailboxSetting? = null,
    /** The notifications of the device (M31); hidden when null. The categories other than messages need no account. */
    notifications: NotificationsSettingsState? = null,
    /** The personal dashboard on top (E-04, shown by the shell); the account screen alone otherwise. */
    dashboard: Boolean = false,
    /** Opens one's own profile page (S-13); hidden when null or without an account. */
    onOpenProfile: (() -> Unit)? = null,
    /** Opens the publications saved on this device (S-07); hidden when null. */
    onOpenSaved: (() -> Unit)? = null,
) {
    val palette = PpfTheme.palette
    val compact = windowClass.width == WindowWidthClass.COMPACT
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var unfolded by rememberSaveable { mutableStateOf(listOf<String>()) }
    var pending by remember { mutableStateOf<PendingDialog?>(null) }
    val state = session.state
    val ready = state as? AccountUiState.Ready
    Column(
        modifier = modifier.fillMaxSize().background(palette.surface0).verticalScroll(scroll).padding(horizontal = if (compact) 20.dp else 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Column(Modifier.readingWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.space_mon_espace),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink,
                    modifier = Modifier.weight(1f).semantics { heading() }.testTag(MySpaceTags.TITLE),
                )
                PpfIconButton(
                    Lucide.Settings,
                    stringResource(Res.string.myspace_to_settings),
                    onClick = { scope.launch { scroll.animateScrollTo(scroll.maxValue) } },
                    modifier = Modifier.testTag(MySpaceTags.TO_SETTINGS),
                    tint = palette.ink,
                )
            }
            IdentityHeader(ready)
            if ((ready != null && onOpenProfile != null) || onOpenSaved != null) {
                Column {
                    if (ready != null && onOpenProfile != null) {
                        PpfListRow(
                            title = stringResource(Res.string.profile_open_mine),
                            detail = stringResource(Res.string.profile_open_mine_detail),
                            icon = Lucide.CircleUserRound,
                            onClick = onOpenProfile,
                            modifier = Modifier.testTag(MySpaceTags.PROFILE),
                            trailing = { Icon(Lucide.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(20.dp)) },
                        )
                    }
                    if (onOpenSaved != null) {
                        PpfListRow(
                            title = stringResource(Res.string.saved_title),
                            detail = stringResource(Res.string.saved_open_detail),
                            icon = Lucide.Bookmark,
                            onClick = onOpenSaved,
                            modifier = Modifier.testTag(MySpaceTags.SAVED),
                            trailing = { Icon(Lucide.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(20.dp)) },
                        )
                    }
                }
            }

            // A task of the account in progress (creating, restoring, protecting the device, a lost account) takes the page.
            val lostControl = session.lostControl.state != null && state != AccountUiState.Loading && state != AccountUiState.Unreadable
            val task = lostControl || state is AccountUiState.Creating || state is AccountUiState.Restoring || (ready != null && session.lockStepPending)
            when {
                lostControl -> LostControlCard(session, windowClass)
                state is AccountUiState.Creating -> CreatingCard(session, state, windowClass)
                state is AccountUiState.Restoring -> RestoringCard(session, state)
                // Right after the account arrives on this device: « Protéger PPF sur cet appareil » first (M33, D-082).
                ready != null && session.lockStepPending -> PpfFlatBlock {
                    AppLockSetupStep(onDone = session::lockStepDone, onSkip = session::lockStepDone)
                }
                state == AccountUiState.Loading -> PpfStateMessage(sentence = stringResource(Res.string.account_loading), loading = true, modifier = Modifier.testTag(MySpaceTags.STATE))
                state == AccountUiState.Unreadable -> PpfStateMessage(icon = Lucide.TriangleExclamationPoint, sentence = stringResource(Res.string.account_failed), modifier = Modifier.testTag(MySpaceTags.STATE))
            }
            if (ready != null && !task) {
                session.compromise?.let { CompromisedBanner(it) }
                if (ready.reminderDue && session.phraseCheck == null) PhraseReminderCard(session)
                RevealedBlock(session, ready, windowClass)
            }
            // Without an account, creating one comes first: it stays in sight above the citizen path.
            if (state == AccountUiState.NoAccount && !task) NoAccountLinks(session)
            if (dashboard && !task) CitizenDashboard()

            // The settings: one row per family, unfolded in place.
            val everything = LocalMySpaceSectionsUnfolded.current
            val forced = buildList {
                // « Vérifier ma phrase » is typed inside the row of the phrase: it stays open meanwhile.
                if (session.phraseCheck != null) add(MySpaceSection.RECOVERY)
            }
            Column(Modifier.testTag(MySpaceTags.SETTINGS)) {
                PpfSectionHeader(stringResource(Res.string.dashboard_settings_title))
                @Composable
                fun row(section: MySpaceSection, icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, detail: String, content: @Composable () -> Unit) {
                    val open = everything || section.id in unfolded || section in forced
                    val stateText = stringResource(if (open) Res.string.myspace_section_open else Res.string.myspace_section_closed)
                    PpfListRow(
                        title = title,
                        detail = detail,
                        icon = icon,
                        divider = !open,
                        onClick = { unfolded = if (section.id in unfolded) unfolded - section.id else unfolded + section.id },
                        modifier = Modifier.testTag(MySpaceTags.section(section)).semantics { stateDescription = stateText },
                        trailing = { Icon(if (open) Lucide.ChevronUp else Lucide.ChevronDown, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(20.dp)) },
                    )
                    if (open) {
                        Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
                        HorizontalDivider(color = palette.border)
                    }
                }
                if (notifications != null) {
                    row(MySpaceSection.NOTIFICATIONS, Lucide.Bell, stringResource(Res.string.notif_title), stringResource(Res.string.myspace_notifications_detail)) {
                        NotificationsCard(notifications)
                    }
                }
                if (ready != null && !task) {
                    row(MySpaceSection.ACCOUNT, Lucide.CircleUserRound, stringResource(Res.string.myspace_account), stringResource(Res.string.myspace_account_detail)) {
                        AccountBlock(session, ready, onShowSecret = { pending = PendingDialog.REVEAL_SECRET }, onSignOut = { pending = PendingDialog.SIGN_OUT })
                    }
                }
                row(MySpaceSection.SECURITY, Lucide.Lock, stringResource(Res.string.myspace_security), stringResource(Res.string.myspace_security_detail)) {
                    // The lock, the hidden content and the quick erase of this device (M33), with or without an account.
                    DeviceSecurityCard()
                }
                if (ready != null && !task) {
                    row(MySpaceSection.PRIVACY, Lucide.EyeOff, stringResource(Res.string.myspace_privacy), stringResource(Res.string.myspace_privacy_detail)) {
                        PrivacyBlock(session, mailbox)
                    }
                    row(MySpaceSection.RECOVERY, Lucide.KeyRound, stringResource(Res.string.myspace_recovery), stringResource(Res.string.myspace_recovery_detail)) {
                        // The phrase, its check and the recovery key (S-146, D-134).
                        RecoveryCard(session, ready, onShowPhrase = { pending = PendingDialog.REVEAL_PHRASE }, notifications = notifications)
                    }
                }
                row(MySpaceSection.HELP, Lucide.LifeBuoy, stringResource(Res.string.myspace_help), stringResource(Res.string.myspace_help_detail)) {
                    HelpBlock(session, showLostControl = !task)
                }
            }
            // Which version is installed, on which system: what a tester reports with a problem.
            val platform = currentPlatform()
            // The size of the window in dp and the font setting: what a tester reports about a layout (D-183).
            val density = LocalDensity.current
            val window = LocalWindowInfo.current.containerSize
            val windowLine = stringResource(
                Res.string.window_label,
                (window.width / density.density).roundToInt(),
                (window.height / density.density).roundToInt(),
                ((density.fontScale * 100).roundToInt() / 100.0).toString().replace('.', ','),
            )
            Text(
                stringResource(Res.string.version_label, AppInfo.VERSION) + " · " + stringResource(Res.string.platform_label, platform.name, platform.version) + " · " + windowLine,
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkSubtle,
                modifier = Modifier.testTag(MY_SPACE_VERSION_TAG),
            )
        }
    }
    if (ready != null) pending?.let { dialog -> SecretDialog(dialog, session, onDone = { pending = null }) }
}

/** The line that names the installed version, at the bottom of "Mon espace". */
const val MY_SPACE_VERSION_TAG: String = "my-space-version"

/** The avatar and the pseudonym of the account of this device; without account, a neutral disc and what it means. */
@Composable
private fun IdentityHeader(ready: AccountUiState.Ready?) {
    val palette = PpfTheme.palette
    Row(Modifier.fillMaxWidth().testTag(MySpaceTags.HEADER), verticalAlignment = Alignment.CenterVertically) {
        if (ready != null) {
            val hex = ready.publicKey.hex
            Avatar(seed = hex, letters = avatarLetters(hex), size = 56.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(shortNpub(hex), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.ink, modifier = Modifier.testTag(MySpaceTags.PSEUDONYM))
                Text(stringResource(Res.string.account_pseudonym_hint), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            }
        } else {
            PpfIconDisc(Lucide.User, meaning = PpfMeaning.POLITICS, size = 56.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(Res.string.myspace_no_account), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.ink, modifier = Modifier.testTag(MySpaceTags.PSEUDONYM))
                Text(stringResource(Res.string.myspace_no_account_detail), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            }
        }
    }
}

/** Without account: creating one and bringing one back are two text links (the one filled button of the page is the journey's). */
@Composable
private fun NoAccountLinks(session: AccountSession) {
    val palette = PpfTheme.palette
    Column {
        Text(stringResource(Res.string.account_intro_title), style = MaterialTheme.typography.titleSmall, color = palette.ink)
        Text(stringResource(Res.string.account_intro_text), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
        Spacer(Modifier.height(4.dp))
        PpfLinkWord(stringResource(Res.string.myspace_create), onClick = session::beginCreation, modifier = Modifier.testTag(AccountTags.CREATE))
        PpfLinkWord(stringResource(Res.string.account_restore), onClick = session::beginRestore, modifier = Modifier.testTag(AccountTags.RESTORE), muted = true)
    }
}

@Composable
private fun CreatingCard(session: AccountSession, state: AccountUiState.Creating, windowClass: WindowClass) {
    PpfFlatBlock {
        when (state.step) {
            CreationStep.SHOW_PHRASE -> {
                Text(stringResource(Res.string.account_phrase_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(Res.string.account_phrase_warning), style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.inkMuted)
                Spacer(Modifier.height(8.dp))
                // D-134: without the sheet of paper, an account never checked in person cannot be recovered.
                Text(stringResource(Res.string.account_phrase_paper), style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.ink)
                Spacer(Modifier.height(16.dp))
                PhraseGrid(state.phrase, windowClass)
                Spacer(Modifier.height(16.dp))
                PpfPrimaryButton(onClick = session::phraseNoted, text = stringResource(Res.string.account_phrase_noted), modifier = Modifier.fillMaxWidth().testTag(AccountTags.PHRASE_NOTED))
                PpfTextButton(onClick = session::cancel, text = stringResource(Res.string.account_cancel), modifier = Modifier.testTag(AccountTags.CANCEL), color = PpfTheme.palette.inkMuted)
            }
            CreationStep.VERIFY -> VerifyStep(session, state)
        }
    }
}

@Composable
private fun VerifyStep(session: AccountSession, state: AccountUiState.Creating) {
    val answers = remember(state.phrase) { mutableStateOf(List(state.checkedPositions.size) { "" }) }
    val humanPositions = state.checkedPositions.map { it + 1 }
    Text(stringResource(Res.string.account_verify_title), style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    Text(
        text = stringResource(Res.string.account_verify_instruction, humanPositions[0], humanPositions[1], humanPositions[2]),
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.testTag(AccountTags.VERIFY_INSTRUCTION),
    )
    Spacer(Modifier.height(8.dp))
    humanPositions.forEachIndexed { index, position ->
        OutlinedTextField(
            value = answers.value[index],
            onValueChange = { typed -> answers.value = answers.value.toMutableList().also { it[index] = typed } },
            label = { Text(stringResource(Res.string.account_verify_word_label, position)) },
            singleLine = true,
            isError = state.verificationFailed,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth().testTag(AccountTags.VERIFY_FIELD + index),
        )
    }
    if (state.verificationFailed) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(Res.string.account_verify_error),
            color = PpfTheme.palette.accentInk,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.testTag(AccountTags.VERIFY_ERROR),
        )
    }
    Spacer(Modifier.height(12.dp))
    var warning by remember { mutableStateOf(false) }
    KeepChoice(keep = state.keepPhrase, onKeep = { warning = true }, onUndo = { session.setCreationKeepPhrase(false) })
    if (warning) KeepPhraseDialog(onConfirm = { session.setCreationKeepPhrase(true); warning = false }, onCancel = { warning = false })
    Spacer(Modifier.height(12.dp))
    PpfPrimaryButton(onClick = { session.verifyAndCreate(answers.value) }, text = stringResource(Res.string.account_verify_submit), modifier = Modifier.fillMaxWidth().testTag(AccountTags.VERIFY_SUBMIT))
    Row {
        PpfTextButton(onClick = session::reviewPhrase, text = stringResource(Res.string.account_review_phrase))
        PpfTextButton(onClick = session::cancel, text = stringResource(Res.string.account_cancel), modifier = Modifier.testTag(AccountTags.CANCEL), color = PpfTheme.palette.inkMuted)
    }
    Spacer(Modifier.height(8.dp))
    Text(stringResource(Res.string.account_verify_later_hint), style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkSubtle)
    PpfTextButton(onClick = session::postponeVerification, text = stringResource(Res.string.account_verify_later), modifier = Modifier.testTag(RecoveryTags.VERIFY_LATER), color = PpfTheme.palette.inkMuted)
}

/** The numbered words, two columns on a phone, three elsewhere. */
@Composable
internal fun PhraseGrid(phrase: RecoveryPhrase, windowClass: WindowClass) {
    val columns = if (windowClass.width == WindowWidthClass.COMPACT) 2 else 3
    SelectionContainer {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            phrase.words.withIndex().chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { (index, word) ->
                        Text(
                            text = "${index + 1}. $word",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.weight(1f).testTag(AccountTags.PHRASE_WORD + index),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RestoringCard(session: AccountSession, state: AccountUiState.Restoring) {
    var input by rememberSaveable { mutableStateOf("") }
    PpfFlatBlock {
        Text(stringResource(Res.string.account_restore_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text(stringResource(Res.string.account_restore_label)) },
            minLines = 3,
            isError = state.error != null,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth().testTag(AccountTags.RESTORE_INPUT),
        )
        state.error?.let { error ->
            Spacer(Modifier.height(8.dp))
            Text(
                text = restoreErrorText(error),
                color = PpfTheme.palette.accentInk,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag(AccountTags.RESTORE_ERROR),
            )
            if (error is RestoreError.AmbiguousLanguage) {
                Row {
                    error.candidates.forEach { language ->
                        PpfTextButton(
                            onClick = { session.restore(input, language) },
                            text = stringResource(if (language == PhraseLanguage.FRENCH) Res.string.account_language_french else Res.string.account_language_english),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        PpfPrimaryButton(onClick = { session.restore(input) }, text = stringResource(Res.string.account_restore_submit), modifier = Modifier.fillMaxWidth().testTag(AccountTags.RESTORE_SUBMIT))
        PpfTextButton(onClick = session::cancel, text = stringResource(Res.string.account_cancel), modifier = Modifier.testTag(AccountTags.CANCEL), color = PpfTheme.palette.inkMuted)
    }
}

@Composable
internal fun restoreErrorText(error: RestoreError): String = when (error) {
    RestoreError.WordCount -> stringResource(Res.string.account_restore_error_word_count)
    is RestoreError.UnknownWords -> stringResource(Res.string.account_restore_error_unknown_words, error.words.joinToString(", "))
    RestoreError.Checksum -> stringResource(Res.string.account_restore_error_checksum)
    is RestoreError.AmbiguousLanguage -> stringResource(Res.string.account_restore_ambiguous)
    RestoreError.InvalidSecretKey -> stringResource(Res.string.account_restore_error_key)
}

private enum class PendingDialog { REVEAL_PHRASE, REVEAL_SECRET, SIGN_OUT }

/** The phrase or the secret key while it is shown (after its warning): on top of the page, with the button that hides it. */
@Composable
private fun RevealedBlock(session: AccountSession, state: AccountUiState.Ready, windowClass: WindowClass) {
    val revealed = state.revealed ?: return
    PpfTintBlock(Modifier.testTag(MySpaceTags.REVEALED)) {
        when (revealed) {
            is Revealed.Phrase -> {
                Text(stringResource(Res.string.account_phrase_title), style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                PhraseGrid(revealed.phrase, windowClass)
            }
            is Revealed.SecretKey -> {
                Text(stringResource(Res.string.account_secret_label), style = MaterialTheme.typography.labelLarge)
                SelectionContainer {
                    Text(
                        text = revealed.nsec,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.testTag(AccountTags.SECRET_KEY),
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        PpfSecondaryButton(onClick = session::hideRevealed, text = stringResource(Res.string.account_hide), icon = Lucide.EyeOff)
    }
}

/** « Mon compte »: the public key, the secret key behind its warning, the voter's level, the team access, signing out. */
@Composable
private fun AccountBlock(session: AccountSession, state: AccountUiState.Ready, onShowSecret: () -> Unit, onSignOut: () -> Unit) {
    val palette = PpfTheme.palette
    PpfFlatBlock {
        Text(stringResource(Res.string.account_public_key_label), style = MaterialTheme.typography.labelLarge)
        SelectionContainer {
            Text(
                text = state.publicKey.npub,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.testTag(AccountTags.PUBLIC_KEY),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(Res.string.account_public_key_explanation), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
        if (state.revealed !is Revealed.SecretKey) {
            PpfLinkWord(stringResource(Res.string.account_show_secret), onClick = onShowSecret, modifier = Modifier.testTag(AccountTags.SHOW_SECRET))
        }
    }
    // The voter's level, its week, a validation or certification under way (Décider, TE-08).
    VoterLevelCard()
    // « Équipe PPF »: a discreet line, for the members of the team who want « Administration » in their menu (D-258).
    TeamAccessCard(session)
    PpfLinkWord(stringResource(Res.string.account_sign_out), onClick = onSignOut, modifier = Modifier.testTag(AccountTags.SIGN_OUT), muted = true)
}

/** « Confidentialité »: what the others can see (never the votes), and how long the server keeps the private messages. */
@Composable
private fun PrivacyBlock(session: AccountSession, mailbox: MailboxSetting?) {
    val palette = PpfTheme.palette
    PpfFlatBlock {
        Text(stringResource(Res.string.account_visibility_title), style = MaterialTheme.typography.titleSmall)
        SettingRow(stringResource(Res.string.account_votes_label), divider = false) {
            Icon(Lucide.Lock, contentDescription = null, tint = palette.success, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(Res.string.account_votes_never), style = MaterialTheme.typography.labelLarge, color = palette.success)
        }
        Text(stringResource(Res.string.account_votes_explanation), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
    }
    // A compromised account can no longer change its settings on the server: the card would only fail.
    if (mailbox != null && session.compromise == null) MailboxCard(mailbox, session)
}

/** « Aide »: the presentation of the first launch to see again, the lost account, and whether anonymous voting works here. */
@Composable
private fun HelpBlock(session: AccountSession, showLostControl: Boolean) {
    PpfFlatBlock {
        // The tutorial of the first launch, to see again (D-216).
        LocalTutorial.current?.takeIf { it.available }?.let { tutorial ->
            PpfLinkWord(stringResource(Res.string.tutorial_replay), onClick = tutorial::replay, modifier = Modifier.testTag(TutorialTags.REPLAY))
        }
        if (showLostControl) {
            PpfLinkWord(stringResource(Res.string.lost_open), onClick = session.lostControl::begin, modifier = Modifier.testTag(LostControlTags.OPEN), muted = true)
        }
        // About the application: its symbol (D-185), and whether anonymous voting works on this device (self-test of D-110).
        PpfSymbol(32.dp, Modifier.padding(top = 8.dp))
        VoteCheckLine()
    }
}

/** The warning before a secret is shown or the account leaves this device: confirm or cancel, nothing happens before. */
@Composable
private fun SecretDialog(dialog: PendingDialog, session: AccountSession, onDone: () -> Unit) {
    val palette = PpfTheme.palette
    val (title, text, confirmLabel) = when (dialog) {
        PendingDialog.REVEAL_PHRASE -> Triple(Res.string.account_reveal_warning_title, Res.string.account_reveal_phrase_warning, Res.string.account_reveal_confirm)
        PendingDialog.REVEAL_SECRET -> Triple(Res.string.account_reveal_warning_title, Res.string.account_reveal_secret_warning, Res.string.account_reveal_confirm)
        PendingDialog.SIGN_OUT -> Triple(Res.string.account_sign_out, Res.string.account_sign_out_warning, Res.string.account_sign_out_confirm)
    }
    AlertDialog(
        onDismissRequest = onDone,
        containerColor = palette.surface2,
        titleContentColor = palette.ink,
        textContentColor = palette.inkMuted,
        shape = MaterialTheme.shapes.medium,
        icon = { Icon(Lucide.TriangleExclamationPoint, contentDescription = null, tint = palette.warning) },
        title = { Text(stringResource(title), style = MaterialTheme.typography.titleMedium) },
        text = { Text(stringResource(text), style = MaterialTheme.typography.bodyLarge) },
        confirmButton = {
            TextButton(
                onClick = {
                    when (dialog) {
                        PendingDialog.REVEAL_PHRASE -> session.revealPhrase()
                        PendingDialog.REVEAL_SECRET -> session.revealSecretKey()
                        PendingDialog.SIGN_OUT -> session.signOut()
                    }
                    onDone()
                },
                modifier = Modifier.testTag(AccountTags.DIALOG_CONFIRM),
            ) {
                Text(stringResource(confirmLabel), color = if (dialog == PendingDialog.SIGN_OUT) palette.accentInk else palette.brand)
            }
        },
        dismissButton = {
            TextButton(onClick = onDone) { Text(stringResource(Res.string.account_cancel), color = palette.inkMuted) }
        },
    )
}
