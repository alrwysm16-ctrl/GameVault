package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AvatarGallery
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.VaultBackground
import com.example.ui.theme.LocalGameVaultPalette
import com.example.ui.theme.LocalStrings
import kotlinx.coroutines.delay

@Composable
fun SplashVaultScreen(
    onFinished: () -> Unit
) {
    val palette = LocalGameVaultPalette.current
    val strings = LocalStrings.current
    val ringRotation = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.65f) }

    LaunchedEffect(Unit) {
        logoScale.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        ringRotation.animateTo(360f, tween(700, easing = FastOutSlowInEasing))
        delay(250)
        onFinished()
    }

    VaultBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(180.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(palette.accentPrimary, palette.accentSecondary, Color.Transparent)
                        ),
                        startAngle = ringRotation.value - 90f,
                        sweepAngle = 260f,
                        useCenter = false,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Image(
                    painter = painterResource(id = R.drawable.ic_gamevault_logo),
                    contentDescription = strings.appName,
                    modifier = Modifier
                        .size(134.dp)
                        .scale(logoScale.value)
                        .clip(CircleShape)
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = strings.appName,
                style = MaterialTheme.typography.displaySmall,
                color = palette.textPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = strings.splashSubtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.accentPrimary
            )
        }
    }
}

@Composable
fun OnboardingScreen(
    onComplete: (name: String, title: String, avatarId: String, avatarUri: String, loadDemo: Boolean) -> Unit
) {
    val palette = LocalGameVaultPalette.current
    val strings = LocalStrings.current

    var step by remember { mutableIntStateOf(0) } // 0..2 slides, 3 profile creation
    var playerName by remember { mutableStateOf("") }
    var playerTitle by remember { mutableStateOf("") }
    var selectedAvatarId by remember { mutableStateOf("neon_controller") }
    var selectedAvatarUri by remember { mutableStateOf("") }
    var loadDemo by remember { mutableStateOf(true) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) selectedAvatarUri = uri.toString()
    }

    val slides = listOf(
        Triple(Icons.Rounded.SportsEsports, strings.onboard1Title, strings.onboard1Desc),
        Triple(Icons.Rounded.BarChart, strings.onboard2Title, strings.onboard2Desc),
        Triple(Icons.Rounded.AutoAwesome, strings.onboard3Title, strings.onboard3Desc)
    )

    VaultBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_gamevault_logo),
                        contentDescription = null,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(strings.appName, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                }
                if (step < 3) {
                    TextButton(
                        onClick = { step = 3 },
                        modifier = Modifier.testTag("onboarding_skip")
                    ) {
                        Text(strings.skip, color = palette.textSecondary)
                    }
                }
            }

            if (step < 3) {
                Spacer(Modifier.weight(1f))
                val (icon, title, desc) = slides[step]
                GlassCard(
                    glowBorder = true,
                    contentPadding = PaddingValues(28.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(palette.brandGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = Color(0xFF07050F),
                                modifier = Modifier.size(46.dp)
                            )
                        }
                        Spacer(Modifier.height(24.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) { idx ->
                        val active = idx == step
                        val w by animateFloatAsState(if (active) 28f else 8f, label = "dot")
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(w.dp)
                                .clip(CircleShape)
                                .background(if (active) palette.accentPrimary else palette.surfaceElevated)
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                NeonGradientButton(
                    text = strings.next,
                    onClick = { step++ },
                    testTag = "onboarding_next",
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                // شاشة إنشاء ملف اللاعب
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = strings.createProfileTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.height(16.dp))
                    PlayerAvatar(
                        avatarId = selectedAvatarId,
                        avatarUri = selectedAvatarUri,
                        contentDescription = strings.chooseAvatar,
                        size = 92.dp
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = palette.accentPrimary)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.uploadAvatar, color = palette.accentPrimary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.chooseAvatar,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textSecondary,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(AvatarGallery.presets) { preset ->
                            val isSelected = selectedAvatarId == preset.id && selectedAvatarUri.isBlank()
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) palette.accentPrimary else palette.border,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        selectedAvatarId = preset.id
                                        selectedAvatarUri = ""
                                    }
                                    .padding(3.dp)
                            ) {
                                PlayerAvatar(
                                    avatarId = preset.id,
                                    avatarUri = "",
                                    contentDescription = preset.id,
                                    size = 50.dp
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    OutlinedTextField(
                        value = playerName,
                        onValueChange = { playerName = it },
                        label = { Text(strings.playerNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accentPrimary,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = playerTitle,
                        onValueChange = { playerTitle = it },
                        label = { Text(strings.playerTitleLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accentPrimary,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_title_input")
                    )
                    Spacer(Modifier.height(16.dp))
                    GlassCard(
                        onClick = { loadDemo = !loadDemo },
                        glowBorder = loadDemo,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (loadDemo) palette.accentPrimary else palette.surfaceElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                if (loadDemo) {
                                    Text("✓", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = strings.loadSampleData,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
                NeonGradientButton(
                    text = strings.startVault,
                    onClick = {
                        onComplete(
                            playerName.ifBlank { if (strings.isArabic) "لاعب الخزنة" else "Vault Gamer" },
                            playerTitle.ifBlank { if (strings.isArabic) "مستكشف الألعاب" else "Game Explorer" },
                            selectedAvatarId,
                            selectedAvatarUri,
                            loadDemo
                        )
                    },
                    testTag = "finish_onboarding_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
