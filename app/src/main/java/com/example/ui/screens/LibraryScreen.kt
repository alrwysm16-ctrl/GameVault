package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.GameEntity
import com.example.data.local.GameListEntity
import com.example.data.local.GameStatus
import com.example.ui.components.ActiveSessionBanner
import com.example.ui.components.GameCoverArtwork
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.SkeletonBox
import com.example.ui.components.formatPlaytime
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalGameVaultPalette
import com.example.ui.theme.LocalStrings
import com.example.ui.viewmodel.GameVaultUiState

enum class LibrarySort {
    NEWEST, MOST_PLAYED, NAME, RATING
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    uiState: GameVaultUiState,
    onOpenGame: (String) -> Unit,
    onAddGame: () -> Unit,
    onOpenLists: () -> Unit,
    onOpenDailyChallenge: () -> Unit,
    onOpenShareStudio: () -> Unit,
    onOpenProfileSettings: () -> Unit,
    onToggleFavorite: (GameEntity) -> Unit,
    onDeleteGames: (List<String>) -> Unit,
    onMoveGamesToList: (String, List<String>) -> Unit,
    onAddTagToGames: (List<String>, String) -> Unit,
    onSetViewMode: (Boolean, Int) -> Unit,
    onLoadSampleData: () -> Unit,
    onOpenActivePlayer: () -> Unit,
    onStopActiveSession: () -> Unit
) {
    val palette = LocalGameVaultPalette.current
    val strings = LocalStrings.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") } // ALL, FAV, or genre/status
    var sortBy by remember { mutableStateOf(LibrarySort.NEWEST) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val multiSelectMode = selectedIds.isNotEmpty()

    var showMoveListDialog by remember { mutableStateOf(false) }
    var showAddTagDialog by remember { mutableStateOf(false) }
    var newTagInput by remember { mutableStateOf("") }

    val genres = remember(uiState.games) {
        uiState.games.map { it.genre }.filter { it.isNotBlank() }.distinct()
    }
    val platforms = remember(uiState.games) {
        uiState.games.map { it.platform }.filter { it.isNotBlank() }.distinct()
    }

    val continuePlaying = remember(uiState.games) {
        uiState.games.filter { it.lastPlayedAt > 0L || it.playtimeSeconds > 0L }
            .sortedByDescending { maxOf(it.lastPlayedAt, it.playtimeSeconds) }
            .take(5)
    }

    val filteredGames = remember(uiState.games, searchQuery, selectedFilter, sortBy) {
        uiState.games.filter { g ->
            val matchesQuery = searchQuery.isBlank() ||
                g.title.contains(searchQuery, ignoreCase = true) ||
                g.genre.contains(searchQuery, ignoreCase = true) ||
                g.platform.contains(searchQuery, ignoreCase = true) ||
                g.tags.contains(searchQuery, ignoreCase = true)

            val matchesFilter = when (selectedFilter) {
                "ALL" -> true
                "FAV" -> g.favorite
                "STATUS_PLAYING" -> g.status == GameStatus.PLAYING.key
                "STATUS_COMPLETED" -> g.status == GameStatus.COMPLETED.key
                "STATUS_BACKLOG" -> g.status == GameStatus.BACKLOG.key
                else -> g.genre == selectedFilter || g.platform == selectedFilter
            }
            matchesQuery && matchesFilter
        }.let { list ->
            when (sortBy) {
                LibrarySort.NEWEST -> list.sortedByDescending { it.addedAt }
                LibrarySort.MOST_PLAYED -> list.sortedByDescending { it.playtimeSeconds }
                LibrarySort.NAME -> list.sortedBy { it.title.lowercase() }
                LibrarySort.RATING -> list.sortedByDescending { it.rating }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // الترويسة العلوية
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_gamevault_logo),
                contentDescription = strings.appName,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .border(1.dp, palette.accentPrimary.copy(alpha = 0.6f), CircleShape)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.myLibrary,
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = "${uiState.games.size} ${strings.gamesCountSuffix} • ${strings.levelLabel} ${uiState.levelProgress.level}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
            }
            IconButton(
                onClick = onOpenShareStudio,
                modifier = Modifier.testTag("library_share_btn")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = strings.shareQuick, tint = palette.textSecondary)
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .testTag("profile_avatar_button")
                    .clickable(onClick = onOpenProfileSettings),
                contentAlignment = Alignment.Center
            ) {
                PlayerAvatar(
                    avatarId = uiState.prefs.avatarId,
                    avatarUri = uiState.prefs.avatarUri,
                    contentDescription = strings.profileSettingsTitle,
                    size = 40.dp
                )
            }
        }

        // شريط المؤقت النشط إن وُجد
        if (uiState.activeTimer.gameId != null) {
            ActiveSessionBanner(
                gameTitle = uiState.activeTimer.gameTitle,
                elapsedSeconds = uiState.activeTimer.elapsedSeconds,
                onOpenPlayer = onOpenActivePlayer,
                onStopAndSave = onStopActiveSession,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        // شريط التحديد المتعدد عند الضغط المطوّل
        AnimatedVisibility(visible = multiSelectMode) {
            GlassCard(
                glowBorder = true,
                elevated = true,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { selectedIds = emptySet() }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = palette.textPrimary)
                    }
                    Text(
                        text = "${selectedIds.size} ${strings.selectedCount}",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accentPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { showAddTagDialog = true }) {
                        Icon(Icons.Rounded.LocalOffer, contentDescription = strings.addTag, tint = palette.accentPrimary)
                    }
                    IconButton(onClick = { showMoveListDialog = true }) {
                        Icon(Icons.Rounded.FolderCopy, contentDescription = strings.moveToList, tint = palette.accentSecondary)
                    }
                    IconButton(onClick = {
                        onDeleteGames(selectedIds.toList())
                        selectedIds = emptySet()
                    }) {
                        Icon(Icons.Rounded.Delete, contentDescription = strings.deleteSelected, tint = palette.pink)
                    }
                }
            }
        }

        if (uiState.isLoading) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SkeletonBox(modifier = Modifier.fillMaxWidth().height(52.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SkeletonBox(modifier = Modifier.weight(1f).height(190.dp))
                    SkeletonBox(modifier = Modifier.weight(1f).height(190.dp))
                }
            }
        } else {
            // شريط البحث + تبديل العرض والترتيب
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(strings.searchPlaceholder, color = palette.textSecondary, maxLines = 1)
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.accentPrimary)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = palette.textSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.surface,
                        unfocusedContainerColor = palette.surface,
                        focusedBorderColor = palette.accentPrimary,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("library_search_input")
                )
                Spacer(Modifier.width(8.dp))
                Box {
                    IconButton(onClick = { sortMenuExpanded = true }) {
                        Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort", tint = palette.textPrimary)
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                        containerColor = palette.surfaceElevated
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.sortNewest, color = palette.textPrimary) },
                            onClick = { sortBy = LibrarySort.NEWEST; sortMenuExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text(strings.sortMostPlayed, color = palette.textPrimary) },
                            onClick = { sortBy = LibrarySort.MOST_PLAYED; sortMenuExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text(strings.sortName, color = palette.textPrimary) },
                            onClick = { sortBy = LibrarySort.NAME; sortMenuExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text(strings.sortRating, color = palette.textPrimary) },
                            onClick = { sortBy = LibrarySort.RATING; sortMenuExpanded = false }
                        )
                    }
                }
                IconButton(
                    onClick = {
                        if (uiState.prefs.libraryListView) {
                            onSetViewMode(false, 2)
                        } else if (uiState.prefs.libraryGridColumns == 2) {
                            onSetViewMode(false, 3)
                        } else {
                            onSetViewMode(true, 2)
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (uiState.prefs.libraryListView) Icons.Rounded.GridView else Icons.AutoMirrored.Rounded.ViewList,
                        contentDescription = "Toggle View",
                        tint = palette.accentPrimary
                    )
                }
            }

            // اختصارات سريعة: القوائم، التحدي اليومي، وفلاتر المكتبة
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    QuickActionPill(
                        text = strings.listsQuick,
                        icon = Icons.Rounded.FolderCopy,
                        tint = palette.accentSecondary,
                        onClick = onOpenLists,
                        testTag = "quick_lists_btn"
                    )
                }
                item {
                    QuickActionPill(
                        text = strings.dailyChallengeQuick,
                        icon = Icons.Rounded.Whatshot,
                        tint = palette.yellow,
                        onClick = onOpenDailyChallenge,
                        testTag = "quick_daily_btn"
                    )
                }
                item {
                    FilterChipPill(
                        label = strings.filterAll,
                        selected = selectedFilter == "ALL",
                        onClick = { selectedFilter = "ALL" }
                    )
                }
                item {
                    FilterChipPill(
                        label = strings.filterFavorites,
                        selected = selectedFilter == "FAV",
                        onClick = { selectedFilter = "FAV" }
                    )
                }
                item {
                    FilterChipPill(
                        label = strings.statusPlaying,
                        selected = selectedFilter == "STATUS_PLAYING",
                        onClick = { selectedFilter = "STATUS_PLAYING" }
                    )
                }
                item {
                    FilterChipPill(
                        label = strings.statusCompleted,
                        selected = selectedFilter == "STATUS_COMPLETED",
                        onClick = { selectedFilter = "STATUS_COMPLETED" }
                    )
                }
                items(genres) { genre ->
                    FilterChipPill(
                        label = genre,
                        selected = selectedFilter == genre,
                        onClick = { selectedFilter = genre }
                    )
                }
                items(platforms) { plat ->
                    FilterChipPill(
                        label = plat,
                        selected = selectedFilter == plat,
                        onClick = { selectedFilter = plat }
                    )
                }
            }

            if (uiState.games.isEmpty()) {
                // حالة فارغة جميلة
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(
                        glowBorder = true,
                        contentPadding = PaddingValues(28.dp),
                        modifier = Modifier.widthIn(max = 460.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(74.dp)
                                    .clip(CircleShape)
                                    .background(palette.brandGradient),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.SportsEsports,
                                    contentDescription = null,
                                    tint = Color(0xFF07050F),
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                strings.emptyLibraryTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                strings.emptyLibraryDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(20.dp))
                            NeonGradientButton(
                                text = strings.addFirstGame,
                                icon = Icons.Rounded.Add,
                                onClick = onAddGame,
                                testTag = "empty_add_game_btn",
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            TextButton(
                                onClick = onLoadSampleData,
                                modifier = Modifier.testTag("empty_load_sample_btn")
                            ) {
                                Text(strings.loadSampleData, color = palette.accentPrimary)
                            }
                        }
                    }
                }
            } else if (uiState.prefs.libraryListView) {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (continuePlaying.isNotEmpty() && searchQuery.isBlank() && selectedFilter == "ALL") {
                        item {
                            ContinuePlayingStrip(
                                games = continuePlaying,
                                onOpenGame = onOpenGame
                            )
                        }
                    }
                    items(filteredGames, key = { it.id }) { game ->
                        val isSelected = game.id in selectedIds
                        GameListRowCard(
                            game = game,
                            isSelected = isSelected,
                            isArabic = strings.isArabic,
                            onClick = {
                                if (multiSelectMode) {
                                    selectedIds = if (isSelected) selectedIds - game.id else selectedIds + game.id
                                } else {
                                    onOpenGame(game.id)
                                }
                            },
                            onLongClick = {
                                selectedIds = if (isSelected) selectedIds - game.id else selectedIds + game.id
                            },
                            onToggleFav = { onToggleFavorite(game) }
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(uiState.prefs.libraryGridColumns),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (continuePlaying.isNotEmpty() && searchQuery.isBlank() && selectedFilter == "ALL") {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ContinuePlayingStrip(
                                games = continuePlaying,
                                onOpenGame = onOpenGame
                            )
                        }
                    }
                    items(filteredGames, key = { it.id }) { game ->
                        val isSelected = game.id in selectedIds
                        GameGridCard(
                            game = game,
                            isSelected = isSelected,
                            isArabic = strings.isArabic,
                            compact = uiState.prefs.libraryGridColumns == 3,
                            onClick = {
                                if (multiSelectMode) {
                                    selectedIds = if (isSelected) selectedIds - game.id else selectedIds + game.id
                                } else {
                                    onOpenGame(game.id)
                                }
                            },
                            onLongClick = {
                                selectedIds = if (isSelected) selectedIds - game.id else selectedIds + game.id
                            },
                            onToggleFav = { onToggleFavorite(game) }
                        )
                    }
                }
            }
        }
    }

    if (showMoveListDialog) {
        MoveToListDialog(
            lists = uiState.lists,
            isArabic = strings.isArabic,
            onSelectList = { lid ->
                onMoveGamesToList(lid, selectedIds.toList())
                selectedIds = emptySet()
                showMoveListDialog = false
            },
            onDismiss = { showMoveListDialog = false }
        )
    }

    if (showAddTagDialog) {
        AlertDialog(
            onDismissRequest = { showAddTagDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text(strings.addTag, color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = newTagInput,
                    onValueChange = { newTagInput = it },
                    placeholder = { Text(strings.tagsLabel, color = palette.textSecondary) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onAddTagToGames(selectedIds.toList(), newTagInput)
                    newTagInput = ""
                    selectedIds = emptySet()
                    showAddTagDialog = false
                }) { Text(strings.saveGame, color = palette.accentPrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showAddTagDialog = false }) {
                    Text(strings.skip, color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun ContinuePlayingStrip(
    games: List<GameEntity>,
    onOpenGame: (String) -> Unit
) {
    val palette = LocalGameVaultPalette.current
    val strings = LocalStrings.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = strings.continuePlaying,
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(games, key = { "cont_${it.id}" }) { g ->
                GlassCard(
                    contentPadding = PaddingValues(10.dp),
                    onClick = { onOpenGame(g.id) },
                    modifier = Modifier.width(156.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GameCoverArtwork(
                            game = g,
                            modifier = Modifier.size(44.dp),
                            cornerRadius = 12.dp,
                            emojiSizeSp = 22
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = g.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatPlaytime(g.playtimeSeconds, strings.isArabic),
                                fontFamily = InterFontFamily,
                                fontSize = 11.sp,
                                color = palette.accentPrimary
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GameGridCard(
    game: GameEntity,
    isSelected: Boolean,
    isArabic: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFav: () -> Unit
) {
    val palette = LocalGameVaultPalette.current
    val borderColor = if (isSelected) palette.accentPrimary else palette.border

    Box(
        modifier = Modifier
            .testTag("game_card_${game.id}")
            .clip(RoundedCornerShape(20.dp))
            .background(palette.surface.copy(alpha = 0.9f))
            .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(20.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(if (compact) 8.dp else 12.dp)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth()) {
                GameCoverArtwork(
                    game = game,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                    cornerRadius = 14.dp,
                    emojiSizeSp = if (compact) 28 else 38
                )
                IconButton(
                    onClick = onToggleFav,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(
                        imageVector = if (game.favorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                        contentDescription = "Favorite",
                        tint = if (game.favorite) palette.yellow else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (isSelected) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = palette.accentPrimary,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .size(22.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = game.title,
                style = MaterialTheme.typography.titleMedium,
                fontSize = if (compact) 13.sp else 15.sp,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = game.genre,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatPlaytime(game.playtimeSeconds, isArabic),
                    fontFamily = InterFontFamily,
                    fontSize = 11.sp,
                    color = palette.accentPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                if (game.rating > 0f && !compact) {
                    Text(
                        text = "★ ${String.format("%.1f", game.rating)}",
                        fontFamily = InterFontFamily,
                        fontSize = 11.sp,
                        color = palette.yellow
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GameListRowCard(
    game: GameEntity,
    isSelected: Boolean,
    isArabic: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFav: () -> Unit
) {
    val palette = LocalGameVaultPalette.current
    GlassCard(
        glowBorder = isSelected,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            GameCoverArtwork(
                game = game,
                modifier = Modifier.size(58.dp),
                cornerRadius = 14.dp,
                emojiSizeSp = 26
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${game.genre} • ${game.platform}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                    maxLines = 1
                )
                Text(
                    text = formatPlaytime(game.playtimeSeconds, isArabic),
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    color = palette.accentPrimary
                )
            }
            IconButton(onClick = onToggleFav) {
                Icon(
                    imageVector = if (game.favorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                    contentDescription = "Favorite",
                    tint = if (game.favorite) palette.yellow else palette.textSecondary
                )
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalGameVaultPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) palette.accentPrimary else palette.surface)
            .border(1.dp, if (selected) palette.accentPrimary else palette.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color(0xFF040308) else palette.textSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun QuickActionPill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalGameVaultPalette.current
    Row(
        modifier = Modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceElevated)
            .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
    }
}

@Composable
fun MoveToListDialog(
    lists: List<GameListEntity>,
    isArabic: Boolean,
    onSelectList: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalGameVaultPalette.current
    val strings = LocalStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        title = { Text(strings.moveToList, color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                lists.forEach { l ->
                    GlassCard(
                        onClick = { onSelectList(l.id) },
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(l.colorHex))
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (isArabic) l.nameAr else l.nameEn,
                                color = palette.textPrimary,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.skip, color = palette.textSecondary)
            }
        }
    )
}
