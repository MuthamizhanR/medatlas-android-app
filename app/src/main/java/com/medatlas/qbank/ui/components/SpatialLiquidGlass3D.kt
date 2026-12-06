package com.medatlas.qbank.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medatlas.qbank.R
import com.medatlas.qbank.data.RetentionSnapshot
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalStudioColors
import com.medatlas.qbank.ui.theme.NewsreaderFamily
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import java.util.Calendar

/**
 * MedAtlas OS v15.0.0 — Real Optical Frosted Glass & 3D Gyroscope Physics Engine.
 * Zero 2D cartoon gradients or plastic gloss; uses genuine GPU backdrop blur (Haze),
 * subtle 0.75dp refractive architectural rims, hardware rotation-vector 3D parallax,
 * and cinema-grade 3D rendered artwork across every screen.
 */

@Immutable
data class SpatialTilt3D(
    val pitch: Float = 0f, // Normalized [-1f, 1f]
    val roll: Float = 0f   // Normalized [-1f, 1f]
)

val LocalHazeState = compositionLocalOf<HazeState?> { null }
val LocalSpatialTilt = compositionLocalOf { SpatialTilt3D() }

/**
 * Live 60Hz hardware gyroscope / rotation-vector sensor listener with smooth low-pass damping.
 * Drives subtle real-world 3D perspective & depth parallax on tablets and phones.
 */
@Composable
fun rememberHardwareSpatialTilt(): SpatialTilt3D {
    val context = LocalContext.current
    var pitch by remember { mutableFloatStateOf(0f) }
    var roll by remember { mutableFloatStateOf(0f) }

    DisposableEffect(context) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sm?.getDefaultSensor(Sensor.TYPE_GRAVITY)

        if (sm == null || sensor == null) {
            onDispose {}
        } else {
            val rotMatrix = FloatArray(9)
            val orient = FloatArray(3)
            var basePitch: Float? = null
            var baseRoll: Float? = null
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val rawPitch: Float
                    val rawRoll: Float
                    if (event.sensor.type == Sensor.TYPE_GRAVITY) {
                        rawPitch = (event.values[1] / 9.81f).coerceIn(-1f, 1f)
                        rawRoll = (event.values[0] / 9.81f).coerceIn(-1f, 1f)
                    } else {
                        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                        SensorManager.getOrientation(rotMatrix, orient)
                        rawPitch = (orient[1] / 0.75f).coerceIn(-1f, 1f)
                        rawRoll = (orient[2] / 0.75f).coerceIn(-1f, 1f)
                    }
                    if (basePitch == null) {
                        basePitch = rawPitch
                        baseRoll = rawRoll
                    }
                    // Gently re-center baseline so natural tablet holding angle stays neutral
                    basePitch = basePitch!! * 0.996f + rawPitch * 0.004f
                    baseRoll = baseRoll!! * 0.996f + rawRoll * 0.004f
                    val relP = ((rawPitch - basePitch!!) * 2.1f).coerceIn(-1f, 1f)
                    val relR = ((rawRoll - baseRoll!!) * 2.1f).coerceIn(-1f, 1f)
                    // Smooth low-pass filter for buttery 60fps optical feel
                    pitch = pitch * 0.84f + relP * 0.16f
                    roll = roll * 0.84f + relR * 0.16f
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            onDispose { sm.unregisterListener(listener) }
        }
    }

    return SpatialTilt3D(pitch = pitch, roll = roll)
}

/**
 * Applies physical 3D perspective rotation driven by live device tilt (zero layout thrash; GPU layer only).
 */
fun Modifier.spatialTilt3D(
    maxDegrees: Float = 4.5f,
    cameraDistanceDp: Float = 18f
): Modifier = composed {
    val tilt = LocalSpatialTilt.current
    this.graphicsLayer {
        rotationX = (-tilt.pitch * maxDegrees).coerceIn(-maxDegrees, maxDegrees)
        rotationY = (tilt.roll * maxDegrees).coerceIn(-maxDegrees, maxDegrees)
        cameraDistance = cameraDistanceDp * density
    }
}

/**
 * VisionOS-grade Optical Frosted Glass Surface:
 * - Real GPU backdrop blur via Haze (when HazeState is provided)
 * - Refined matte frosted translucency (zero cartoonish glossy plastic!)
 * - Razor-thin 0.75dp refractive edge rim that reacts gently to device tilt
 * - Physical spring compression on press
 */
