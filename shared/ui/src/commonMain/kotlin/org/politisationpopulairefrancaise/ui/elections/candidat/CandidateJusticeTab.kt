package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateProfile
import org.politisationpopulairefrancaise.core.elections.candidat.JusticeSection
import org.politisationpopulairefrancaise.ui.components.InfoCard
import org.politisationpopulairefrancaise.ui.components.Inset
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/*
 * The tab « Affaires judiciaires » (owner's decision of 12 November 2026, contract section 10.4), by the method
 * M17 of the cahier fonctionnel: the procedures in course with their exact, dated stage; the final convictions with
 * the sentence pronounced and the one served; the acquittals, dismissals and cases closed without further action.
 * The same three sections, in the same place and order for everyone, each one said empty when it is. The
 * presumption of innocence is recalled at the top. No total, no count, no mark or colour of alert: the stage of a
 * procedure is written in full words, in the ink colours.
 */
internal fun LazyListScope.justiceTab(profile: CandidateProfile, state: CandidateSheetState) {
    item(key = "justice-intro") {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Quiet(stringResource(Res.string.candidat_justice_intro))
            Inset(Modifier.fillMaxWidth()) { Text(stringResource(Res.string.voir_presumption), style = MaterialTheme.typography.bodySmall) }
        }
    }
    JusticeSection.entries.forEach { section ->
        val cases = profile.casesIn(section)
        item(key = "justice-head-${section.id}") {
            Text(
                stringResource(section.title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp).testTag(CandidateTags.section(section.id)).semantics { heading() },
            )
        }
        if (cases.isEmpty()) {
            item(key = "justice-empty-${section.id}") { InfoCard(Modifier.fillMaxWidth()) { Quiet(stringResource(section.empty, profile.today.toFrench())) } }
        }
        items(count = cases.size, key = { "justice-${cases[it].address.identifier}" }) { index ->
            val case = cases[index]
            val key = "justice-${case.address.identifier}"
            InfoCard(Modifier.fillMaxWidth().testTag(CandidateTags.entry(key))) {
                Text(case.date.toFrench(), style = MaterialTheme.typography.labelMedium, color = PpfTheme.palette.inkSubtle)
                Spacer(Modifier.height(2.dp))
                // The sentence pronounced and the one actually served stay in sight, not behind « Détail et sources ».
                FactRow(case, key, state, showSentence = false)
                case.sentence?.let { Text(stringResource(Res.string.voir_sentence, it), style = MaterialTheme.typography.bodyMedium) }
                case.sentenceServed?.let { Text(stringResource(Res.string.voir_sentence_served, it), style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}
