package org.politisationpopulairefrancaise.ui.content

import org.politisationpopulairefrancaise.ui.components.readingWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.ui.components.SystemBack
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.WindowWidthClass
import org.politisationpopulairefrancaise.core.comprendre.Parcours
import org.politisationpopulairefrancaise.core.comprendre.ParcoursProgress
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.editorial.ContentOrigin
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.ui.comprendre.CapCard
import org.politisationpopulairefrancaise.ui.comprendre.CapDetail
import org.politisationpopulairefrancaise.ui.comprendre.ComprendreFinder
import org.politisationpopulairefrancaise.ui.comprendre.ComprendreLibrary
import org.politisationpopulairefrancaise.ui.comprendre.ComprendreTheme
import org.politisationpopulairefrancaise.ui.comprendre.capOrigin
import org.politisationpopulairefrancaise.ui.comprendre.DecryptageCard
import org.politisationpopulairefrancaise.ui.comprendre.DecryptageDetail
import org.politisationpopulairefrancaise.ui.comprendre.HistoryCard
import org.politisationpopulairefrancaise.ui.comprendre.HistoryDetail
import org.politisationpopulairefrancaise.ui.comprendre.QuiDecideCard
import org.politisationpopulairefrancaise.ui.comprendre.QuiDecideDetail
import org.politisationpopulairefrancaise.ui.comprendre.TeachingSheetDetail
import org.politisationpopulairefrancaise.ui.comprendre.CourseScreen
import org.politisationpopulairefrancaise.ui.comprendre.courseMetaLine
import org.politisationpopulairefrancaise.ui.comprendre.elus.CommuneChooserDialog
import org.politisationpopulairefrancaise.ui.comprendre.elus.MesElusCard
import org.politisationpopulairefrancaise.ui.comprendre.elus.MesElusPage
import org.politisationpopulairefrancaise.ui.comprendre.displayTitle
import org.politisationpopulairefrancaise.ui.comprendre.progressLine
import org.politisationpopulairefrancaise.ui.components.BadgeStyle
import org.politisationpopulairefrancaise.ui.components.ExampleBadge
import org.politisationpopulairefrancaise.ui.components.PageHeader
import org.politisationpopulairefrancaise.ui.components.PpfBadge
import org.politisationpopulairefrancaise.ui.components.PpfCard
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfSelectableChip
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.PpfTextField
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.comprendre_cancel
import org.politisationpopulairefrancaise.ui.resources.comprendre_clear_confirm
import org.politisationpopulairefrancaise.ui.resources.comprendre_clear_progress
import org.politisationpopulairefrancaise.ui.resources.comprendre_clear_text
import org.politisationpopulairefrancaise.ui.resources.comprendre_clear_title
import org.politisationpopulairefrancaise.ui.resources.comprendre_course_kind
import org.politisationpopulairefrancaise.ui.resources.comprendre_courses_intro
import org.politisationpopulairefrancaise.ui.resources.comprendre_courses_none
import org.politisationpopulairefrancaise.ui.resources.comprendre_courses_title
import org.politisationpopulairefrancaise.ui.resources.comprendre_discover_day
import org.politisationpopulairefrancaise.ui.resources.comprendre_discover_resume
import org.politisationpopulairefrancaise.ui.resources.comprendre_discover_start
import org.politisationpopulairefrancaise.ui.resources.comprendre_discover_text
import org.politisationpopulairefrancaise.ui.resources.comprendre_discover_title
import org.politisationpopulairefrancaise.ui.resources.comprendre_checks_intro
import org.politisationpopulairefrancaise.ui.resources.comprendre_decryptages_title
import org.politisationpopulairefrancaise.ui.resources.comprendre_history_intro
import org.politisationpopulairefrancaise.ui.resources.comprendre_history_title
import org.politisationpopulairefrancaise.ui.resources.comprendre_kind_history
import org.politisationpopulairefrancaise.ui.resources.comprendre_kind_teaching
import org.politisationpopulairefrancaise.ui.resources.comprendre_kind_cap
import org.politisationpopulairefrancaise.ui.resources.comprendre_cap_title
import org.politisationpopulairefrancaise.ui.resources.comprendre_search_placeholder
import org.politisationpopulairefrancaise.ui.resources.comprendre_want_title
import org.politisationpopulairefrancaise.ui.resources.comprendre_theme_all
import org.politisationpopulairefrancaise.ui.resources.comprendre_theme_droits
import org.politisationpopulairefrancaise.ui.resources.comprendre_theme_institutions
import org.politisationpopulairefrancaise.ui.resources.comprendre_theme_argent_public
import org.politisationpopulairefrancaise.ui.resources.comprendre_theme_travail
import org.politisationpopulairefrancaise.ui.resources.comprendre_theme_vie_chere
import org.politisationpopulairefrancaise.ui.resources.comprendre_theme_medias
import org.politisationpopulairefrancaise.ui.resources.comprendre_theme_s_organiser
import org.politisationpopulairefrancaise.ui.resources.comprendre_theme_histoire
import org.politisationpopulairefrancaise.ui.resources.comprendre_results_count
import org.politisationpopulairefrancaise.ui.resources.comprendre_results_none
import org.politisationpopulairefrancaise.ui.resources.comprendre_results_clear
import org.politisationpopulairefrancaise.ui.resources.comprendre_resume_step
import org.politisationpopulairefrancaise.ui.resources.comprendre_resume_title
import org.politisationpopulairefrancaise.ui.resources.comprendre_resume_action
import org.politisationpopulairefrancaise.ui.resources.comprendre_section_count
import org.politisationpopulairefrancaise.ui.resources.comprendre_reading_time
import org.politisationpopulairefrancaise.ui.resources.comprendre_cap_intro
import org.politisationpopulairefrancaise.ui.resources.comprendre_kind_who
import org.politisationpopulairefrancaise.ui.resources.comprendre_who_intro
import org.politisationpopulairefrancaise.ui.resources.comprendre_who_title
import org.politisationpopulairefrancaise.ui.resources.comprendre_dossiers_title
import org.politisationpopulairefrancaise.ui.resources.comprendre_private_note
import org.politisationpopulairefrancaise.ui.resources.comprendre_rights_intro
import org.politisationpopulairefrancaise.ui.resources.comprendre_rights_title
import org.politisationpopulairefrancaise.ui.resources.appels_title
import org.politisationpopulairefrancaise.ui.resources.content_back
import org.politisationpopulairefrancaise.ui.resources.content_none
import org.politisationpopulairefrancaise.ui.resources.content_origin_ai
import org.politisationpopulairefrancaise.ui.resources.content_origin_human
import org.politisationpopulairefrancaise.ui.resources.content_refresh
import org.politisationpopulairefrancaise.ui.resources.content_status_loading
import org.politisationpopulairefrancaise.ui.resources.content_status_offline
import org.politisationpopulairefrancaise.ui.resources.content_status_synced
import org.politisationpopulairefrancaise.ui.resources.content_status_unavailable
import org.politisationpopulairefrancaise.ui.resources.content_status_unreachable
import org.politisationpopulairefrancaise.ui.resources.content_topics
import org.politisationpopulairefrancaise.ui.resources.content_type_article
import org.politisationpopulairefrancaise.ui.resources.content_type_decryptage
import org.politisationpopulairefrancaise.ui.resources.content_type_dossier
import org.politisationpopulairefrancaise.ui.resources.content_type_fiche
import org.politisationpopulairefrancaise.ui.resources.content_updated
import org.politisationpopulairefrancaise.ui.resources.desc_comprendre
import org.politisationpopulairefrancaise.ui.resources.glossaire_home_intro
import org.politisationpopulairefrancaise.ui.resources.glossaire_home_open
import org.politisationpopulairefrancaise.ui.resources.glossaire_kind
import org.politisationpopulairefrancaise.ui.glossaire.GlossaryScreen
import org.politisationpopulairefrancaise.ui.glossaire.LocalGlossary
import org.jetbrains.compose.resources.pluralStringResource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import org.politisationpopulairefrancaise.ui.resources.organisations_content_type
import org.politisationpopulairefrancaise.ui.resources.space_comprendre
import org.politisationpopulairefrancaise.ui.resources.space_revendications
import org.politisationpopulairefrancaise.ui.resources.space_voir
import org.politisationpopulairefrancaise.ui.resources.temoignages_content_type
import org.politisationpopulairefrancaise.ui.resources.suites_content_type
import org.politisationpopulairefrancaise.ui.resources.space_decider
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import org.politisationpopulairefrancaise.ui.resources.comprendre_sources
import org.politisationpopulairefrancaise.ui.resources.informer_fiche_outline
import org.politisationpopulairefrancaise.ui.resources.informer_fiche_read_all
import org.politisationpopulairefrancaise.ui.resources.informer_fiche_read_less
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import org.politisationpopulairefrancaise.ui.components.PpfBackLink
import org.politisationpopulairefrancaise.ui.components.PpfListRow
import org.politisationpopulairefrancaise.ui.components.PpfMeaning
import org.politisationpopulairefrancaise.ui.components.PpfRichRow
import org.politisationpopulairefrancaise.ui.components.PpfSectionHeader
import org.politisationpopulairefrancaise.ui.components.PpfTintBlock
import org.politisationpopulairefrancaise.ui.resources.informer_all_rubrics
import org.politisationpopulairefrancaise.ui.resources.informer_contents_count
import org.politisationpopulairefrancaise.ui.resources.informer_courses_count
import org.politisationpopulairefrancaise.ui.resources.informer_courses_progress

