@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.livetv.ondemand

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed as listItemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.tv.domain.model.CatalogRow
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.livetv.ui.LiveText
import com.nuvio.tv.ui.components.GridContentCard
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.components.PosterCardStyle
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.flow.distinctUntilChanged

/** Mosaic: where the list view was, kept while the app runs (opening a title and coming back). */
internal object OnDemandListReturn {
    @Volatile var selectedUid: String? = null
    @Volatile var focusedId: String? = null
    @Volatile var inGrid: Boolean = false
}

/**
 * Mosaic: Movies / Series as "list + grid", like TiviMate. Left: your lists (the ones switched on
 * in Listen verwalten, in that order, names exactly as the provider sends them). Right: the
 * posters of the highlighted list. Above: the highlighted title.
 */
@Composable
internal fun OnDemandListGrid(
    rows: List<CatalogRow>,
    posterCardStyle: PosterCardStyle,
    showLabels: Boolean,
    onOpen: (metaId: String) -> Unit,
    onFocus: (MetaPreview) -> Unit,
    onLoadMore: (uid: String) -> Unit,
    onEnrich: (uid: String) -> Unit,
    onStopEnrich: () -> Unit,
    isWatched: (MetaPreview) -> Boolean,
    onLongPress: (MetaPreview) -> Unit
) {
    var selectedUid by remember {
        mutableStateOf(OnDemandListReturn.selectedUid?.takeIf { uid -> rows.any { it.catalogId == uid } } ?: rows.firstOrNull()?.catalogId)
    }
    // The list may change (a different tab, lists switched off): stay on one that exists.
    LaunchedEffect(rows.map { it.catalogId }) {
        if (rows.none { it.catalogId == selectedUid }) selectedUid = rows.firstOrNull()?.catalogId
    }
    val row = rows.firstOrNull { it.catalogId == selectedUid }
    val items = row?.items.orEmpty()
    var focusedId by remember { mutableStateOf(OnDemandListReturn.focusedId) }
    val focused = items.firstOrNull { it.id == focusedId }
    var inGrid by remember { mutableStateOf(false) }

    val listFocus = remember { mutableStateMapOf<String, FocusRequester>() }
    fun listRequester(uid: String) = listFocus.getOrPut(uid) { FocusRequester() }
    val restoredCard = remember { FocusRequester() }
    val firstCard = remember { FocusRequester() }
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = rows.indexOfFirst { it.catalogId == selectedUid }.coerceAtLeast(0)
    )

    // Back in the grid: to the list on the left (Back there opens the menu, as before).
    BackHandler(enabled = inGrid) {
        selectedUid?.let { uid -> runCatching { listRequester(uid).requestFocus() } }
    }

    // Covers for the whole highlighted list, not just the first page.
    LaunchedEffect(selectedUid, items.size) { selectedUid?.let(onEnrich) }
    DisposableEffect(Unit) { onDispose { onStopEnrich() } }

    // A different list: the grid starts at the top.
    LaunchedEffect(selectedUid) {
        OnDemandListReturn.selectedUid = selectedUid
        if (!OnDemandListReturn.inGrid) runCatching { gridState.scrollToItem(0) }
    }

    // More titles near the end of the grid.
    val loadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(gridState, selectedUid, items.size, row?.hasMore) {
        snapshotFlow {
            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last to gridState.layoutInfo.totalItemsCount
        }.distinctUntilChanged().collect { (last, total) ->
            if (total > 0 && last >= total - 12 && row?.hasMore == true) selectedUid?.let(loadMore)
        }
    }

    // Coming back from a title: onto that title again; otherwise onto the highlighted list.
    LaunchedEffect(Unit) {
        val backToCard = OnDemandListReturn.inGrid && !OnDemandListReturn.focusedId.isNullOrBlank()
        if (backToCard) {
            val index = items.indexOfFirst { it.id == OnDemandListReturn.focusedId }
            if (index >= 0) runCatching { gridState.scrollToItem(index) }
        }
        repeat(8) {
            withFrameNanos { }
            if (backToCard && runCatching { restoredCard.requestFocus() }.isSuccess) return@LaunchedEffect
            val uid = selectedUid ?: return@LaunchedEffect
            if (runCatching { listRequester(uid).requestFocus() }.isSuccess) return@LaunchedEffect
        }
    }

    val colors = NuvioTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 32.dp, end = 24.dp, top = 24.dp)
    ) {
        // ------------------------------------------------------------ the highlighted title
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .padding(start = 316.dp, end = 120.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (focused != null) {
                LiveText(focused.name, size = 26.sp, weight = FontWeight.Bold, maxLines = 1)
                val meta = listOfNotNull(
                    focused.releaseInfo?.takeIf { it.isNotBlank() },
                    focused.runtime?.takeIf { it.isNotBlank() },
                    focused.genres.take(2).joinToString(", ").takeIf { it.isNotBlank() },
                    focused.imdbRating?.takeIf { it > 0f }?.let { "★ " + String.format(java.util.Locale.GERMANY, "%.1f", it) }
                ).joinToString("  ·  ")
                if (meta.isNotBlank()) LiveText(meta, size = 15.sp, color = colors.TextSecondary)
                focused.description?.takeIf { it.isNotBlank() }?.let {
                    LiveText(it, size = 14.sp, color = colors.TextSecondary, maxLines = 3)
                }
            } else if (row != null) {
                LiveText(row.catalogName, size = 26.sp, weight = FontWeight.Bold, maxLines = 1)
            }
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ------------------------------------------------------------ left: your lists
            LazyColumn(
                state = listState,
                modifier = Modifier.width(300.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                listItemsIndexed(rows, key = { _, r -> r.catalogId }) { _, r ->
                    ListEntry(
                        name = r.catalogName,
                        selected = r.catalogId == selectedUid,
                        requester = listRequester(r.catalogId),
                        onClick = { runCatching { firstCard.requestFocus() } },
                        onFocused = {
                            inGrid = false
                            OnDemandListReturn.inGrid = false
                            if (selectedUid != r.catalogId) {
                                selectedUid = r.catalogId
                                focusedId = null
                                OnDemandListReturn.focusedId = null
                            }
                        }
                    )
                }
            }

            // ------------------------------------------------------------ right: its posters
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .onFocusChanged {
                        if (it.hasFocus) { inGrid = true; OnDemandListReturn.inGrid = true }
                    }
            ) {
                when {
                    row == null -> Unit
                    items.isEmpty() && row?.hasMore == true -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
                    items.isEmpty() -> LiveText("Diese Liste ist leer.", size = 15.sp, color = colors.TextSecondary)
                    else -> LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = posterCardStyle.width),
                        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 40.dp),
                        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md),
                        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg)
                    ) {
                        itemsIndexed(items, key = { index, item -> "$index:${item.id}" }) { index, item ->
                            GridContentCard(
                                item = item,
                                posterCardStyle = posterCardStyle,
                                showLabel = showLabels,
                                focusRequester = when {
                                    item.id == OnDemandListReturn.focusedId -> restoredCard
                                    index == 0 -> firstCard
                                    else -> null
                                },
                                isWatched = isWatched(item),
                                onLongPress = { onLongPress(item) },
                                onFocused = {
                                    focusedId = item.id
                                    OnDemandListReturn.focusedId = item.id
                                    onFocus(item)
                                },
                                onClick = { onOpen(item.id) }
                            )
                        }
                        if (row?.hasMore == true) {
                            item(key = "loading_more") {
                                Box(Modifier.padding(top = 12.dp), contentAlignment = Alignment.Center) { LoadingIndicator() }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One list on the left: highlighted when focused, marked when it's the one shown. */
@Composable
private fun ListEntry(
    name: String,
    selected: Boolean,
    requester: FocusRequester,
    onClick: () -> Unit,
    onFocused: () -> Unit
) {
    val colors = NuvioTheme.colors
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(shape)
            .background(
                when {
                    focused -> colors.FocusRing
                    selected -> Color.White.copy(alpha = 0.10f)
                    else -> Color.Transparent
                }
            )
            .focusRequester(requester)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        LiveText(
            name,
            size = 16.sp,
            weight = if (selected || focused) FontWeight.SemiBold else FontWeight.Normal,
            color = if (focused) colors.Background else colors.TextPrimary,
            maxLines = 1,
            marquee = focused
        )
    }
}
