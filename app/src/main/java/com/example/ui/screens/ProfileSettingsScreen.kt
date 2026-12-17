package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.cloud.onGoogleSignInClicked
import com.example.data.cloud.signOutGoogle
import com.example.data.local.AccentOption
import com.example.data.local.AppLanguage
import com.example.ui.components.AvatarGallery
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.VaultBackground
import com.example.ui.theme.LocalGameVaultPalette
import com.example.ui.theme.LocalStrings
import com.example.ui.viewmodel.GameVaultUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsScreen(
    uiState: GameVaultUiState,
    onBack: () -> Unit,
    onUpdateProfile: (name: String, title: String, avatarId: String, avatarUri: String, showcased: List<String>) -> Unit,
    onChangeLanguage: (AppLanguage) -> Unit,
    onChangeAccent: (AccentOption) -> Unit,
    onBuildExportJson: suspend () -> String,
    onImportBackupJson: (String) -> Unit,
    onSyncUpCloud: () -> Unit,
    onRestoreCloud: () -> Unit,
    onChangeFeedback: (haptics: Boolean, sounds: Boolean) -> Unit,
    onSetSecurityLock: (pinCode: String, biometric: Boolean) -> Unit,
    onLoadSampleData: () -> Unit,
    onClearSampleData: () -> Unit,
    onWipeAllData: () -> Unit,
    onNotify: (String) -> Unit
) {
    val palette = LocalGameVaultPalette.current
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var playerName by remember(uiState.prefs.playerName) { mutableStateOf(uiState.prefs.playerName) }
    var playerTitle by remember(uiState.prefs.playerTitle) { mutableStateOf(uiState.prefs.playerTitle) }
    var avatarId by remember(uiState.prefs.avatarId) { mutableStateOf(uiState.prefs.avatarId) }
    var avatarUri by remember(uiState.prefs.avatarUri) { mutableStateOf(uiState.prefs.avatarUri) }
    var showcased by remember(uiState.prefs.showcasedBadges) { mutableStateOf(uiState.prefs.showcasedBadges) }

    var showPinDialog by remember { mutableStateOf(false) }
    var pinDraft by remember { mutableStateOf("") }
    var wipeConfirmStep by remember { mutableIntStateOf(0) } // 0 none, 1 first confirm, 2 final confirm

    // مراقبة حالة تسجيل الدخول في Firebase Auth (اختياري للمزامنة السحابية)
    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) avatarUri = uri.toString()
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = onBuildExportJson()
                val ok = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                onNotify(
                    if (ok) {
                        if (strings.isArabic) "تم تصدير النسخة الاحتياطية بنجاح" else "JSON backup exported"
                    } else {
                        if (strings.isArabic) "فشل تصدير الملف" else "Failed to export backup"
                    }
                )
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.readText()
                    } catch (_: Exception) {
                        null
                    }
                }
                if (!raw.isNullOrBlank()) {
                    onImportBackupJson(raw)
                } else {
                    onNotify(if (strings.isArabic) "تعذر قراءة الملف" else "Could not read file")
                }
            }
        }
    }

    val badgeCandidates = remember(uiState.badges) {
        val unlocked = uiState.badges.filter { it.unlocked }
        if (unlocked.isNotEmpty()) unlocked else uiState.badges.take(6)
    }

    VaultBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 620.dp)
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
                Text(strings.profileSettingsTitle, style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1) بطاقة تعديل ملف اللاعب والشارات المعروضة
                GlassCard(glowBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PlayerAvatar(
                                avatarId = avatarId,
                                avatarUri = avatarUri,
                                contentDescription = playerName,
                                size = 68.dp
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${strings.levelLabel} ${uiState.levelProgress.level} • ${
                                        if (strings.isArabic) uiState.levelProgress.titleAr else uiState.levelProgress.titleEn
                                    }",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.accentPrimary
                                )
                                TextButton(
                                    onClick = {
                                        avatarPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = palette.accentPrimary)
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.uploadAvatar, color = palette.accentPrimary)
                                }
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(AvatarGallery.presets) { preset ->
                                val selected = avatarId == preset.id && avatarUri.isBlank()
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .border(if (selected) 2.dp else 1.dp, if (selected) palette.accentPrimary else palette.border, CircleShape)
                                        .clickable {
                                            avatarId = preset.id
                                            avatarUri = ""
                                        }
                                        .padding(2.dp)
                                ) {
                                    PlayerAvatar(preset.id, "", preset.id, size = 46.dp)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = playerName,
                            onValueChange = { playerName = it },
                            label = { Text(strings.playerNameLabel) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = vaultTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = playerTitle,
                            onValueChange = { playerTitle = it },
                            label = { Text(strings.playerTitleLabel) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = vaultTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = if (strings.isArabic) "أبرز 3 شارات في ملفك" else "Top 3 Showcased Badges",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            badgeCandidates.take(9).forEach { badge ->
                                val id = badge.definition.id
                                val isPicked = id in showcased
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isPicked) palette.accentPrimary.copy(alpha = 0.2f) else palette.surfaceElevated)
                                        .border(1.dp, if (isPicked) palette.accentPrimary else palette.border, RoundedCornerShape(12.dp))
                                        .clickable {
                                            showcased = if (isPicked) {
                                                showcased - id
                                            } else {
                                                (showcased + id).takeLast(3)
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = if (strings.isArabic) badge.definition.titleAr else badge.definition.titleEn,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isPicked) palette.accentPrimary else palette.textSecondary
                                    )
                                }
                            }
                        }

                        NeonGradientButton(
                            text = strings.saveGame,
                            icon = Icons.Rounded.Check,
                            onClick = {
                                onUpdateProfile(playerName, playerTitle, avatarId, avatarUri, showcased)
                            },
                            testTag = "save_profile_btn",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 2) اللغة ولون التمييز
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(strings.languageSetting, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            LangOptionButton(
                                text = "العربية (RTL)",
                                selected = uiState.prefs.language == AppLanguage.AR,
                                onClick = { onChangeLanguage(AppLanguage.AR) },
                                testTag = "lang_ar_btn",
                                modifier = Modifier.weight(1f)
                            )
                            LangOptionButton(
                                text = "English (LTR)",
                                selected = uiState.prefs.language == AppLanguage.EN,
                                onClick = { onChangeLanguage(AppLanguage.EN) },
                                testTag = "lang_en_btn",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(strings.accentSetting, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AccentOption.entries.forEach { opt ->
                                val selected = uiState.prefs.accent == opt
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color(opt.primaryHex))
                                        .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else palette.border, CircleShape)
                                        .clickable { onChangeAccent(opt) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = opt.key, tint = Color(0xFF040308))
                                    }
                                }
                            }
                        }
                    }
                }

                // 3) النسخ الاحتياطي المحلي JSON
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.backupSection, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { exportJsonLauncher.launch("gamevault_backup_${System.currentTimeMillis()}.json") },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_json_btn")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = palette.accentPrimary)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.exportJson, color = palette.accentPrimary)
                            }
                            OutlinedButton(
                                onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("import_json_btn")
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = palette.accentSecondary)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.importJson, color = palette.accentSecondary)
                            }
                        }
                    }
                }

                // 4) النسخ السحابي الاختياري (Firebase + Google Sign-In)
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.cloudBackupSection, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        val user = currentUser
                        if (user == null) {
                            OutlinedButton(
                                onClick = {
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            onNotify(if (strings.isArabic) "تم تسجيل الدخول بنجاح" else "Signed in with Google")
                                        },
                                        onAuthError = { err -> onNotify(err) },
                                        scope = scope
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("google_signin_btn")
                            ) {
                                Text(strings.signInGoogle, color = palette.accentPrimary)
                            }
                        } else {
                            key(user.uid) {
                                Text(
                                    text = user.displayName ?: user.email ?: user.uid,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.green,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (uiState.cloudSyncLoading) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = palette.accentPrimary, strokeWidth = 2.dp)
                                        Spacer(Modifier.width(10.dp))
                                        Text(if (strings.isArabic) "جاري المزامنة..." else "Syncing...", color = palette.textSecondary)
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = onSyncUpCloud,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = palette.accentPrimary)
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.syncUpCloud, color = palette.accentPrimary)
                                        }
                                        OutlinedButton(
                                            onClick = onRestoreCloud,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = palette.accentSecondary)
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.restoreCloud, color = palette.accentSecondary)
                                        }
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        signOutGoogle(credentialManager, scope) {
                                            onNotify(if (strings.isArabic) "تم تسجيل الخروج" else "Signed out")
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.Logout, contentDescription = null, tint = palette.pink)
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.signOutGoogle, color = palette.pink)
                                }
                            }
                        }
                    }
                }

                // 5) الاهتزاز والأصوات
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.feedbackSection, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.hapticsToggle, color = palette.textPrimary, modifier = Modifier.weight(1f))
                            Switch(
                                checked = uiState.prefs.hapticsEnabled,
                                onCheckedChange = { onChangeFeedback(it, uiState.prefs.soundsEnabled) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.soundsToggle, color = palette.textPrimary, modifier = Modifier.weight(1f))
                            Switch(
                                checked = uiState.prefs.soundsEnabled,
                                onCheckedChange = { onChangeFeedback(uiState.prefs.hapticsEnabled, it) }
                            )
                        }
                    }
                }

                // 6) قفل الخزنة (PIN + البصمة)
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.securitySection, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        val hasPin = uiState.prefs.pinCode.isNotEmpty()
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    pinDraft = ""
                                    showPinDialog = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = palette.accentPrimary)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.setPinLock, color = palette.accentPrimary)
                            }
                            if (hasPin) {
                                OutlinedButton(
                                    onClick = { onSetSecurityLock("", false) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(strings.removePinLock, color = palette.pink)
                                }
                            }
                        }
                        if (hasPin) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.biometricToggle, color = palette.textPrimary, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = uiState.prefs.biometricEnabled,
                                    onCheckedChange = { onSetSecurityLock(uiState.prefs.pinCode, it) }
                                )
                            }
                        }
                    }
                }

                // 7) البيانات التجريبية ومسح البيانات
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onLoadSampleData,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(strings.loadSampleData, color = palette.accentPrimary, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onClearSampleData,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(strings.clearSampleData, color = palette.yellow, maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = { wipeConfirmStep = 1 },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("wipe_all_data_btn")
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = palette.pink)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.wipeAllData, color = palette.pink)
                        }
                    }
                }

                // 8) حول GameVault وسياسة الخصوصية
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_gamevault_logo),
                                contentDescription = strings.appName,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(strings.aboutPrivacyTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text("GameVault v1.0", style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                            }
                        }
                        Text(
                            text = strings.privacyStatement,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }

                Spacer(Modifier.height(28.dp))
            }
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text(strings.setPinLock, color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = pinDraft,
                    onValueChange = { next -> pinDraft = next.filter { it.isDigit() }.take(4) },
                    label = { Text("4-Digit PIN") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    enabled = pinDraft.length == 4,
                    onClick = {
                        onSetSecurityLock(pinDraft, uiState.prefs.biometricEnabled)
                        showPinDialog = false
                        onNotify(if (strings.isArabic) "تم تفعيل قفل PIN" else "PIN lock enabled")
                    }
                ) { Text(strings.saveGame, color = palette.accentPrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text(strings.skip, color = palette.textSecondary) }
            }
        )
    }

    if (wipeConfirmStep == 1) {
        AlertDialog(
            onDismissRequest = { wipeConfirmStep = 0 },
            containerColor = palette.surfaceElevated,
            title = { Text(strings.wipeAllData, color = palette.pink) },
            text = {
                Text(
                    if (strings.isArabic) "سيتم حذف جميع الألعاب والجلسات والقوائم والإعدادات من هذا الجهاز."
                    else "This will erase all games, sessions, lists, and settings from this device.",
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { wipeConfirmStep = 2 }) {
                    Text(strings.next, color = palette.pink)
                }
            },
            dismissButton = {
                TextButton(onClick = { wipeConfirmStep = 0 }) {
                    Text(strings.skip, color = palette.textSecondary)
                }
            }
        )
    } else if (wipeConfirmStep == 2) {
        AlertDialog(
            onDismissRequest = { wipeConfirmStep = 0 },
            containerColor = palette.surfaceElevated,
            title = {
                Text(
                    if (strings.isArabic) "تأكيد نهائي" else "Final Confirmation",
                    color = palette.pink
                )
            },
            text = {
                Text(
                    if (strings.isArabic) "هل أنت متأكد تماماً؟ لا يمكن التراجع عن هذه الخطوة."
                    else "Are you completely sure? This action cannot be undone.",
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    wipeConfirmStep = 0
                    onWipeAllData()
                }) {
                    Text(strings.deleteAction, color = palette.pink, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { wipeConfirmStep = 0 }) {
                    Text(strings.skip, color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun LangOptionButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalGameVaultPalette.current
    Box(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) palette.accentPrimary else palette.surfaceElevated)
            .border(1.dp, if (selected) palette.accentPrimary else palette.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color(0xFF040308) else palette.textPrimary,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