@Composable
fun OpticalFrostedGlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = LocalStudioColors.current.primary,
    cornerRadius: Dp = 22.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    blurRadius: Dp = 24.dp,
    hazeState: HazeState? = LocalHazeState.current,
    enableTilt3D: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val studio = LocalStudioColors.current
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.982f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "opticalGlassScale"
    )
    val shape: Shape = RoundedCornerShape(cornerRadius)

    val frostedBase = if (studio.isLight) {
        Color.White.copy(alpha = 0.76f)
    } else {
        Color(0xFF12161F).copy(alpha = if (hazeState != null) 0.62f else 0.86f)
    }

    val rimBrush = remember(studio.isLight, accentColor) {
        Brush.linearGradient(
            colors = if (studio.isLight) {
                listOf(
                    Color.White.copy(alpha = 0.85f),
                    accentColor.copy(alpha = 0.22f),
                    Color(0xFF0F172A).copy(alpha = 0.10f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.22f),
                    accentColor.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.04f)
                )
            }
        )
    }

    val hazeMod = if (hazeState != null) {
        Modifier.hazeChild(
            state = hazeState,
            shape = shape,
            style = HazeDefaults.style(
                backgroundColor = studio.canvas,
                tint = frostedBase,
                blurRadius = blurRadius,
                noiseFactor = 0.08f
            )
        )
    } else {
        Modifier.background(frostedBase, shape)
    }

    val tiltMod = if (enableTilt3D) Modifier.spatialTilt3D(maxDegrees = 3.5f) else Modifier
    val clickMod = if (onClick != null) {
        Modifier.clickable(interactionSource = interaction, indication = null) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
    } else Modifier

    Column(
        modifier = modifier
            .then(tiltMod)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .then(hazeMod)
            .border(width = 0.75.dp, brush = rimBrush, shape = shape)
            .then(clickMod)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Full-bleed Cinema-Grade 3D Rendered Hero Stage with:
 * - Real photorealistic 3D WebP backdrop
 * - Live gyroscope + gentle breath 3D depth parallax
 * - Local HazeState so overlaid frosted glass HUD elements physically blur the 3D render behind them!
 */
@Composable
fun Spatial3DHeroStage(
    @DrawableRes drawableRes: Int,
    contentDescription: String,
    height: Dp,
    accentColor: Color = LocalStudioColors.current.primary,
    cornerRadius: Dp = 26.dp,
    modifier: Modifier = Modifier,
    overlayContent: @Composable BoxScope.(heroHaze: HazeState) -> Unit
) {
    val studio = LocalStudioColors.current
    val tilt = LocalSpatialTilt.current
    val localHaze = remember { HazeState() }
    val shape = RoundedCornerShape(cornerRadius)

    val breathTransition = rememberInfiniteTransition(label = "hero3dBreath")
    val breathScale by breathTransition.animateFloat(
        initialValue = 1.05f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heroBreathScale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .border(
                width = 0.85.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (studio.isLight) 0.55f else 0.24f),
                        accentColor.copy(alpha = 0.30f),
                        Color.White.copy(alpha = 0.05f)
                    )
                ),
                shape = shape
            )
            .background(Color(0xFF070B14))
    ) {
        // 3D Photorealistic Layer with real GPU Haze source + Gyroscope Parallax
        Box(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = localHaze)
        ) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = breathScale
                        scaleY = breathScale
                        translationX = (-tilt.roll * 26f).coerceIn(-28f, 28f)
                        translationY = (-tilt.pitch * 18f).coerceIn(-20f, 20f)
                    }
            )
            // Subtle architectural scrim for razor-sharp typography contrast (never flat opaque)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF060911).copy(alpha = 0.84f),
                                Color(0xFF060911).copy(alpha = 0.44f),
                                Color(0xFF060911).copy(alpha = 0.16f)
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFF060911).copy(alpha = 0.72f)
                            )
                        )
                    )
            )
        }

        // Foreground HUD overlay — can call Modifier.hazeChild(localHaze) for real frosted glass over the 3D render!
        overlayContent(localHaze)
    }
}

/**
 * Dr. Atlas — Photorealistic 3D Attending Physician Mascot & Retention Mentor Bar.
 * Combines cinema-grade 3D portrait, context-aware clinical coaching, Duolingo streak/XP/quests,
 * and real optical frosted glass alignment.
 */
