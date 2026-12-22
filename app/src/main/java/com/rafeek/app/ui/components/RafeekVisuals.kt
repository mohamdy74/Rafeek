package com.rafeek.app.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafeek.app.core.content.EmotionCategory
import com.rafeek.app.domain.DayTone
import com.rafeek.app.domain.HeatmapDayCell
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    // Lightweight single Surface (avoids double overdraw border layers during scroll)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

/**
 * Lush, lightweight Dawn Olive Tree & Crescent visual.
 * Uses static cached geometry (zero 60fps infinite redraw lag while scrolling!).
 */
@Composable
fun CalmGrowthVisual(
    cumulativeDays: Int,
    wavesSurvived: Int,
    modifier: Modifier = Modifier
) {
    val growth = ((cumulativeDays * 0.05f) + (wavesSurvived * 0.025f)).coerceIn(0.28f, 1.0f)
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val bg = MaterialTheme.colorScheme.surface

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(175.dp)
            .clip(RoundedCornerShape(18.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val baseX = w / 2f
            val baseY = h * 0.85f

            // Calm dawn sky gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.14f),
                        gold.copy(alpha = 0.08f),
                        bg
                    )
                )
            )

            // Soft lantern halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(gold.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(baseX, h * 0.38f),
                    radius = w * 0.36f
                ),
                radius = w * 0.36f,
                center = Offset(baseX, h * 0.38f)
            )

            // Subtle crescent moon in upper corner
            val moonCenter = Offset(w * 0.18f, h * 0.26f)
            drawCircle(color = gold.copy(alpha = 0.85f), radius = 16f, center = moonCenter)
            drawCircle(color = primary.copy(alpha = 0.24f), radius = 16f, center = moonCenter + Offset(7f, -4f))
            drawCircle(color = bg.copy(alpha = 0.92f), radius = 14f, center = moonCenter + Offset(6f, -3f))

            // Rolling ground hills
            val backHill = Path().apply {
                moveTo(0f, h)
                lineTo(0f, baseY - 12f)
                quadraticTo(w * 0.28f, baseY - 38f, w * 0.62f, baseY - 8f)
                quadraticTo(w * 0.82f, baseY + 6f, w, baseY - 20f)
                lineTo(w, h)
                close()
            }
            drawPath(backHill, color = primary.copy(alpha = 0.10f))

            val frontHill = Path().apply {
                moveTo(0f, h)
                lineTo(0f, baseY + 6f)
                quadraticTo(baseX, baseY - 22f, w, baseY + 8f)
                lineTo(w, h)
                close()
            }
            drawPath(frontHill, color = primary.copy(alpha = 0.20f))

            // Glowing roots
            val rootColor = gold.copy(alpha = 0.45f)
            drawLine(rootColor, Offset(baseX, baseY - 2f), Offset(baseX - 48f, baseY + 14f), 3.5f, StrokeCap.Round)
            drawLine(rootColor, Offset(baseX, baseY - 2f), Offset(baseX + 48f, baseY + 14f), 3.5f, StrokeCap.Round)

            // Trunk & symmetric olive branches
            val trunkHeight = 56f + 36f * growth
            val trunkTop = Offset(baseX, baseY - trunkHeight)
            drawLine(gold.copy(alpha = 0.86f), Offset(baseX, baseY), trunkTop, 9f, StrokeCap.Round)
            drawLine(gold.copy(alpha = 0.72f), Offset(baseX, baseY - trunkHeight * 0.48f), Offset(baseX - 38f * growth - 12f, trunkTop.y + 18f), 4.5f, StrokeCap.Round)
            drawLine(gold.copy(alpha = 0.72f), Offset(baseX, baseY - trunkHeight * 0.56f), Offset(baseX + 38f * growth + 12f, trunkTop.y + 14f), 4.5f, StrokeCap.Round)

            // Lush olive canopy
            val leafCount = 9 + (growth * 10).toInt()
            for (i in 0 until leafCount) {
                val angle = (i.toFloat() / leafCount) * 2f * PI.toFloat()
                val rx = (22f + (i % 3) * 16f) * (0.72f + 0.35f * growth)
                val ry = (14f + (i % 2) * 14f) * (0.72f + 0.35f * growth)
                val cx = trunkTop.x + cos(angle) * rx * 1.25f
                val cy = trunkTop.y + sin(angle) * ry * 0.9f
                val color = if (i % 4 == 0) gold.copy(alpha = 0.48f) else primary.copy(alpha = 0.42f + (i % 3) * 0.14f)
                drawCircle(color = color, radius = 15f + (i % 3) * 5f, center = Offset(cx, cy))
            }

            // Quiet stars / light motes
            listOf(0.76f to 0.22f, 0.86f to 0.36f, 0.34f to 0.18f, 0.65f to 0.16f).forEachIndexed { idx, (sx, sy) ->
                drawCircle(
                    color = gold.copy(alpha = 0.55f + (idx % 2) * 0.25f),
                    radius = if (idx % 2 == 0) 3.5f else 2.2f,
                    center = Offset(w * sx, h * sy)
                )
            }
        }
    }
}

