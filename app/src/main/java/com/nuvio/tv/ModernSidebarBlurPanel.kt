package com.nuvio.tv

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxSize
import com.nuvio.tv.livetv.ui.shrinkToFit
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.nuvio.tv.ui.components.AutoResizeText
import com.nuvio.tv.ui.components.BrandWordmark
import com.nuvio.tv.ui.components.ProfileAvatarCircle
import com.nuvio.tv.ui.theme.NuvioComponents
import com.nuvio.tv.ui.theme.NuvioMotion
import com.nuvio.tv.ui.theme.NuvioRadii
import com.nuvio.tv.ui.theme.NuvioStrokes
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.accentBrush
import com.nuvio.tv.ui.util.contentTextDirection
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.draw.drawWithCache
import com.nuvio.tv.ui.util.rememberRawSvgPainter
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.hazeEffect

private val SidebarLeadingVisualSize = NuvioComponents.tokens.sidebar.leadingVisual
private val SidebarContentGap = NuvioComponents.tokens.sidebar.contentGap
/** Mosaic 0.29 (design 5): each icon sits in a 44dp circle, 8dp from the rail's edges. */
private val MosaicItemHeight = 44.dp
private val MosaicItemMargin = 8.dp
private val SidebarProfileContentGap = NuvioComponents.tokens.sidebar.contentGap + NuvioTheme.spacing.xs