/** A section of the home of "Comprendre" that the menu can open directly (D-240). */
enum class ComprendreSection { CAP, COURSES, WHO, ELUS, RIGHTS, CHECKS, HISTORY, GLOSSARY }

object ContentTags {
    const val GUIDE_CARD = "article-" // followed by the slug
    const val GUIDE_LIST = "guide-list"
    const val GUIDE_DETAIL = "guide-detail"
    const val BACK = "guide-back"
    const val REFRESH = "content-refresh"
    const val STATUS = "content-status"

    /** In a guide: its « En bref » box, its outline, « Tout lire » and its sources. */
    const val SUMMARY = "guide-summary"
    const val OUTLINE = "guide-outline"
    const val READ_ALL = "guide-read-all"
    const val SOURCES = "guide-sources"
}

object ComprendreTags {
    const val HOME = "comprendre-home"
    const val COURSE_LIST = "course-list"
    const val COURSE_CARD = "course-" // followed by the slug
    const val CLEAR_PROGRESS = "comprendre-clear-progress"
    const val CLEAR_CONFIRM = "comprendre-clear-confirm"
    const val CLEAR_CANCEL = "comprendre-clear-cancel"
    const val WHO_LIST = "who-decides-list"
    const val CHECK_LIST = "decryptage-list"
    const val HISTORY_LIST = "history-list"
    const val CAP_LIST = "cap-list"
    const val GLOSSARY = "comprendre-glossary"
    const val GLOSSARY_OPEN = "comprendre-glossary-open"
    const val DISCOVER = "comprendre-discover"
    const val SEARCH = "comprendre-search"
    const val THEMES = "comprendre-themes"
    const val THEME = "comprendre-theme-" // followed by the key of the theme, or "tout"
    const val RESULTS = "comprendre-results"
    const val RESUME = "comprendre-resume"
    const val DOSSIER_LIST = "dossier-list"

    /** A rubric row of the home: followed by the name of the section in lower case (« courses », « rights », « dossiers »). */
    const val RUBRIC = "comprendre-rubric-"
    const val RUBRIC_BACK = "comprendre-rubric-back"

    /** A card of the home: followed by the slug of the content. */
    const val CARD = "comprendre-card-"
}

/**
 * "Comprendre" (vision, pillar 2; cahier fonctionnel, M6 and M13.1): the courses "Comprendre en
 * 5 minutes" with their quizzes, the practical guides readable offline, then the dossiers and the
 * fact-checks when there are some. One pane on phones and tablets (the home, then the content with
 * a back button), two panes side by side on wide windows (the home stays on the left).
 */
