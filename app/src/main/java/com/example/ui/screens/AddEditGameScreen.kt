package com.example.ui.screens

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AutoFillGameResult
import com.example.data.local.GameEntity
import com.example.data.local.GameSourceType
import com.example.data.local.GameStatus
import com.example.ui.components.GameCoverArtwork
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.SkeletonBox
import com.example.ui.components.VaultBackground
import com.example.ui.theme.LocalGameVaultPalette
import com.example.ui.theme.LocalStrings
import com.example.ui.viewmodel.AiOpState
import kotlinx.coroutines.flow.SharedFlow

private data class InstalledAppEntry(
    val label: String,
    val packageName: String
)

@Composable
fun AddEditGameScreen(
    existingGame: GameEntity?,
    existingGames: List<GameEntity>,
    aiState: AiOpState,
    autoFillFlow: SharedFlow<Pair<AutoFillGameResult, Boolean>>,
    onAutoFillClick: (String) -> Unit,
    onSave: (GameEntity) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalGameVaultPalette.current
    val strings = LocalStrings.current
    val context = LocalContext.current

    var sourceType by remember(existingGame) {
        mutableStateOf(GameSourceType.fromKey(existingGame?.sourceType))
    }
    var title by remember(existingGame) { mutableStateOf(existingGame?.title ?: "") }
    var sourceValue by remember(existingGame) { mutableStateOf(existingGame?.sourceValue ?: "") }
    var genre by remember(existingGame) { mutableStateOf(existingGame?.genre ?: "") }
    var platform by remember(existingGame) { mutableStateOf(existingGame?.platform ?: "") }
    var status by remember(existingGame) { mutableStateOf(GameStatus.fromKey(existingGame?.status)) }
    var tags by remember(existingGame) { mutableStateOf(existingGame?.tags ?: "") }
    var description by remember(existingGame) { mutableStateOf(existingGame?.description ?: "") }
    var notes by remember(existingGame) { mutableStateOf(existingGame?.notes ?: "") }
    var rating by remember(existingGame) { mutableFloatStateOf(existingGame?.rating ?: 4f) }
    var coverUri by remember(existingGame) { mutableStateOf(existingGame?.coverUri ?: "") }
    var coverEmoji by remember(existingGame) { mutableStateOf(existingGame?.coverEmoji ?: "🎮") }
    var colorStart by remember(existingGame) { mutableLongStateOf(existingGame?.coverColorStart ?: 0xFF00E5FF) }
    var colorEnd by remember(existingGame) { mutableLongStateOf(existingGame?.coverColorEnd ?: 0xFFB14DFF) }
    var offlineNotice by remember { mutableStateOf(false) }
    var showAppsPicker by remember { mutableStateOf(false) }

    LaunchedEffect(autoFillFlow) {
        autoFillFlow.collect { (res, usedOfflineFallback) ->
            if (title.isBlank()) title = res.title
            genre = res.genre
            platform = res.platform
            description = res.description
            if (tags.isBlank()) tags = res.tags
            coverEmoji = res.emoji
            colorStart = res.colorStartHex
            colorEnd = res.colorEndHex
            offlineNotice = usedOfflineFallback
        }
    }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) coverUri = uri.toString()
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            sourceValue = uri.toString()
            if (title.isBlank()) {
                title = uri.lastPathSegment?.substringAfterLast("/")?.substringBeforeLast(".") ?: "Local Game"
            }
        }
    }

    val isDuplicate = remember(title, sourceValue, existingGames, existingGame) {
        val normTitle = title.trim().lowercase()
        val normSrc = sourceValue.trim().lowercase()
        existingGames.any { g ->
            g.id != existingGame?.id && (
                (normTitle.isNotEmpty() && g.title.trim().lowercase() == normTitle) ||
                    (normSrc.isNotEmpty() && g.sourceValue.trim().lowercase() == normSrc)
                )
        }
    }

    val installedApps = remember(showAppsPicker) {
        if (!showAppsPicker) emptyList()
        else {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
            resolved.mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm).toString()
                InstalledAppEntry(label, pkg)
            }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
        }
    }

    val previewGame = GameEntity(
        title = title.ifBlank { strings.appName },
        genre = genre,
        platform = platform,
        coverUri = coverUri,
        coverEmoji = coverEmoji,
        coverColorStart = colorStart,
        coverColorEnd = colorEnd
    )

    VaultBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Text(
                    text = if (existingGame == null) strings.addGameTitle else strings.editGameTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.textPrimary
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // معاينة الغلاف + زر اختيار صورة
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GameCoverArtwork(
                        game = previewGame,
                        modifier = Modifier.size(92.dp),
                        cornerRadius = 18.dp,
                        emojiSizeSp = 38
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                coverPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = palette.accentPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.customCoverBtn, color = palette.accentPrimary)
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("🎮", "🏎️", "👾", "🧩", "⚡", "🚀", "♟️", "🗡️")) { emo ->
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(if (coverEmoji == emo) palette.accentPrimary.copy(alpha = 0.25f) else palette.surface)
                                        .border(1.dp, if (coverEmoji == emo) palette.accentPrimary else palette.border, CircleShape)
                                        .clickable {
                                            coverEmoji = emo
                                            coverUri = ""
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(emo, fontSize = 18.sp)
                                }
                            }
                        }
                    }
                }

                // طريقة الإضافة: رابط / ملف / من الجهاز
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SourceModeChip(
                        label = strings.sourceLink,
                        icon = Icons.Rounded.Link,
                        selected = sourceType == GameSourceType.LINK,
                        onClick = { sourceType = GameSourceType.LINK },
                        modifier = Modifier.weight(1f)
                    )
                    SourceModeChip(
                        label = strings.sourceFile,
                        icon = Icons.Rounded.FolderOpen,
                        selected = sourceType == GameSourceType.FILE,
                        onClick = { sourceType = GameSourceType.FILE },
                        modifier = Modifier.weight(1f)
                    )
                    SourceModeChip(
                        label = strings.sourceDeviceApp,
                        icon = Icons.Rounded.Apps,
                        selected = sourceType == GameSourceType.APP,
                        onClick = { sourceType = GameSourceType.APP },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.gameTitleLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = vaultTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_game_title_input")
                )

                OutlinedTextField(
                    value = sourceValue,
                    onValueChange = { sourceValue = it },
                    label = { Text(strings.gameSourceLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = vaultTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_game_source_input")
                )

                if (sourceType == GameSourceType.FILE) {
                    OutlinedButton(
                        onClick = { filePicker.launch(arrayOf("*/*")) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = palette.accentPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.pickFileBtn, color = palette.accentPrimary)
                    }
                } else if (sourceType == GameSourceType.APP) {
                    OutlinedButton(
                        onClick = { showAppsPicker = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = palette.accentPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.pickDeviceAppBtn, color = palette.accentPrimary)
                    }
                }

                // زر التعبئة الذكية بالذكاء الاصطناعي (Gemini)
                if (aiState is AiOpState.Loading) {
                    SkeletonBox(modifier = Modifier.fillMaxWidth().height(50.dp))
                } else {
                    GlassCard(
                        glowBorder = true,
                        onClick = {
                            val q = title.ifBlank { sourceValue }
                            if (q.isNotBlank()) onAutoFillClick(q)
                        },
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_autofill_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.accentPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.aiAutoFillBtn,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.accentPrimary
                            )
                        }
                    }
                }

                if (offlineNotice) {
                    Text(
                        text = strings.offlineFillNotice,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.yellow
                    )
                }

                if (isDuplicate) {
                    GlassCard(
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, palette.pink, RoundedCornerShape(16.dp))
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = palette.pink)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.duplicateWarning, color = palette.pink, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = genre,
                        onValueChange = { genre = it },
                        label = { Text(strings.genreLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = vaultTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = platform,
                        onValueChange = { platform = it },
                        label = { Text(strings.platformLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = vaultTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                // الحالة
                Text(strings.statusLabel, style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val statuses = listOf(
                        GameStatus.PLAYING to strings.statusPlaying,
                        GameStatus.BACKLOG to strings.statusBacklog,
                        GameStatus.COMPLETED to strings.statusCompleted,
                        GameStatus.DROPPED to strings.statusDropped
                    )
                    items(statuses) { (st, label) ->
                        val selected = status == st
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.accentPrimary else palette.surface)
                                .border(1.dp, if (selected) palette.accentPrimary else palette.border, RoundedCornerShape(12.dp))
                                .clickable { status = st }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (selected) Color(0xFF040308) else palette.textSecondary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                // التقييم الشخصي (5 نجوم)
                Text(strings.ratingLabel, style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (star in 1..5) {
                        IconButton(onClick = { rating = star.toFloat() }) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "Star $star",
                                tint = if (star <= rating.toInt()) palette.yellow else palette.surfaceElevated,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text(strings.tagsLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = vaultTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.descriptionLabel) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    colors = vaultTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesLabel) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    colors = vaultTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))
                NeonGradientButton(
                    text = strings.saveGame,
                    icon = Icons.Rounded.Check,
                    enabled = title.isNotBlank(),
                    testTag = "save_game_button",
                    onClick = {
                        val finalGame = (existingGame ?: GameEntity(
                            title = title.trim(),
                            genre = genre.ifBlank { if (strings.isArabic) "مغامرات" else "Adventure" },
                            platform = platform.ifBlank { if (strings.isArabic) "ويب HTML5" else "Web HTML5" }
                        )).copy(
                            title = title.trim(),
                            genre = genre.ifBlank { if (strings.isArabic) "مغامرات" else "Adventure" },
                            platform = platform.ifBlank { if (strings.isArabic) "ويب HTML5" else "Web HTML5" },
                            status = status.key,
                            sourceType = sourceType.key,
                            sourceValue = sourceValue.trim(),
                            description = description.trim(),
                            notes = notes.trim(),
                            rating = rating,
                            tags = tags.trim(),
                            coverUri = coverUri,
                            coverEmoji = coverEmoji,
                            coverColorStart = colorStart,
                            coverColorEnd = colorEnd
                        )
                        onSave(finalGame)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showAppsPicker) {
        AlertDialog(
            onDismissRequest = { showAppsPicker = false },
            containerColor = palette.surfaceElevated,
            title = { Text(strings.pickDeviceAppBtn, color = palette.textPrimary) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(installedApps) { app ->
                        GlassCard(
                            onClick = {
                                if (title.isBlank()) title = app.label
                                sourceValue = app.packageName
                                if (platform.isBlank()) platform = if (strings.isArabic) "أندرويد" else "Android"
                                showAppsPicker = false
                            },
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(app.label, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(app.packageName, color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppsPicker = false }) {
                    Text(strings.skip, color = palette.accentPrimary)
                }
            }
        )
    }
}

@Composable
private fun SourceModeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGameVaultPalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) palette.accentPrimary else palette.surface)
            .border(1.dp, if (selected) palette.accentPrimary else palette.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (selected) Color(0xFF040308) else palette.textSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            color = if (selected) Color(0xFF040308) else palette.textSecondary,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
fun vaultTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = LocalGameVaultPalette.current.surface,
    unfocusedContainerColor = LocalGameVaultPalette.current.surface,
    focusedBorderColor = LocalGameVaultPalette.current.accentPrimary,
    unfocusedBorderColor = LocalGameVaultPalette.current.border,
    focusedTextColor = LocalGameVaultPalette.current.textPrimary,
    unfocusedTextColor = LocalGameVaultPalette.current.textPrimary,
    focusedLabelColor = LocalGameVaultPalette.current.accentPrimary,
    unfocusedLabelColor = LocalGameVaultPalette.current.textSecondary
)