/**
 * Breathing Wave Orb that ONLY animates while running (prevents idle scroll lag!).
 */
@Composable
fun BreathingWaveOrb(
    secondsLeft: Int,
    totalSeconds: Int,
    isRunning: Boolean,
    phaseText: String,
    modifier: Modifier = Modifier
) {
    val scale = if (isRunning) {
        val inf = rememberInfiniteTransition(label = "breath_orb")
        val anim by inf.animateFloat(
            initialValue = 0.80f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                tween(4000, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "breath_scale"
        )
        anim
    } else {
        0.88f
    }

    val progress by animateFloatAsState(
        targetValue = if (totalSeconds > 0) (totalSeconds - secondsLeft).toFloat() / totalSeconds else 0f,
        animationSpec = tween(350, easing = LinearEasing),
        label = "arc_progress"
    )
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier.size(220.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f - 10f

            drawCircle(primary.copy(alpha = 0.10f), radius = maxR * scale, center = center)
            drawCircle(primary.copy(alpha = 0.17f), radius = maxR * 0.80f * scale, center = center)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(gold.copy(alpha = 0.28f), primary.copy(alpha = 0.20f)),
                    center = center,
                    radius = maxR * 0.64f * scale
                ),
                radius = maxR * 0.64f * scale,
                center = center
            )

            drawArc(
                color = primary.copy(alpha = 0.20f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(10f, 10f),
                size = Size(size.width - 20f, size.height - 20f),
                style = Stroke(width = 10f, cap = StrokeCap.Round)
            )
            drawArc(
                color = if (secondsLeft <= 0) gold else primary,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = Offset(10f, 10f),
                size = Size(size.width - 20f, size.height - 20f),
                style = Stroke(width = 10f, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val mins = secondsLeft / 60
            val secs = secondsLeft % 60
            Text(
                text = "%02d:%02d".format(mins, secs),
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = phaseText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Interactive Arabic Emotion Wheel WITH crisp Arabic labels drawn directly on every wedge!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArabicEmotionWheel(
    categories: List<EmotionCategory>,
    selectedCategory: EmotionCategory?,
    selectedSubFeeling: String,
    onSelectCategory: (EmotionCategory) -> Unit,
    onSelectSubFeeling: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val centerBg = MaterialTheme.colorScheme.background
    val labelPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.White.toArgb()
            textAlign = Paint.Align.CENTER
            textSize = with(density) { 12.sp.toPx() }
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(236.dp)
                .pointerInput(categories) {
                    detectTapGestures { offset ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = offset.x - cx
                        val dy = offset.y - cy
                        var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                        if (angle < 0f) angle += 360f
                        val shifted = (angle + 90f) % 360f
                        val slice = 360f / categories.size
                        val idx = (shifted / slice).toInt().coerceIn(0, categories.lastIndex)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectCategory(categories[idx])
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val slice = 360f / categories.size
                val radius = size.minDimension / 2f
                val cx = size.width / 2f
                val cy = size.height / 2f

                categories.forEachIndexed { idx, cat ->
                    val isSelected = selectedCategory?.name == cat.name
                    val color = Color(cat.colorHex).copy(alpha = if (isSelected) 0.95f else 0.50f)
                    val inset = if (isSelected) 0f else 8f
                    val startAngle = -90f + idx * slice
                    drawArc(
                        color = color,
                        startAngle = startAngle + 2f,
                        sweepAngle = slice - 4f,
                        useCenter = true,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f)
                    )

                    // Draw crisp Arabic label directly inside each slice
                    val midAngleRad = Math.toRadians((startAngle + slice / 2f).toDouble())
                    val labelR = radius * 0.64f
                    val lx = cx + (cos(midAngleRad) * labelR).toFloat()
                    val ly = cy + (sin(midAngleRad) * labelR).toFloat() + 6f
                    val shortLabel = cat.name.substringBefore("/")
                    drawContext.canvas.nativeCanvas.drawText(shortLabel, lx, ly, labelPaint)
                }

                // Inner center disc
                drawCircle(color = centerBg, radius = radius * 0.31f, center = Offset(cx, cy))
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = radius * 0.31f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2f)
                )
            }
            Text(
                text = selectedCategory?.name?.replace("/", "\n") ?: "اضغط\nشعورك",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
        }

        if (selectedCategory != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "أدق وصف لشعورك:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                selectedCategory.subFeelings.forEach { sub ->
                    ChipSelect(sub, selectedSubFeeling == sub, MaterialTheme.colorScheme.secondary) {
                        onSelectSubFeeling(sub)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipSelect(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
        label = "chip_bg"
    )
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, if (selected) accent else Color.Transparent, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun CompassionateHeatmap(
    cells: List<HeatmapDayCell>,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val neutral = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        val rows = cells.chunked(7)
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { cell ->
                    val bg = when (cell.tone) {
                        DayTone.UNLOGGED -> neutral.copy(alpha = 0.45f)
                        DayTone.PROTECTIVE_LIGHT -> primary.copy(alpha = 0.40f)
                        DayTone.PROTECTIVE_STRONG -> primary.copy(alpha = 0.88f)
                        DayTone.SLIP_NEUTRAL -> Color(0xFF4B5C61)
                        DayTone.SLIP_WITH_RETURN -> Color(0xFF566B70)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(bg),
                        contentAlignment = Alignment.Center
                    ) {
                        if (cell.tone == DayTone.SLIP_WITH_RETURN) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(gold, CircleShape)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LegendDot(primary.copy(alpha = 0.88f), "يوم حامٍ")
            LegendDot(primary.copy(alpha = 0.40f), "خطوة")
            LegendDot(Color(0xFF566B70), "زلة محايدة")
            LegendDot(gold, "فعل رجوع")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(9.dp).background(color, RoundedCornerShape(3.dp)))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun DescriptiveRiskHeatmap(
    matrix: List<List<Int>>,
    modifier: Modifier = Modifier
) {
    val dayNames = listOf("س", "ح", "ن", "ث", "ر", "خ", "ج")
    val maxVal = matrix.flatten().maxOrNull()?.coerceAtLeast(1) ?: 1
    val accent = MaterialTheme.colorScheme.secondary

    Column(modifier = modifier.fillMaxWidth()) {
        matrix.forEachIndexed { rowIdx, cols ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = dayNames.getOrElse(rowIdx) { "" },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 6.dp)
                )
                cols.forEach { count ->
                    val alpha = if (count == 0) 0.14f else (0.30f + 0.70f * count.toFloat() / maxVal)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (count == 0) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha) else accent.copy(alpha = alpha))
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("00:00", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("12:00", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("20:00–23:00", style = MaterialTheme.typography.labelMedium, color = accent)
        }
    }
}

@Composable
fun FocusRippleGame(
    onGoalReached: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var taps by remember { mutableIntStateOf(0) }
    var targetX by remember { mutableStateOf(0.5f) }
    var targetY by remember { mutableStateOf(0.5f) }
    val animX by animateFloatAsState(targetX, spring(stiffness = 220f), label = "gx")
    val animY by animateFloatAsState(targetY, spring(stiffness = 220f), label = "gy")
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary

    LaunchedEffect(taps) {
        if (taps == 12) onGoalReached()
    }

    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "المس الدائرة المضيئة بهدوء مع تنفسك ($taps / 12)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.background)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val cx = animX * size.width
                        val cy = animY * size.height
                        val dist = kotlin.math.hypot(offset.x - cx, offset.y - cy)
                        if (dist <= 65f) {
                            taps += 1
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            targetX = 0.16f + Random.nextFloat() * 0.68f
                            targetY = 0.22f + Random.nextFloat() * 0.56f
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(animX * size.width, animY * size.height)
                drawCircle(primary.copy(alpha = 0.18f), radius = 48f, center = c)
                drawCircle(primary.copy(alpha = 0.35f), radius = 34f, center = c)
                drawCircle(if (taps >= 12) gold else primary, radius = 22f, center = c)
            }
        }
    }
}