@Composable
fun ComprendreScreen(
    library: ContentLibrary,
    comprendre: ComprendreLibrary,
    windowClass: WindowClass,
    modifier: Modifier = Modifier,
    onNavigate: (Space) -> Unit = {},
    requestedSection: ComprendreSection? = null,
    onSectionHandled: () -> Unit = {},
) {
    // The bundled contents are imported by the library: read the courses once it is done, and after each synchronization.
    LaunchedEffect(library.status) { comprendre.reload() }

    val twoPanes = windowClass.width == WindowWidthClass.EXPANDED
    val compact = windowClass.width == WindowWidthClass.COMPACT
    val course = comprendre.openCourse
    val article = comprendre.openArticle
    val guide = library.selected
    val elus = comprendre.elus
    val elusOpen = elus?.pageOpen == true
    val glossary = LocalGlossary.current
    val actions = HomeActions(
        openGuide = { comprendre.close(); comprendre.closeArticle(); elus?.closePage(); library.open(it) },
        openCourse = { library.close(); elus?.closePage(); comprendre.open(it) },
        openArticle = { library.close(); elus?.closePage(); comprendre.openArticle(it) },
        openElus = { library.close(); comprendre.close(); comprendre.closeArticle(); elus?.openPage() },
        openGlossary = { comprendre.close(); comprendre.closeArticle(); library.close(); elus?.closePage(); glossary?.browse() },
    )
    // A section asked by the menu (D-240): the glossary and « Mes élus » open their page, the others close
    // what is open and scroll the home to their heading.
    var sectionToScroll by remember { mutableStateOf<ComprendreSection?>(null) }
    // Where the reader is on the home (search, theme, rubric): kept while a content is open, so that « back » returns there.
    val homeState = rememberSaveable(saver = ComprendreHomeState.Saver) { ComprendreHomeState() }
    LaunchedEffect(requestedSection) {
        val section = requestedSection ?: return@LaunchedEffect
        when (section) {
            ComprendreSection.GLOSSARY -> actions.openGlossary()
            ComprendreSection.ELUS -> actions.openElus()
            else -> {
                comprendre.close(); comprendre.closeArticle(); library.close(); elus?.closePage(); glossary?.stopBrowsing()
                sectionToScroll = section
            }
        }
        onSectionHandled()
    }
    // A content linked to an entry of the glossary (« Pour aller plus loin »): opened once it is read.
    val pending = glossary?.pendingContent
    LaunchedEffect(pending, comprendre.courses, comprendre.decryptages, comprendre.stories, comprendre.sheets, comprendre.dossiers, library.guides) {
        if (pending == null) return@LaunchedEffect
        val course = comprendre.courses.firstOrNull { it.address == pending }
        val linked = (comprendre.decryptages.map { it.article } + comprendre.stories.map { it.article } + comprendre.sheets.map { it.article } + comprendre.dossiers)
            .firstOrNull { it.address.toString() == pending }
        val fiche = library.guides.firstOrNull { it.address.toString() == pending }
        when {
            course != null -> actions.openCourse(course)
            linked != null -> actions.openArticle(linked)
            fiche != null -> actions.openGuide(fiche)
            else -> return@LaunchedEffect
        }
        glossary.pendingDone()
    }
    // A content that could not be found is forgotten when the reader leaves the space.
    DisposableEffect(glossary) { onDispose { glossary?.pendingDone() } }
    val hasDetail = course != null || article != null || guide != null || elusOpen
    // The system's back closes the open course, article, page « Mes élus » or guide first.
    SystemBack(enabled = hasDetail) {
        when {
            course != null -> comprendre.close()
            article != null -> comprendre.closeArticle()
            elus != null && elusOpen -> elus.closePage()
            else -> library.close()
        }
    }

    @Composable
    fun Detail(onBack: Boolean, detailModifier: Modifier) {
        when {
            course != null -> CourseScreen(comprendre, course, onBack = if (onBack) comprendre::close else null, onNavigate = onNavigate, compact = compact, modifier = detailModifier)
            article != null -> ArticleDetail(comprendre, article, onBack = if (onBack) comprendre::closeArticle else null, onNavigate = onNavigate, compact = compact, modifier = detailModifier, onOpenElus = actions.openElus)
            elus != null && elusOpen -> MesElusPage(elus, onBack = if (onBack) elus::closePage else null, compact = compact, modifier = detailModifier)
            guide != null -> GuideDetail(guide, onBack = if (onBack) library::close else null, compact = compact, modifier = detailModifier)
        }
    }

    // The panes carry their own test tags, so the host's modifier stays on this container.
    Box(modifier.fillMaxSize().background(PpfTheme.palette.surface0)) {
        when {
            // The full glossary takes the whole space, with its own list and detail (D-048).
            glossary != null && glossary.browsing -> GlossaryScreen(glossary, windowClass, onBack = glossary::stopBrowsing, modifier = Modifier.fillMaxSize())
            twoPanes -> Row(Modifier.fillMaxSize()) {
                ComprendreHome(library, comprendre, actions, Modifier.width(400.dp).fillMaxSize(), compact = false, withHeader = false, home = homeState, scrollTo = sectionToScroll, onScrolled = { sectionToScroll = null })
                VerticalDivider(color = PpfTheme.palette.border)
                if (hasDetail) {
                    Detail(onBack = false, detailModifier = Modifier.fillMaxSize())
                } else {
                    Column(Modifier.fillMaxSize().padding(24.dp)) {
                        PageHeader(stringResource(Res.string.space_comprendre), stringResource(Res.string.desc_comprendre))
                    }
                }
            }
            hasDetail -> Detail(onBack = true, detailModifier = Modifier.fillMaxSize())
            else -> ComprendreHome(library, comprendre, actions, Modifier.fillMaxSize(), compact = compact, withHeader = true, home = homeState, scrollTo = sectionToScroll, onScrolled = { sectionToScroll = null })
        }
    }
    // The choice of the commune opens over the sheet or the page it was asked from.
    elus?.let { CommuneChooserDialog(it) }
}

/** Where the reader is on the home of "Comprendre": the words searched, the theme chosen, the rubric open. */
private class ComprendreHomeState(query: String = "", themeKey: String? = null, rubric: String? = null) {
    val query = mutableStateOf(query)
    val themeKey = mutableStateOf(themeKey)
    val rubric = mutableStateOf(rubric)

