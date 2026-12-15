package org.politisationpopulairefrancaise.ui.elections.comparateur

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.voir.PoliticalParty
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_no_party
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_open_party
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.withoutExample

/*
 * The pieces of the comparator shared by its screens. The information cards are the common card of the rubric
 * (`InfoCard`, owner's remark of 12 November 2026 on the « blanc sur blanc ») and the photos the common portrait
 * (`Portrait`): the comparator draws neither itself.
 */

/**
 * The name of a party, always a link to its sheet (« Les partis politiques doivent être des liens cliquables »),
 * in the same ink for every party: never a party colour. Without a party on the sheet, the same words for everyone.
 * The link is a target of 48 dp at least, as every touch target of the application.
 */
@Composable
internal fun PartyLink(party: PoliticalParty?, onOpenParty: (ContentAddress) -> Unit, modifier: Modifier = Modifier, tag: String? = null) {
    val palette = PpfTheme.palette
    if (party == null) {
        Text(stringResource(Res.string.elections_cmp_no_party), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = modifier)
        return
    }
    val name = party.name.withoutExample()
    val label = stringResource(Res.string.elections_cmp_open_party, name)
    val target = PpfTheme.dimens.touchTarget
    Box(
        modifier
            .heightIn(min = target)
            .widthIn(min = target)
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(role = Role.Button, onClickLabel = label) { onOpenParty(party.address) }
            .then(if (tag != null) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            name,
            style = MaterialTheme.typography.bodySmall,
            color = palette.brand,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier.padding(vertical = 4.dp),
        )
    }
}
