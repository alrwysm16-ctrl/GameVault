package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.GameEntity
import com.example.data.local.GameListCrossRef
import com.example.data.local.GameListEntity
import com.example.data.local.GameSourceType
import com.example.data.local.PlaySessionEntity
import com.example.domain.BadgeState
import com.example.ui.components.ActiveSessionBanner
import com.example.ui.components.GameCoverArtwork
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.VaultBackground
import com.example.ui.components.formatPlaytime
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalGameVaultPalette
import com.example.ui.theme.LocalStrings
import com.example.ui.viewmodel.ActivePlayTimerState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameDetailScreen(
    game: GameEntity?,
    sessions: List<PlaySessionEntity>,
    lists: List<GameListEntity>,
    listCrossRefs: List<GameListCrossRef>,
    badges: List<BadgeState>,
    activeTimer: ActivePlayTimerState,
    onBack: () -> Unit,
    onPlayInApp: (GameEntity) -> Unit,
    onStartExternalTimer: (GameEntity) -> Unit,
    onStopActiveSession: () -> Unit,
    onToggleFavorite: (GameEntity) -> Unit,
    onSaveNotes: (GameEntity, String) -> Unit,
    onEdit: (GameEntity) -> Unit,
    onDelete: (GameEntity) -> Unit,
    onShareGame: (GameEntity) -> Unit,
    onToggleList: (listId: String, gameId: String, currentlyIn: Boolean) -> Unit,
    onNotifyError: (String) -> Unit
) {
    val palette = LocalGameVaultPalette.current
    val strings = LocalStrings.current
    val context = LocalContext.current

    if (game == null) {
        VaultBackground {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                TextButton(onClick = onBack) { Text(strings.skip, color = palette.accentPrimary) }
            }
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 overview, 1 stats, 2 notes, 3 badges
    var notesDraft by remember(game.id, game.notes) { mutableStateOf(game.notes) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showListSheet by remember { mutableStateOf(false) }

    val gameSessions = remember(sessions, game.id) { sessions.filter { it.gameId == game.id } }
    val isThisGameActive = activeTimer.gameId == game.id

    fun handlePlayClick() {
        val srcType = GameSourceType.fromKey(game.sourceType)
        val src = game.sourceValue.trim()
        when (srcType) {
            GameSourceType.LINK -> {
                onPlayInApp(game)
            }
            GameSourceType.FILE -> {
                if (src.endsWith(".html", ignoreCase = true) || src.endsWith(".htm", ignoreCase = true)) {
                    onPlayInApp(game)
                } else if (src.isNotBlank()) {
                    try {
                        onStartExternalTimer(game)
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(Uri.parse(src), "*/*")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, game.title))
                    } catch (_: Exception) {
                        onNotifyError(if (strings.isArabic) "لا يوجد تطبيق مناسب لفتح هذا الملف — تم تشغيل المؤقت اليدوي" else "No external app found — manual timer started")
                    }
                } else {
                    onStartExternalTimer(game)
                }
            }
            GameSourceType.APP -> {
                onStartExternalTimer(game)
                if (src.isNotBlank()) {
                    val launchIntent = context.packageManager.getLaunchIntentForPackage(src)
                    if (launchIntent != null) {
                        context.startActivity(launchIntent)
                    } else {
                        onNotifyError(if (strings.isArabic) "التطبيق غير مثبّت، تم بدء المؤقت داخل الخزنة" else "App not installed; started Vault timer")
                    }
                }
            }
        }
    }

    VaultBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            // خلفية الغلاف الضبابية المتدرجة في الأعلى
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp)
            ) {
                GameCoverArtwork(
                    game = game,
                    cornerRadius = 0.dp,
                    emojiSizeSp = 72,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.45f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    palette.background.copy(alpha = 0.72f),
                                    palette.background
                                )
                            )
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
            ) {
                // شريط علوي: رجوع + مفضلة + قائمة + تعديل + مشاركة + حذف
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { onToggleFavorite(game) }) {
                        Icon(
                            if (game.favorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                            contentDescription = "Favorite",
                            tint = if (game.favorite) palette.yellow else palette.textPrimary
                        )
                    }
                    IconButton(onClick = { showListSheet = true }) {
                        Icon(Icons.Rounded.FolderCopy, contentDescription = strings.listsQuick, tint = palette.textPrimary)
                    }
                    IconButton(onClick = { onShareGame(game) }) {
                        Icon(Icons.Rounded.Share, contentDescription = strings.shareQuick, tint = palette.textPrimary)
                    }
                    IconButton(onClick = { onEdit(game) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = strings.editAction, tint = palette.accentPrimary)
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Rounded.Delete, contentDescription = strings.deleteAction, tint = palette.pink)
                    }
                }

                // بطاقة الغلاف والعنوان
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GameCoverArtwork(
                        game = game,
                        modifier = Modifier.size(116.dp),
                        cornerRadius = 24.dp,
                        emojiSizeSp = 50
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${game.genre} • ${game.platform}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    Spacer(Modifier.height(14.dp))

                    // شريط الإحصائيات السريعة الثلاثي (مثل التصميم)
                    GlassCard(
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatMiniColumn(
                                value = formatPlaytime(game.playtimeSeconds, strings.isArabic),
                                label = strings.playtimeHours,
                                color = palette.accentPrimary
                            )
                            StatMiniColumn(
                                value = "${gameSessions.size}",
                                label = strings.sessionsCount,
                                color = palette.yellow
                            )
                            StatMiniColumn(
                                value = if (game.rating > 0f) "★ ${String.format("%.1f", game.rating)}" else "-",
                                label = strings.myRating,
                                color = palette.pink
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    if (isThisGameActive) {
                        ActiveSessionBanner(
                            gameTitle = activeTimer.gameTitle,
                            elapsedSeconds = activeTimer.elapsedSeconds,
                            onOpenPlayer = { onPlayInApp(game) },
                            onStopAndSave = onStopActiveSession
                        )
                        Spacer(Modifier.height(10.dp))
                        NeonGradientButton(
                            text = strings.stopAndSaveSession,
                            icon = Icons.Rounded.Stop,
                            onClick = onStopActiveSession,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        NeonGradientButton(
                            text = strings.playNow,
                            icon = Icons.Rounded.PlayArrow,
                            onClick = { handlePlayClick() },
                            testTag = "play_now_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // 4 تبويبات داخل صفحة اللعبة
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val tabs = listOf(strings.overviewTab, strings.statsTab, strings.notesTab, strings.achievementsTab)
                        tabs.forEachIndexed { idx, label ->
                            val selected = selectedTab == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) palette.accentPrimary else palette.surface)
                                    .border(1.dp, if (selected) palette.accentPrimary else palette.border, RoundedCornerShape(12.dp))
                                    .clickable { selectedTab = idx }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color(0xFF040308) else palette.textSecondary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    when (selectedTab) {
                        0 -> {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = game.description.ifBlank {
                                            if (strings.isArabic) "لا يوجد وصف بعد — يمكنك إضافته من التعديل." else "No description yet."
                                        },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.textPrimary
                                    )
                                    if (game.tagList.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            game.tagList.forEach { tag ->
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(palette.surfaceElevated)
                                                        .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                                ) {
                                                    Text("#$tag", color = palette.accentPrimary, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }
                                    val dateStr = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(game.addedAt))
                                    Text(
                                        text = if (strings.isArabic) "أُضيفت في $dateStr" else "Added on $dateStr",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                        1 -> {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (gameSessions.isEmpty()) {
                                        Text(
                                            if (strings.isArabic) "لا توجد جلسات مسجلة بعد. اضغط العب الآن!" else "No sessions yet. Hit Play Now!",
                                            color = palette.textSecondary
                                        )
                                    } else {
                                        gameSessions.take(8).forEach { s ->
                                            val dt = SimpleDateFormat("MM/dd HH:mm", Locale.US).format(Date(s.startedAt))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(dt, fontFamily = InterFontFamily, color = palette.textSecondary, fontSize = 13.sp)
                                                Text(
                                                    formatPlaytime(s.durationSeconds, strings.isArabic),
                                                    fontFamily = InterFontFamily,
                                                    color = palette.accentPrimary,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        2 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = notesDraft,
                                    onValueChange = { notesDraft = it },
                                    label = { Text(strings.notesLabel) },
                                    minLines = 4,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = vaultTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                NeonGradientButton(
                                    text = strings.saveNotes,
                                    onClick = { onSaveNotes(game, notesDraft) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        else -> {
                            val unlocked = badges.filter { it.unlocked }.take(6)
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    unlocked.forEach { b ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(b.definition.accentHex))
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = if (strings.isArabic) b.definition.titleAr else b.definition.titleEn,
                                                color = palette.textPrimary,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(36.dp))
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = palette.surfaceElevated,
            title = { Text(strings.confirmDelete, color = palette.textPrimary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(game)
                }) { Text(strings.deleteAction, color = palette.pink) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(strings.skip, color = palette.textSecondary)
                }
            }
        )
    }

    if (showListSheet) {
        AlertDialog(
            onDismissRequest = { showListSheet = false },
            containerColor = palette.surfaceElevated,
            title = { Text(strings.listsQuick, color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    lists.forEach { l ->
                        val inList = listCrossRefs.any { it.listId == l.id && it.gameId == game.id }
                        GlassCard(
                            glowBorder = inList,
                            onClick = { onToggleList(l.id, game.id, inList) },
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(l.colorHex))
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = if (strings.isArabic) l.nameAr else l.nameEn,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (inList) {
                                    Text("✓", color = palette.accentPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showListSheet = false }) {
                    Text(strings.saveGame, color = palette.accentPrimary)
                }
            }
        )
    }
}

@Composable
private fun StatMiniColumn(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LocalGameVaultPalette.current.textSecondary
        )
    }
}
