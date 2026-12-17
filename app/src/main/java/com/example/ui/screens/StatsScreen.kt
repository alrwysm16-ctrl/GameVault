package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ActivityHeatmap12Weeks
import com.example.ui.components.GameCoverArtwork
import com.example.ui.components.GenreDonutChart
import com.example.ui.components.GlassCard
import com.example.ui.components.MonthlyLineChart
import com.example.ui.components.SkeletonBox
import com.example.ui.components.WeeklyBarChart
import com.example.ui.components.formatPlaytime
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalGameVaultPalette
import com.example.ui.theme.LocalStrings
import com.example.ui.viewmodel.GameVaultUiState

@Composable
fun StatsScreen(
    uiState: GameVaultUiState,
    onRefreshAiSummary: () -> Unit,
    onUpdateWeeklyGoal: (Int) -> Unit,
    onOpenGame: (String) -> Unit
) {
    val palette = LocalGameVaultPalette.current
    val strings = LocalStrings.current
    val stats = uiState.stats

    var showGoalDialog by remember { mutableStateOf(false) }
    var goalHoursDraft by remember(uiState.prefs.weeklyGoalMinutes) {
        mutableStateOf((uiState.prefs.weeklyGoalMinutes / 60).coerceAtLeast(1).toString())
    }

    val weekMins = (stats.thisWeekSeconds / 60L).toInt()
    val goalMins = uiState.prefs.weeklyGoalMinutes.coerceAtLeast(30)
    val goalFraction = (weekMins.toFloat() / goalMins.toFloat()).coerceIn(0f, 1f)
    val goalExceeded = weekMins >= goalMins

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = strings.myStats,
            style = MaterialTheme.typography.headlineMedium,
            color = palette.textPrimary
        )

        // بطاقة الملخص الأسبوعي الرئيسية + السلسلة + الرسم الأسبوعي (مطابق لدليل الستايل)
        GlassCard(glowBorder = true, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(strings.thisWeek, style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                        Text(
                            text = formatPlaytime(stats.thisWeekSeconds, strings.isArabic),
                            fontFamily = InterFontFamily,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.accentPrimary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surfaceElevated)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = palette.yellow)
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "${stats.currentStreakDays}",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = palette.yellow,
                                fontSize = 18.sp
                            )
                            Text(strings.streakDaysLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                    }
                }
                WeeklyBarChart(bars = stats.weeklyBars, isArabic = strings.isArabic)
            }
        }

        // مؤشرات إضافية: الإجمالي، اليوم، متوسط الجلسة، أطول جلسة
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            StatTile(
                label = strings.totalTimeLabel,
                value = formatPlaytime(stats.totalPlaytimeSeconds, strings.isArabic),
                color = palette.accentPrimary,
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = strings.todayLabel,
                value = formatPlaytime(stats.todaySeconds, strings.isArabic),
                color = palette.green,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            StatTile(
                label = strings.avgSessionLabel,
                value = formatPlaytime(stats.avgSessionSeconds, strings.isArabic),
                color = palette.accentSecondary,
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = strings.longestSessionLabel,
                value = formatPlaytime(stats.longestSessionSeconds, strings.isArabic),
                color = palette.pink,
                modifier = Modifier.weight(1f)
            )
        }

        // الهدف الأسبوعي القابل للتعديل
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.weeklyGoalTitle}: ${goalMins / 60} ${if (strings.isArabic) "ساعة" else "hrs"}",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    IconButton(onClick = { showGoalDialog = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = strings.editGoal, tint = palette.accentPrimary)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.surfaceElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(goalFraction)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.brandGradient)
                    )
                }
                if (goalExceeded) {
                    Text(
                        text = strings.goalReachedTip,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.green
                    )
                }
            }
        }

        // ملخص Gemini الأسبوعي بجملتين
        GlassCard(glowBorder = true, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.accentPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.aiSummaryTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    }
                    IconButton(
                        onClick = onRefreshAiSummary,
                        modifier = Modifier.testTag("refresh_ai_summary_btn")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = strings.refreshAiSummary, tint = palette.accentPrimary)
                    }
                }
                if (uiState.aiSummaryLoading) {
                    SkeletonBox(modifier = Modifier.fillMaxWidth().height(48.dp))
                } else {
                    Text(
                        text = uiState.prefs.aiWeeklySummary.ifBlank {
                            if (strings.isArabic) "اضغط زر التحديث للحصول على ملخص أسبوعي مخصص من Gemini."
                            else "Tap refresh to generate your personalized Gemini weekly insight."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }
        }

        // خريطة النشاط الحرارية (12 أسبوعاً)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.heatmapTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                ActivityHeatmap12Weeks(days = stats.heatmap84Days)
            }
        }

        // الاتجاه الشهري (خط)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.monthlyChartTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                MonthlyLineChart(points = stats.monthlyLineMinutes)
            }
        }

        // توزيع الأنواع (دائري)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.genreChartTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                GenreDonutChart(slices = stats.genreDistribution)
            }
        }

        // أكثر 5 ألعاب لعباً
        if (stats.topGames.isNotEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.topGamesTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    stats.topGames.forEachIndexed { idx, g ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${idx + 1}",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = palette.accentPrimary,
                                modifier = Modifier.width(22.dp)
                            )
                            GameCoverArtwork(
                                game = g,
                                modifier = Modifier.size(40.dp),
                                cornerRadius = 10.dp,
                                emojiSizeSp = 20
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = g.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatPlaytime(g.playtimeSeconds, strings.isArabic),
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accentPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showGoalDialog) {
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text(strings.editGoal, color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = goalHoursDraft,
                    onValueChange = { goalHoursDraft = it.filter { ch -> ch.isDigit() } },
                    label = { Text(if (strings.isArabic) "الساعات الأسبوعية" else "Weekly Hours") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val hrs = goalHoursDraft.toIntOrNull()?.coerceIn(1, 100) ?: 10
                    onUpdateWeeklyGoal(hrs * 60)
                    showGoalDialog = false
                }) { Text(strings.saveGame, color = palette.accentPrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showGoalDialog = false }) { Text(strings.skip, color = palette.textSecondary) }
            }
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalGameVaultPalette.current
    GlassCard(
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
    ) {
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                fontFamily = InterFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}
