package com.medatlas.qbank.ui.horizon

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalHorizonColors
import com.medatlas.qbank.ui.theme.PlusJakartaFamily

enum class HorizonTab(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Home", Icons.Rounded.Home),
    QBANK("qbank", "QBank", Icons.Rounded.Quiz),
    CARDS("cards", "Cards", Icons.Rounded.Style),
    THEATER("theater", "Theater", Icons.Rounded.PlayCircle),
    GRAPH("graph", "Graph", Icons.Rounded.AutoGraph)
}

/**
 * Brand-New Meta Horizon Spatial MedAtlas Logo (Canvas Vector)
 */
@Composable
fun HorizonLogo(size: Dp = 32.dp, modifier: Modifier = Modifier) {
    val h = LocalHorizonColors.current
    val mPath = remember { Path() }
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val ht = this.size.height
        val cx = w / 2f
        val cy = ht / 2f
        val r = minOf(w, ht) * 0.43f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(h.metaBlue.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(cx, cy),
                radius = minOf(w, ht) * 0.52f
            ),
            radius = minOf(w, ht) * 0.52f,
            center = Offset(cx, cy)
        )
        drawCircle(
            brush = Brush.linearGradient(listOf(h.metaBlue, h.metaCyan)),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = (w * 0.08f).coerceAtLeast(2.2f))
        )

        mPath.reset()
        mPath.moveTo(w * 0.30f, ht * 0.62f)
        mPath.lineTo(w * 0.30f, ht * 0.39f)
        mPath.lineTo(cx, ht * 0.54f)
        mPath.lineTo(w * 0.70f, ht * 0.39f)
        mPath.lineTo(w * 0.70f, ht * 0.62f)

        drawPath(
            path = mPath,
            brush = Brush.linearGradient(listOf(h.metaCyan, Color.White)),
            style = Stroke(width = (w * 0.095f).coerceAtLeast(2.4f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Meta Horizon Frosted Spatial Surface Card with tactile spring press & optional zenith glow
 */
@Composable
fun HorizonCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    accentGlow: Color? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val h = LocalHorizonColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "horizon_card_scale"
    )

    val topRim = if (h.isLight) Color.White else Color.White.copy(alpha = 0.14f)
    val bottomRim = if (h.isLight) h.border else h.border.copy(alpha = 0.7f)

    Surface(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .border(1.dp, Brush.verticalGradient(listOf(topRim, bottomRim)), shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                } else Modifier
            ),
        shape = shape,
        color = h.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    if (accentGlow != null) {
                        val center = Offset(size.width * 0.85f, size.height * 0.10f)
                        val r = (size.width * 0.56f).coerceAtLeast(120f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(accentGlow.copy(alpha = if (h.isLight) 0.10f else 0.18f), Color.Transparent),
                                center = center,
                                radius = r
                            ),
                            radius = r,
                            center = center
                        )
                    }
                }
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Signature Meta Horizon Full-Rounded Pill Button with Spring Physics
 */
@Composable
fun HorizonPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = true,
    accent: Color = LocalHorizonColors.current.metaBlue
) {
    val h = LocalHorizonColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "horizon_pill_scale"
    )
    val shape = RoundedCornerShape(999.dp)

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .height(44.dp)
            .clip(shape)
            .background(if (primary) accent else h.surfaceElevated)
            .border(
                1.dp,
                if (primary) Color.White.copy(alpha = 0.22f) else h.border,
                shape
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (primary) Color.White else h.ink,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                fontFamily = PlusJakartaFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (primary) Color.White else h.ink,
                maxLines = 1
            )
        }
    }
}

/**
 * Meta Horizon Circular Pill Icon Button
 */
@Composable
fun HorizonIconPill(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    active: Boolean = false,
    accent: Color = LocalHorizonColors.current.metaBlue
) {
    val h = LocalHorizonColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "horizon_icon_scale"
    )
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .size(size)
            .clip(CircleShape)
            .background(if (active) accent else h.surfaceElevated)
            .border(1.dp, if (active) accent else h.border, CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) Color.White else h.ink,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

/**
 * Meta Horizon Segmented Pill Switcher (scrollable = false by default to prevent nested scroll crashes!)
 */
