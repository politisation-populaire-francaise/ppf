package org.politisationpopulairefrancaise.ui.voir

import org.politisationpopulairefrancaise.ui.components.readingWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.ui.components.PpfTextLink
import org.politisationpopulairefrancaise.ui.elections.reel.RealDeciderSheets
import org.politisationpopulairefrancaise.ui.elections.reel.RealPartyList
import org.politisationpopulairefrancaise.ui.elections.reel.RealPersonList
import org.politisationpopulairefrancaise.ui.elections.reel.RealSheetActions
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.reel_mention
import org.politisationpopulairefrancaise.ui.resources.reel_mention_dated
import org.politisationpopulairefrancaise.ui.resources.reelf_back_to_real
import org.politisationpopulairefrancaise.ui.resources.reelf_demo
import org.politisationpopulairefrancaise.ui.resources.reelf_list_parties
import org.politisationpopulairefrancaise.ui.resources.reelf_list_people
import org.politisationpopulairefrancaise.ui.resources.reelf_list_rule
import org.politisationpopulairefrancaise.ui.resources.reelf_server_only
import org.politisationpopulairefrancaise.ui.resources.reelf_server_only_title
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/*
 * The lists of parties and persons of "Voir" when the device holds the real sheets of the server (D-277, D-278):
 * the real parties and persons, alphabetical, each opening its real sheet; the [EXEMPLE] sheets one link away.
 */

/** Test tags of the real lists of "Voir". */
object RealVoirTags {
    const val PARTIES = "voir-real-parties"
    const val PEOPLE = "voir-real-people"
    const val DEMO = "voir-real-demo"
    const val BACK_TO_REAL = "voir-real-back"
    const val SERVER_ONLY = "voir-real-server-only"
}

/** What a real sheet opened in "Voir" can open: other real sheets, in the stack of "Voir". */
internal fun realActions(state: VoirState) = RealSheetActions(
    openPerson = { state.open(VoirDestination.RealPerson(it)) },
    openParty = { state.open(VoirDestination.RealParty(it)) },
)

@Composable
private fun RealListHead(title: String, real: RealDeciderSheets) {
    ListIntro(title, "")
    val date = real.data.dataDate
    Text(
        date?.let { stringResource(Res.string.reel_mention_dated, it.toFrench()) } ?: stringResource(Res.string.reel_mention),
        style = MaterialTheme.typography.bodySmall,
        color = PpfTheme.palette.inkMuted,
    )
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun RealListFoot(state: VoirState, examples: Boolean) {
    Column(Modifier.readingWidth().padding(top = 16.dp)) {
        Text(stringResource(Res.string.reelf_list_rule), style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted)
        // The application bundles no fictional sheet: the demonstration exists only where examples are read (tests).
        if (examples) PpfTextLink(stringResource(Res.string.reelf_demo), { state.showExampleSheets = true }, Modifier.testTag(RealVoirTags.DEMO))
    }
}

@Composable
internal fun RealPartiesPage(real: RealDeciderSheets, state: VoirState, examples: Boolean = false) {
    Column(Modifier.testTag(RealVoirTags.PARTIES)) {
        RealListHead(stringResource(Res.string.reelf_list_parties), real)
        RealPartyList(real.data, onOpen = { state.open(VoirDestination.RealParty(it)) })
        RealListFoot(state, examples)
    }
}

@Composable
internal fun RealPeoplePage(real: RealDeciderSheets, state: VoirState, examples: Boolean = false) {
    Column(Modifier.testTag(RealVoirTags.PEOPLE)) {
        RealListHead(stringResource(Res.string.reelf_list_people), real)
        RealPersonList(real.data, onOpen = { state.open(VoirDestination.RealPerson(it)) })
        RealListFoot(state, examples)
    }
}

/**
 * Without the sheets of the server and without any example (the application bundles none): said plainly, never an
 * empty list nor fictional persons in their place.
 */
@Composable
internal fun ServerOnlySheets(title: String) {
    Column(Modifier.testTag(RealVoirTags.SERVER_ONLY)) {
        ListIntro(title, "")
        Text(stringResource(Res.string.reelf_server_only_title), style = MaterialTheme.typography.titleMedium, color = PpfTheme.palette.ink)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(Res.string.reelf_server_only), style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.inkMuted)
    }
}

/** Above the [EXEMPLE] lists opened from the real ones: the way back to the real sheets. */
@Composable
internal fun ExamplesHeader(real: RealDeciderSheets?, state: VoirState) {
    if (real == null || !state.showExampleSheets) return
    PpfTextLink(stringResource(Res.string.reelf_back_to_real), { state.showExampleSheets = false }, Modifier.padding(bottom = 8.dp).testTag(RealVoirTags.BACK_TO_REAL))
}