@Composable
fun DrAtlasMentorCard(
    retention: RetentionSnapshot,
    totalQuestions: Int,
    dueFlashcards: Int,
    isTablet: Boolean,
    onQuickRounds: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    var questsExpanded by remember { mutableStateOf(false) }

    val greeting = remember(retention.streakDays, retention.todayMcqs, totalQuestions, dueFlashcards) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val timeGreeting = when {
            hour < 12 -> "Morning rounds, Doctor."
            hour < 17 -> "Afternoon ward check, Doctor."
            else -> "Evening clinical review, Doctor."
        }
        when {
            totalQuestions == 0 -> "$timeGreeting Import your INI-CET or USMLE modules to illuminate the towers."
            retention.currentCombo >= 5 -> "Outstanding ${retention.currentCombo}x diagnostic combo — keep the momentum locked."
            retention.todayMcqs == 0 -> "$timeGreeting ${dueFlashcards} FSRS cards due; start a focused block to extend your ${retention.streakDays}-day streak."
            else -> "${retention.todayMcqs} MCQs cleared today (${retention.totalXp} XP). ${15 - retention.todayMcqs.coerceAtMost(15)} left for today's XP bonus."
        }
    }

    OpticalFrostedGlassCard(
        modifier = modifier.fillMaxWidth(),
        accentColor = studio.primary,
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(if (isTablet) 18.dp else 14.dp),
        enableTilt3D = true
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Dr. Atlas 3D Photorealistic Attending Physician Avatar with Subtle Cyan Rim Aura
                Box(
                    modifier = Modifier
                        .size(if (isTablet) 74.dp else 62.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.36f),
                                    studio.primary.copy(alpha = 0.65f),
                                    Color.White.copy(alpha = 0.08f)
                                )
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .background(Color(0xFF070B14))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.render_dr_atlas_3d),
                        contentDescription = "Dr. Atlas — 3D Clinical Mentor",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Subtle live status indicator dot
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(5.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(studio.emerald)
                            .border(1.2.dp, Color(0xFF070B14), CircleShape)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Dr. Atlas",
                            fontFamily = NewsreaderFamily,
                            fontSize = if (isTablet) 20.sp else 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = studio.ink
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = studio.primary.copy(alpha = 0.16f),
                            border = BorderStroke(0.75.dp, studio.primary.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "LV.${retention.level} ${retention.rankTitle.uppercase()}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = studio.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.bodySmall,
                        color = studio.inkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.sp
                    )

                    // Crisp Architectural XP Progress Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { retention.levelProgress },
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = studio.primary,
                            trackColor = studio.track
                        )
                        Text(
                            text = "${retention.totalXp} XP",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = studio.ink
                        )
                    }
                }

                if (isTablet) {
                    OxygenPopButton(
                        text = "Daily Rounds",
                        onClick = onQuickRounds,
                        icon = Icons.Outlined.AutoAwesome,
                        accentColor = studio.primary,
                        compact = true
                    )
                }
            }

            // Cleanly aligned Telemetry & Quests Bar (Zero uneven shouldering)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MetricGlassChip(
                    icon = Icons.Outlined.LocalFireDepartment,
                    text = "${retention.streakDays}d Streak",
                    accent = studio.gold,
                    modifier = Modifier.weight(1f)
                )
                MetricGlassChip(
                    icon = Icons.Outlined.Shield,
                    text = "${retention.streakFreezes} Freeze",
                    accent = studio.primary,
                    modifier = Modifier.weight(1f)
                )
                val doneQuests = retention.quests.count { it.completed }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = studio.elevated.copy(alpha = 0.72f),
                    border = BorderStroke(0.75.dp, studio.border.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .weight(1.15f)
                        .clickable { questsExpanded = !questsExpanded }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.MilitaryTech,
                            contentDescription = null,
                            tint = studio.emerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Quests $doneQuests/${retention.quests.size}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = studio.ink,
                            maxLines = 1
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = if (questsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = "Toggle Daily Quests",
                            tint = studio.inkMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Expandable Daily Quests Drawer
            AnimatedVisibility(
                visible = questsExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    retention.quests.forEach { quest ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = studio.elevated.copy(alpha = 0.65f),
                            border = BorderStroke(
                                0.75.dp,
                                if (quest.completed) studio.emerald.copy(alpha = 0.5f) else studio.border.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (quest.completed) {
                                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = studio.emerald, modifier = Modifier.size(14.dp))
                                        }
                                        Text(
                                            text = quest.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = studio.ink
                                        )
                                    }
                                    Text(
                                        text = "${quest.current.coerceAtMost(quest.target)}/${quest.target} · +${quest.rewardXp} XP",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (quest.completed) studio.emerald else studio.gold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { quest.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = if (quest.completed) studio.emerald else studio.primary,
                                    trackColor = studio.track
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricGlassChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = studio.elevated.copy(alpha = 0.72f),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = text,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = studio.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