@Composable
internal fun ModernSidebarBlurPanel(
    drawerItems: List<DrawerItem>,
    selectedDrawerRoute: String?,
    keepSidebarFocusDuringCollapse: Boolean,
    sidebarLabelAlpha: Float,
    sidebarIconScale: Float,
    sidebarExpandProgress: Float,
    isSidebarExpanded: Boolean,
    sidebarCollapsePending: Boolean,
    blurEnabled: Boolean,
    sidebarHazeState: HazeState,
    panelShape: RoundedCornerShape,
    drawerItemFocusRequesters: Map<String, FocusRequester>,
    onDrawerItemFocused: (Int) -> Unit,
    onDrawerItemClick: (String) -> Unit,
    activeProfileName: String,
    activeProfileColorHex: String,
    activeProfileAvatarImageUrl: String?,
    showProfileSelector: Boolean,
    onSwitchProfile: () -> Unit
) {
    val delayedBlurProgress =
        ((sidebarExpandProgress - 0.34f) / 0.66f).coerceIn(0f, 1f)
    val showPanelBlur = blurEnabled &&
        isSidebarExpanded &&
        !sidebarCollapsePending &&
        delayedBlurProgress > 0f
    val expandedPanelBlurModifier = if (showPanelBlur) {
        Modifier.hazeEffect(state = sidebarHazeState) {
            blurRadius = NuvioTheme.effects.blurPanel * delayedBlurProgress
            noiseFactor = 0.04f * delayedBlurProgress
            inputScale = HazeInputScale.Fixed(0.66f)
        }
    } else {
        Modifier
    }
    val colors = NuvioTheme.colors
    val bgElevated = colors.BackgroundElevated
    val bgCard = colors.BackgroundCard
    val borderBase = colors.Border
    val isAmoledBlack = bgElevated == Color.Black
    val panelBackgroundBrush = remember(blurEnabled, isAmoledBlack, bgElevated, bgCard) {
        val baseColor = if (isAmoledBlack) Color.Black else Color(0xFF161618)
        val alpha = when {
            blurEnabled -> 0.65f
            isAmoledBlack -> 1f
            else -> 0.97f
        }
        Brush.verticalGradient(listOf(
            baseColor.copy(alpha = alpha),
            baseColor.copy(alpha = alpha)
        ))
    }
    val panelBorderColor = remember(isAmoledBlack, blurEnabled, borderBase) {
        if (!blurEnabled && isAmoledBlack) borderBase.copy(alpha = 0.9f) else Color.Transparent
    }

    Column(
        modifier = Modifier
            .fillMaxHeight()
            // Mosaic 0.29: no fade or zoom: folded, the same panel is the slim rail (cut to width outside).
            .clip(panelShape)
            .then(expandedPanelBlurModifier)
            // Mosaic 0.29.3: background and edge are drawn in the width that is visible right now,
            // with round corners there. They were drawn at full menu width and only cut to the
            // rail width outside, so on some TVs the folded rail was cut square on the right.
            .drawBehind {
                val railPx = MosaicRailWidth.toPx()
                val p = sidebarExpandProgress.coerceIn(0f, 1f)
                val visibleWidth = (railPx + (size.width - railPx) * p).coerceIn(minOf(railPx, size.width), size.width)
                val outline = panelShape.createOutline(
                    androidx.compose.ui.geometry.Size(visibleWidth, size.height),
                    layoutDirection,
                    this
                )
                drawOutline(outline, brush = panelBackgroundBrush)
                if (panelBorderColor != Color.Transparent) {
                    drawOutline(
                        outline,
                        color = panelBorderColor,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = NuvioStrokes.tokens.hairline.toPx())
                    )
                }
            }
            .padding(vertical = NuvioTheme.spacing.lg - NuvioTheme.spacing.xxs)
    ) {
        // Names, logo and highlights come in as the menu opens; the icons stay where they are.
        val openAlpha = sidebarExpandProgress.coerceIn(0f, 1f)
        if (showProfileSelector && activeProfileName.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = NuvioTheme.spacing.md),
                contentAlignment = Alignment.Center
            ) {
                SidebarProfileItem(
                    profileName = activeProfileName,
                    profileColorHex = activeProfileColorHex,
                    profileAvatarImageUrl = activeProfileAvatarImageUrl,
                    focusEnabled = keepSidebarFocusDuringCollapse,
                    labelAlpha = sidebarLabelAlpha,
                    onFocusChanged = { focused ->
                        if (focused) onDrawerItemFocused(drawerItems.size)
                    },
                    onClick = onSwitchProfile,
                    modifier = Modifier.fillMaxWidth(0.92f)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = NuvioTheme.spacing.md),
                contentAlignment = Alignment.CenterStart
            ) {
                // Mosaic 0.29: the "M" sits where the icons are, so the slim rail shows it at the
                // top; opening the menu adds the word "mosaic" beside it (no clock).
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = MosaicItemMargin),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // The M in a circle-sized box, so it lines up with the icons below.
                    Box(Modifier.size(MosaicItemHeight), contentAlignment = Alignment.Center) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(R.drawable.app_logo_mark),
                            contentDescription = stringResource(R.string.app_name),
                            modifier = Modifier.size(SidebarLeadingVisualSize)
                        )
                    }
                    // Opened: "mosaic" fills the rest, ending as far from the right edge as the M
                    // is from the left.
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(R.drawable.app_logo_text),
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                        alignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .padding(start = 8.dp, end = 5.dp)
                            .graphicsLayer { alpha = openAlpha }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(NuvioTheme.spacing.lg))

        // Live TV fork: every page in one menu. Slimmer items, a thin line between Nuvio's pages
        // and the Live TV pages, Settings kept at the bottom, and the list starts under the logo
        // (scrolling if it ever doesn't fit) instead of being centred, which grew up into the
        // logo as pages were added.
        val renderItem: @Composable (Int, DrawerItem) -> Unit = { index, item ->
            key(item.route) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Mosaic: no divider lines between menu sections.
                    SidebarNavigationItem(
                        label = item.label,
                        iconRes = item.iconRes,
                        icon = item.icon,
                        selected = selectedDrawerRoute == item.route,
                        focusEnabled = keepSidebarFocusDuringCollapse,
                        labelAlpha = openAlpha,
                        backgroundAlpha = openAlpha,
                        iconScale = sidebarIconScale,
                        onFocusChanged = {
                            if (it) {
                                onDrawerItemFocused(index)
                            }
                        },
                        onClick = { onDrawerItemClick(item.route) },
                        // Live TV fork: recording dot.
                        badge = item.badge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MosaicItemMargin)
                            .focusRequester(drawerItemFocusRequesters.getValue(item.route))
                    )
                }
            }
        }
        // Shrinks a little to fit when the pages don't (Settings → Menu & Features).
        val fitMenu = com.nuvio.tv.livetv.ui.LocalSideMenuFit.current
        androidx.compose.foundation.layout.BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val room = maxHeight - 8.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    // Room for the highlighted item, which grows a little.
                    .padding(vertical = 4.dp)
            ) {
                // Mosaic: the menu items sit in the middle of the free space, with the same
                // distance above and below.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = room),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shrinkToFit(fitMenu, room, 0.5f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        drawerItems.forEachIndexed { index, item -> if (!item.pinnedBottom) renderItem(index, item) }
                    }
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            drawerItems.forEachIndexed { index, item -> if (item.pinnedBottom) renderItem(index, item) }
        }
    }
}

