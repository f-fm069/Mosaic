package com.nuvio.tv.core.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The floating menu's glass (the same dark see-through fill and faint edge). */
private val FrameFill = Color(0xFF161618).copy(alpha = 0.72f)
private val FrameEdge = Color.White.copy(alpha = 0.08f)

/** Same distance from the top and bottom of the screen as the floating menu. */
/**
 * Mosaic 0.29: the one gap used everywhere: screen edge → menu rail, rail → content, list → list.
 * (The rail sits 14 dp from the left edge; the user wanted every gap like that one.)
 */
val MosaicGap = 12.dp
/**
 * 0.29.1+: how far the pills in a group list keep inside its frame, on top of the frame's own reach,
 * so a pill's round ends follow the frame's 30 dp corners instead of covering them.
 */
val MosaicFrameInset = 9.dp

/** How far a [mosaicGlassFrame] reaches beyond its content on each side. */
val MosaicFramePad = 6.dp
/** Mosaic 0.29: Filme, Serien and Live TV group lists all this wide (85 % of the old 300). */
val MosaicGroupListWidth = 255.dp
/** Start padding for content in a glass frame right after the rail (frame edge one gap from the rail). */
val MosaicFramedStart = MosaicGap + MosaicFramePad
private val FrameTop = MosaicGap
private val FrameBottom = MosaicGap
private val FrameRadius = 30.dp

/**
 * Mosaic 0.29: the group / list column (Filme, Serien, Live TV groups, the settings list) in a
 * floating glass frame like the menu beside it: as tall as the menu (measured from the screen, not
 * from the page, so every page lines up), a little wider than the column.
 */
fun Modifier.mosaicGlassFrame(sidePad: Dp = 6.dp, matchMenuHeight: Boolean = true): Modifier = composed {
    var topInRoot by remember { mutableFloatStateOf(0f) }
    var rootHeight by remember { mutableFloatStateOf(0f) }
    this
        .onGloballyPositioned { c ->
            topInRoot = c.positionInRoot().y
            rootHeight = c.findRootCoordinates().size.height.toFloat()
        }
        .drawBehind {
            if (rootHeight <= 0f) return@drawBehind
            // Live TV: its group list sits under the info panel, so the frame keeps to the list.
            val top = if (matchMenuHeight) FrameTop.toPx() - topInRoot else -sidePad.toPx()
            val bottom = if (matchMenuHeight) rootHeight - FrameBottom.toPx() - topInRoot else size.height + sidePad.toPx()
            if (bottom <= top) return@drawBehind
            val pad = sidePad.toPx()
            val r = FrameRadius.toPx()
            val tl = Offset(-pad, top)
            val sz = Size(size.width + 2 * pad, bottom - top)
            drawRoundRect(FrameFill, topLeft = tl, size = sz, cornerRadius = CornerRadius(r, r))
            drawRoundRect(FrameEdge, topLeft = tl, size = sz, cornerRadius = CornerRadius(r, r), style = Stroke(1.dp.toPx()))
        }
}
