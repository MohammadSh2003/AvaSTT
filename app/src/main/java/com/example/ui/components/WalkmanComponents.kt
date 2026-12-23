package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.WalkmanBlue
import com.example.ui.theme.WalkmanCyan
import com.example.ui.theme.WalkmanMidnight
import com.example.ui.theme.WalkmanNavy
import com.example.ui.theme.WalkmanOutline
import com.example.ui.theme.WalkmanPink
import com.example.ui.theme.WalkmanPurple
import com.example.ui.theme.WalkmanRoyalBlue
import com.example.ui.theme.WalkmanSurface
import com.example.ui.theme.WalkmanTextMuted
import com.example.ui.theme.WalkmanTextPrimary
import com.example.ui.theme.WalkmanVoid
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen Sony Ericsson Walkman midnight navy ambient backdrop with cached
 * blue, purple, and pink luminous radial halos.
 */
@Composable
fun WalkmanBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val bgBrush = Brush.verticalGradient(
                    colors = listOf(WalkmanMidnight, WalkmanVoid, Color(0xFF060916))
                )
                val blueCenter = Offset(size.width * 0.2f, size.height * 0.12f)
                val blueRadius = size.width * 0.72f
                val blueBrush = Brush.radialGradient(
                    colors = listOf(WalkmanBlue.copy(alpha = 0.14f), Color.Transparent),
                    center = blueCenter,
                    radius = blueRadius
                )
                val purpleCenter = Offset(size.width * 0.55f, size.height * 0.25f)
                val purpleRadius = size.width * 0.78f
                val purpleBrush = Brush.radialGradient(
                    colors = listOf(WalkmanPurple.copy(alpha = 0.16f), Color.Transparent),
                    center = purpleCenter,
                    radius = purpleRadius
                )
                val pinkCenter = Offset(size.width * 0.85f, size.height * 0.35f)
                val pinkRadius = size.width * 0.6f
                val pinkBrush = Brush.radialGradient(
                    colors = listOf(WalkmanPink.copy(alpha = 0.11f), Color.Transparent),
                    center = pinkCenter,
                    radius = pinkRadius
                )
                onDrawBehind {
                    drawRect(brush = bgBrush)
                    drawCircle(brush = blueBrush, radius = blueRadius, center = blueCenter)
                    drawCircle(brush = purpleBrush, radius = purpleRadius, center = purpleCenter)
                    drawCircle(brush = pinkBrush, radius = pinkRadius, center = pinkCenter)
                }
            }
    ) {
        content()
    }
}

private const val ORB_RING_STEPS = 40
private val ORB_THETA = FloatArray(ORB_RING_STEPS + 1) { i ->
    (i.toFloat() / ORB_RING_STEPS) * (2f * PI.toFloat())
}
private val ORB_COS = FloatArray(ORB_RING_STEPS + 1) { i -> cos(ORB_THETA[i]) }
private val ORB_SIN = FloatArray(ORB_RING_STEPS + 1) { i -> sin(ORB_THETA[i]) }

/**
 * Iconic Walkman-inspired glowing microphone orb with concentric organic
 * blue -> purple -> pink layered wave rings reacting live to RMS amplitude.
 * Optimized to avoid per-frame Path/Brush allocations and keep the first frame instant.
 */
