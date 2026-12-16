package org.politisationpopulairefrancaise.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The sizes of the shell and of the common components (design tokens, like [PpfPalette]): the
 * heights of the bars, the touch targets, the margins of the screens. Every screen takes its sizes
 * from here rather than from values written in place, so that one pass of density (« l'application
 * est trop grande », 11 November 2026) changes the whole application at once.
 *
 * Touch targets never go under 48 dp (WCAG 2.2, 2.5.8, and the Android accessibility guidelines).
 */
@Immutable
data class PpfDimens(
    /** The smallest side of anything that can be touched. */
    val touchTarget: Dp = 48.dp,
    /** The icon buttons of the bars and of the screens. */
    val iconButton: Dp = 48.dp,
    /** The icons of the bars and of the icon buttons. */
    val barIcon: Dp = 22.dp,
    /** The top bar of phones and tablets. */
    val topBarHeight: Dp = 56.dp,
    /** The top bar of wide windows. */
    val desktopTopBarHeight: Dp = 64.dp,
    /** The bottom bar of phones: an icon in its pill, then a label on one line. */
    val bottomBarHeight: Dp = 64.dp,
    /** The pill behind the icon of the selected entry of the bottom bar. */
    val bottomBarPillWidth: Dp = 56.dp,
    val bottomBarPillHeight: Dp = 28.dp,
    val bottomBarLabelSize: TextUnit = 12.sp,
    val bottomBarLabelLineHeight: TextUnit = 14.sp,
    /** The entries of the rail when the window is low (a phone in landscape). */
    val compactRailItemHeight: Dp = 48.dp,
    /** The side bar of wide windows. */
    val sideBarWidth: Dp = 280.dp,
    /** The wordmark of the top bars: the full name, on two lines (D-244). */
    val wordmarkSize: TextUnit = 14.sp,
    /** Kept for the callers written before D-244; the top bars no longer shrink the name. */
    val wordmarkSmallSize: TextUnit = 12.sp,
    /** The short form « PPF », shown when the full name does not fit beside the controls of the bar (D-244). */
    val wordmarkShortSize: TextUnit = 18.sp,
    /** The symbol of PPF before the name in the top bars (D-185). */
    val topBarSymbolSize: Dp = 28.dp,
    /** The title of a page ([PageHeader][org.politisationpopulairefrancaise.ui.components.PageHeader]). */
    val pageTitleSize: TextUnit = 28.sp,
    val pageTitleLineHeight: TextUnit = 34.sp,
    /** The inner margin of a card. */
    val cardPadding: Dp = 16.dp,
    /**
     * The widest a column of text or a list may be: about 75 characters of body text in Atkinson
     * Hyperlegible 16 sp, the measure that stays easy to read (owner, 16 December 2026: on the
     * desktop the lines were « difficilement lisible »). Wider windows centre the column.
     */
    val readingWidth: Dp = 720.dp,
    /** The widest a page of cards may be, on large screens; beyond, it is centred. */
    val pageMaxWidth: Dp = 1080.dp,
    /** The narrowest a card of a grid may be: below, the grid has one column fewer. */
    val gridCellMinWidth: Dp = 300.dp,
) {
    companion object {
        /**
         * The sizes of phones (compact width), given by the shell: titles of pages and margins of cards
         * a step smaller, so that more of each screen shows above the fold (« l'application est trop
         * grande », 11 November 2026). Touch targets and bars are unchanged.
         */
        val compact: PpfDimens = PpfDimens(pageTitleSize = 24.sp, pageTitleLineHeight = 30.sp, cardPadding = 14.dp)
    }
}

val LocalPpfDimens = staticCompositionLocalOf { PpfDimens() }

/**
 * The spacing scale of the redesign (D-245): the margin of a page and the gaps between its parts.
 * New code takes its distances from here rather than from values written in place; the existing
 * screens move to it when their rubric is restyled.
 *
 * Read it with [PpfTheme.spacing][PpfTheme]: the shell gives [compact] to phones.
 */
@Immutable
data class PpfSpacing(
    /** The side margin of a page: 16 dp on phones, 24 dp on larger windows. */
    val pageMargin: Dp = 24.dp,
    /** Between an icon and its label, between two lines of one block. */
    val xxs: Dp = 4.dp,
    /** Between two related elements. */
    val xs: Dp = 8.dp,
    /** Between two rows of a list. */
    val sm: Dp = 12.dp,
    /** Between two blocks of a page; the inner margin of a card. */
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    /** Between two sections of a page. */
    val xl: Dp = 24.dp,
) {
    companion object {
        /** Phones (compact width): the narrower page margin, the same gaps. */
        val compact: PpfSpacing = PpfSpacing(pageMargin = 16.dp)
    }
}

val LocalPpfSpacing = staticCompositionLocalOf { PpfSpacing() }