    companion object {
        val Saver = androidx.compose.runtime.saveable.listSaver<ComprendreHomeState, String>(
            save = { listOf(it.query.value, it.themeKey.value.orEmpty(), it.rubric.value.orEmpty()) },
            restore = { ComprendreHomeState(it[0], it[1].ifEmpty { null }, it[2].ifEmpty { null }) },
        )
    }
}

private class HomeActions(
    val openGuide: (Article) -> Unit,
    val openCourse: (Parcours) -> Unit,
    val openArticle: (Article) -> Unit,
    val openElus: () -> Unit,
    val openGlossary: () -> Unit,
)

/** The rubrics of the home that open a list: the sections of the menu and the dossiers. */
private const val RUBRIC_DOSSIERS = "DOSSIERS"

/**
 * The home of "Comprendre" in three blocks (decision of the owner, 15 December 2026, D-245): the
 * search, the course to resume, then the ways in as simple rows (the themes « Je veux comprendre… »
 * and all the rubrics). A theme or a search shows its results as rows; a rubric opens its list with
 * a way back. Nothing is sent: the search, the theme and the progress stay on the device.
 */
@Composable
private fun ComprendreHome(
    library: ContentLibrary,
    comprendre: ComprendreLibrary,
    actions: HomeActions,
    modifier: Modifier,
    compact: Boolean,
    withHeader: Boolean,
    home: ComprendreHomeState,
    scrollTo: ComprendreSection? = null,
    onScrolled: () -> Unit = {},
) {
    val palette = PpfTheme.palette
    var confirmClear by remember { mutableStateOf(false) }
    var query by home.query
    var themeKey by home.themeKey
    var rubric by home.rubric
    val theme = ComprendreTheme.entries.firstOrNull { it.key == themeKey }
    val filtering = query.isNotBlank() || theme != null
    fun shown(article: Article) = ComprendreFinder.matches(article, theme, query)
    val capTexts = comprendre.capTexts.filter { shown(it.article) }
    val courses = comprendre.courses.filter { shown(it.article) }
    val sheets = comprendre.sheets.filter { shown(it.article) }
    val checks = comprendre.decryptages.filter { shown(it.article) }
    val guides = library.guides.filter { shown(it) }
    val stories = comprendre.stories.filter { shown(it.article) }
    val dossiers = comprendre.dossiers.filter { shown(it) }
    val found = capTexts.size + courses.size + sheets.size + checks.size + guides.size + stories.size + dossiers.size
    val scroll = rememberScrollState()
    val homeScope = rememberCoroutineScope()
    // A sub-rubric asked by the menu (D-240) opens its list; the search and the theme are cleared first.
    LaunchedEffect(scrollTo) {
        val target = scrollTo ?: return@LaunchedEffect
        query = ""
        themeKey = null
        rubric = target.name
        scroll.scrollTo(0)
        onScrolled()
    }
    val openRubric = rubric.takeIf { !filtering }
    SystemBack(enabled = openRubric != null) { rubric = null }

    @Composable
    fun Contents(key: String, titled: Boolean) {
        @Composable
        fun <T> Listed(title: String, items: List<T>, tag: String, empty: String? = null, row: @Composable (T, Boolean) -> Unit) {
            if (items.isEmpty() && (titled || empty == null)) return
            Column(Modifier.fillMaxWidth().testTag(tag)) {
                if (titled) PpfSectionHeader(title, Modifier.heightIn(min = 48.dp))
                if (items.isEmpty() && empty != null) Text(empty, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                items.forEachIndexed { index, item -> row(item, index < items.lastIndex) }
            }
        }
        when (key) {
            ComprendreSection.CAP.name -> Listed(stringResource(Res.string.comprendre_cap_title), capTexts, ComprendreTags.CAP_LIST) { text, _ ->
                CapCard(text, onOpen = { actions.openArticle(text.article) }, selected = comprendre.openArticle?.address == text.article.address, modifier = Modifier.testTag(ComprendreTags.CARD + text.article.slug))
            }
            ComprendreSection.COURSES.name -> Listed(
                stringResource(Res.string.comprendre_courses_title),
                courses,
                ComprendreTags.COURSE_LIST,
                empty = stringResource(Res.string.comprendre_courses_none).takeIf { library.status != LibraryStatus.Loading },
            ) { course, _ ->
                CourseCard(course, comprendre, onOpen = { actions.openCourse(course) }, selected = comprendre.openCourse?.address == course.address)
            }
            ComprendreSection.WHO.name -> Listed(stringResource(Res.string.comprendre_who_title), sheets, ComprendreTags.WHO_LIST) { sheet, _ ->
                QuiDecideCard(sheet, onOpen = { actions.openArticle(sheet.article) }, selected = comprendre.openArticle?.address == sheet.article.address, modifier = Modifier.testTag(ComprendreTags.CARD + sheet.article.slug))
            }
            ComprendreSection.CHECKS.name -> Listed(stringResource(Res.string.comprendre_decryptages_title), checks, ComprendreTags.CHECK_LIST) { check, _ ->
                DecryptageCard(check, onOpen = { actions.openArticle(check.article) }, selected = comprendre.openArticle?.address == check.article.address, modifier = Modifier.testTag(ComprendreTags.CARD + check.article.slug))
            }
            ComprendreSection.RIGHTS.name -> Listed(
                stringResource(Res.string.comprendre_rights_title),
                guides,
                ContentTags.GUIDE_LIST,
                empty = stringResource(Res.string.content_none).takeIf { library.status != LibraryStatus.Loading },
            ) { guide, _ ->
                GuideCard(guide, onOpen = { actions.openGuide(guide) }, selected = library.selected?.address == guide.address)
            }
            ComprendreSection.HISTORY.name -> Listed(stringResource(Res.string.comprendre_history_title), stories, ComprendreTags.HISTORY_LIST) { story, _ ->
                HistoryCard(story, onOpen = { actions.openArticle(story.article) }, selected = comprendre.openArticle?.address == story.article.address, modifier = Modifier.testTag(ComprendreTags.CARD + story.article.slug))
            }
            RUBRIC_DOSSIERS -> Listed(stringResource(Res.string.comprendre_dossiers_title), dossiers, ComprendreTags.DOSSIER_LIST) { dossier, _ ->
                GuideCard(dossier, onOpen = { actions.openArticle(dossier) }, selected = comprendre.openArticle?.address == dossier.address)
            }
        }
    }
    val listKeys = listOf(ComprendreSection.CAP.name, ComprendreSection.COURSES.name, ComprendreSection.WHO.name, ComprendreSection.CHECKS.name, ComprendreSection.RIGHTS.name, ComprendreSection.HISTORY.name, RUBRIC_DOSSIERS)

    Column(modifier.background(palette.surface0).verticalScroll(scroll).padding(if (compact) 16.dp else 24.dp).testTag(ComprendreTags.HOME)) {
        Column(Modifier.readingWidth()) {
            if (openRubric != null) {
                // One rubric: its title, its contents as rows, and the way back to the home.
                PpfBackLink(stringResource(Res.string.space_comprendre), { rubric = null }, Modifier.testTag(ComprendreTags.RUBRIC_BACK))
                Text(rubricTitle(openRubric), style = MaterialTheme.typography.headlineSmall, color = palette.ink, modifier = Modifier.padding(vertical = 8.dp).semantics { heading() })
                Contents(openRubric, titled = false)
                if (openRubric == ComprendreSection.WHO.name) {
                    comprendre.elus?.let { elus -> MesElusCard(elus, onOpen = actions.openElus, selected = elus.pageOpen) }
                }
                return@Column
            }

            // Block 1: the search.
            PpfTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(Res.string.comprendre_search_placeholder),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag(ComprendreTags.SEARCH),
            )
            Spacer(Modifier.height(16.dp))

            if (filtering) {
                Column(Modifier.fillMaxWidth().testTag(ComprendreTags.RESULTS)) {
                    if (theme != null) {
                        Text(themeLabel(theme), style = MaterialTheme.typography.headlineSmall, color = palette.ink, modifier = Modifier.semantics { heading() })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (found == 0) stringResource(Res.string.comprendre_results_none) else stringResource(Res.string.comprendre_results_count, found),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted,
                            modifier = Modifier.weight(1f),
                        )
                        PpfTextButton(onClick = { query = ""; themeKey = null }, text = stringResource(Res.string.comprendre_results_clear), color = palette.brand, modifier = Modifier.testTag(ComprendreTags.THEME + "tout"))
                    }
                }
                listKeys.forEach { Contents(it, titled = true) }
                return@Column
            }

            // Block 2: the course to resume, or the lesson of the day for a newcomer (CO-19).
            val resume = comprendre.courses
                .filter { !it.daily }
                .mapNotNull { course -> comprendre.progressOf(course)?.takeIf { !it.completed }?.let { course to it } }
                .lastOrNull()
            val daily = comprendre.courses.firstOrNull { it.daily && comprendre.progressOf(it)?.completed != true }
            val dailyLesson = daily?.let { it.nextLesson(comprendre.progressOf(it)) }
            val openDaily: () -> Unit = {
                if (daily != null && dailyLesson != null) {
                    actions.openCourse(daily)
                    comprendre.goToLesson(dailyLesson)
                }
            }
            if (resume != null) {
                val (course, progress) = resume
                ResumeBlock(
                    label = stringResource(Res.string.comprendre_resume_title),
                    title = displayTitle(course),
                    detail = stringResource(Res.string.comprendre_resume_step, (progress.furthestStep + 1).coerceAtMost(course.steps.size), course.steps.size),
                    action = stringResource(Res.string.comprendre_resume_action),
                    example = course.article.title.startsWith(FeedPost.EXAMPLE_MARKER),
                    tag = ComprendreTags.RESUME,
                    onOpen = { actions.openCourse(course) },
                )
                Spacer(Modifier.height(20.dp))
            } else if (daily != null && dailyLesson != null) {
                val started = comprendre.progressOf(daily) != null
                ResumeBlock(
                    label = stringResource(Res.string.comprendre_discover_title),
                    title = displayTitle(daily),
                    detail = stringResource(Res.string.comprendre_discover_day, dailyLesson + 1, daily.steps.size),
                    action = if (started) stringResource(Res.string.comprendre_discover_resume, dailyLesson + 1) else stringResource(Res.string.comprendre_discover_start),
                    example = daily.article.title.startsWith(FeedPost.EXAMPLE_MARKER),
                    tag = ComprendreTags.DISCOVER,
                    onOpen = openDaily,
                )
                Spacer(Modifier.height(20.dp))
            }

            // Block 3: the ways in, as simple rows. First by need, then every rubric.
            PpfSectionHeader(stringResource(Res.string.comprendre_want_title), Modifier.heightIn(min = 48.dp))
            Column(Modifier.fillMaxWidth().testTag(ComprendreTags.THEMES)) {
                val everything = comprendre.capTexts.map { it.article } + comprendre.courses.map { it.article } + comprendre.sheets.map { it.article } +
                    comprendre.decryptages.map { it.article } + library.guides + comprendre.stories.map { it.article } + comprendre.dossiers
                ComprendreTheme.entries.forEachIndexed { index, entry ->
                    val count = everything.count { ComprendreFinder.isInTheme(it, entry) }
                    PpfListRow(
                        title = themeLabel(entry),
                        detail = pluralStringResource(Res.plurals.informer_contents_count, count, count),
                        onClick = { themeKey = entry.key },
                        divider = index < ComprendreTheme.entries.lastIndex,
                        modifier = Modifier.testTag(ComprendreTags.THEME + entry.key),
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            PpfSectionHeader(stringResource(Res.string.informer_all_rubrics), Modifier.heightIn(min = 48.dp))
            if (resume != null && daily != null && dailyLesson != null) {
                PpfRichRow(
                    title = displayTitle(daily),
                    onClick = openDaily,
                    detail = stringResource(Res.string.comprendre_discover_day, dailyLesson + 1, daily.steps.size) + " · " + stringResource(Res.string.comprendre_discover_resume, dailyLesson + 1),
                    icon = Lucide.Lightbulb,
                    example = daily.article.title.startsWith(FeedPost.EXAMPLE_MARKER),
                    modifier = Modifier.testTag(ComprendreTags.DISCOVER),
                )
            }
            @Composable
            fun RubricRow(key: String, icon: androidx.compose.ui.graphics.vector.ImageVector, count: Int, detail: String? = null) {
                if (count == 0 && key != ComprendreSection.COURSES.name && key != ComprendreSection.RIGHTS.name) return
                PpfListRow(
                    title = rubricTitle(key),
                    detail = detail ?: pluralStringResource(Res.plurals.informer_contents_count, count, count),
                    onClick = {
                        rubric = key
                        homeScope.launch { scroll.scrollTo(0) }
                    },
                    icon = icon,
                    modifier = Modifier.testTag(ComprendreTags.RUBRIC + key.lowercase()),
                )
            }
            RubricRow(ComprendreSection.CAP.name, Lucide.Flag, comprendre.capTexts.size)
            val inProgress = comprendre.courses.count { comprendre.progressOf(it)?.completed == false }
            val finished = comprendre.courses.count { comprendre.progressOf(it)?.completed == true }
            RubricRow(
                ComprendreSection.COURSES.name,
                Lucide.Lightbulb,
                comprendre.courses.size,
                detail = pluralStringResource(Res.plurals.informer_courses_count, comprendre.courses.size, comprendre.courses.size) +
                    if (inProgress + finished > 0) " · " + stringResource(Res.string.informer_courses_progress, inProgress, finished) else "",
            )
            RubricRow(ComprendreSection.WHO.name, Lucide.Landmark, comprendre.sheets.size)
            comprendre.elus?.let { elus -> MesElusCard(elus, onOpen = actions.openElus, selected = elus.pageOpen) }
            RubricRow(ComprendreSection.RIGHTS.name, Lucide.ShieldCheck, library.guides.size)
            RubricRow(ComprendreSection.CHECKS.name, Lucide.CircleCheck, comprendre.decryptages.size)
            RubricRow(ComprendreSection.HISTORY.name, Lucide.ScrollText, comprendre.stories.size)
            RubricRow(RUBRIC_DOSSIERS, Lucide.Newspaper, comprendre.dossiers.size)
            GlossaryRow(actions.openGlossary)

            // Quiet foot of the page: where the contents come from, what stays on the device.
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { StatusLine(library.status) }
                if (library.status != LibraryStatus.Offline && library.status != LibraryStatus.Unavailable) {
                    PpfIconButton(Lucide.RefreshCw, stringResource(Res.string.content_refresh), library::refresh, Modifier.testTag(ContentTags.REFRESH), tint = palette.inkMuted)
                }
            }
            Text(stringResource(Res.string.comprendre_private_note), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle)
            if (comprendre.progress.isNotEmpty()) {
                PpfTextButton(
                    onClick = { confirmClear = true },
                    text = stringResource(Res.string.comprendre_clear_progress),
                    color = palette.accentStrong,
                    modifier = Modifier.testTag(ComprendreTags.CLEAR_PROGRESS),
                )
            }
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = palette.surface2,
            titleContentColor = palette.ink,
            textContentColor = palette.inkMuted,
            shape = MaterialTheme.shapes.medium,
            icon = { Icon(Lucide.TriangleExclamationPoint, contentDescription = null, tint = palette.warning) },
            title = { Text(stringResource(Res.string.comprendre_clear_title), style = MaterialTheme.typography.titleMedium) },
            text = { Text(stringResource(Res.string.comprendre_clear_text), style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; comprendre.clearProgress() }, modifier = Modifier.testTag(ComprendreTags.CLEAR_CONFIRM)) {
                    Text(stringResource(Res.string.comprendre_clear_confirm), color = palette.accentStrong)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }, modifier = Modifier.testTag(ComprendreTags.CLEAR_CANCEL)) {
                    Text(stringResource(Res.string.comprendre_cancel), color = palette.inkMuted)
                }
            },
        )
    }
}

