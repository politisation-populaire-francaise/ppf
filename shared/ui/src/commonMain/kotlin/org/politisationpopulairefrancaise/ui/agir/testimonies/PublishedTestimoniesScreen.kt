package org.politisationpopulairefrancaise.ui.agir.testimonies

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.WindowWidthClass
import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.agir.testimonies.PublicTestimony
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.ui.components.BadgeStyle
import org.politisationpopulairefrancaise.ui.components.InfoBox
import org.politisationpopulairefrancaise.ui.components.PageHeader
import org.politisationpopulairefrancaise.ui.components.PpfBadge
import org.politisationpopulairefrancaise.ui.components.PpfCard
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfListRow
import org.politisationpopulairefrancaise.ui.components.PpfSecondaryButton
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.SystemBack
import org.politisationpopulairefrancaise.ui.components.readingWidth
import org.politisationpopulairefrancaise.ui.content.LibraryStatus
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_back
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_back_list
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_call
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_call_unknown
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_count
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_empty
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_fact_date
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_fact_time
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_for_call
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_for_call_empty
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_intro
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_mine
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_open
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_never_public
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_photo_description
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_photo_loading
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_photo_not_loaded
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_photos
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_place
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_published_on
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_refresh
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_reviewed
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_see_call
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_title
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_unavailable
import org.politisationpopulairefrancaise.ui.resources.temoignages_publies_unreachable
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** Test tags of « Témoignages publiés ». */
object PublishedTestimoniesTags {
    const val SCREEN = "temoignages-publies-screen"
    const val BACK = "temoignages-publies-back"
    const val COUNT = "temoignages-publies-count"
    const val EMPTY = "temoignages-publies-empty"
    const val TESTIFY = "temoignages-publies-testify"
    const val ITEM = "temoignages-publies-item-" // followed by the slug
    const val DETAIL = "temoignages-publies-detail"
    const val DETAIL_BACK = "temoignages-publies-detail-back"
    const val DETAIL_TEXT = "temoignages-publies-detail-text"
    const val REVIEWED = "temoignages-publies-reviewed"
    const val PHOTO = "temoignages-publies-photo-" // followed by the index
    const val SEE_CALL = "temoignages-publies-see-call"

    /** The section of the page of a call for witnesses. */
    const val FOR_CALL = "temoignages-publies-for-call"
    const val FOR_CALL_ITEM = "temoignages-publies-for-call-item-" // followed by the slug
    const val FOR_CALL_EMPTY = "temoignages-publies-for-call-empty"
    const val NEVER_PUBLIC = "temoignages-publies-never-public"

    /** The link from « Témoigner ». */
    const val OPEN = "temoignages-publies-open"
}

/**
 * « Témoignages publiés » (AG-07, VO-08): the list of the testimonies the team published, then the
 * page of one. On computers the page opens beside the list; on phones and tablets it takes the
 * screen with its own way back. [onTestify] opens « Témoigner » (the form and « Mes témoignages »).
 * [callTitle] names the call for witnesses a testimony answers when the device knows it, and
 * [onOpenCall] opens it (null: no link).
 */
@Composable
fun PublishedTestimoniesScreen(
    library: PublishedTestimoniesLibrary,
    windowClass: WindowClass,
    onBack: () -> Unit,
    onTestify: () -> Unit,
    modifier: Modifier = Modifier,
    callTitle: (String) -> String? = { null },
    onOpenCall: ((String) -> Unit)? = null,
) {
    LaunchedEffect(library) { library.start() }
    val compact = windowClass.width == WindowWidthClass.COMPACT
    val expanded = windowClass.width == WindowWidthClass.EXPANDED
    val selected = library.selected
    if (selected != null && !expanded) {
        SystemBack(enabled = true) { library.close() }
        Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(if (compact) 16.dp else 24.dp).testTag(PublishedTestimoniesTags.SCREEN)) {
            Column(Modifier.readingWidth()) {
                Detail(library, selected, callTitle, onOpenCall, onClose = library::close)
            }
        }
        return
    }
    Column(modifier.fillMaxSize().padding(if (compact) 16.dp else 24.dp).testTag(PublishedTestimoniesTags.SCREEN)) {
        if (expanded) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(Modifier.weight(2f).verticalScroll(rememberScrollState())) {
                    ListPart(library, onBack, onTestify)
                }
                Column(Modifier.weight(3f).verticalScroll(rememberScrollState())) {
                    if (selected != null) Detail(library, selected, callTitle, onOpenCall, onClose = library::close)
                }
            }
        } else {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Column(Modifier.readingWidth()) { ListPart(library, onBack, onTestify) }
            }
        }
    }
}

