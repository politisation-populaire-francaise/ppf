package org.politisationpopulairefrancaise.ui.team

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.device.DeviceEraseRegistry
import org.politisationpopulairefrancaise.core.team.TeamAccess
import org.politisationpopulairefrancaise.core.team.TeamLinkAnswer
import org.politisationpopulairefrancaise.ui.account.AccountSession
import org.politisationpopulairefrancaise.ui.account.AccountUiState
import org.politisationpopulairefrancaise.ui.components.PpfFlatBlock
import org.politisationpopulairefrancaise.ui.components.PpfPrimaryButton
import org.politisationpopulairefrancaise.ui.components.PpfSecondaryButton
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.PpfTextField
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** The access of the team of PPF to its back-office from the menu (D-258); null in tests and previews. */
val LocalTeamAccess = staticCompositionLocalOf<TeamAccess?> { null }

object TeamAdminTags {
    /** The entry « Administration » at the end of the menu: only on the application of a team member. */
    const val MENU_ENTRY = "nav-team-admin"
    const val OPEN_CARD = "team-access-open"
    const val CODE = "team-access-code"
    const val ACTIVATE = "team-access-activate"
    const val DEACTIVATE = "team-access-deactivate"
    const val STATUS = "team-access-status"
}

/**
 * Keeps the access honest: at launch, an application whose access is on asks the server whether its link
 * still holds (a citizen's application asks nothing), and the quick erase forgets the access.
 */
@Composable
fun TeamAccessEffects(access: TeamAccess?, session: AccountSession, erasables: DeviceEraseRegistry) {
    if (access == null) return
    DisposableEffect(access) {
        val unregister = erasables.register(access)
        onDispose { unregister() }
    }
    val ready = session.state is AccountUiState.Ready
    LaunchedEffect(access, ready) {
        if (ready) session.signer?.let { access.refresh(it) }
    }
}

/**
 * « Administration », last entry of the menu, shown only when the access is on: it opens the back-office of
 * the team in the browser, where the passkey is asked as usual.
 */
@Composable
fun TeamAdminMenuEntry(onPicked: () -> Unit = {}) {
    val access = LocalTeamAccess.current ?: return
    val url by access.url.collectAsState()
    val target = url ?: return
    val palette = PpfTheme.palette
    val uris = LocalUriHandler.current
    HorizontalDivider(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = palette.border)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClickLabel = stringResource(Res.string.team_admin_open_label)) {
                if (runCatching { uris.openUri(target) }.isSuccess) onPicked()
            }
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp)
            .testTag(TeamAdminTags.MENU_ENTRY),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.ShieldCheck, contentDescription = null, tint = palette.brand, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(stringResource(Res.string.team_admin_menu), style = MaterialTheme.typography.titleSmall, color = palette.ink, modifier = Modifier.weight(1f), maxLines = 1)
        Icon(Lucide.ExternalLink, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(16.dp))
    }
}

/**
 * « Équipe PPF » at the bottom of « Mon espace »: a discreet line that unfolds the steps to turn the access
 * on (a one-time code shown by the back-office, typed here, then the check by the server), or to turn it off.
 */
@Composable
fun TeamAccessCard(session: AccountSession) {
    val access = LocalTeamAccess.current ?: return
    if (!access.available) return
    if (session.state !is AccountUiState.Ready) return
    val palette = PpfTheme.palette
    val url by access.url.collectAsState()
    var open by rememberSaveable { mutableStateOf(false) }
    var message by remember { mutableStateOf<TeamAccessMessage?>(null) }
    var busy by remember { mutableStateOf(false) }
    var code by rememberSaveable { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val uris = LocalUriHandler.current

    if (!open && url == null) {
        PpfTextButton(onClick = { open = true }, text = stringResource(Res.string.team_access_open), modifier = Modifier.testTag(TeamAdminTags.OPEN_CARD), color = palette.inkMuted)
        return
    }
    PpfFlatBlock {
        Text(stringResource(Res.string.team_access_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        val current = url
        if (current != null) {
            Text(stringResource(Res.string.team_access_on), style = MaterialTheme.typography.bodyMedium, color = palette.success, modifier = Modifier.testTag(TeamAdminTags.STATUS))
            Spacer(Modifier.height(4.dp))
            Text(stringResource(Res.string.team_access_on_explanation), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            Spacer(Modifier.height(12.dp))
            PpfPrimaryButton(
                onClick = { message = if (runCatching { uris.openUri(current) }.isSuccess) null else TeamAccessMessage.NO_BROWSER },
                text = stringResource(Res.string.team_admin_menu),
                icon = Lucide.ExternalLink,
                modifier = Modifier.fillMaxWidth(),
            )
            if (message == TeamAccessMessage.NO_BROWSER) {
                Spacer(Modifier.height(8.dp))
                SelectionContainer { Text(current, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace) }
            }
            Spacer(Modifier.height(8.dp))
            // The moderators read and publish the testimonies here, on their own device (M5).
            TestimonyReviewEntry(session.signer)
            Spacer(Modifier.height(8.dp))
            PpfSecondaryButton(
                onClick = {
                    access.deactivate()
                    message = null
                    code = ""
                    open = false
                },
                text = stringResource(Res.string.team_access_deactivate),
                modifier = Modifier.fillMaxWidth().testTag(TeamAdminTags.DEACTIVATE),
            )
        } else {
            Text(stringResource(Res.string.team_access_intro), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            Spacer(Modifier.height(12.dp))
            Text(stringResource(Res.string.team_access_step_1), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(Res.string.team_access_step_2), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            PpfTextField(
                value = code,
                onValueChange = { typed -> code = typed.take(20) },
                placeholder = stringResource(Res.string.team_access_code_placeholder),
                modifier = Modifier.fillMaxWidth().testTag(TeamAdminTags.CODE),
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
            )
            Spacer(Modifier.height(12.dp))
            PpfPrimaryButton(
                onClick = {
                    val signer = session.signer ?: return@PpfPrimaryButton
                    busy = true
                    message = null
                    scope.launch {
                        message = when (access.activate(signer, code)) {
                            is TeamLinkAnswer.Linked -> null
                            TeamLinkAnswer.NotLinked -> if (code.isBlank()) TeamAccessMessage.NOT_LINKED else TeamAccessMessage.BAD_CODE
                            TeamLinkAnswer.Unreachable -> TeamAccessMessage.UNREACHABLE
                        }
                        busy = false
                    }
                },
                text = stringResource(if (busy) Res.string.team_access_checking else Res.string.team_access_activate),
                enabled = !busy,
                icon = Lucide.ShieldCheck,
                modifier = Modifier.fillMaxWidth().testTag(TeamAdminTags.ACTIVATE),
            )
            Spacer(Modifier.height(8.dp))
            Text(stringResource(Res.string.team_access_privacy), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle)
        }
        message?.let {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(it.text),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.accentInk,
                modifier = Modifier.testTag(TeamAdminTags.STATUS),
            )
        }
    }
}

private enum class TeamAccessMessage(val text: org.jetbrains.compose.resources.StringResource) {
    BAD_CODE(Res.string.team_access_bad_code),
    NO_BROWSER(Res.string.team_access_no_browser),
    NOT_LINKED(Res.string.team_access_not_linked),
    UNREACHABLE(Res.string.team_access_unreachable),
}