@Composable
private fun SidebarNavigationItem(
    label: String,
    iconRes: Int?,
    icon: ImageVector?,
    selected: Boolean,
    focusEnabled: Boolean,
    labelAlpha: Float,
    iconScale: Float,
    onFocusChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    backgroundAlpha: Float = 1f,
    badge: Boolean = false,
    trailingIcon: ImageVector? = null,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val colors = NuvioTheme.colors
    // Mosaic 0.29 (design 5): capsules. Folded, the page you are on is a white circle with a dark
    // icon; opened, it widens into a faint glass pill and the focus is the white pill.
    val shape = RoundedCornerShape(50)
    val p = labelAlpha.coerceIn(0f, 1f)
    val focusAmount by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = tween(durationMillis = NuvioMotion.tokens.durations.fast),
        label = "sidebarItemFocus"
    )
    val ink = Color(0xFF111114)
    val idleIcon = Color(0xFFB9B9C8)
    val onWhite = isFocused || (selected && p < 0.5f)
    val contentColor = when {
        isFocused -> ink
        selected -> Color.White
        else -> colors.text.onOverlay
    }
    val iconTint = when {
        onWhite -> ink
        selected -> Color.White
        else -> idleIcon
    }
    val iconBrush: Brush? = null
    val pillModifier = Modifier.drawBehind {
        val h = size.height
        val r = androidx.compose.ui.geometry.CornerRadius(h / 2f, h / 2f)
        if (selected) {
            val w = h + (size.width - h) * p
            val a = 1f + (0.16f - 1f) * p
            drawRoundRect(Color.White.copy(alpha = a), size = androidx.compose.ui.geometry.Size(w, h), cornerRadius = r)
        }
        if (focusAmount > 0f) {
            drawRoundRect(Color.White.copy(alpha = focusAmount), size = size, cornerRadius = r)
        }
    }
    val backgroundColor = Color.Transparent

    Card(
        onClick = onClick,
        modifier = modifier
            .then(pillModifier)
            .onFocusChanged {
                isFocused = it.hasFocus
                onFocusChanged(it.hasFocus)
            }
            .focusProperties { canFocus = focusEnabled },
        colors = CardDefaults.colors(
            containerColor = backgroundColor,
            focusedContainerColor = backgroundColor,
        ),
        border = CardDefaults.border(
            border = androidx.tv.material3.Border.None,
            focusedBorder = androidx.tv.material3.Border(
                border = androidx.compose.foundation.BorderStroke(NuvioStrokes.tokens.thin, Color.Transparent),
                shape = shape
            )
        ),
        shape = CardDefaults.shape(shape = shape),
        scale = CardDefaults.scale(focusedScale = 1f, pressedScale = 1f)
    ) {
        Row(
            modifier = Modifier
                .semantics {
                    contentDescription = label
                    role = Role.Tab
                    this.selected = selected
                }
                .fillMaxWidth()
                .height(MosaicItemHeight)
                .padding(start = (MosaicItemHeight - SidebarLeadingVisualSize) / 2, end = NuvioTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
        Box(
            modifier = Modifier
                .size(SidebarLeadingVisualSize)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
            contentAlignment = Alignment.Center
        ) {
            val iconModifier = if (iconBrush != null) {
                Modifier
                    .size(NuvioComponents.tokens.sidebar.iconSize)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithCache {
                        onDrawWithContent {
                            drawContent()
                            drawRect(brush = iconBrush, blendMode = BlendMode.SrcIn)
                        }
                    }
            } else {
                Modifier.size(NuvioComponents.tokens.sidebar.iconSize)
            }
            when {
                icon != null -> Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = iconModifier
                )
                iconRes != null -> Icon(
                    painter = rememberRawSvgPainter(iconRes),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = iconModifier
                )
            }
            // Live TV fork: something is recording: a small red dot on the icon, like a badge.
            if (badge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(9.dp)
                        .background(Color(0xFFE53935), CircleShape)
                )
            }
        }
        Spacer(modifier = Modifier.width(SidebarContentGap))

        // Live TV fork: every label the same size, small enough for all of them to fit (see
        // SidebarLabel).
        SidebarLabel(
            text = label,
            color = contentColor,
            key = label + if (trailingIcon != null) "|arrow" else "",
            modifier = Modifier
                .weight(1f)
                .graphicsLayer { alpha = labelAlpha }
        )
        if (trailingIcon != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { alpha = labelAlpha }
            )
        }
        }
    }
}

