package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.sharing.ShareAspect
import com.example.sharing.ShareCardGenerator
import com.example.sharing.ShareCardType
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.VaultBackground
import com.example.ui.components.formatPlaytime
import com.example.ui.theme.LocalGameVaultPalette
import com.example.ui.theme.LocalStrings
import com.example.ui.viewmodel.GameVaultUiState

@Composable
fun ShareStudioScreen(
    uiState: GameVaultUiState,
    initialGameId: String? = null,
    onBack: () -> Unit,
    onNotify: (String) -> Unit
) {
    val palette = LocalGameVaultPalette.current
    val strings = LocalStrings.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var cardType by remember(initialGameId) {
        mutableStateOf(
            if (!initialGameId.isNullOrBlank()) ShareCardType.SINGLE_GAME else ShareCardType.LIBRARY
        )
    }
    var aspect by remember { mutableStateOf(ShareAspect.POST_SQUARE) }
    var selectedGameId by remember(initialGameId, uiState.games) {
        mutableStateOf(initialGameId ?: uiState.games.firstOrNull()?.id.orEmpty())
    }

    val selectedGame = remember(selectedGameId, uiState.games) {
        uiState.games.firstOrNull { it.id == selectedGameId } ?: uiState.games.firstOrNull()
    }
    val unlockedBadges = remember(uiState.badges) { uiState.badges.filter { it.unlocked } }
    val totalHours = uiState.stats.totalPlaytimeSeconds / 3600.0

    val previewBitmap = remember(
        cardType,
        aspect,
        selectedGame,
        uiState.prefs,
        uiState.levelProgress,
        totalHours,
        uiState.games,
        unlockedBadges,
        strings.isArabic
    ) {
        ShareCardGenerator.generateBitmap(
            type = cardType,
            aspect = aspect,
            prefs = uiState.prefs,
            levelProgress = uiState.levelProgress,
            totalHours = totalHours,
            games = uiState.games,
            unlockedBadges = unlockedBadges,
            selectedGame = selectedGame,
            isArabic = strings.isArabic
        )
    }

    val summaryText = remember(cardType, selectedGame, uiState, strings.isArabic) {
        when (cardType) {
            ShareCardType.LIBRARY -> if (strings.isArabic) {
                "مكتبتي في GameVault: ${uiState.games.size} لعبة • ${formatPlaytime(uiState.stats.totalPlaytimeSeconds, true)} • المستوى ${uiState.levelProgress.level}"
            } else {
                "My GameVault: ${uiState.games.size} games • ${formatPlaytime(uiState.stats.totalPlaytimeSeconds, false)} • Level ${uiState.levelProgress.level}"
            }
            ShareCardType.PROFILE -> if (strings.isArabic) {
                "${uiState.prefs.playerName} (${uiState.prefs.playerTitle}) — المستوى ${uiState.levelProgress.level} في GameVault (${unlockedBadges.size} شارة)"
            } else {
                "${uiState.prefs.playerName} (${uiState.prefs.playerTitle}) — Level ${uiState.levelProgress.level} on GameVault (${unlockedBadges.size} badges)"
            }
            ShareCardType.SINGLE_GAME -> {
                val g = selectedGame
                if (g == null) strings.appName
                else if (strings.isArabic) {
                    "${g.coverEmoji} ${g.title} (${g.genre}) — لعبتها ${formatPlaytime(g.playtimeSeconds, true)} في GameVault!"
                } else {
                    "${g.coverEmoji} ${g.title} (${g.genre}) — ${formatPlaytime(g.playtimeSeconds, false)} played on GameVault!"
                }
            }
        }
    }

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
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Text(strings.shareStudioTitle, style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // اختيار نوع البطاقة
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShareChoiceChip(
                        label = strings.cardLibrary,
                        selected = cardType == ShareCardType.LIBRARY,
                        onClick = { cardType = ShareCardType.LIBRARY },
                        modifier = Modifier.weight(1f)
                    )
                    ShareChoiceChip(
                        label = strings.cardProfile,
                        selected = cardType == ShareCardType.PROFILE,
                        onClick = { cardType = ShareCardType.PROFILE },
                        modifier = Modifier.weight(1f)
                    )
                    ShareChoiceChip(
                        label = strings.cardSingleGame,
                        selected = cardType == ShareCardType.SINGLE_GAME,
                        onClick = { cardType = ShareCardType.SINGLE_GAME },
                        modifier = Modifier.weight(1f)
                    )
                }

                // اختيار المقاس 1:1 أو 9:16
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShareChoiceChip(
                        label = strings.formatPost,
                        selected = aspect == ShareAspect.POST_SQUARE,
                        onClick = { aspect = ShareAspect.POST_SQUARE },
                        modifier = Modifier.weight(1f)
                    )
                    ShareChoiceChip(
                        label = strings.formatStory,
                        selected = aspect == ShareAspect.STORY_TALL,
                        onClick = { aspect = ShareAspect.STORY_TALL },
                        modifier = Modifier.weight(1f)
                    )
                }

                // اختيار لعبة محددة إن كان النوع SINGLE_GAME
                if (cardType == ShareCardType.SINGLE_GAME && uiState.games.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.games, key = { it.id }) { g ->
                            val isChosen = g.id == selectedGame?.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isChosen) palette.accentPrimary else palette.surface)
                                    .border(1.dp, if (isChosen) palette.accentPrimary else palette.border, RoundedCornerShape(14.dp))
                                    .clickable { selectedGameId = g.id }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "${g.coverEmoji} ${g.title}",
                                    color = if (isChosen) Color(0xFF040308) else palette.textPrimary,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // معاينة البطاقة
                GlassCard(
                    glowBorder = true,
                    contentPadding = PaddingValues(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val ratio = if (aspect == ShareAspect.STORY_TALL) 9f / 16f else 1f
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = strings.shareStudioTitle,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(ratio)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }

                NeonGradientButton(
                    text = strings.shareDirect,
                    icon = Icons.Rounded.Share,
                    onClick = { ShareCardGenerator.shareImage(context, previewBitmap, summaryText) },
                    testTag = "share_direct_btn",
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val ok = ShareCardGenerator.saveToGallery(context, previewBitmap)
                            onNotify(
                                if (ok) {
                                    if (strings.isArabic) "تم حفظ البطاقة في المعرض" else "Card saved to gallery"
                                } else {
                                    if (strings.isArabic) "تعذر الحفظ في المعرض" else "Could not save to gallery"
                                }
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_gallery_btn")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.saveToGallery, color = palette.accentPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(summaryText))
                            onNotify(if (strings.isArabic) "تم نسخ ملخص المشاركة" else "Summary copied")
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("copy_summary_btn")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.accentSecondary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.copySummary, color = palette.accentSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ShareChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGameVaultPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) palette.accentPrimary else palette.surface)
            .border(1.dp, if (selected) palette.accentPrimary else palette.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF040308) else palette.textSecondary,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