@Composable
fun HorizonSegmentBar(
    items: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false
) {
    val h = LocalHorizonColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = h.surfaceElevated,
        border = BorderStroke(1.dp, h.border)
    ) {
        val rowMod = if (scrollable) {
            Modifier.horizontalScroll(rememberScrollState()).padding(4.dp)
        } else {
            Modifier.padding(4.dp)
        }
        Row(
            modifier = rowMod,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (key, label) ->
                val active = key == selectedKey
                val bg by animateColorAsState(
                    targetValue = if (active) h.metaBlue else Color.Transparent,
                    animationSpec = tween(180),
                    label = "seg_bg"
                )
                val ink by animateColorAsState(
                    targetValue = if (active) Color.White else h.inkSecondary,
                    animationSpec = tween(180),
                    label = "seg_ink"
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(bg)
                        .clickable { onSelect(key) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = PlusJakartaFamily,
                        fontSize = 12.5.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = ink,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Floating Top Meta Horizon Spotlight Command Bar
 */
@Composable
fun HorizonSpotlightBar(
    isTablet: Boolean,
    activeTab: HorizonTab,
    focusRunning: Boolean,
    focusRemainingSec: Int,
    onGoHome: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenQuickMenu: () -> Unit
) {
    val h = LocalHorizonColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(h.bg.copy(alpha = 0.96f))
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = if (isTablet) 24.dp else 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onGoHome)
                .padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            HorizonLogo(size = 32.dp)
            if (isTablet) {
                Column {
                    Text("MedAtlas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = h.ink)
                    Text(activeTab.label.uppercase(), fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, color = h.metaCyan)
                }
            }
        }

        // Floating Spotlight Search Pill
        Surface(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 520.dp)
                .height(42.dp)
                .testTag("topbar_search_button")
                .clickable(onClick = onOpenSearch),
            shape = RoundedCornerShape(999.dp),
            color = h.surface,
            border = BorderStroke(1.dp, h.border)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = h.inkSecondary, modifier = Modifier.size(18.dp))
                Text(
                    text = if (isTablet) "Search MCQs, chapters, FSRS cards, or topics..." else "Search MedAtlas...",
                    style = MaterialTheme.typography.bodySmall,
                    color = h.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (focusRunning) {
                    Surface(shape = RoundedCornerShape(999.dp), color = h.emerald.copy(alpha = 0.18f)) {
                        Text(
                            text = "%02d:%02d".format(focusRemainingSec / 60, focusRemainingSec % 60),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = h.emerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // Meta Horizon Universal Menu Pill
        HorizonIconPill(
            icon = Icons.Rounded.Apps,
            contentDescription = "Quick Menu",
            onClick = onOpenQuickMenu,
            size = 42.dp,
            active = true,
            accent = h.metaBlue,
            modifier = Modifier.testTag("topbar_import_button")
        )
    }
}

/**
 * Signature Meta Horizon Floating Pill Navigation Dock (Bottom Center on both Mobile & Tablet)
 */
@Composable
fun HorizonFloatingDock(
    activeTab: HorizonTab,
    isTablet: Boolean,
    onSelectTab: (HorizonTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val h = LocalHorizonColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (h.isLight) h.surface.copy(alpha = 0.96f) else Color(0xF21C2026),
            border = BorderStroke(1.dp, if (h.isLight) h.border else Color.White.copy(alpha = 0.12f)),
            shadowElevation = 10.dp,
            modifier = if (isTablet) Modifier.widthIn(max = 560.dp) else Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizonTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    val bg by animateColorAsState(
                        targetValue = if (selected) h.metaBlue else Color.Transparent,
                        animationSpec = tween(180),
                        label = "dock_bg"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) Color.White else h.inkSecondary,
                        animationSpec = tween(180),
                        label = "dock_ink"
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(bg)
                            .clickable { onSelectTab(tab) }
                            .padding(
                                horizontal = if (isTablet || selected) 14.dp else 10.dp,
                                vertical = 9.dp
                            )
                            .testTag("nav_bar_${tab.route}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        if (isTablet || selected) {
                            Text(
                                text = tab.label,
                                fontFamily = PlusJakartaFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Animated GPU Canvas Readiness Ring (Meta Blue -> Cyan gradient sweep)
 */
@Composable
fun HorizonReadinessRing(
    percent: Int,
    label: String,
    ringSize: Dp = 94.dp,
    modifier: Modifier = Modifier
) {
    val h = LocalHorizonColors.current
    val sweep by animateFloatAsState(
        targetValue = (percent.coerceIn(0, 100) / 100f) * 360f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "horizon_ring"
    )
    Box(modifier = modifier.size(ringSize), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(ringSize).graphicsLayer { }) {
            val strokePx = 7.dp.toPx()
            val inset = strokePx + 3.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            drawArc(
                color = h.track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (sweep > 1f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(h.metaBlue, h.metaCyan, h.emerald, h.metaBlue)),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$percent%", fontFamily = JetBrainsMonoFamily, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = h.ink)
            Text(label, fontFamily = JetBrainsMonoFamily, fontSize = 8.5.sp, color = h.inkSecondary)
        }
    }
}