@Composable
private fun ListPart(library: PublishedTestimoniesLibrary, onBack: () -> Unit, onTestify: () -> Unit) {
    val palette = PpfTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PpfIconButton(Lucide.ArrowLeft, stringResource(Res.string.temoignages_publies_back), onBack, Modifier.testTag(PublishedTestimoniesTags.BACK), tint = palette.ink)
        PageHeader(stringResource(Res.string.temoignages_publies_title), stringResource(Res.string.temoignages_publies_intro))
        InfoBox(Lucide.ShieldCheck) {
            Text(stringResource(Res.string.temoignages_publies_reviewed), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(Res.string.temoignages_publies_never_public), style = MaterialTheme.typography.bodyMedium)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PpfSecondaryButton(onTestify, stringResource(Res.string.temoignages_publies_mine), Modifier.testTag(PublishedTestimoniesTags.TESTIFY), icon = Lucide.Camera)
        }
        when (library.status) {
            LibraryStatus.Unavailable -> Text(stringResource(Res.string.temoignages_publies_unavailable), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            LibraryStatus.Unreachable -> Text(stringResource(Res.string.temoignages_publies_unreachable), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            else -> Unit
        }
        val list = library.testimonies
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                pluralStringResource(Res.plurals.temoignages_publies_count, list.size, list.size),
                style = MaterialTheme.typography.titleMedium,
                color = palette.ink,
                modifier = Modifier.weight(1f).semantics { heading() }.testTag(PublishedTestimoniesTags.COUNT),
            )
            PpfTextButton(library::refresh, stringResource(Res.string.temoignages_publies_refresh))
        }
        if (list.isEmpty()) {
            Text(stringResource(Res.string.temoignages_publies_empty), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted, modifier = Modifier.testTag(PublishedTestimoniesTags.EMPTY))
        }
        for (testimony in list) {
            Item(library, testimony, selected = library.selected?.address == testimony.address)
        }
    }
}

@Composable
private fun Item(library: PublishedTestimoniesLibrary, testimony: PublicTestimony, selected: Boolean) {
    val palette = PpfTheme.palette
    PpfCard(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(PublishedTestimoniesTags.ITEM + testimony.slug), onClick = { library.open(testimony) }, selected = selected) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val first = testimony.photos.firstOrNull()?.let { library.photo(it.sha256) }
            if (first != null) {
                // The title says what the card is; the small photo adds nothing for a screen reader.
                Image(first, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(56.dp).clip(MaterialTheme.shapes.small))
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(testimony.title, style = MaterialTheme.typography.titleSmall, color = palette.ink)
                summary(testimony).takeIf { it.isNotEmpty() }?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                }
                if (testimony.photos.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Lucide.Camera, contentDescription = null, tint = palette.inkSubtle, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(pluralStringResource(Res.plurals.temoignages_publies_photos, testimony.photos.size, testimony.photos.size), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle)
                    }
                }
            }
        }
    }
}

/** « 12 novembre 2026, Lyon »: the date of the facts, then the place, without a dash. */
private fun summary(testimony: PublicTestimony): String = listOfNotNull(
    testimony.factDate?.let(::frenchDate),
    testimony.factTime,
    testimony.place,
).joinToString(", ")

private fun frenchDate(iso: String): String = CivilDate.parseIso(iso)?.toFrench() ?: iso

