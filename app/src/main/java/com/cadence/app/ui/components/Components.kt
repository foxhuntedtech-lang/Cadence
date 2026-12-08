package com.cadence.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cadence.app.data.DayActivityPoint
import com.cadence.app.ui.theme.BarInactive
import com.cadence.app.ui.theme.CardBorder
import com.cadence.app.ui.theme.CardDark
import com.cadence.app.ui.theme.CardDarkElevated
import com.cadence.app.ui.theme.InkOnSage
import com.cadence.app.ui.theme.MutedOnSage
import com.cadence.app.ui.theme.PillBorder
import com.cadence.app.ui.theme.SageBright
import com.cadence.app.ui.theme.SageMid
import com.cadence.app.ui.theme.SageSurface
import com.cadence.app.ui.theme.TextLight
import com.cadence.app.ui.theme.TextMuted
import java.time.format.TextStyle
import java.util.Locale

/**
 * Geometric layered Cadence logo mark (inspired by the architectural isometric mark + micrographic precision).
 */
@Composable
fun CadenceLogoMark(size: Dp = 30.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Back outlined tilted capsule/parallelogram
        val backPath = Path().apply {
            moveTo(w * 0.24f, h * 0.18f)
            lineTo(w * 0.68f, h * 0.18f)
            lineTo(w * 0.52f, h * 0.82f)
            lineTo(w * 0.08f, h * 0.82f)
            close()
        }
        drawPath(
            path = backPath,
            color = TextMuted.copy(alpha = 0.75f),
            style = Stroke(width = 1.3.dp.toPx())
        )

        // Front solid pale-sage offset geometric block
        val frontPath = Path().apply {
            moveTo(w * 0.54f, h * 0.30f)
            lineTo(w * 0.92f, h * 0.30f)
            lineTo(w * 0.78f, h * 0.76f)
            lineTo(w * 0.40f, h * 0.76f)
            close()
        }
        drawPath(
            path = frontPath,
            color = SageSurface
        )
    }
}

/**
 * Sleek pill toggle switch matching the reference dashboard UI.
 */