@Composable
private fun rubricTitle(key: String): String = stringResource(
    when (key) {
        ComprendreSection.CAP.name -> Res.string.comprendre_cap_title
        ComprendreSection.COURSES.name -> Res.string.comprendre_courses_title
        ComprendreSection.WHO.name -> Res.string.comprendre_who_title
        ComprendreSection.CHECKS.name -> Res.string.comprendre_decryptages_title
        ComprendreSection.RIGHTS.name -> Res.string.comprendre_rights_title
        ComprendreSection.HISTORY.name -> Res.string.comprendre_history_title
        else -> Res.string.comprendre_dossiers_title
    },
)

/**
 * The blue block of the home: the course to resume, or the lesson of the day (« Je découvre », CO-19:
 * a suggestion only, nothing counts days, nothing is locked, the progress stays on the device).
 */
@Composable
private fun ResumeBlock(label: String, title: String, detail: String, action: String, example: Boolean, tag: String, onOpen: () -> Unit) {
    val palette = PpfTheme.palette
    PpfTintBlock(Modifier.testTag(tag), meaning = PpfMeaning.POLITICS, onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = palette.brand, modifier = Modifier.weight(1f).semantics { heading() })
            if (example) ExampleBadge()
        }
        Spacer(Modifier.height(4.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = palette.ink)
        Spacer(Modifier.height(2.dp))
        Text(detail, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(action, style = MaterialTheme.typography.titleSmall, color = palette.brand)
            Spacer(Modifier.width(4.dp))
            Icon(Lucide.ChevronRight, contentDescription = null, tint = palette.brand, modifier = Modifier.size(18.dp))
        }
    }
}