@Composable
private fun SidebarProfileItem(
    profileName: String,
    profileColorHex: String,
    profileAvatarImageUrl: String?,
    focusEnabled: Boolean,
    labelAlpha: Float,
    onFocusChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val colors = NuvioTheme.colors
    val shape = RoundedCornerShape(14.dp) // Mosaic: rounded rectangle instead of a full pill
    val backgroundColor = if (isFocused) Color.White.copy(alpha = 0.12f) else Color.Transparent
    Card(
        onClick = onClick,
        modifier = modifier
            .onFocusChanged {
                isFocused = it.hasFocus
                onFocusChanged(it.hasFocus)
            }
            .focusProperties { canFocus = focusEnabled },
        colors = CardDefaults.colors(
            containerColor = backgroundColor,
            focusedContainerColor = backgroundColor,
        ),
        border = CardDefaults.border(
            border = androidx.tv.material3.Border.None,
            focusedBorder = androidx.tv.material3.Border(
                border = androidx.compose.foundation.BorderStroke(NuvioStrokes.tokens.thin, Color.Transparent),
                shape = shape
            )
        ),
        shape = CardDefaults.shape(shape = shape),
        scale = CardDefaults.scale(focusedScale = 1f, pressedScale = 1f)
    ) {
        Row(
            modifier = Modifier
                .semantics {
                    contentDescription = profileName
                    role = Role.Button
                }
                .fillMaxWidth()
                .padding(horizontal = NuvioTheme.spacing.lg - NuvioTheme.spacing.xxs, vertical = NuvioTheme.spacing.sm + NuvioTheme.spacing.xxs),
            verticalAlignment = Alignment.CenterVertically
        ) {
        Box(
            modifier = Modifier.size(SidebarLeadingVisualSize),
            contentAlignment = Alignment.Center
        ) {
            ProfileAvatarCircle(
                name = profileName,
                colorHex = profileColorHex,
                size = SidebarLeadingVisualSize,
                avatarImageUrl = profileAvatarImageUrl,
                imageCrossfade = false
            )
        }
        Spacer(modifier = Modifier.width(SidebarProfileContentGap))
        AutoResizeText(
            text = profileName,
            color = colors.text.onOverlay,
            modifier = Modifier
                .weight(1f)
                .graphicsLayer { alpha = labelAlpha },
            style = androidx.tv.material3.MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.SemiBold,
                textDirection = profileName.contentTextDirection()
            )
        )
        }
    }
}
