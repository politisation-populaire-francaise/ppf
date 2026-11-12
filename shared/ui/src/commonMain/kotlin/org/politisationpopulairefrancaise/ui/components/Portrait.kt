package org.politisationpopulairefrancaise.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.portrait_credit
import org.politisationpopulairefrancaise.ui.resources.portrait_none
import org.politisationpopulairefrancaise.ui.resources.portrait_photo_of
import org.politisationpopulairefrancaise.ui.resources.portrait_source
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/*
 * The portrait of a public person (owner's decision of 12 November 2026: « pour chaque candidat ajoute une photo
 * publique et libre de droit de lui à la place du rond de couleur avec ses initiales »). A photograph under a free
 * licence, hosted by PPF, with its author, its licence and its source one touch away. The same rule for everyone:
 * without a free photograph, the same neutral silhouette and the words « Pas de photo libre de droits », never
 * coloured initials for some persons only.
 *
 * The component draws; it does not load. The caller gives the decoded image (asked from PPF's own server for every
 * candidate of an election at once, never one alone: the server must not learn whose sheet is read).
 */

/** The rights of a photograph: who made it, under which licence, and the page it comes from. */
data class PortraitCredits(val author: String, val licence: String, val source: String)

/**
 * The portrait itself, round, [size] wide: the photograph when [image] is given, otherwise the neutral silhouette,
 * identical for everyone. [name] is the person's name, for the description read by screen readers.
 */
@Composable
fun Portrait(image: ImageBitmap?, name: String, modifier: Modifier = Modifier, size: Dp = 64.dp) {
    val palette = PpfTheme.palette
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = stringResource(Res.string.portrait_photo_of, name),
            contentScale = ContentScale.Crop,
            modifier = modifier.size(size).clip(CircleShape).border(1.dp, palette.borderStrong, CircleShape),
        )
    } else {
        val none = stringResource(Res.string.portrait_none)
        Box(
            modifier = modifier.size(size).clip(CircleShape).background(palette.surface2).border(1.dp, palette.borderStrong, CircleShape)
                .semantics {
                    role = Role.Image
                    contentDescription = none
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Lucide.User, contentDescription = null, tint = palette.inkSubtle, modifier = Modifier.size(size * 0.5f))
        }
    }
}

/**
 * The line under or beside a portrait: the author and the licence of the photograph with a link to its source
 * ([onOpenSource] opens the page, after the caller's usual warning), or « Pas de photo libre de droits » when
 * [credits] is null.
 */
@Composable
fun PortraitCreditsLine(credits: PortraitCredits?, onOpenSource: (String) -> Unit, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    Column(modifier) {
        if (credits == null) {
            Text(stringResource(Res.string.portrait_none), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle)
        } else {
            Text(stringResource(Res.string.portrait_credit, credits.author, credits.licence), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle)
            PpfTextButton(onClick = { onOpenSource(credits.source) }, text = stringResource(Res.string.portrait_source))
        }
    }
}