/** The row « Glossaire » of the home (D-048), shown once the device holds entries. */
@Composable
private fun GlossaryRow(onOpen: () -> Unit) {
    val glossary = LocalGlossary.current ?: return
    val count = glossary.index.size
    if (count == 0) return
    Column(Modifier.fillMaxWidth().testTag(ComprendreTags.GLOSSARY)) {
        PpfListRow(
            title = stringResource(Res.string.glossaire_kind),
            detail = pluralStringResource(Res.plurals.glossaire_home_open, count, count),
            onClick = onOpen,
            icon = Lucide.BookOpen,
            divider = false,
            modifier = Modifier.testTag(ComprendreTags.GLOSSARY_OPEN),
        )
    }
}

@Composable
private fun themeLabel(theme: ComprendreTheme): String = stringResource(
    when (theme) {
        ComprendreTheme.RIGHTS -> Res.string.comprendre_theme_droits
        ComprendreTheme.INSTITUTIONS -> Res.string.comprendre_theme_institutions
        ComprendreTheme.MONEY -> Res.string.comprendre_theme_argent_public
        ComprendreTheme.WORK -> Res.string.comprendre_theme_travail
        ComprendreTheme.LIVING -> Res.string.comprendre_theme_vie_chere
        ComprendreTheme.MEDIA -> Res.string.comprendre_theme_medias
        ComprendreTheme.ORGANISE -> Res.string.comprendre_theme_s_organiser
        ComprendreTheme.HISTORY -> Res.string.comprendre_theme_histoire
    },
)

