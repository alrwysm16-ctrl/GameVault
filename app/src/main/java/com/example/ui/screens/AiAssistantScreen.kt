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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.local.ChatMessageEntity
import com.example.data.local.GameEntity
import com.example.ui.components.GameCoverArtwork
import com.example.ui.components.GlassCard
import com.example.ui.components.SkeletonBox
import com.example.ui.components.formatPlaytime
import com.example.ui.theme.LocalGameVaultPalette
import com.example.ui.theme.LocalStrings
import com.example.ui.viewmodel.AiOpState
import com.example.ui.viewmodel.GameVaultUiState

@Composable
fun AiAssistantScreen(
    uiState: GameVaultUiState,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onPlayGame: (String) -> Unit
) {
    val palette = LocalGameVaultPalette.current
    val strings = LocalStrings.current
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val quickChips = if (strings.isArabic) {
        listOf("عندي 10 دقائق", "مزاج هادئ", "أبي تحدي", "كم لعبت هذا الشهر؟", "ما أكثر لعبة لعبتها؟")
    } else {
        listOf("I have 10 mins", "Chill mood", "Give me a challenge", "How much this month?", "Most played game?")
    }

    LaunchedEffect(uiState.chatMessages.size) {
        if (uiState.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.chatMessages.lastIndex)
        }
    }

    val gamesMap = remember(uiState.games) { uiState.games.associateBy { it.id } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(bottom = 86.dp)
    ) {
        // ترويسة المساعد الذكي
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(palette.brandGradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF07050F))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.aiAssistantTitle, style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                Text(strings.aiSubtitle, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            }
            if (uiState.chatMessages.isNotEmpty()) {
                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier.testTag("clear_chat_btn")
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = strings.clearChat, tint = palette.pink)
                }
            }
        }

        // سجل المحادثة
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (uiState.chatMessages.isEmpty()) {
                item {
                    GlassCard(glowBorder = true, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (strings.isArabic) {
                                "أهلاً ${uiState.prefs.playerName}! أخبرني عن وقتك أو مزاجك الآن وسأرشّح لك أنسب الألعاب من مكتبتك، أو اسألني عن إحصائيات لعبك."
                            } else {
                                "Hey ${uiState.prefs.playerName}! Tell me your mood or available time and I'll pick games from your library, or ask about your stats."
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary
                        )
                    }
                }
            }

            items(uiState.chatMessages, key = { it.id }) { msg ->
                ChatBubbleItem(
                    message = msg,
                    gamesMap = gamesMap,
                    isArabic = strings.isArabic,
                    playLabel = strings.playAction,
                    onPlayGame = onPlayGame
                )
            }

            if (uiState.aiChatState is AiOpState.Loading) {
                item {
                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.75f).height(64.dp))
                }
            }
        }

        // أزرار سريعة
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickChips) { chip ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surfaceElevated)
                        .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                        .clickable { onSendMessage(chip) }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(chip, style = MaterialTheme.typography.labelLarge, color = palette.accentPrimary)
                }
            }
        }

        // حقل الإدخال
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text(strings.typeMessagePlaceholder, color = palette.textSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = vaultTextFieldColors(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_chat_input")
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .testTag("ai_chat_send_btn")
                    .clip(CircleShape)
                    .background(palette.brandGradient)
                    .clickable(enabled = inputText.isNotBlank()) {
                        val txt = inputText
                        inputText = ""
                        onSendMessage(txt)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = Color(0xFF07050F))
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessageEntity,
    gamesMap: Map<String, GameEntity>,
    isArabic: Boolean,
    playLabel: String,
    onPlayGame: (String) -> Unit
) {
    val palette = LocalGameVaultPalette.current
    val isUser = message.role == "user"

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        if (isUser) {
            Box(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.brandGradient)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF07050F)
                )
            }
        } else {
            GlassCard(
                modifier = Modifier.widthIn(max = 330.dp),
                contentPadding = PaddingValues(14.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textPrimary
                )
            }

            // بطاقات الألعاب المقترحة مع زر العب مباشرة
            val ids = message.suggestedGameIds.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val reasons = message.suggestedReasons.split("||")
            if (ids.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ids.forEachIndexed { idx, gid ->
                        val g = gamesMap[gid] ?: return@forEachIndexed
                        val reason = reasons.getOrNull(idx).orEmpty().ifBlank { g.genre }
                        GlassCard(
                            glowBorder = true,
                            contentPadding = PaddingValues(10.dp),
                            onClick = { onPlayGame(g.id) },
                            modifier = Modifier.widthIn(max = 330.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                GameCoverArtwork(game = g, modifier = Modifier.size(46.dp), cornerRadius = 12.dp, emojiSizeSp = 22)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(g.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        text = "$reason • ${formatPlaytime(g.playtimeSeconds, isArabic)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.accentSecondary)
                                        .clickable { onPlayGame(g.id) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(playLabel, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
