package com.nuvio.tv.core.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.drawBehind
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Mosaic 0.29: the gliding pill behind a row of tabs (seasons, Sports pages, OneTube tabs, list
 * areas). The row is the host ([glidePillHost]); the tab that should carry the pill marks itself
 * with [glidePillTarget]. When the highlight moves, the pill slides over to the new tab instead
 * of jumping. With "Verbesserte Darstellung und Effekte" off it jumps, as before.
 */
/** How long the highlight rests on a tab before its page opens. */
const val GLIDE_DWELL_MS = 330L

@Stable
class GlidePillState {
    internal var host: LayoutCoordinates? = null
    internal var target by mutableStateOf<Rect?>(null)
    internal var color by mutableStateOf(Color.Transparent)
    // Kept here (not in the row) so the pill keeps gliding when a page rebuilds its top bar.
    internal val x = Animatable(0f)
    internal val y = Animatable(0f)
    internal val w = Animatable(0f)
    internal val h = Animatable(0f)
    internal var placed by mutableStateOf(false)
    /** Mosaic 0.29: where every tab of the row is (for the glass bar behind them all). */
    internal val items = androidx.compose.runtime.mutableStateMapOf<Any, Rect>()
}

/** The frosted bar behind a row of tabs (tvOS-like): one glass strip, the tabs are plain text on it. */
private val GlassFill = Color(0x2EFFFFFF)
private val GlassEdge = Color(0x40FFFFFF)

/** The pill's colour right now (the focus colour or the soft "you are here" one). */
val GlidePillState.pillColor: Color get() = color

@Composable
fun rememberGlidePillState(): GlidePillState = remember { GlidePillState() }

/** Draws the pill behind the row's tabs. Put it on the row (or a Box around it). */
@Composable
fun Modifier.glidePillHost(state: GlidePillState, radius: Dp = 20.dp, visible: Boolean = true, glass: Boolean = true): Modifier {
    val x = state.x
    val y = state.y
    val w = state.w
    val h = state.h
    val target = state.target
    LaunchedEffect(target) {
        val t = target ?: return@LaunchedEffect
        if (!state.placed || !MosaicEffects.enabled) {
            x.snapTo(t.left); y.snapTo(t.top); w.snapTo(t.width); h.snapTo(t.height)
            state.placed = true
            return@LaunchedEffect
        }
        val spec = spring<Float>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
        coroutineScope {
            launch { x.animateTo(t.left, spec) }
            launch { y.animateTo(t.top, spec) }
            launch { w.animateTo(t.width, spec) }
            launch { h.animateTo(t.height, spec) }
        }
    }
    return this
        .onGloballyPositioned { state.host = it }
        .drawBehind {
            if (glass && state.items.isNotEmpty()) {
                var l = Float.MAX_VALUE; var t = Float.MAX_VALUE; var r = -Float.MAX_VALUE; var b = -Float.MAX_VALUE
                state.items.values.forEach { l = minOf(l, it.left); t = minOf(t, it.top); r = maxOf(r, it.right); b = maxOf(b, it.bottom) }
                val pad = 4.dp.toPx()
                l -= pad; t -= pad; r += pad; b += pad
                val tr = ((b - t) / 2f).coerceAtMost(radius.toPx() + pad)
                drawRoundRect(color = GlassFill, topLeft = Offset(l, t), size = Size(r - l, b - t), cornerRadius = CornerRadius(tr, tr))
                drawRoundRect(
                    color = GlassEdge, topLeft = Offset(l, t), size = Size(r - l, b - t), cornerRadius = CornerRadius(tr, tr),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                )
            }
            if (!visible || !state.placed || state.target == null) return@drawBehind
            val c = state.color
            if (c.alpha <= 0f) return@drawBehind
            val r = radius.toPx().coerceAtMost(h.value / 2f)
            drawRoundRect(
                color = c,
                topLeft = Offset(x.value, y.value),
                size = Size(w.value, h.value),
                cornerRadius = CornerRadius(r, r)
            )
        }
}

/**
 * Marks a tab. While [active] (the focused tab, or the chosen one while the row has no focus)
 * the pill moves to it, in [color].
 */
/**
 * Mosaic 0.29: how much of a tab the pill covers right now (0..1), following the slide frame by
 * frame, so a tab's text turns dark exactly as the white pill arrives under it (not before).
 */
@Composable
fun rememberPillCoverage(): androidx.compose.runtime.MutableFloatState =
    remember { androidx.compose.runtime.mutableFloatStateOf(0f) }

@Composable
fun Modifier.glidePillTarget(
    state: GlidePillState,
    active: Boolean,
    color: Color,
    coverage: androidx.compose.runtime.MutableFloatState? = null
): Modifier {
    val key = remember { Any() }
    if (coverage != null) {
        LaunchedEffect(state, key) {
            androidx.compose.runtime.snapshotFlow {
                val b = state.items[key]
                if (b == null || !state.placed || state.target == null || b.width <= 0f) 0f
                else {
                    val l = state.x.value
                    val r = l + state.w.value
                    ((minOf(b.right, r) - maxOf(b.left, l)) / b.width).coerceIn(0f, 1f)
                }
            }.collect { coverage.floatValue = it }
        }
    }
    if (active) androidx.compose.runtime.SideEffect {
        if (state.color != color) state.color = color
        // Became the active tab without moving: take the bounds already known.
        state.items[key]?.let { if (state.target != it) state.target = it }
    }
    androidx.compose.runtime.DisposableEffect(state, key) { onDispose { state.items.remove(key) } }
    val isActive by androidx.compose.runtime.rememberUpdatedState(active)
    val pillColor by androidx.compose.runtime.rememberUpdatedState(color)
    return this.onGloballyPositioned { coords ->
        val host = state.host ?: return@onGloballyPositioned
        if (!host.isAttached || !coords.isAttached) return@onGloballyPositioned
        val box = runCatching { host.localBoundingBoxOf(coords, clipBounds = false) }.getOrNull()
            ?: return@onGloballyPositioned
        if (state.items[key] != box) state.items[key] = box
        if (!isActive) return@onGloballyPositioned
        if (state.target != box) state.target = box
        if (state.color != pillColor) state.color = pillColor
    }
}
