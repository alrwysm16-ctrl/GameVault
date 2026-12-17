package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DayBarPoint
import com.example.domain.GenreSlice
import com.example.domain.HeatmapDay
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalGameVaultPalette

@Composable
fun WeeklyBarChart(
    bars: List<DayBarPoint>,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalGameVaultPalette.current
    val maxVal = (bars.maxOfOrNull { it.minutes } ?: 60).coerceAtLeast(15)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
        ) {
            if (bars.isEmpty()) return@Canvas
            val count = bars.size
            val slotW = size.width / count
            val barW = (slotW * 0.52f).coerceAtMost(36.dp.toPx())
            val maxH = size.height - 8.dp.toPx()

            bars.forEachIndexed { idx, point ->
                val ratio = (point.minutes.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val barH = (maxH * ratio).coerceAtLeast(6.dp.toPx())
                val left = idx * slotW + (slotW - barW) / 2f
                val top = size.height - barH

                drawRoundRect(
                    color = palette.surfaceElevated,
                    topLeft = Offset(left, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                )

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(palette.accentPrimary, palette.accentSecondary)
                    ),
                    topLeft = Offset(left, top),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            bars.forEach { b ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isArabic) b.labelAr else b.labelEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1
                    )
                    Text(
                        text = "${b.minutes}",
                        fontFamily = InterFontFamily,
                        fontSize = 10.sp,
                        color = palette.accentPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun MonthlyLineChart(
    points: List<Int>,
    modifier: Modifier = Modifier
) {
    val palette = LocalGameVaultPalette.current
    val maxVal = (points.maxOrNull() ?: 60).coerceAtLeast(20)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(120.dp)
    ) {
        if (points.size < 2) return@Canvas
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)
        val linePath = Path()
        val fillPath = Path()

        points.forEachIndexed { idx, value ->
            val x = idx * stepX
            val ratio = (value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
            val y = size.height - 10.dp.toPx() - (size.height - 20.dp.toPx()) * ratio
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == points.lastIndex) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    palette.accentPrimary.copy(alpha = 0.32f),
                    Color.Transparent
                )
            )
        )
        drawPath(
            path = linePath,
            brush = Brush.horizontalGradient(
                colors = listOf(palette.accentPrimary, palette.accentSecondary)
            ),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun GenreDonutChart(
    slices: List<GenreSlice>,
    modifier: Modifier = Modifier
) {
    val palette = LocalGameVaultPalette.current
    val sliceColors = listOf(
        palette.accentPrimary,
        palette.accentSecondary,
        palette.pink,
        palette.yellow,
        palette.green
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(modifier = Modifier.size(116.dp)) {
            if (slices.isEmpty()) {
                drawArc(
                    color = palette.surfaceElevated,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 18.dp.toPx())
                )
                return@Canvas
            }
            var startAngle = -90f
            slices.forEachIndexed { idx, s ->
                val sweep = (s.fraction * 360f).coerceAtLeast(8f)
                drawArc(
                    color = sliceColors[idx % sliceColors.size],
                    startAngle = startAngle,
                    sweepAngle = sweep - 3f,
                    useCenter = false,
                    style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
                )
                startAngle += sweep
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slices.forEachIndexed { idx, s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(sliceColors[idx % sliceColors.size])
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = s.genre,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${(s.fraction * 100).toInt()}%",
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun ActivityHeatmap12Weeks(
    days: List<HeatmapDay>,
    modifier: Modifier = Modifier
) {
    val palette = LocalGameVaultPalette.current
    val weeks = days.chunked(7)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        weeks.forEach { week ->
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                week.forEach { day ->
                    val cellColor = when (day.level) {
                        0 -> palette.surfaceElevated
                        1 -> palette.accentPrimary.copy(alpha = 0.25f)
                        2 -> palette.accentPrimary.copy(alpha = 0.50f)
                        3 -> palette.accentPrimary.copy(alpha = 0.78f)
                        else -> palette.accentPrimary
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(cellColor)
                    )
                }
            }
        }
    }
}
