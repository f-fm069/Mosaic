package com.nuvio.tv.core.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Mosaic 0.29: "Abstands-Raster anzeigen". Thin lines over every page at the one gap
 * ([MosaicGap]): the screen edge, the rail, and where content should begin, so a page that
 * sticks out or leaves too much room shows at a glance.
 */
object MosaicGrid {
    private const val PREFS = "mosaic_grid"
    var shown by mutableStateOf(false)
        private set

    fun init(context: Context) {
        shown = runCatching {
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("shown", false)
        }.getOrDefault(false)
    }

    fun set(context: Context, value: Boolean) {
        shown = value
        runCatching {
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("shown", value).apply()
        }
    }
}

/** Drawn over the whole app when [MosaicGrid.shown]. [railWidth] is the folded menu rail. */
@Composable
fun MosaicGridOverlay(railWidth: androidx.compose.ui.unit.Dp) {
    if (!MosaicGrid.shown) return
    Canvas(Modifier.fillMaxSize()) {
        val g = MosaicGap.toPx()
        val r = railWidth.toPx()
        val line = 1.dp.toPx()
        val red = Color(0xFFFF3B30)
        val green = Color(0xFF34C759)
        // Red: the rail's edges (screen edge + gap, rail's right side).
        drawLine(red, Offset(g, 0f), Offset(g, size.height), line)
        drawLine(red, Offset(g + r, 0f), Offset(g + r, size.height), line)
        // Green: where content must begin (one gap after the rail), and the top/bottom gaps.
        drawLine(green, Offset(g + r + g, 0f), Offset(g + r + g, size.height), line)
        drawLine(green, Offset(0f, g), Offset(size.width, g), line)
        drawLine(green, Offset(0f, size.height - g), Offset(size.width, size.height - g), line)
        drawLine(green, Offset(size.width - g, 0f), Offset(size.width - g, size.height), line)
    }
}
