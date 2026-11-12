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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.portrait_credit
import org.politisationpopulairefrancaise.ui.resources.portrait_failed
import org.politisationpopulairefrancaise.ui.resources.portrait_failed_of
import org.politisationpopulairefrancaise.ui.resources.portrait_loading
import org.politisationpopulairefrancaise.ui.resources.portrait_loading_of
import org.politisationpopulairefrancaise.ui.resources.portrait_none
import org.politisationpopulairefrancaise.ui.resources.portrait_none_of
import org.politisationpopulairefrancaise.ui.resources.portrait_photo_of
import org.politisationpopulairefrancaise.ui.resources.portrait_source
import org.politisationpopulairefrancaise.ui.resources.portrait_until_everyone
import org.politisationpopulairefrancaise.ui.resources.portrait_until_everyone_of
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/*
 * The portrait of a public person (owner's decision of 12 November 2026: « pour chaque candidat ajoute une photo
 * publique et libre de droit de lui à la place du rond de couleur avec ses initiales »). A photograph under a free
 * licence, hosted by PPF, with its author, its licence and its source one touch away. The same rule for everyone:
 * without a free photograph, the same neutral silhouette and the words « Pas de photo libre de droits », never
 * coloured initials for some persons only.
 *
 * The component draws; it does not load. The caller gives the decoded image (asked from PPF's own server for every
 * candidate of an election at once, never one alone: the server must not learn whose sheet is read), and says
 * where the photographs stand ([PortraitStatus]) for every person of the sheet at once, never for one alone: while
 * they load, or when they cannot be fetched, nobody is told « Pas de photo libre de droits » wrongly.
 */

/** The rights of a photograph: who made it, under which licence, and the page it comes from. */
data class PortraitCredits(val author: String, val licence: String, val source: String)

/** Where the photograph of a person stands while none is drawn. The caller decides it for a whole sheet (all or none). */
enum class PortraitStatus {
    /** PPF holds no free photograph of this person: the neutral silhouette and « Pas de photo libre de droits ». */
    NONE,

    /**
     * PPF does not hold a free photograph of every person of the sheet, so that none is shown (the same treatment for
     * everyone): the same silhouette for all, with words that are true for each one, whether or not a photograph of
     * this person exists.
     */
    UNTIL_EVERYONE,

    /** The photographs of the sheet are being fetched: a neutral disc without a silhouette, then the photograph. */
    LOADING,

    /** The photographs could not be fetched (no network): the silhouette, and the words say so. */
    FAILED,
}

/**
 * The portrait itself, round, [size] wide: the photograph when [image] is given, otherwise the neutral silhouette,
 * identical for everyone (a plain disc while the photographs load). [name] is the person's name, for the description
 * read by screen readers (« Nom, pas de photo libre de droits »).
 *
 * @param status where the photographs stand while [image] is null.
 * @param described false when the portrait sits in a card read as one whole that already says the name: nothing is
 *   read for it. A [PortraitCreditsLine] beside it stays silent when it repeats the state, so keep this true there.
 */
@Composable
fun Portrait(
    image: ImageBitmap?,
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    status: PortraitStatus = PortraitStatus.NONE,
    described: Boolean = true,
) {
    val palette = PpfTheme.palette
    if (image != null) {
        val words = stringResource(Res.string.portrait_photo_of, name)
        Image(
            bitmap = image,
            contentDescription = if (described) words else null,
            contentScale = ContentScale.Crop,
            modifier = modifier.size(size).clip(CircleShape).border(1.dp, palette.borderStrong, CircleShape),
        )
    } else {
        val words = stringResource(status.namedWords, name)
        Box(
            modifier = modifier.size(size).clip(CircleShape).background(palette.surface2).border(1.dp, palette.borderStrong, CircleShape)
                .then(
                    if (described) {
                        Modifier.semantics {
                            role = Role.Image
                            contentDescription = words
                        }
                    } else {
                        Modifier.clearAndSetSemantics { }
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            // While the photographs load, a plain disc: no silhouette that would look like « no photograph ».
            if (status != PortraitStatus.LOADING) {
                Icon(Lucide.User, contentDescription = null, tint = palette.inkSubtle, modifier = Modifier.size(size * 0.5f))
            }
        }
    }
}

/** The words of the portrait itself, with the name, for screen readers. */
private val PortraitStatus.namedWords: StringResource
    get() = when (this) {
        PortraitStatus.NONE -> Res.string.portrait_none_of
        PortraitStatus.UNTIL_EVERYONE -> Res.string.portrait_until_everyone_of
        PortraitStatus.LOADING -> Res.string.portrait_loading_of
        PortraitStatus.FAILED -> Res.string.portrait_failed_of
    }

/** The visible words of the line beside the portrait. */
private val PortraitStatus.lineWords: StringResource
    get() = when (this) {
        PortraitStatus.NONE -> Res.string.portrait_none
        PortraitStatus.UNTIL_EVERYONE -> Res.string.portrait_until_everyone
        PortraitStatus.LOADING -> Res.string.portrait_loading
        PortraitStatus.FAILED -> Res.string.portrait_failed
    }

/**
 * The line under or beside a portrait: the author and the licence of the photograph with a link to its source
 * ([onOpenSource] opens the page, after the caller's usual warning), or, when [credits] is null, the words of
 * [status] (« Pas de photo libre de droits » by default). Those words are not read by screen readers: the portrait
 * beside already says them, with the name, and they would be heard twice.
 */
@Composable
fun PortraitCreditsLine(
    credits: PortraitCredits?,
    onOpenSource: (String) -> Unit,
    modifier: Modifier = Modifier,
    status: PortraitStatus = PortraitStatus.NONE,
) {
    val palette = PpfTheme.palette
    Column(modifier) {
        if (credits == null) {
            Text(stringResource(status.lineWords), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle, modifier = Modifier.clearAndSetSemantics { })
        } else {
            Text(stringResource(Res.string.portrait_credit, credits.author, credits.licence), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle)
            PpfTextButton(onClick = { onOpenSource(credits.source) }, text = stringResource(Res.string.portrait_source))
        }
    }
}