/** A dossier, a fact-check, a story or a « Qui décide de ça ? » sheet, each with its own layout. */
@Composable
private fun ArticleDetail(comprendre: ComprendreLibrary, article: Article, onBack: (() -> Unit)?, onNavigate: (Space) -> Unit, compact: Boolean, modifier: Modifier, onOpenElus: () -> Unit) {
    val check = comprendre.decryptages.firstOrNull { it.article.address == article.address }
    val story = comprendre.stories.firstOrNull { it.article.address == article.address }
    val sheet = comprendre.sheets.firstOrNull { it.article.address == article.address }
    val teaching = comprendre.teachingSheets.firstOrNull { it.article.address == article.address }
    val cap = comprendre.capTexts.firstOrNull { it.article.address == article.address }
    val method = comprendre.methodPage
    when {
        cap != null -> CapDetail(cap, onBack, onNavigate, compact, modifier)
        teaching != null -> TeachingSheetDetail(teaching, comprendre.courses.firstOrNull { it.address == teaching.courseAddress }, onBack, onNavigate, compact, modifier)
        check != null -> DecryptageDetail(check, onOpenMethod = method?.let { page -> { comprendre.openArticle(page) } }, onBack = onBack, onNavigate = onNavigate, compact = compact, modifier = modifier)
        story != null -> HistoryDetail(story, onBack, onNavigate, compact, modifier)
        sheet != null -> QuiDecideDetail(sheet, comprendre.persons, onBack, onNavigate, compact, modifier, elus = comprendre.elus, onOpenElus = onOpenElus)
        else -> GuideDetail(article, onBack = onBack, compact = compact, modifier = modifier)
    }
}

/** A course as a row: its title, where the reader stands, how long it takes. */
@Composable
private fun CourseCard(course: Parcours, comprendre: ComprendreLibrary, onOpen: () -> Unit, selected: Boolean) {
    val progress = comprendre.progressOf(course)
    PpfRichRow(
        title = displayTitle(course),
        onClick = onOpen,
        overline = progressLine(course, progress),
        overlineColor = if (progress?.completed == true) PpfTheme.palette.success else if (progress != null) PpfTheme.palette.brand else PpfTheme.palette.inkMuted,
        detail = courseMetaLine(course),
        example = course.article.title.startsWith(FeedPost.EXAMPLE_MARKER),
        modifier = Modifier.selectedRow(selected).testTag(ComprendreTags.COURSE_CARD + course.article.slug),
    )
}

/** The pale ground of the row whose content is open in the other pane of a wide window. */
@Composable
private fun Modifier.selectedRow(selected: Boolean): Modifier = if (selected) background(PpfTheme.palette.brandTint) else this

@Composable
private fun StatusLine(status: LibraryStatus) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.testTag(ContentTags.STATUS)) {
        if (status == LibraryStatus.Loading) {
            CircularProgressIndicator(Modifier.width(16.dp).height(16.dp), color = PpfTheme.palette.brand)
            Spacer(Modifier.width(8.dp))
        }
        val text = when (status) {
            LibraryStatus.Loading -> stringResource(Res.string.content_status_loading)
            LibraryStatus.Unavailable -> stringResource(Res.string.content_status_unavailable)
            LibraryStatus.Offline -> stringResource(Res.string.content_status_offline)
            is LibraryStatus.Synced -> stringResource(Res.string.content_status_synced, status.pulled)
            LibraryStatus.Unreachable -> stringResource(Res.string.content_status_unreachable)
        }
        Text(text, style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkSubtle)
    }
}

/** A practical guide or a dossier as a row: its title, then what it is, its reading time and its origin. */
@Composable
private fun GuideCard(guide: Article, onOpen: () -> Unit, selected: Boolean) {
    PpfRichRow(
        title = guide.title.removePrefix(FeedPost.EXAMPLE_MARKER).trim(),
        onClick = onOpen,
        detail = metaLine(guide, withReadingTime = true),
        example = guide.title.startsWith(FeedPost.EXAMPLE_MARKER),
        modifier = Modifier.selectedRow(selected).testTag(ContentTags.GUIDE_CARD + guide.slug),
    )
}

/**
 * A practical guide, from its title to its sources (D-246): what it is in words, its title, its
 * « En bref » box always whole, the outline, the first sections, the others behind « Tout lire »,
 * and the sources, always shown.
 */
