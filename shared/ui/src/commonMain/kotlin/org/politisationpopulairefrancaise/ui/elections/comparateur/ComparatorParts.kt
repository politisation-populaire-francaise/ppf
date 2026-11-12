package org.politisationpopulairefrancaise.ui.elections.comparateur

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.comparateur.ComparisonCandidate
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.voir.PoliticalParty
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_no_party
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_no_photo
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_open_party
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.withoutExample

/*
 * The three pieces of the comparator that will come from the common components of the rubric (owner's remarks of
 * 12 November 2026, docs/integration/elections.md, section 10.2). Each has ONE place here, so that the common card
 * and the common portrait of the candidate block replace them without touching the screens.
 */

/**
 * An information card that stands out from the page (« le fond de couleur des card […] doit être un petit peu plus
 * foncé […] car là ça fait trop "blanc sur blanc" ») : a tinted surface and a visible rule, from the tokens of the
 * palette only, in light and in dark. The page of the comparator is drawn on [PpfPalette.surface2]; the cards on
 * [PpfPalette.surface1]. To be replaced by the common card of the rubric.
 */
@Composable
internal fun ComparatorCard(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(PpfTheme.dimens.cardPadding),
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = PpfTheme.palette
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) palette.brandTint else palette.surface1,
        contentColor = palette.ink,
        border = BorderStroke(1.dp, if (selected) palette.brand else palette.borderStrong),
    ) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}

/**
 * The place of the candidate's photo (« pour chaque candidat ajoute une photo publique et libre de droit ») : until
 * the common portrait of the rubric is merged, the same neutral silhouette for everyone, never coloured initials
 * for some only. The photo, when there is one for all, will be drawn here with its author, licence and source.
 */
@Composable
internal fun CandidatePortraitSlot(candidate: ComparisonCandidate, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val palette = PpfTheme.palette
    val words = stringResource(Res.string.elections_cmp_no_photo, candidate.name.withoutExample())
    Box(
        modifier.size(size).clip(CircleShape).background(palette.surface2).border(1.dp, palette.borderStrong, CircleShape).semantics { contentDescription = words },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Lucide.User, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(size * 0.55f))
    }
}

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
    Box(
        modifier
            .heightIn(min = MIN_TARGET)
            .widthIn(min = MIN_TARGET)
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

/** The smallest touch target of the application (docs/integration/elections.md, section 6). */
private val MIN_TARGET: Dp = 48.dp
