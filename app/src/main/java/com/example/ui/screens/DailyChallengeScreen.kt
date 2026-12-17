package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ui.components.GameCoverArtwork
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.VaultBackground
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalGameVaultPalette
import com.example.ui.theme.LocalStrings
import com.example.ui.viewmodel.GameVaultUiState
import kotlinx.coroutines.delay
import java.util.Calendar

@Composable
fun DailyChallengeScreen(
    uiState: GameVaultUiState,
    onBack: () -> Unit,
    onPlayGame: (String) -> Unit,
    onSwapChallenge: () -> Unit,
    onToggleReminder: (Boolean, Int, Int) -> Unit
) {
    val palette = LocalGameVaultPalette.current
    val strings = LocalStrings.current
    val context = LocalContext.current

    var remainingSeconds by remember { mutableLongStateOf(secondsUntilMidnight()) }
    LaunchedEffect(Unit) {
        while (true) {
            remainingSeconds = secondsUntilMidnight()
            delay(1000L)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleReminder(true, uiState.prefs.reminderHour, uiState.prefs.reminderMinute)
        }
    }

    val challenge = uiState.todayChallenge
    val game = uiState.games.firstOrNull { it.id == challenge?.gameId }

    val hrs = remainingSeconds / 3600L
    val mins = (remainingSeconds % 3600L) / 60L
    val secs = remainingSeconds % 60L
    val countdownText = String.format("%02d:%02d:%02d", hrs, mins, secs)

    VaultBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Text(strings.dailyChallengeTitle, style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
            }

            // عدّاد تنازلي لنهاية اليوم
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.timeLeftToday, style = MaterialTheme.typography.bodyLarge, color = palette.textSecondary)
                    Text(
                        text = countdownText,
                        fontFamily = InterFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accentPrimary
                    )
                }
            }

            if (challenge != null) {
                val targetSecs = (challenge.targetMinutes * 60L).coerceAtLeast(60L)
                val fraction = (challenge.progressSeconds.toFloat() / targetSecs.toFloat()).coerceIn(0f, 1f)

                GlassCard(glowBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (game != null) {
                                GameCoverArtwork(
                                    game = game,
                                    modifier = Modifier.size(64.dp),
                                    cornerRadius = 16.dp,
                                    emojiSizeSp = 30
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(palette.surfaceElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Whatshot, contentDescription = null, tint = palette.yellow)
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(challenge.gameTitle, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                                Text(
                                    text = if (strings.isArabic) "الهدف: العب ${challenge.targetMinutes} دقيقة • +${challenge.xpReward} XP"
                                    else "Goal: Play ${challenge.targetMinutes} min • +${challenge.xpReward} XP",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.yellow
                                )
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
                                    .fillMaxWidth(fraction)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.brandGradient)
                            )
                        }

                        if (challenge.completed) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.green)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.challengeCompleted, color = palette.green, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            NeonGradientButton(
                                text = strings.playNow,
                                icon = Icons.Rounded.PlayArrow,
                                onClick = { onPlayGame(challenge.gameId) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        OutlinedButton(
                            onClick = onSwapChallenge,
                            enabled = !challenge.swappedToday && !challenge.completed,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("swap_challenge_btn")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = palette.accentPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.swapChallenge, color = palette.accentPrimary)
                        }
                    }
                }
            } else {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(strings.emptyLibraryDesc, color = palette.textSecondary)
                }
            }

            // تفعيل التذكير اليومي
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = palette.accentPrimary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(strings.enableDailyReminder, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                text = String.format("%02d:%02d", uiState.prefs.reminderHour, uiState.prefs.reminderMinute),
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = palette.textSecondary
                            )
                        }
                    }
                    Switch(
                        checked = uiState.prefs.notificationsEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!granted) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    return@Switch
                                }
                            }
                            onToggleReminder(enable, uiState.prefs.reminderHour, uiState.prefs.reminderMinute)
                        }
                    )
                }
            }

            // سجل التحديات المكتملة
            val completedHistory = uiState.challenges.filter { it.completed }
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.challengeHistory, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    if (completedHistory.isEmpty()) {
                        Text(
                            if (strings.isArabic) "لم يكتمل أي تحدٍ بعد. ابدأ اليوم!" else "No completed challenges yet.",
                            color = palette.textSecondary
                        )
                    } else {
                        completedHistory.forEach { c ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${c.gameTitle} (${c.dateKey})", color = palette.textPrimary)
                                Text("+${c.xpReward} XP", fontFamily = InterFontFamily, color = palette.green, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun secondsUntilMidnight(): Long {
    val now = Calendar.getInstance()
    val midnight = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return ((midnight.timeInMillis - now.timeInMillis) / 1000L).coerceAtLeast(0L)
}
