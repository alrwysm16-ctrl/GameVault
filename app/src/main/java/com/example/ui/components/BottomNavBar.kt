package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalGameVaultPalette
import com.example.ui.theme.LocalStrings

enum class MainTab(val route: String) {
    LIBRARY("library"),
    STATS("stats"),
    ADD("add_game"),
    ACHIEVEMENTS("achievements"),
    ASSISTANT("assistant")
}

@Composable
fun VaultBottomNavBar(
    currentRoute: String,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGameVaultPalette.current
    val strings = LocalStrings.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = 20.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = palette.accentSecondary.copy(alpha = 0.38f),
                    spotColor = palette.accentPrimary.copy(alpha = 0.32f)
                )
                .clip(RoundedCornerShape(28.dp))
                .background(palette.surface.copy(alpha = 0.94f))
                .border(1.dp, palette.border, RoundedCornerShape(28.dp))
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavTabItem(
                selected = currentRoute == MainTab.LIBRARY.route,
                label = strings.tabLibrary,
                iconSelected = Icons.Rounded.SportsEsports,
                iconDefault = Icons.Outlined.SportsEsports,
                testTag = "nav_library",
                onClick = { onSelectTab(MainTab.LIBRARY) },
                modifier = Modifier.weight(1f)
            )
            NavTabItem(
                selected = currentRoute == MainTab.STATS.route,
                label = strings.tabStats,
                iconSelected = Icons.Rounded.BarChart,
                iconDefault = Icons.Outlined.BarChart,
                testTag = "nav_stats",
                onClick = { onSelectTab(MainTab.STATS) },
                modifier = Modifier.weight(1f)
            )

            // زر + المركزي المتوهّج
            Box(
                modifier = Modifier
                    .testTag("nav_add_game")
                    .size(52.dp)
                    .shadow(
                        elevation = 16.dp,
                        shape = CircleShape,
                        ambientColor = palette.accentPrimary,
                        spotColor = palette.accentSecondary
                    )
                    .clip(CircleShape)
                    .background(palette.brandGradient)
                    .clickable { onSelectTab(MainTab.ADD) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = strings.tabAdd,
                    tint = Color(0xFF040308),
                    modifier = Modifier.size(28.dp)
                )
            }

            NavTabItem(
                selected = currentRoute == MainTab.ACHIEVEMENTS.route,
                label = strings.tabAchievements,
                iconSelected = Icons.Rounded.EmojiEvents,
                iconDefault = Icons.Outlined.EmojiEvents,
                testTag = "nav_achievements",
                onClick = { onSelectTab(MainTab.ACHIEVEMENTS) },
                modifier = Modifier.weight(1f)
            )
            NavTabItem(
                selected = currentRoute == MainTab.ASSISTANT.route,
                label = strings.tabAssistant,
                iconSelected = Icons.Rounded.AutoAwesome,
                iconDefault = Icons.Outlined.AutoAwesome,
                testTag = "nav_assistant",
                onClick = { onSelectTab(MainTab.ASSISTANT) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun NavTabItem(
    selected: Boolean,
    label: String,
    iconSelected: ImageVector,
    iconDefault: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGameVaultPalette.current
    val tint = if (selected) palette.accentPrimary else palette.textSecondary

    Column(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) iconSelected else iconDefault,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .size(if (selected) 5.dp else 0.dp)
                .clip(CircleShape)
                .background(if (selected) palette.accentPrimary else Color.Transparent)
        )
    }
}

@Composable
fun VaultNavigationRail(
    currentRoute: String,
    onSelectTab: (MainTab) -> Unit
) {
    val palette = LocalGameVaultPalette.current
    val strings = LocalStrings.current

    NavigationRail(
        containerColor = palette.surface.copy(alpha = 0.96f),
        contentColor = palette.textPrimary
    ) {
        Spacer(Modifier.height(16.dp))
        NavigationRailItem(
            selected = currentRoute == MainTab.LIBRARY.route,
            onClick = { onSelectTab(MainTab.LIBRARY) },
            icon = { Icon(Icons.Rounded.SportsEsports, contentDescription = strings.tabLibrary) },
            label = { Text(strings.tabLibrary) }
        )
        NavigationRailItem(
            selected = currentRoute == MainTab.STATS.route,
            onClick = { onSelectTab(MainTab.STATS) },
            icon = { Icon(Icons.Rounded.BarChart, contentDescription = strings.tabStats) },
            label = { Text(strings.tabStats) }
        )
        NavigationRailItem(
            selected = currentRoute == MainTab.ADD.route,
            onClick = { onSelectTab(MainTab.ADD) },
            icon = { Icon(Icons.Rounded.Add, contentDescription = strings.tabAdd) },
            label = { Text(strings.tabAdd) }
        )
        NavigationRailItem(
            selected = currentRoute == MainTab.ACHIEVEMENTS.route,
            onClick = { onSelectTab(MainTab.ACHIEVEMENTS) },
            icon = { Icon(Icons.Rounded.EmojiEvents, contentDescription = strings.tabAchievements) },
            label = { Text(strings.tabAchievements) }
        )
        NavigationRailItem(
            selected = currentRoute == MainTab.ASSISTANT.route,
            onClick = { onSelectTab(MainTab.ASSISTANT) },
            icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = strings.tabAssistant) },
            label = { Text(strings.tabAssistant) }
        )
    }
}
