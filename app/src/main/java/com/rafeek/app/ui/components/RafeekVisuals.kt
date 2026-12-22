package com.rafeek.app.ui.components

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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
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
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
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
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Calm animated olive tree & golden dawn lantern.
 * Grows with cumulative protective days + waves survived — NEVER resets on a slip!
 */
@Composable
fun CalmGrowthVisual(
    cumulativeDays: Int,
    wavesSurvived: Int,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "tree_life")
    val sway by inf.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            tween(4200, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "sway"
    )
    val glowPulse by inf.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            tween(3200, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "glow"
    )
    val growth = ((cumulativeDays * 0.06f) + (wavesSurvived * 0.03f)).coerceIn(0.18f, 1.0f)
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary

    Canvas(modifier = modifier.height(190.dp).fillMaxWidth()) {
        val w = size.width
        val h = size.height
        val baseX = w / 2f
        val baseY = h * 0.88f

        // Dawn lantern halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(gold.copy(alpha = glowPulse * 0.45f), Color.Transparent),
                center = Offset(baseX, h * 0.34f),
                radius = w * 0.36f
            ),
            radius = w * 0.36f,
            center = Offset(baseX, h * 0.34f)
        )

        // Ground hill
        val ground = Path().apply {
            moveTo(0f, h)
            quadraticTo(baseX, baseY - 22f, w, h)
            close()
        }
        drawPath(ground, color = primary.copy(alpha = 0.14f))

        // Glowing roots (always stay strong)
        val rootColor = gold.copy(alpha = 0.35f)
        drawLine(rootColor, Offset(baseX, baseY), Offset(baseX - 42f, baseY + 18f), 4f, StrokeCap.Round)
        drawLine(rootColor, Offset(baseX, baseY), Offset(baseX + 42f, baseY + 18f), 4f, StrokeCap.Round)

        // Swaying trunk & branches
        rotate(degrees = sway * 0.6f, pivot = Offset(baseX, baseY)) {
            val trunkTop = Offset(baseX, baseY - (72f + 42f * growth))
            drawLine(
                color = gold.copy(alpha = 0.78f),
                start = Offset(baseX, baseY),
                end = trunkTop,
                strokeWidth = 10f,
                cap = StrokeCap.Round
            )

            // Branch angles
            val leafCount = (5 + (growth * 14).toInt()).coerceAtMost(19)
            val branchSpread = 38f + 48f * growth
            drawLine(
                color = gold.copy(alpha = 0.65f),
                start = Offset(baseX, baseY - 46f * growth),
                end = Offset(baseX - branchSpread * 0.7f, trunkTop.y + 18f),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = gold.copy(alpha = 0.65f),
                start = Offset(baseX, baseY - 56f * growth),
                end = Offset(baseX + branchSpread * 0.7f, trunkTop.y + 14f),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )

            // Foliage canopy circles
            for (i in 0 until leafCount) {
                val angle = (i.toFloat() / leafCount) * 2f * PI.toFloat()
                val r = (18f + (i % 3) * 14f) * (0.65f + 0.4f * growth)
                val cx = trunkTop.x + cos(angle) * r * 1.35f
                val cy = trunkTop.y + sin(angle) * r * 0.85f
                val leafColor = if (i % 4 == 0) gold.copy(alpha = 0.52f) else primary.copy(alpha = 0.42f + (i % 3) * 0.14f)
                drawCircle(color = leafColor, radius = 14f + (i % 3) * 6f * growth, center = Offset(cx, cy))
            }
        }

        // Calm floating fireflies / light motes
        val motes = listOf(0.28f to 0.30f, 0.72f to 0.28f, 0.42f to 0.18f, 0.62f to 0.22f)
        motes.forEachIndexed { i, (mx, my) ->
            val drift = sin((sway + i) * 0.9f) * 8f
            drawCircle(
                color = gold.copy(alpha = 0.45f + (i % 2) * 0.25f),
                radius = 4f,
                center = Offset(w * mx, h * my + drift)
            )
        }
    }
}

/**
 * Breathing Wave Orb with 90-second countdown arc and smooth rhythmic expansion.
 */
@Composable
fun BreathingWaveOrb(
    secondsLeft: Int,
    totalSeconds: Int,
    isRunning: Boolean,
    phaseText: String,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "breath_orb")
    val breathScale by inf.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            tween(4000, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "breath_scale"
    )
    val scale = if (isRunning) breathScale else 0.88f
    val progress by animateFloatAsState(
        targetValue = if (totalSeconds > 0) (totalSeconds - secondsLeft).toFloat() / totalSeconds else 0f,
        animationSpec = tween(400, easing = LinearEasing),
        label = "arc_progress"
    )
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier.size(230.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f - 10f

            // Outer translucent breathing rings
            drawCircle(primary.copy(alpha = 0.10f), radius = maxR * scale, center = center)
            drawCircle(primary.copy(alpha = 0.16f), radius = maxR * 0.82f * scale, center = center)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(gold.copy(alpha = 0.30f), primary.copy(alpha = 0.22f)),
                    center = center,
                    radius = maxR * 0.65f * scale
                ),
                radius = maxR * 0.65f * scale,
                center = center
            )

            // Progress arc
            drawArc(
                color = primary.copy(alpha = 0.22f),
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
 * Interactive touchable Arabic Emotion Wheel (Canvas radial segments + sub-feelings chips).
 */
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

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(210.dp)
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
                categories.forEachIndexed { idx, cat ->
                    val isSelected = selectedCategory?.name == cat.name
                    val color = Color(cat.colorHex).copy(alpha = if (isSelected) 0.92f else 0.42f)
                    drawArc(
                        color = color,
                        startAngle = -90f + idx * slice + 2f,
                        sweepAngle = slice - 4f,
                        useCenter = true,
                        topLeft = Offset(if (isSelected) 0f else 8f, if (isSelected) 0f else 8f),
                        size = Size(
                            size.width - if (isSelected) 0f else 16f,
                            size.height - if (isSelected) 0f else 16f
                        )
                    )
                }
                drawCircle(
                    color = Color(0xFF0A1416),
                    radius = size.minDimension * 0.24f
                )
            }
            Text(
                text = selectedCategory?.name ?: "اختر\nشعورك",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            categories.take(3).forEach { cat ->
                val sel = selectedCategory?.name == cat.name
                ChipSelect(cat.name, sel, Color(cat.colorHex)) { onSelectCategory(cat) }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            categories.drop(3).forEach { cat ->
                val sel = selectedCategory?.name == cat.name
                ChipSelect(cat.name, sel, Color(cat.colorHex)) { onSelectCategory(cat) }
            }
        }

        if (selectedCategory != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "أدق شعور الآن:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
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

/**
 * Compassionate 28-day habit heatmap.
 * Slip days are neutral slate with a gentle amber dot when a return action was taken.
 */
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

/**
 * Descriptive 7x24 wave/trigger occurrence heatmap (no invented risk score).
 */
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

/**
 * Short calming distraction mini-game for the 20-minute Wave extension.
 * User taps the glowing ripple circle to redirect impulsive loops.
 */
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
