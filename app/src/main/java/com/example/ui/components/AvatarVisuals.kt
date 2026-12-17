package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.LocalGameVaultPalette

data class BuiltInAvatar(
    val id: String,
    val icon: ImageVector,
    val colorStart: Long,
    val colorEnd: Long
)

object AvatarGallery {
    val presets: List<BuiltInAvatar> = listOf(
        BuiltInAvatar("neon_controller", Icons.Rounded.SportsEsports, 0xFF00E5FF, 0xFFB14DFF),
        BuiltInAvatar("cyber_bolt", Icons.Rounded.Bolt, 0xFFFFC53D, 0xFFFF3DA5),
        BuiltInAvatar("flame_hero", Icons.Rounded.LocalFireDepartment, 0xFFFF3DA5, 0xFFB14DFF),
        BuiltInAvatar("star_rocket", Icons.Rounded.RocketLaunch, 0xFF00E5FF, 0xFF2EE59D),
        BuiltInAvatar("vault_shield", Icons.Rounded.Shield, 0xFFB14DFF, 0xFF00E5FF),
        BuiltInAvatar("neon_gem", Icons.Rounded.Diamond, 0xFF2EE59D, 0xFF00B8D4),
        BuiltInAvatar("arcade_dice", Icons.Rounded.Casino, 0xFFFFC53D, 0xFF00E5FF),
        BuiltInAvatar("ai_spark", Icons.Rounded.AutoAwesome, 0xFFB14DFF, 0xFFFF3DA5)
    )

    fun byId(id: String): BuiltInAvatar = presets.firstOrNull { it.id == id } ?: presets.first()
}

@Composable
fun PlayerAvatar(
    avatarId: String,
    avatarUri: String,
    contentDescription: String,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalGameVaultPalette.current
    val preset = AvatarGallery.byId(avatarId)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(Color(preset.colorStart), Color(preset.colorEnd))
                )
            )
            .border(1.5.dp, palette.accentPrimary.copy(alpha = 0.7f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (avatarUri.isNotBlank()) {
            AsyncImage(
                model = avatarUri,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = preset.icon,
                contentDescription = contentDescription,
                tint = Color(0xFF07050F),
                modifier = Modifier.size(size * 0.54f)
            )
        }
    }
}
