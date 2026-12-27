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
import com.nuvio.tv.core.ui.mosaicGlassFrame
import com.nuvio.tv.core.ui.MosaicGroupListWidth
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.togetherWith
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
    /** Set when a title is opened; the next list view picks up where it was, then clears it. */
    @Volatile var backFromTitle: Boolean = false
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
    onLongPress: (MetaPreview) -> Unit,
    /** Opens "Listen verwalten" (shown as an entry while none of the provider's lists is on). */
    onManageLists: () -> Unit = {}
) {
    // Back from a title: the same list and title again. Otherwise (opened from the menu, or
    // switched between Movies and Series) the first of your own lists, with its first poster.
    val restoring = remember {
        OnDemandListReturn.backFromTitle.also { OnDemandListReturn.backFromTitle = false }
    }
    fun firstOwn(rs: List<CatalogRow>) = rs.firstOrNull { !isFixedList(it.catalogId) }?.catalogId
    var selectedUid by remember {
        mutableStateOf(
            (if (restoring) OnDemandListReturn.selectedUid?.takeIf { uid -> rows.any { it.catalogId == uid } } else null)
                ?: firstOwn(rows)
                ?: rows.firstOrNull()?.catalogId
        )
    }
    // Until the user presses a key, the start may still move to the first own list and its
    // first poster as they come in (the provider's lists load after the fixed ones).
    var autoStart by remember { mutableStateOf(!restoring) }
    val startedAt = remember { System.currentTimeMillis() }
    // The list may change (a different tab, lists switched off): stay on one that exists.
    LaunchedEffect(rows.map { it.catalogId }) {
        if (rows.none { it.catalogId == selectedUid }) {
            selectedUid = firstOwn(rows) ?: rows.firstOrNull()?.catalogId
        } else if (autoStart && selectedUid?.let(::isFixedList) != false) {
            firstOwn(rows)?.let { selectedUid = it }
        }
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
    // Mosaic 0.29 (Kino): one row of posters instead of the grid.
    val gridState = rememberLazyListState()
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = rows.indexOfFirst { it.catalogId == selectedUid }.coerceAtLeast(0)
    )

    // Mosaic 0.29 (Kino): Left on the first poster opens the list column again and puts the
    // highlight on the highlighted list.
    var openListAsk by remember { mutableStateOf(0) }
    LaunchedEffect(openListAsk) {
        if (openListAsk == 0) return@LaunchedEffect
        val uid = selectedUid ?: return@LaunchedEffect
        repeat(8) {
            withFrameNanos { }
            if (runCatching { listRequester(uid).requestFocus() }.isSuccess) return@LaunchedEffect
        }
    }

    // Back in the grid: to the list on the left (Back there opens the menu, as before).
    BackHandler(enabled = inGrid) {
        // The list column is folded away while on the posters: bring it back, then onto it.
        inGrid = false
        OnDemandListReturn.inGrid = false
        openListAsk++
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
        if (!restoring) return@LaunchedEffect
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

    // A fresh start: onto the first poster of the highlighted list as soon as it has one
    // (meanwhile onto the list itself), unless the user has already moved.
    LaunchedEffect(autoStart, selectedUid, items.isNotEmpty()) {
        if (!autoStart) return@LaunchedEffect
        if (System.currentTimeMillis() - startedAt > 15_000L) { autoStart = false; return@LaunchedEffect }
        val uid = selectedUid ?: return@LaunchedEffect
        if (items.isNotEmpty()) {
            runCatching { gridState.scrollToItem(0) }
            repeat(10) {
                withFrameNanos { }
                if (runCatching { firstCard.requestFocus() }.isSuccess) { autoStart = false; return@LaunchedEffect }
            }
        }
        repeat(8) {
            withFrameNanos { }
            if (runCatching { listRequester(uid).requestFocus() }.isSuccess) return@LaunchedEffect
        }
    }

    val colors = NuvioTheme.colors
    val context = androidx.compose.ui.platform.LocalContext.current
    val effects = com.nuvio.tv.core.ui.MosaicEffects.enabled
    // Above the posters: the highlighted title; on the list, the list's first title. With the
    // effects on it waits a moment while you scroll quickly, so in-between titles are skipped.
    val wanted = focused ?: items.firstOrNull()
    var settled by remember { mutableStateOf(wanted) }
    LaunchedEffect(wanted, effects) {
        if (effects && settled != null && wanted?.id != settled?.id) kotlinx.coroutines.delay(150)
        settled = wanted
    }
    val shown = settled
    // The neighbours' pictures are fetched ahead (effects on), so the next one is just there.
    LaunchedEffect(shown?.id, effects) {
        if (!effects || shown == null) return@LaunchedEffect
        val i = items.indexOfFirst { it.id == shown.id }
        if (i < 0) return@LaunchedEffect
        val loader = coil3.SingletonImageLoader.get(context)
        items.subList(i + 1, (i + 5).coerceAtMost(items.size)).forEach { next ->
            (next.background ?: next.landscapePoster)?.takeIf { it.isNotBlank() }?.let { url ->
                loader.enqueue(coil3.request.ImageRequest.Builder(context).data(url).size(1280, 720).build())
            }
        }
    }
    // Mosaic 0.29: the picture lies behind the whole page (also behind the list's glass frame).
    Box(Modifier.fillMaxSize()) {
            // ------------------------------------------------------------ the title's picture, fading out
            val picture = shown?.let { it.background ?: it.landscapePoster }?.takeIf { it.isNotBlank() }
            // Loaded at screen size (not the original, often 4K), which saves memory and time.
            val pictureRequest = remember(picture) {
                picture?.let { coil3.request.ImageRequest.Builder(context).data(it).size(1280, 720).build() }
            }
            val backdrop: @Composable (coil3.request.ImageRequest) -> Unit = { request ->
                Box(Modifier.fillMaxSize()) {
                    coil3.compose.AsyncImage(
                        model = request,
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            if (pictureRequest != null || effects) {
                Box(
                    // Mosaic 0.29 (Kino): the picture fills the whole page.
                    Modifier.fillMaxSize()
                ) {
                    if (effects) {
                        androidx.compose.animation.Crossfade(
                            targetState = pictureRequest,
                            animationSpec = androidx.compose.animation.core.tween(220, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                            label = "mosaicBackdrop"
                        ) { request -> if (request != null) backdrop(request) }
                    } else if (pictureRequest != null) {
                        backdrop(pictureRequest)
                    }
                    // Fades out slowly towards the menu, under the glass list (no hard edge).
                    Box(
                        Modifier.fillMaxSize().background(
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                0f to colors.Background, 0.18f to colors.Background.copy(alpha = 0.85f),
                                0.42f to colors.Background.copy(alpha = 0.45f), 0.75f to Color.Transparent
                            )
                        )
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                0.4f to Color.Transparent, 0.85f to colors.Background.copy(alpha = 0.85f), 1f to colors.Background
                            )
                        )
                    )
                }
            }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type == androidx.compose.ui.input.key.KeyEventType.KeyDown) autoStart = false
                false
            },
        // Mosaic 0.29 (B): frame pad 6 + the gap 12, then the posters' own 8 so a focused
        // poster's frame stays inside.
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // ------------------------------------------------------------ left: your lists, from the top
        // Mosaic 0.29 (Kino): the list column folds away while you are on the posters (Left on the
        // first poster brings it back), so the picture gets the screen.
        val listWidth by androidx.compose.animation.core.animateDpAsState(
            targetValue = if (inGrid) 0.dp else MosaicGroupListWidth,
            animationSpec = if (effects) androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                else androidx.compose.animation.core.snap(),
            label = "kinoListWidth"
        )
        if (listWidth > 1.dp) LazyColumn(
            state = listState,
            // Mosaic 0.29: the lists in a floating glass frame like the menu.
            modifier = Modifier.padding(start = com.nuvio.tv.core.ui.MosaicFramedStart).width(listWidth).fillMaxHeight().mosaicGlassFrame().padding(start = com.nuvio.tv.core.ui.MosaicFrameInset, end = com.nuvio.tv.core.ui.MosaicFrameInset, top = 16.dp, bottom = 14.dp), // list stays inside its frame
            verticalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 20.dp, bottom = 32.dp) // Mosaic 0.29: same gap left and right
        ) {
            listItemsIndexed(rows, key = { _, r -> r.catalogId }) { index, r ->
              Column {
                // A thin line between the fixed lists and the provider's.
                if (index > 0 && isFixedList(rows[index - 1].catalogId) && !isFixedList(r.catalogId)) {
                    Box(
                        Modifier
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color.White.copy(alpha = 0.15f))
                    )
                }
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
            // None of the provider's lists is on yet: a way straight to choosing them.
            if (rows.none { !isFixedList(it.catalogId) }) {
                item(key = "mosaic.manage_lists") {
                    Column {
                        Box(
                            Modifier
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Color.White.copy(alpha = 0.15f))
                        )
                        ListEntry(
                            name = androidx.compose.ui.res.stringResource(com.nuvio.tv.R.string.mosaic_lists_choose),
                            selected = false,
                            requester = remember { FocusRequester() },
                            onClick = onManageLists,
                            onFocused = {}
                        )
                        LiveText(
                            androidx.compose.ui.res.stringResource(com.nuvio.tv.R.string.mosaic_lists_none_on),
                            size = 13.sp, color = colors.TextTertiary, maxLines = 3,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Box(Modifier.weight(1f).fillMaxHeight()) {
            // Without the list: its own 8 dp from the gap line (the focus frame stays inside).
            Column(Modifier.fillMaxSize().padding(end = 24.dp)) {
                // ------------------------------------------------------------ the title
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .padding(start = 8.dp, bottom = 12.dp),
                ) {
                    val info: @Composable (com.nuvio.tv.domain.model.MetaPreview?) -> Unit = { title ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (title != null) {
                                LiveText(title.name, size = 34.sp, weight = FontWeight.ExtraBold, maxLines = 2, shadow = true)
                                val meta = listOfNotNull(
                                    title.releaseInfo?.takeIf { it.isNotBlank() },
                                    title.runtime?.takeIf { it.isNotBlank() },
                                    title.genres.take(3).joinToString(", ").takeIf { it.isNotBlank() },
                                    title.imdbRating?.takeIf { it > 0f }?.let { "★ " + String.format(java.util.Locale.getDefault(), "%.1f", it) }
                                ).joinToString("  ·  ")
                                if (meta.isNotBlank()) LiveText(meta, size = 15.sp, color = colors.TextPrimary, shadow = true)
                                title.description?.takeIf { it.isNotBlank() }?.let {
                                    LiveText(it, size = 15.sp, color = colors.TextPrimary.copy(alpha = 0.85f), maxLines = 3, shadow = true)
                                }
                            }
                        }
                    }
                    if (effects) {
                        androidx.compose.animation.AnimatedContent(
                            targetState = shown,
                            contentKey = { it?.id },
                            transitionSpec = {
                                androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200)) togetherWith
                                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160))
                            },
                            label = "mosaicTitleInfo"
                        ) { title -> info(title) }
                    } else {
                        info(shown)
                    }
                }

                // ------------------------------------------------------------ the list's name, small
                if (row != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Mosaic 0.29 (Kino): the list's name and how many titles, and how to switch lists.
                        LiveText(
                            row.catalogName + (if (items.isNotEmpty()) "  ·  " + java.text.NumberFormat.getIntegerInstance().format(items.size) + (if (row.hasMore) "+" else "") else ""),
                            size = 15.sp, weight = FontWeight.SemiBold, color = colors.TextSecondary,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        if (inGrid) {
                            LiveText(
                                com.nuvio.tv.core.ui.tr("Left: switch lists", "Links: Listen wechseln"),
                                size = 13.sp, color = colors.TextSecondary, maxLines = 1,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.Black.copy(alpha = 0.45f))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        // How to keep a title: a quiet hint, as few people find a long press.
                        if (items.isNotEmpty()) {
                            // On a small dark glass pill, so it stays readable over the picture.
                            LiveText(
                                androidx.compose.ui.res.stringResource(com.nuvio.tv.R.string.mosaic_hint_hold_ok),
                                size = 13.sp, color = colors.TextSecondary, maxLines = 1,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.Black.copy(alpha = 0.45f))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // ------------------------------------------------------------ its posters
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 28.dp)
                        .onFocusChanged {
                            if (it.hasFocus) { inGrid = true; OnDemandListReturn.inGrid = true }
                        }
                ) {
                    when {
                        row == null -> Unit
                        items.isEmpty() && row?.hasMore == true -> Box(Modifier.fillMaxWidth().height(posterCardStyle.height), contentAlignment = Alignment.Center) { LoadingIndicator() }
                        items.isEmpty() -> LiveText(
                            emptyText(row?.catalogId.orEmpty()),
                            size = 15.sp, color = colors.TextSecondary, maxLines = 3,
                            modifier = Modifier.padding(start = 8.dp, top = 8.dp)
                        )
                        else -> androidx.compose.foundation.lazy.LazyRow(
                            state = gridState,
                            modifier = Modifier.onPreviewKeyEvent { e ->
                                if (e.type == androidx.compose.ui.input.key.KeyEventType.KeyDown &&
                                    e.key == androidx.compose.ui.input.key.Key.DirectionLeft &&
                                    focusedId != null && items.indexOfFirst { it.id == focusedId } == 0
                                ) {
                                    inGrid = false
                                    OnDemandListReturn.inGrid = false
                                    openListAsk++
                                    true
                                } else false
                            },
                            contentPadding = PaddingValues(start = 8.dp, end = 40.dp, top = 8.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
                        ) {
                            listItemsIndexed(items, key = { index, item -> "$index:${item.id}" }) { index, item ->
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
                                    onLongPress = { OnDemandListReturn.backFromTitle = true; onLongPress(item) },
                                    onFocused = {
                                        focusedId = item.id
                                        OnDemandListReturn.focusedId = item.id
                                        onFocus(item)
                                    },
                                    onClick = { OnDemandListReturn.backFromTitle = true; onOpen(item.id) }
                                )
                            }
                            if (row?.hasMore == true) {
                                item(key = "loading_more") {
                                    // Mosaic 0.29: a small pill saying more is coming, with the count so far.
                                    Box(Modifier.height(posterCardStyle.height), contentAlignment = Alignment.Center) {
                                        LiveText(
                                            com.nuvio.tv.core.ui.tr("Loading more · ", "Wird geladen · ") + items.size,
                                            size = 13.sp, color = colors.TextSecondary, maxLines = 1,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(Color.Black.copy(alpha = 0.45f))
                                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    } // backdrop Box
}

/** Mosaic's fixed lists (Meine Liste, Verlauf, Alle, Zuletzt hinzugefügt) have ids starting "mosaic.". */
private fun isFixedList(id: String) = id.startsWith("mosaic.")

@Composable
private fun emptyText(id: String): String = androidx.compose.ui.res.stringResource(
    when {
        id.startsWith("mosaic.mine") -> com.nuvio.tv.R.string.mosaic_od_mine_empty
        id.startsWith("mosaic.history") -> com.nuvio.tv.R.string.mosaic_od_history_empty
        else -> com.nuvio.tv.R.string.mosaic_od_list_empty
    }
)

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
