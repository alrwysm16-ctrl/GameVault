package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.GameEntity
import com.example.data.local.GameListEntity
import com.example.ui.components.GameCoverArtwork
import com.example.ui.components.GlassCard
import com.example.ui.components.VaultBackground
import com.example.ui.components.formatPlaytime
import com.example.ui.theme.LocalGameVaultPalette
import com.example.ui.theme.LocalStrings
import com.example.ui.viewmodel.GameVaultUiState

@Composable
fun ListsScreen(
    uiState: GameVaultUiState,
    onBack: () -> Unit,
    onOpenGame: (String) -> Unit,
    onCreateList: (name: String, colorHex: Long, iconKey: String) -> Unit,
    onDeleteCustomList: (String) -> Unit,
    onReorderLists: (List<GameListEntity>) -> Unit
) {
    val palette = LocalGameVaultPalette.current
    val strings = LocalStrings.current

    var selectedListId by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newListName by remember { mutableStateOf("") }
    var newListColor by remember { mutableLongStateOf(0xFF00E5FF) }

    val selectedList = uiState.lists.firstOrNull { it.id == selectedListId }
    val gamesInSelectedList: List<GameEntity> = remember(selectedListId, uiState.games, uiState.listCrossRefs) {
        if (selectedListId == null) emptyList()
        else {
            val gameIds = uiState.listCrossRefs.filter { it.listId == selectedListId }.map { it.gameId }.toSet()
            uiState.games.filter { it.id in gameIds }
        }
    }

    VaultBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    if (selectedList != null) selectedListId = null else onBack()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Text(
                    text = if (selectedList != null) {
                        if (strings.isArabic) selectedList.nameAr else selectedList.nameEn
                    } else strings.listsTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (selectedList == null) {
                    IconButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("create_list_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = strings.createList, tint = palette.accentPrimary)
                    }
                }
            }

            if (selectedList != null) {
                if (gamesInSelectedList.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(strings.noGamesInList, color = palette.textSecondary)
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(gamesInSelectedList, key = { _, g -> g.id }) { _, game ->
                            GlassCard(
                                onClick = { onOpenGame(game.id) },
                                contentPadding = PaddingValues(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    GameCoverArtwork(game = game, modifier = Modifier.size(54.dp), cornerRadius = 12.dp, emojiSizeSp = 24)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(game.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                        Text(
                                            "${game.genre} • ${formatPlaytime(game.playtimeSeconds, strings.isArabic)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(uiState.lists, key = { _, l -> l.id }) { index, listItem ->
                        val count = uiState.listCrossRefs.count { it.listId == listItem.id }
                        GlassCard(
                            onClick = { selectedListId = listItem.id },
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color(listItem.colorHex).copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color(listItem.colorHex))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (strings.isArabic) listItem.nameAr else listItem.nameEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "$count ${strings.gamesCountSuffix}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textSecondary
                                    )
                                }
                                if (index > 0) {
                                    IconButton(onClick = {
                                        val mutable = uiState.lists.toMutableList()
                                        val item = mutable.removeAt(index)
                                        mutable.add(index - 1, item)
                                        onReorderLists(mutable)
                                    }) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up", tint = palette.textSecondary)
                                    }
                                }
                                if (index < uiState.lists.lastIndex) {
                                    IconButton(onClick = {
                                        val mutable = uiState.lists.toMutableList()
                                        val item = mutable.removeAt(index)
                                        mutable.add(index + 1, item)
                                        onReorderLists(mutable)
                                    }) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down", tint = palette.textSecondary)
                                    }
                                }
                                if (listItem.builtInType.isEmpty()) {
                                    IconButton(onClick = { onDeleteCustomList(listItem.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = strings.deleteAction, tint = palette.pink)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        val colorChoices = listOf(0xFF00E5FF, 0xFFB14DFF, 0xFFFF3DA5, 0xFFFFC53D, 0xFF2EE59D)
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text(strings.createList, color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newListName,
                        onValueChange = { newListName = it },
                        label = { Text(strings.listNameLabel) },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        colorChoices.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(if (newListColor == hex) 2.5.dp else 0.dp, Color.White, CircleShape)
                                    .clickable { newListColor = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newListName.isNotBlank()) {
                        onCreateList(newListName, newListColor, "folder")
                        newListName = ""
                        showCreateDialog = false
                    }
                }) { Text(strings.saveGame, color = palette.accentPrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text(strings.skip, color = palette.textSecondary) }
            }
        )
    }
}