@Composable
fun WalkmanMicOrb(
    isListening: Boolean,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "walkman_wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isListening) 2400 else 6500,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    val breath by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    val animatedRms by animateFloatAsState(
        targetValue = if (isListening) rmsLevel.coerceIn(0.18f, 1f) else 0f,
        animationSpec = spring(stiffness = 220f),
        label = "rms"
    )

    val reusablePath = remember { Path() }
    val strokeIdle = remember { Stroke(width = 1.4f) }
    val strokeActive = remember { Stroke(width = 2.2f) }
    val ringBaseColors = remember {
        listOf(
            WalkmanBlue.copy(alpha = 0.22f),
            WalkmanRoyalBlue.copy(alpha = 0.24f),
            WalkmanPurple.copy(alpha = 0.26f),
            WalkmanPink.copy(alpha = 0.22f),
            WalkmanCyan.copy(alpha = 0.25f)
        )
    }

    Box(
        modifier = modifier.size(260.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val scale = if (isListening) 1f + animatedRms * 0.06f else breath
                    scaleX = scale
                    scaleY = scale
                }
                .drawWithCache {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension / 2f
                    val ringFillBrushes = ringBaseColors.map { color ->
                        Brush.sweepGradient(
                            colors = listOf(
                                color,
                                WalkmanPurple.copy(alpha = 0.16f),
                                WalkmanPink.copy(alpha = 0.22f),
                                WalkmanBlue.copy(alpha = 0.18f),
                                color
                            ),
                            center = center
                        )
                    }
                    val auraIdle = Brush.radialGradient(
                        colors = listOf(
                            WalkmanPurple.copy(alpha = 0.45f),
                            WalkmanBlue.copy(alpha = 0.20f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = maxR * 0.56f
                    )
                    val auraActive = Brush.radialGradient(
                        colors = listOf(
                            WalkmanPink.copy(alpha = 0.55f),
                            WalkmanBlue.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = maxR * 0.58f
                    )

                    onDrawBehind {
                        val ringCount = if (isListening) 5 else 4
                        val wobbleAmp = maxR * if (isListening) 0.045f + animatedRms * 0.05f else 0.022f
                        val activeStroke = if (isListening) strokeActive else strokeIdle

                        for (ring in 0 until ringCount) {
                            val baseRadius = maxR * (0.50f + ring * 0.095f)
                            val lobes = 5 + (ring % 3)
                            val ringPhase = phase + ring * 0.85f

                            reusablePath.reset()
                            for (i in 0..ORB_RING_STEPS) {
                                val theta = ORB_THETA[i]
                                val wave = sin(theta * lobes + ringPhase) * wobbleAmp +
                                    cos(theta * 3f - ringPhase * 0.7f) * (wobbleAmp * 0.4f)
                                val r = baseRadius + wave
                                val x = center.x + r * ORB_COS[i]
                                val y = center.y + r * ORB_SIN[i]
                                if (i == 0) reusablePath.moveTo(x, y) else reusablePath.lineTo(x, y)
                            }
                            reusablePath.close()

                            drawPath(path = reusablePath, brush = ringFillBrushes[ring])
                            drawPath(
                                path = reusablePath,
                                color = ringBaseColors[ring].copy(alpha = if (isListening) 0.52f else 0.36f),
                                style = activeStroke
                            )
                        }

                        drawCircle(
                            brush = if (isListening) auraActive else auraIdle,
                            radius = maxR * if (isListening) 0.58f else 0.56f,
                            center = center
                        )
                    }
                }
        )

        // Tactile glowing center microphone sphere (large > 48.dp touch target)
        Box(
            modifier = Modifier
                .size(116.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = if (isListening) {
                            listOf(WalkmanBlue, WalkmanPurple, WalkmanPink)
                        } else {
                            listOf(
                                WalkmanRoyalBlue.copy(alpha = 0.92f),
                                WalkmanPurple.copy(alpha = 0.92f),
                                WalkmanPink.copy(alpha = 0.72f)
                            )
                        }
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.55f),
                            WalkmanBlue.copy(alpha = 0.35f),
                            WalkmanPink.copy(alpha = 0.55f)
                        )
                    ),
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = Color.White, bounded = true),
                    onClick = onClick
                )
                .testTag("mic_orb_button"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(98.dp)
                    .clip(CircleShape)
                    .background(WalkmanMidnight.copy(alpha = if (isListening) 0.36f else 0.58f)),
                contentAlignment = Alignment.Center
            ) {
                if (isListening) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LiveEqualizerBars(rmsLevel = animatedRms)
                        Spacer(modifier = Modifier.height(6.dp))
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = "توقف ضبط",
                            tint = WalkmanTextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "شروع ضبط صدا",
                        tint = WalkmanTextPrimary,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveEqualizerBars(rmsLevel: Float) {
    val infinite = rememberInfiniteTransition(label = "eq")
    val tick by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "eq_tick"
    )
    val barBrush = remember {
        Brush.verticalGradient(listOf(WalkmanCyan, WalkmanPurple, WalkmanPink))
    }
    Canvas(modifier = Modifier.size(width = 48.dp, height = 28.dp)) {
        val bars = 7
        val gap = 4.dp.toPx()
        val barWidth = (size.width - gap * (bars - 1)) / bars
        for (i in 0 until bars) {
            val weight = 0.45f + 0.55f * ((sin(tick * 1.4f + i * 0.9f) + 1f) / 2f)
            val h = (size.height * (0.28f + rmsLevel * 0.72f) * weight).coerceIn(5f, size.height)
            val x = i * (barWidth + gap)
            val y = (size.height - h) / 2f
            drawRoundRect(
                brush = barBrush,
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Compact decorative Walkman audio waveform ribbon.
 */
@Composable
fun WalkmanWaveRibbon(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .drawWithCache {
                val midY = size.height / 2f
                val barCount = 44
                val step = size.width / barCount
                val bars = (0 until barCount).map { i ->
                    val norm = i.toFloat() / barCount
                    val env = sin(norm * PI).toFloat()
                    val h = (size.height * (0.14f + 0.76f * env * (0.5f + 0.5f * kotlin.math.abs(sin(i * 0.75f)))))
                    val color = when {
                        norm < 0.35f -> WalkmanBlue
                        norm < 0.7f -> WalkmanPurple
                        else -> WalkmanPink
                    }.copy(alpha = 0.55f + env * 0.35f)
                    Triple(Offset(i * step + step * 0.25f, midY - h / 2f), Size(step * 0.45f, h), color)
                }
                onDrawBehind {
                    val radius = CornerRadius(3f, 3f)
                    for ((topLeft, rectSize, color) in bars) {
                        drawRoundRect(color = color, topLeft = topLeft, size = rectSize, cornerRadius = radius)
                    }
                }
            }
    )
}

enum class BottomNavTab(
    val route: String,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
) {
    LISTEN("listen", "ضبط", Icons.Filled.GraphicEq, Icons.Outlined.Mic),
    HISTORY("history", "آرشیو", Icons.Filled.History, Icons.Outlined.History),
    SETTINGS("settings", "تنظیمات", Icons.Filled.Settings, Icons.Outlined.Settings)
}

/**
 * Floating pill-shaped dark glass navigation bar matching the reference design.
 * Explicitly respects WindowInsets.navigationBars.
 */
@Composable
fun WalkmanBottomNavBar(
    currentRoute: String,
    onSelect: (BottomNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        WalkmanVoid.copy(alpha = 0.88f),
                        WalkmanVoid
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            WalkmanOutline.copy(alpha = 0.6f),
                            WalkmanPurple.copy(alpha = 0.35f),
                            WalkmanOutline.copy(alpha = 0.6f)
                        )
                    ),
                    shape = RoundedCornerShape(30.dp)
                ),
            shape = RoundedCornerShape(30.dp),
            color = WalkmanNavy.copy(alpha = 0.94f),
            tonalElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavTab.entries.forEach { tab ->
                    val selected = currentRoute == tab.route
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                if (selected) {
                                    Brush.horizontalGradient(
                                        listOf(
                                            WalkmanRoyalBlue.copy(alpha = 0.42f),
                                            WalkmanPurple.copy(alpha = 0.36f)
                                        )
                                    )
                                } else {
                                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                }
                            )
                            .clickable(onClick = { onSelect(tab) })
                            .testTag("nav_${tab.route}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                contentDescription = tab.label,
                                tint = if (selected) WalkmanBlue else WalkmanTextMuted,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) WalkmanTextPrimary else WalkmanTextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reusable Walkman glass card container.
 */
@Composable
fun WalkmanGlassCard(
    modifier: Modifier = Modifier,
    accentBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val borderBrush = if (accentBorder) {
        Brush.linearGradient(
            listOf(
                WalkmanBlue.copy(alpha = 0.55f),
                WalkmanPurple.copy(alpha = 0.45f),
                WalkmanPink.copy(alpha = 0.45f)
            )
        )
    } else {
        Brush.linearGradient(listOf(WalkmanOutline.copy(alpha = 0.65f), WalkmanOutline.copy(alpha = 0.35f)))
    }
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, borderBrush, RoundedCornerShape(20.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(20.dp),
        color = WalkmanSurface.copy(alpha = 0.86f)
    ) {
        content()
    }
}

fun formatDuration(seconds: Int): String {
    val m = (seconds / 60).coerceAtLeast(0)
    val s = (seconds % 60).coerceAtLeast(0)
    return "%02d:%02d".format(m, s)
}

fun formatRemainingTrial(seconds: Int, isPurchased: Boolean): String {
    if (isPurchased) return "نسخه کامل فعال"
    return "${formatDuration(seconds)} رایگان"
}
