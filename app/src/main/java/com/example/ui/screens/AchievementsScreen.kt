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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BadgeState
import com.example.ui.components.GlassCard
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalGameVaultPalette
import com.example.ui.theme.LocalStrings
import com.example.ui.viewmodel.GameVaultUiState

@Composable
fun AchievementsScreen(
    uiState: GameVaultUiState,
    onOpenDailyChallenge: () -> Unit
) {
    val palette = LocalGameVaultPalette.current
    val strings = LocalStrings.current
    val level = uiState.levelProgress
    val unlockedCount = uiState.badges.count { it.unlocked }
    var inspectedBadge by remember { mutableStateOf<BadgeState?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = strings.achievementsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary
                    )

                    // بطاقة المستوى و XP
                    GlassCard(glowBorder = true, modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${strings.levelLabel} ${level.level} • ${if (strings.isArabic) level.titleAr else level.titleEn}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "XP ${level.totalXp}",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.yellow
                                )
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
                                        .fillMaxWidth(level.progressFraction)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.brandGradient)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$unlockedCount / ${uiState.badges.size} ${strings.unlockedLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textSecondary
                                )
                                Text(
                                    text = "${level.currentLevelXp} / ${level.nextLevelXp} XP",
                                    fontFamily = InterFontFamily,
                                    fontSize = 11.sp,
                                    color = palette.accentPrimary
                                )
                            }
                        }
                    }

                    // بطاقة سريعة للتحدي اليومي
                    GlassCard(
                        onClick = onOpenDailyChallenge,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("achievements_daily_card")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(palette.yellow.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Whatshot, contentDescription = null, tint = palette.yellow)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.dailyChallengeTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                val chal = uiState.todayChallenge
                                Text(
                                    text = if (chal != null) {
                                        if (chal.completed) strings.challengeCompleted else "${chal.gameTitle} • ${chal.targetMinutes}m (+${chal.xpReward} XP)"
                                    } else strings.addFirstGame,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (chal?.completed == true) palette.green else palette.accentPrimary
                                )
                            }
                        }
                    }
                }
            }

            items(uiState.badges, key = { it.definition.id }) { badge ->
                BadgeTile(
                    badge = badge,
                    isArabic = strings.isArabic,
                    onClick = { inspectedBadge = badge }
                )
            }
        }
    }

    if (inspectedBadge != null) {
        val b = inspectedBadge!!
        val def = b.definition
        AlertDialog(
            onDismissRequest = { inspectedBadge = null },
            containerColor = palette.surfaceElevated,
            title = {
                Text(
                    text = if (strings.isArabic) def.titleAr else def.titleEn,
                    color = if (b.unlocked) Color(def.accentHex) else palette.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (strings.isArabic) def.conditionAr else def.conditionEn,
                        color = palette.textSecondary
                    )
                    Text(
                        text = if (b.unlocked) {
                            if (strings.isArabic) "الحالة: مفتوحة ✨" else "Status: Unlocked ✨"
                        } else {
                            if (strings.isArabic) "الحالة: مقفلة 🔒" else "Status: Locked 🔒"
                        },
                        color = if (b.unlocked) palette.green else palette.textSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedBadge = null }) {
                    Text(strings.skip, color = palette.accentPrimary)
                }
            }
        )
    }
}

@Composable
private fun BadgeTile(
    badge: BadgeState,
    isArabic: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalGameVaultPalette.current
    val def = badge.definition
    val glowColor = Color(def.accentHex)

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .then(
                if (badge.unlocked) {
                    Modifier
                        .shadow(10.dp, RoundedCornerShape(18.dp), ambientColor = glowColor, spotColor = glowColor)
                        .background(palette.surfaceElevated)
                        .border(1.2.dp, glowColor.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                } else {
                    Modifier
                        .background(palette.surface.copy(alpha = 0.55f))
                        .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                        .alpha(0.58f)
                }
            )
            .clickable(onClick = onClick)
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (badge.unlocked) glowColor.copy(alpha = 0.22f)
                        else palette.surfaceElevated
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (badge.unlocked) iconForBadgeKey(def.iconKey) else Icons.Rounded.Lock,
                    contentDescription = if (isArabic) def.titleAr else def.titleEn,
                    tint = if (badge.unlocked) glowColor else palette.textSecondary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (isArabic) def.titleAr else def.titleEn,
                style = MaterialTheme.typography.labelMedium,
                color = if (badge.unlocked) palette.textPrimary else palette.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontSize = 11.sp
            )
        }
    }
}

fun iconForBadgeKey(key: String): ImageVector = when (key) {
    "gamepad" -> Icons.Rounded.SportsEsports
    "inventory" -> Icons.Rounded.Inventory2
    "library" -> Icons.Rounded.CollectionsBookmark
    "vault" -> Icons.Rounded.Shield
    "crown" -> Icons.Rounded.WorkspacePremium
    "timer" -> Icons.Rounded.Timer
    "hourglass" -> Icons.Rounded.HourglassBottom
    "bolt" -> Icons.Rounded.Bolt
    "flame" -> Icons.Rounded.LocalFireDepartment
    "star" -> Icons.Rounded.Star
    "shield" -> Icons.Rounded.Shield
    "trophy" -> Icons.Rounded.EmojiEvents
    "moon" -> Icons.Rounded.DarkMode
    "sun" -> Icons.Rounded.WbSunny
    "check" -> Icons.Rounded.CheckCircle
    "medal" -> Icons.Rounded.MilitaryTech
    "edit" -> Icons.Rounded.EditNote
    "heart" -> Icons.Rounded.Favorite
    "explore" -> Icons.Rounded.Explore
    "devices" -> Icons.Rounded.Devices
    "folder" -> Icons.Rounded.Folder
    "tag" -> Icons.Rounded.LocalOffer
    "target" -> Icons.Rounded.TrackChanges
    "sparkle" -> Icons.Rounded.AutoAwesome
    else -> Icons.Rounded.EmojiEvents
}