@Composable
private fun Detail(
    library: PublishedTestimoniesLibrary,
    testimony: PublicTestimony,
    callTitle: (String) -> String?,
    onOpenCall: ((String) -> Unit)?,
    onClose: () -> Unit,
) {
    val palette = PpfTheme.palette
    LaunchedEffect(testimony.address) { library.loadPhotos(testimony) }
    Column(Modifier.fillMaxWidth().testTag(PublishedTestimoniesTags.DETAIL), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PpfIconButton(Lucide.ArrowLeft, stringResource(Res.string.temoignages_publies_back_list), onClose, Modifier.testTag(PublishedTestimoniesTags.DETAIL_BACK), tint = palette.ink)
        Text(testimony.title, style = MaterialTheme.typography.headlineSmall, color = palette.ink, modifier = Modifier.semantics { heading() })
        if (testimony.title.contains("[EXEMPLE]") || testimony.text.contains("[EXEMPLE]")) {
            PpfBadge("[EXEMPLE]", BadgeStyle.EXAMPLE)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            testimony.factDate?.let { MetaLine(Lucide.Calendar, stringResource(Res.string.temoignages_publies_fact_date, frenchDate(it))) }
            testimony.factTime?.let { MetaLine(Lucide.Clock, stringResource(Res.string.temoignages_publies_fact_time, it)) }
            testimony.place?.let { MetaLine(Lucide.MapPin, stringResource(Res.string.temoignages_publies_place, it)) }
            MetaLine(Lucide.ShieldCheck, stringResource(Res.string.temoignages_publies_published_on, ParisTime.moment(testimony.publishedAt).date.toFrench()))
        }
        SelectionContainer {
            Text(testimony.text, style = MaterialTheme.typography.bodyLarge, color = palette.ink, modifier = Modifier.testTag(PublishedTestimoniesTags.DETAIL_TEXT))
        }
        testimony.photos.forEachIndexed { index, photo ->
            val image = library.photo(photo.sha256)
            val description = stringResource(Res.string.temoignages_publies_photo_description, index + 1, testimony.title)
            if (image != null) {
                Image(
                    image,
                    contentDescription = description,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).testTag(PublishedTestimoniesTags.PHOTO + index),
                )
            } else {
                PpfCard(Modifier.fillMaxWidth().testTag(PublishedTestimoniesTags.PHOTO + index)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Lucide.Camera, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(if (library.canLoadPhotos) Res.string.temoignages_publies_photo_loading else Res.string.temoignages_publies_photo_not_loaded),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted,
                        )
                    }
                }
            }
        }
        InfoBox(Lucide.ShieldCheck, Modifier.testTag(PublishedTestimoniesTags.REVIEWED)) {
            Text(stringResource(Res.string.temoignages_publies_reviewed), style = MaterialTheme.typography.bodyMedium)
        }
        testimony.callAddress?.let { address ->
            val title = callTitle(address)
            if (title != null) {
                Text(stringResource(Res.string.temoignages_publies_call, title), style = MaterialTheme.typography.bodyMedium, color = palette.ink)
                if (onOpenCall != null) {
                    PpfSecondaryButton({ onOpenCall(address) }, stringResource(Res.string.temoignages_publies_see_call), Modifier.testTag(PublishedTestimoniesTags.SEE_CALL), icon = Lucide.Megaphone)
                }
            } else {
                Text(stringResource(Res.string.temoignages_publies_call_unknown), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            }
        }
    }
}

@Composable
private fun MetaLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    val palette = PpfTheme.palette
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = palette.inkSubtle, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
    }
}

/**
 * On the page of a call for witnesses: « Témoignages publiés en réponse (N) » with the testimonies
 * answering it, each opening its page, or « Aucun témoignage publié pour l’instant », and the reminder
 * that the list of the witnesses is never public. Nothing where the testimonies are not plugged in.
 */
@Composable
fun PublishedTestimoniesForCall(callAddress: String, modifier: Modifier = Modifier) {
    val access = LocalPublishedTestimonies.current ?: return
    val library = access.library
    LaunchedEffect(library) { library.start() }
    val palette = PpfTheme.palette
    val answering = library.answering(callAddress)
    Column(modifier.fillMaxWidth().testTag(PublishedTestimoniesTags.FOR_CALL), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(Res.string.temoignages_publies_for_call, answering.size),
            style = MaterialTheme.typography.titleSmall,
            color = palette.ink,
            modifier = Modifier.semantics { heading() },
        )
        if (answering.isEmpty()) {
            Text(stringResource(Res.string.temoignages_publies_for_call_empty), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted, modifier = Modifier.testTag(PublishedTestimoniesTags.FOR_CALL_EMPTY))
        }
        for (testimony in answering) {
            PpfListRow(
                title = testimony.title,
                onClick = { access.open(testimony) },
                modifier = Modifier.testTag(PublishedTestimoniesTags.FOR_CALL_ITEM + testimony.slug),
                icon = Lucide.Eye,
                detail = summary(testimony).takeIf { it.isNotEmpty() },
            )
        }
        Text(stringResource(Res.string.temoignages_publies_never_public), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle, modifier = Modifier.testTag(PublishedTestimoniesTags.NEVER_PUBLIC))
    }
}

/** The link of « Témoigner » to « Témoignages publiés ». */
@Composable
fun PublishedTestimoniesLink(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier) {
        PpfSecondaryButton(onOpen, stringResource(Res.string.temoignages_publies_open), Modifier.testTag(PublishedTestimoniesTags.OPEN), icon = Lucide.Eye)
    }
}