@Composable
private fun GuideDetail(guide: Article, onBack: (() -> Unit)?, compact: Boolean, modifier: Modifier) {
    val palette = PpfTheme.palette
    val parts = remember(guide.body) { FicheParts.of(guide.body) }
    var open by rememberSaveable(guide.slug) { mutableStateOf(false) }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    // Where each section starts in the scrolled column, for the outline. A plain map, not a state.
    val anchors = remember(guide.slug) { HashMap<Int, Int>() }
    Column(modifier.background(palette.surface0).verticalScroll(scroll).padding(if (compact) 16.dp else 24.dp).testTag(ContentTags.GUIDE_DETAIL)) {
        Column(Modifier.readingWidth()) {
            if (onBack != null) {
                PpfIconButton(Lucide.ArrowLeft, stringResource(Res.string.content_back), onBack, Modifier.testTag(ContentTags.BACK), tint = palette.ink)
                Spacer(Modifier.height(8.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(typeLabel(guide.type), style = MaterialTheme.typography.labelLarge, color = palette.brand)
                if (guide.title.startsWith(FeedPost.EXAMPLE_MARKER)) {
                    Spacer(Modifier.width(8.dp))
                    ExampleBadge()
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = guide.title.removePrefix(FeedPost.EXAMPLE_MARKER).trim(),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(Res.string.comprendre_reading_time, ComprendreFinder.readingMinutes(guide.body)) + " · " + metaLine(guide),
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted,
            )
            if (guide.topics.isNotEmpty()) {
                Text(
                    text = stringResource(Res.string.content_topics, guide.topics.joinToString(", ")),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )
            }
            Spacer(Modifier.height(16.dp))
            if (parts.summary.isNotEmpty()) {
                // « En bref »: always whole, on every device.
                SelectionContainer { MarkdownText(parts.summary, Modifier.testTag(ContentTags.SUMMARY)) }
                Spacer(Modifier.height(8.dp))
            }
            if (parts.sections.size > 1) {
                PpfSectionHeader(stringResource(Res.string.informer_fiche_outline), Modifier.heightIn(min = 48.dp))
                Column(Modifier.fillMaxWidth().testTag(ContentTags.OUTLINE)) {
                    parts.sections.forEachIndexed { index, section ->
                        PpfListRow(
                            title = section.title,
                            onClick = {
                                open = true
                                scope.launch {
                                    // A few frames for a section that was hidden to be laid out, then the scroll to its heading.
                                    repeat(10) { if (anchors[index] == null) withFrameNanos { } }
                                    anchors[index]?.let { scroll.animateScrollTo(it) }
                                }
                            },
                            divider = index < parts.sections.lastIndex,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            if (parts.lead.isNotEmpty()) SelectionContainer { MarkdownText(parts.lead) }
            val shown = if (open) parts.sections.size else parts.shownSections
            parts.sections.take(shown).forEachIndexed { index, section ->
                Column(Modifier.onPlaced { anchors[index] = it.positionInParent().y.toInt() }) {
                    SelectionContainer { MarkdownText(section.markdown) }
                }
            }
            if (parts.hiddenSections.isNotEmpty()) {
                val hidden = parts.hiddenSections.size
                Text(
                    text = if (open) stringResource(Res.string.informer_fiche_read_less) else pluralStringResource(Res.plurals.informer_fiche_read_all, hidden, hidden, parts.hiddenMinutes),
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.brand,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(role = Role.Button) { open = !open }
                        .heightIn(min = 48.dp)
                        .padding(vertical = 12.dp)
                        .testTag(ContentTags.READ_ALL),
                )
            }
            if (parts.sources.isNotEmpty()) {
                PpfSectionHeader(stringResource(Res.string.comprendre_sources), Modifier.heightIn(min = 48.dp))
                // Nothing is spotted in the sources (glossary, D-048).
                SelectionContainer { MarkdownText(parts.sources, Modifier.testTag(ContentTags.SOURCES), glossary = false) }
            }
        }
    }
}

@Composable
private fun typeLabel(type: ArticleType): String = stringResource(
    when (type) {
        ArticleType.FICHE_PRATIQUE -> Res.string.content_type_fiche
        ArticleType.DOSSIER -> Res.string.content_type_dossier
        ArticleType.DECRYPTAGE -> Res.string.content_type_decryptage
        ArticleType.ARTICLE -> Res.string.content_type_article
        ArticleType.PARCOURS -> Res.string.comprendre_course_kind
        ArticleType.HISTOIRE -> Res.string.comprendre_kind_history
        ArticleType.QUI_DECIDE -> Res.string.comprendre_kind_who
        ArticleType.GLOSSAIRE -> Res.string.glossaire_kind
        ArticleType.REVENDICATION -> Res.string.space_revendications
        ArticleType.INDICATEUR, ArticleType.FAIT, ArticleType.PERSONNE, ArticleType.TEXTE, ArticleType.MOUVEMENT, ArticleType.REPONSE, ArticleType.PARTI, ArticleType.TRANSPARENCE, ArticleType.VICTOIRE, ArticleType.COMMUNIQUE -> Res.string.space_voir
        ArticleType.ORGANISATION -> Res.string.organisations_content_type
        ArticleType.APPEL -> Res.string.appels_title
        ArticleType.PETITION, ArticleType.PACTE, ArticleType.ENGAGEMENT, ArticleType.COMPARATEUR, ArticleType.POSITION, ArticleType.ELECTION, ArticleType.CONSULTATION, ArticleType.MODELE_COURRIER, ArticleType.PETITION_LOCALE, ArticleType.SCRUTIN, ArticleType.RESULTATS_ELECTION, ArticleType.CANDIDATURE, ArticleType.SONDAGE, ArticleType.DECLARATION, ArticleType.CHANGEMENT_POSITION, ArticleType.PARCOURS_ELECTORAL, ArticleType.MENTION_PRESSE, ArticleType.ACCUSATION_PUBLIQUE,
        ArticleType.BAREME, ArticleType.DECLARATION_INTERETS, ArticleType.PATRIMOINE, ArticleType.DEPORT, ArticleType.DON_AVANTAGE, ArticleType.REUNION_DECLAREE, ArticleType.AVIS_RECONVERSION, ArticleType.COMPTES_CAMPAGNE, ArticleType.PRET_FLUX_PARTI, ArticleType.ACTIVITE_PARLEMENTAIRE -> Res.string.space_decider
        ArticleType.TEMOIGNAGE -> Res.string.temoignages_content_type
        ArticleType.FICHE_PEDAGOGIQUE -> Res.string.comprendre_kind_teaching
        ArticleType.SUITE -> Res.string.suites_content_type
        ArticleType.CAP -> Res.string.comprendre_kind_cap
    },
)

@Composable
private fun metaLine(guide: Article, withReadingTime: Boolean = false): String {
    val type = typeLabel(guide.type)
    val origin = stringResource(
        when (guide.origin) {
            ContentOrigin.HUMAN -> Res.string.content_origin_human
            ContentOrigin.AI_ASSISTED -> capOrigin(guide) ?: Res.string.content_origin_ai
        },
    )
    val updated = stringResource(Res.string.content_updated, CivilDate.fromEpochSeconds(guide.updatedAt).toFrench())
    if (!withReadingTime) return "$type · $updated · $origin"
    // On the cards: the estimated reading time, to choose a content that fits the time one has.
    val reading = stringResource(Res.string.comprendre_reading_time, ComprendreFinder.readingMinutes(guide.body))
    return "$type · $reading · $updated · $origin"
}