@Composable
fun CadencePillSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) SageSurface else Color(0xFF222723),
        animationSpec = tween(180),
        label = "switchTrack"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) InkOnSage else TextMuted,
        animationSpec = tween(180),
        label = "switchThumb"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 3.dp,
        animationSpec = tween(180),
        label = "switchOffset"
    )

    Box(
        modifier = modifier
            .width(42.dp)
            .height(24.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .border(
                width = 1.dp,
                color = if (checked) SageSurface else PillBorder,
                shape = RoundedCornerShape(50)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(18.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

/**
 * Standard dark architectural Bento card with 1dp hairline border.
 */
@Composable
fun BentoDarkCard(
    modifier: Modifier = Modifier,
    borderColor: Color = CardBorder,
    padding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CardDark,
        modifier = modifier
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .then(
                if (onClick != null) {
                    Modifier.clip(RoundedCornerShape(20.dp)).clickable { onClick() }
                } else {
                    Modifier
                }
            )
    ) {
        Box(modifier = Modifier.padding(padding)) {
            content()
        }
    }
}

/**
 * High-contrast Pale Sage-Mint (#DCE7DC) Bento card with deep carbon typography.
 */
@Composable
fun BentoSageCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SageSurface,
        modifier = modifier.then(
            if (onClick != null) {
                Modifier.clip(RoundedCornerShape(20.dp)).clickable { onClick() }
            } else {
                Modifier
            }
        )
    ) {
        Box(modifier = Modifier.padding(padding)) {
            content()
        }
    }
}

/**
 * Minimalist 1dp hairline pill button (like "Change module" / "Week ↓").
 */
@Composable
fun PillOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onSageBackground: Boolean = false
) {
    val bgColor = when {
        onSageBackground && selected -> InkOnSage
        onSageBackground -> Color.Transparent
        selected -> SageSurface
        else -> Color.Transparent
    }
    val borderCol = when {
        onSageBackground -> InkOnSage.copy(alpha = 0.35f)
        selected -> SageSurface
        else -> PillBorder
    }
    val txtColor = when {
        onSageBackground && selected -> SageSurface
        onSageBackground -> InkOnSage
        selected -> InkOnSage
        else -> TextLight
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderCol, RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 13.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = txtColor,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

/**
 * Thin vertical micro-bar equalizer chart matching the reference energy consumption waveforms.
 */
@Composable
fun VerticalMicroBarChart(
    values: List<Int>,
    highlightActiveTail: Boolean = true,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(54.dp)
) {
    // Condense 24 values into 16 crisp micro-bars, with an architectural baseline profile when all 0
    val bars = remember(values) {
        val raw = if (values.size >= 16) {
            List(16) { idx ->
                val start = (idx * values.size) / 16
                val end = (((idx + 1) * values.size) / 16).coerceAtLeast(start + 1)
                values.subList(start, end.coerceAtMost(values.size)).sum()
            }
        } else {
            List(16) { idx -> values.getOrElse(idx) { 0 } }
        }
        val maxVal = raw.maxOrNull()?.coerceAtLeast(1) ?: 1
        val hasAnyData = raw.any { it > 0 }
        val subtlePattern = listOf(
            0.28f, 0.22f, 0.35f, 0.26f, 0.42f, 0.30f, 0.25f, 0.38f,
            0.48f, 0.56f, 0.68f, 0.82f, 0.74f, 0.88f, 0.66f, 0.58f
        )
        raw.mapIndexed { index, v ->
            if (hasAnyData) {
                val ratio = if (v == 0) 0.18f else (0.28f + 0.72f * (v.toFloat() / maxVal))
                ratio to (v > 0)
            } else {
                subtlePattern[index] to (highlightActiveTail && index >= 10)
            }
        }
    }

    Canvas(modifier = modifier) {
        val count = bars.size
        if (count == 0) return@Canvas
        val barWidth = 2.2.dp.toPx()
        val totalBarsWidth = barWidth * count
        val gap = ((size.width - totalBarsWidth) / (count - 1).coerceAtLeast(1)).coerceAtLeast(1f)

        bars.forEachIndexed { i, (heightFraction, isHighlighted) ->
            val h = (size.height * heightFraction.coerceIn(0.15f, 1f))
            val x = i * (barWidth + gap)
            val y = size.height - h
            drawRoundRect(
                color = if (isHighlighted) SageSurface else BarInactive,
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Architectural micrographic isometric wireframe reticle (inspired by the "Green connections" card graphic).
 */
@Composable
fun MicrographicWireframeGraphic(
    active: Boolean,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(74.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        val gridColor = if (active) SageMid.copy(alpha = 0.28f) else BarInactive
        val accentColor = if (active) SageSurface else TextMuted.copy(alpha = 0.45f)

        // Isometric wireframe room/prism lines
        val rx = w * 0.36f
        val ry = h * 0.38f
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

        // Outer isometric diamond frame
        val top = Offset(cx, cy - ry)
        val right = Offset(cx + rx, cy - ry * 0.2f)
        val bottom = Offset(cx, cy + ry)
        val left = Offset(cx - rx, cy - ry * 0.2f)

        drawLine(gridColor, top, right, strokeWidth = 1.dp.toPx())
        drawLine(gridColor, right, bottom, strokeWidth = 1.dp.toPx())
        drawLine(gridColor, bottom, left, strokeWidth = 1.dp.toPx())
        drawLine(gridColor, left, top, strokeWidth = 1.dp.toPx())
        drawLine(gridColor, top, bottom, strokeWidth = 0.8.dp.toPx(), pathEffect = dash)
        drawLine(gridColor, left, right, strokeWidth = 0.8.dp.toPx(), pathEffect = dash)

        // Glowing central cadence rings
        drawCircle(
            color = accentColor.copy(alpha = if (active) 0.16f else 0.06f),
            radius = h * 0.32f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = accentColor,
            radius = h * 0.20f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.3.dp.toPx())
        )
        drawCircle(
            color = accentColor,
            radius = 3.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
}

/**
 * 7-day report strip with localized weekday headers, thin vertical dividers,
 * tabular counts, and bottom pale-sage highlight bar under Today.
 */
@Composable
fun WeeklyReportStrip(
    days: List<DayActivityPoint>,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    val locale = Locale.getDefault()
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEachIndexed { index, point ->
                val dayLabel = remember(point.date, locale) {
                    point.date.dayOfWeek
                        .getDisplayName(TextStyle.SHORT, locale)
                        .replace(".", "")
                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
                        .take(3)
                }

                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (index > 0) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(46.dp)
                                .background(
                                    if (point.isToday) SageSurface.copy(alpha = 0.45f) else CardBorder
                                )
                        )
                    }
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .fillMaxWidth()
                    ) {
                        Text(
                            text = dayLabel,
                            color = if (point.isToday) TextLight else TextMuted,
                            fontSize = 11.sp,
                            fontWeight = if (point.isToday) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${point.attempts}",
                            color = if (point.isToday) SageBright else TextMuted,
                            fontSize = 14.sp,
                            fontWeight = if (point.isToday) FontWeight.SemiBold else FontWeight.Normal
                        )
                        Text(
                            text = "${point.avoided}✓",
                            color = if (point.isToday) SageMid else TextMuted.copy(alpha = 0.7f),
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Bottom bar track with pale-sage active block under Today (exact match to "Detailed report")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(CardDarkElevated)
        ) {
            days.forEach { point ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            when {
                                point.isToday -> SageSurface
                                point.attempts > 0 -> SageMid.copy(alpha = 0.35f)
                                else -> Color.Transparent
                            }
                        )
                )
            }
        }
    }
}

/**
 * Connected timeline nodes (○──●──●──●) for inside the Pale Sage-Mint card.
 */
@Composable
fun ConnectedAppsNodeTimeline(
    items: List<Pair<String, Int>>,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        items.take(4).forEachIndexed { index, (label, count) ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Horizontal connecting dashed/hairline behind node
                    if (items.size > 1) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                        ) {
                            val startX = if (index == 0) size.width / 2f else 0f
                            val endX = if (index == items.take(4).lastIndex) size.width / 2f else size.width
                            drawLine(
                                color = InkOnSage.copy(alpha = 0.28f),
                                start = Offset(startX, size.height / 2f),
                                end = Offset(endX, size.height / 2f),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
                            )
                        }
                    }

                    val filled = count > 0
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(if (filled) InkOnSage else SageSurface)
                            .border(1.2.dp, InkOnSage, CircleShape)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = label,
                    color = InkOnSage,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                Text(
                    text = "$count",
                    color = MutedOnSage,
                    fontSize = 10.sp
                )
            }
        }
    }
}
