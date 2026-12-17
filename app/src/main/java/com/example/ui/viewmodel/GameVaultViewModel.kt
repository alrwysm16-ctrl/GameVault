package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AutoFillGameResult
import com.example.ai.GameVaultAiRepository
import com.example.data.backup.JsonBackupManager
import com.example.data.cloud.CloudBackupRepository
import com.example.data.local.AccentOption
import com.example.data.local.AppLanguage
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DailyChallengeEntity
import com.example.data.local.GameEntity
import com.example.data.local.GameListCrossRef
import com.example.data.local.GameListEntity
import com.example.data.local.GameStatus
import com.example.data.local.GameVaultDatabase
import com.example.data.local.PlaySessionEntity
import com.example.data.local.SampleDataSeeder
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserPrefs
import com.example.domain.BadgeCatalog
import com.example.domain.BadgeState
import com.example.domain.LevelProgress
import com.example.domain.LevelSystem
import com.example.domain.StatsCalculator
import com.example.domain.VaultStats
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AiOpState {
    data object Idle : AiOpState
    data object Loading : AiOpState
    data class Error(val message: String) : AiOpState
}

data class ActivePlayTimerState(
    val gameId: String? = null,
    val gameTitle: String = "",
    val elapsedSeconds: Long = 0L,
    val isRunning: Boolean = false,
    val startedAtMs: Long = 0L
)

data class GameVaultUiState(
    val isLoading: Boolean = true,
    val prefs: UserPrefs = UserPrefs(),
    val games: List<GameEntity> = emptyList(),
    val sessions: List<PlaySessionEntity> = emptyList(),
    val lists: List<GameListEntity> = emptyList(),
    val listCrossRefs: List<GameListCrossRef> = emptyList(),
    val chatMessages: List<ChatMessageEntity> = emptyList(),
    val challenges: List<DailyChallengeEntity> = emptyList(),
    val todayChallenge: DailyChallengeEntity? = null,
    val stats: VaultStats = StatsCalculator.calculate(emptyList(), emptyList()),
    val levelProgress: LevelProgress = LevelSystem.computeProgress(0),
    val badges: List<BadgeState> = emptyList(),
    val activeTimer: ActivePlayTimerState = ActivePlayTimerState(),
    val aiChatState: AiOpState = AiOpState.Idle,
    val aiAutoFillState: AiOpState = AiOpState.Idle,
    val aiSummaryLoading: Boolean = false,
    val cloudSyncLoading: Boolean = false
)

class GameVaultViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val db = GameVaultDatabase.getInstance(appContext)
    private val dao = db.dao()
    private val prefsRepo = UserPreferencesRepository(appContext)
    private val aiRepo = GameVaultAiRepository()
    private val cloudRepo = CloudBackupRepository(appContext)

    private val _activeTimer = MutableStateFlow(ActivePlayTimerState())
    private val _aiChatState = MutableStateFlow<AiOpState>(AiOpState.Idle)
    private val _aiAutoFillState = MutableStateFlow<AiOpState>(AiOpState.Idle)
    private val _aiSummaryLoading = MutableStateFlow(false)
    private val _cloudSyncLoading = MutableStateFlow(false)

    private val _confettiTrigger = MutableStateFlow(0)
    val confettiTrigger: StateFlow<Int> = _confettiTrigger.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _autoFillResult = MutableSharedFlow<Pair<AutoFillGameResult, Boolean>>(extraBufferCapacity = 2)
    val autoFillResult: SharedFlow<Pair<AutoFillGameResult, Boolean>> = _autoFillResult.asSharedFlow()

    private var timerJob: Job? = null

    private val coreDataFlow = combine(
        prefsRepo.prefsFlow,
        dao.observeGames(),
        dao.observeSessions(),
        dao.observeLists(),
        dao.observeListCrossRefs()
    ) { prefs, games, sessions, lists, refs ->
        CoreDataSnapshot(prefs, games, sessions, lists, refs)
    }

    private val extraDataFlow = combine(
        dao.observeChatMessages(),
        dao.observeDailyChallenges(),
        _activeTimer,
        _aiChatState,
        _aiAutoFillState
    ) { chat, challenges, timer, chatState, fillState ->
        ExtraDataSnapshot(chat, challenges, timer, chatState, fillState)
    }

    val uiState: StateFlow<GameVaultUiState> = combine(
        coreDataFlow,
        extraDataFlow,
        _aiSummaryLoading,
        _cloudSyncLoading
    ) { core, extra, summaryLoading, cloudLoading ->
        val stats = StatsCalculator.calculate(core.games, core.sessions)
        val userChatCount = extra.chat.count { it.role == "user" }
        val totalXp = LevelSystem.calculateTotalXp(
            games = core.games,
            challenges = extra.challenges,
            currentStreakDays = stats.currentStreakDays,
            chatMessageCount = userChatCount
        )
        val levelProgress = LevelSystem.computeProgress(totalXp)
        val badges = BadgeCatalog.evaluate(
            games = core.games,
            sessions = core.sessions,
            lists = core.lists,
            challenges = extra.challenges,
            streakDays = stats.currentStreakDays,
            level = levelProgress.level,
            userChatCount = userChatCount
        )
        val todayKey = StatsCalculator.dateKeyFor(System.currentTimeMillis())
        val todayChallenge = extra.challenges.firstOrNull { it.dateKey == todayKey }

        GameVaultUiState(
            isLoading = false,
            prefs = core.prefs,
            games = core.games,
            sessions = core.sessions,
            lists = core.lists,
            listCrossRefs = core.refs,
            chatMessages = extra.chat,
            challenges = extra.challenges,
            todayChallenge = todayChallenge,
            stats = stats,
            levelProgress = levelProgress,
            badges = badges,
            activeTimer = extra.timer,
            aiChatState = extra.chatState,
            aiAutoFillState = extra.fillState,
            aiSummaryLoading = summaryLoading,
            cloudSyncLoading = cloudLoading
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = GameVaultUiState()
    )

    init {
        viewModelScope.launch {
            SampleDataSeeder.ensureBuiltInLists(dao)
            ensureDailyChallengeExists()
        }

        // مراقبة فتح شارات جديدة أو ارتقاء المستوى لتشغيل الاحتفال
        viewModelScope.launch {
            uiState.collect { state ->
                if (state.isLoading) return@collect
                val unlockedIds = state.badges.filter { it.unlocked }.map { it.definition.id }.toSet()
                val seen = state.prefs.seenUnlockedBadges
                val newBadges = unlockedIds - seen
                val leveledUp = state.levelProgress.level > state.prefs.lastCelebratedLevel && state.prefs.onboardingDone

                if ((newBadges.isNotEmpty() || leveledUp) && state.games.isNotEmpty()) {
                    if (seen.isNotEmpty() || leveledUp) {
                        _confettiTrigger.value += 1
                        if (state.prefs.hapticsEnabled) triggerGentleVibration()
                        val msg = if (state.prefs.language == AppLanguage.AR) {
                            if (leveledUp) "تهانينا! وصلت للمستوى ${state.levelProgress.level}!" else "تم فتح إنجاز جديد!"
                        } else {
                            if (leveledUp) "Level ${state.levelProgress.level} reached!" else "New badge unlocked!"
                        }
                        _toastMessage.tryEmit(msg)
                    }
                    prefsRepo.markBadgesAndLevelSeen(unlockedIds, state.levelProgress.level)
                }
            }
        }
    }

    private suspend fun ensureDailyChallengeExists() {
        val todayKey = StatsCalculator.dateKeyFor(System.currentTimeMillis())
        val existing = dao.getDailyChallengeOnce(todayKey)
        if (existing != null) return
        val games = dao.getAllGamesOnce()
        if (games.isEmpty()) return
        val seedIndex = Math.abs(todayKey.hashCode()) % games.size
        val picked = games[seedIndex]
        dao.upsertDailyChallenge(
            DailyChallengeEntity(
                dateKey = todayKey,
                gameId = picked.id,
                gameTitle = picked.title,
                targetMinutes = 20,
                progressSeconds = 0L,
                completed = false,
                swappedToday = false,
                xpReward = 150
            )
        )
    }

    fun swapDailyChallenge() {
        viewModelScope.launch {
            val todayKey = StatsCalculator.dateKeyFor(System.currentTimeMillis())
            val current = dao.getDailyChallengeOnce(todayKey)
            val games = dao.getAllGamesOnce()
            if (games.size <= 1) {
                emitToast(if (isArabic()) "أضف المزيد من الألعاب لتبديل التحدي" else "Add more games to swap challenge")
                return@launch
            }
            if (current?.swappedToday == true) {
                emitToast(if (isArabic()) "يمكنك تغيير التحدي مرة واحدة يومياً فقط" else "You can only swap once per day")
                return@launch
            }
            val candidate = games.filter { it.id != current?.gameId }.random()
            dao.upsertDailyChallenge(
                DailyChallengeEntity(
                    dateKey = todayKey,
                    gameId = candidate.id,
                    gameTitle = candidate.title,
                    targetMinutes = 20,
                    progressSeconds = 0L,
                    completed = false,
                    swappedToday = true,
                    xpReward = 150
                )
            )
        }
    }

    // --- مؤقت اللعب التلقائي ---
    fun startPlaySession(game: GameEntity) {
        val current = _activeTimer.value
        if (current.gameId == game.id && current.isRunning) return
        if (current.gameId != null && current.gameId != game.id) {
            // حفظ الجلسة السابقة قبل بدء الجديدة
            viewModelScope.launch { persistActiveSession() }
        }
        _activeTimer.value = ActivePlayTimerState(
            gameId = game.id,
            gameTitle = game.title,
            elapsedSeconds = if (current.gameId == game.id) current.elapsedSeconds else 0L,
            isRunning = true,
            startedAtMs = System.currentTimeMillis()
        )
        startTimerLoop()
    }

    fun pausePlaySession() {
        if (!_activeTimer.value.isRunning) return
        _activeTimer.value = _activeTimer.value.copy(isRunning = false)
        timerJob?.cancel()
    }

    fun resumePlaySession() {
        val current = _activeTimer.value
        if (current.gameId == null || current.isRunning) return
        _activeTimer.value = current.copy(isRunning = true)
        startTimerLoop()
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_activeTimer.value.isRunning) {
                delay(1000L)
                if (_activeTimer.value.isRunning) {
                    _activeTimer.value = _activeTimer.value.copy(
                        elapsedSeconds = _activeTimer.value.elapsedSeconds + 1L
                    )
                }
            }
        }
    }

    fun stopAndSavePlaySession() {
        timerJob?.cancel()
        viewModelScope.launch {
            persistActiveSession()
        }
    }

    private suspend fun persistActiveSession() {
        val snapshot = _activeTimer.value
        _activeTimer.value = ActivePlayTimerState()
        val gameId = snapshot.gameId ?: return
        val secs = snapshot.elapsedSeconds
        if (secs < 3L) return

        val recordedSecs = secs.coerceAtLeast(60L) // احتساب جلسة سريعة كدقيقة واحدة على الأقل عند الاختبار أو وقتها الفعلي
        val actualSecs = if (secs >= 60L) secs else recordedSecs
        val game = dao.getGameOnce(gameId) ?: return
        dao.insertSession(
            PlaySessionEntity(
                gameId = gameId,
                startedAt = snapshot.startedAtMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
                durationSeconds = actualSecs
            )
        )
        dao.updateGame(
            game.copy(
                playtimeSeconds = game.playtimeSeconds + actualSecs,
                lastPlayedAt = System.currentTimeMillis()
            )
        )

        // تحديث تقدم التحدي اليومي إن كانت هي لعبة اليوم
        val todayKey = StatsCalculator.dateKeyFor(System.currentTimeMillis())
        val challenge = dao.getDailyChallengeOnce(todayKey)
        if (challenge != null && challenge.gameId == gameId && !challenge.completed) {
            val newProg = challenge.progressSeconds + actualSecs
            val done = newProg >= challenge.targetMinutes * 60L
            dao.upsertDailyChallenge(challenge.copy(progressSeconds = newProg, completed = done))
            if (done) {
                _confettiTrigger.value += 1
                emitToast(if (isArabic()) "أكملت تحدي اليوم! +${challenge.xpReward} XP" else "Daily challenge completed! +${challenge.xpReward} XP")
            }
        } else {
            emitToast(if (isArabic()) "تم حفظ جلسة اللعب (${actualSecs / 60} د)" else "Play session saved (${actualSecs / 60}m)")
        }
    }

    // --- إدارة الألعاب ---
    fun upsertGame(game: GameEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            dao.upsertGame(game)
            syncBuiltInListMembership(game)
            ensureDailyChallengeExists()
            onDone()
        }
    }

    private suspend fun syncBuiltInListMembership(game: GameEntity) {
        if (game.favorite) dao.addGameToList(GameListCrossRef("builtin_favorites", game.id))
        else dao.removeGameFromList("builtin_favorites", game.id)

        val statusListId = when (GameStatus.fromKey(game.status)) {
            GameStatus.PLAYING -> "builtin_playing"
            GameStatus.COMPLETED -> "builtin_completed"
            GameStatus.BACKLOG -> "builtin_backlog"
            GameStatus.DROPPED -> "builtin_dropped"
        }
        listOf("builtin_playing", "builtin_completed", "builtin_backlog", "builtin_dropped").forEach { lid ->
            if (lid == statusListId) dao.addGameToList(GameListCrossRef(lid, game.id))
            else dao.removeGameFromList(lid, game.id)
        }
    }

    fun toggleFavorite(game: GameEntity) {
        viewModelScope.launch {
            val updated = game.copy(favorite = !game.favorite)
            dao.updateGame(updated)
            syncBuiltInListMembership(updated)
        }
    }

    fun updateGameNotes(game: GameEntity, newNotes: String) {
        viewModelScope.launch {
            dao.updateGame(game.copy(notes = newNotes))
            emitToast(if (isArabic()) "تم حفظ الملاحظات" else "Notes saved")
        }
    }

    fun deleteGames(ids: List<String>) {
        viewModelScope.launch {
            dao.deleteGamesByIds(ids)
            emitToast(if (isArabic()) "تم حذف الألعاب المحددة" else "Selected games deleted")
        }
    }

    fun addTagToGames(ids: List<String>, newTag: String) {
        val cleanTag = newTag.trim()
        if (cleanTag.isEmpty()) return
        viewModelScope.launch {
            ids.forEach { id ->
                val g = dao.getGameOnce(id) ?: return@forEach
                val tags = (g.tagList + cleanTag).distinct()
                dao.updateGame(g.copy(tags = tags.joinToString(", ")))
            }
            emitToast(if (isArabic()) "تمت إضافة الوسم" else "Tag added")
        }
    }

    fun moveGamesToList(listId: String, gameIds: List<String>) {
        viewModelScope.launch {
            val refs = gameIds.map { GameListCrossRef(listId = listId, gameId = it) }
            dao.addGamesToList(refs)
            emitToast(if (isArabic()) "تم النقل إلى القائمة" else "Added to list")
        }
    }

    fun toggleGameInList(listId: String, gameId: String, currentlyInList: Boolean) {
        viewModelScope.launch {
            if (currentlyInList) dao.removeGameFromList(listId, gameId)
            else dao.addGameToList(GameListCrossRef(listId, gameId))
        }
    }

    // --- القوائم المخصصة ---
    fun createCustomList(name: String, colorHex: Long, iconKey: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val nextOrder = (uiState.value.lists.maxOfOrNull { it.sortOrder } ?: 4) + 1
            dao.upsertList(
                GameListEntity(
                    nameAr = trimmed,
                    nameEn = trimmed,
                    colorHex = colorHex,
                    iconKey = iconKey,
                    sortOrder = nextOrder,
                    builtInType = ""
                )
            )
        }
    }

    fun deleteCustomList(listId: String) {
        viewModelScope.launch { dao.deleteCustomList(listId) }
    }

    fun reorderLists(reordered: List<GameListEntity>) {
        viewModelScope.launch {
            val updated = reordered.mapIndexed { idx, item -> item.copy(sortOrder = idx) }
            dao.upsertLists(updated)
        }
    }

    // --- الذكاء الاصطناعي (Gemini + بديل محلي) ---
    fun autoFillWithAi(queryOrUrl: String) {
        if (queryOrUrl.isBlank()) return
        viewModelScope.launch {
            _aiAutoFillState.value = AiOpState.Loading
            val arabic = isArabic()
            val result = aiRepo.autoFillGame(queryOrUrl, arabic)
            result.onSuccess { data ->
                _aiAutoFillState.value = AiOpState.Idle
                _autoFillResult.tryEmit(data to false)
            }.onFailure { err ->
                if (err is CancellationException) throw err
                // استخدام البديل المحلي مع توضيح الحالة للمستخدم
                val fallback = aiRepo.localAutoFillFallback(queryOrUrl, arabic)
                _aiAutoFillState.value = AiOpState.Error(err.localizedMessage ?: "AI unavailable")
                _autoFillResult.tryEmit(fallback to true)
            }
        }
    }

    fun refreshWeeklySummary() {
        viewModelScope.launch {
            _aiSummaryLoading.value = true
            val state = uiState.value
            val arabic = isArabic()
            val res = aiRepo.generateWeeklySummary(state.stats, state.games, arabic)
            res.onSuccess { summary ->
                prefsRepo.setAiWeeklySummary(summary)
            }.onFailure { err ->
                if (err is CancellationException) throw err
                val fallback = aiRepo.localWeeklySummaryFallback(state.stats, state.games, arabic)
                prefsRepo.setAiWeeklySummary(fallback)
                emitToast(if (arabic) "تم إنشاء ملخص محلي لعدم توفر الاتصال" else "Generated offline summary")
            }
            _aiSummaryLoading.value = false
        }
    }

    fun sendAssistantMessage(userText: String) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val state = uiState.value
            val arabic = isArabic()
            dao.insertChatMessage(ChatMessageEntity(role = "user", text = trimmed))
            _aiChatState.value = AiOpState.Loading

            val historyPairs = state.chatMessages.map { it.role to it.text }
            val result = aiRepo.askAssistant(trimmed, historyPairs, state.games, state.stats, arabic)
            result.onSuccess { reply ->
                _aiChatState.value = AiOpState.Idle
                dao.insertChatMessage(
                    ChatMessageEntity(
                        role = "assistant",
                        text = reply.replyText,
                        suggestedGameIds = reply.suggestions.joinToString(",") { it.gameId },
                        suggestedReasons = reply.suggestions.joinToString("||") { it.reason }
                    )
                )
            }.onFailure { err ->
                if (err is CancellationException) throw err
                val fallback = aiRepo.localAssistantFallback(trimmed, state.games, state.stats, arabic)
                _aiChatState.value = AiOpState.Error(err.localizedMessage ?: "Offline mode")
                dao.insertChatMessage(
                    ChatMessageEntity(
                        role = "assistant",
                        text = fallback.replyText,
                        suggestedGameIds = fallback.suggestions.joinToString(",") { it.gameId },
                        suggestedReasons = fallback.suggestions.joinToString("||") { it.reason }
                    )
                )
            }
        }
    }

    fun clearChat() {
        viewModelScope.launch { dao.clearChatMessages() }
    }

    // --- التفضيلات والإعدادات ---
    fun completeOnboarding(name: String, title: String, avatarId: String, avatarUri: String) {
        viewModelScope.launch {
            prefsRepo.completeOnboarding(name, title, avatarId, avatarUri)
        }
    }

    fun updateProfile(name: String, title: String, avatarId: String, avatarUri: String, showcased: List<String>) {
        viewModelScope.launch {
            prefsRepo.updateProfile(name, title, avatarId, avatarUri, showcased)
            emitToast(if (isArabic()) "تم تحديث ملف اللاعب" else "Profile updated")
        }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { prefsRepo.setLanguage(lang) }
    }

    fun setAccent(accent: AccentOption) {
        viewModelScope.launch { prefsRepo.setAccent(accent) }
    }

    fun setWeeklyGoal(minutes: Int) {
        viewModelScope.launch { prefsRepo.setWeeklyGoalMinutes(minutes) }
    }

    fun setLibraryViewMode(isList: Boolean, columns: Int) {
        viewModelScope.launch { prefsRepo.setLibraryViewMode(isList, columns) }
    }

    fun setReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            prefsRepo.setReminderSettings(enabled, hour, minute)
            ReminderScheduler.scheduleDailyReminder(appContext, enabled, hour, minute)
        }
    }

    fun setFeedbackSettings(haptics: Boolean, sounds: Boolean) {
        viewModelScope.launch { prefsRepo.setFeedbackSettings(haptics, sounds) }
    }

    fun setSecurityLock(pinCode: String, biometric: Boolean) {
        viewModelScope.launch { prefsRepo.setSecurityLock(pinCode, biometric) }
    }

    // --- البيانات التجريبية والنسخ الاحتياطي ---
    fun loadSampleData() {
        viewModelScope.launch {
            SampleDataSeeder.loadSampleData(dao)
            ensureDailyChallengeExists()
            emitToast(if (isArabic()) "تم تحميل 8 ألعاب تجريبية مع الإحصائيات!" else "Loaded 8 sample games & stats!")
        }
    }

    fun clearSampleData() {
        viewModelScope.launch {
            SampleDataSeeder.clearSampleData(dao)
            emitToast(if (isArabic()) "تمت إزالة البيانات التجريبية" else "Sample data removed")
        }
    }

    fun wipeAllData() {
        viewModelScope.launch {
            dao.wipeAllData()
            SampleDataSeeder.ensureBuiltInLists(dao)
            prefsRepo.resetAllPreferences()
            emitToast(if (isArabic()) "تم مسح جميع البيانات" else "All data cleared")
        }
    }

    suspend fun buildExportJson(): String {
        val prefs = uiState.value.prefs
        val games = dao.getAllGamesOnce()
        val sessions = dao.getAllSessionsOnce()
        val lists = dao.getListsOnce()
        val refs = dao.getListCrossRefsOnce()
        val challenges = uiState.value.challenges
        return JsonBackupManager.exportToJson(prefs, games, sessions, lists, refs, challenges)
    }

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            val result = JsonBackupManager.parseFromJson(rawJson)
            result.onSuccess { bundle ->
                dao.wipeAllData()
                SampleDataSeeder.ensureBuiltInLists(dao)
                dao.upsertLists(bundle.lists)
                dao.upsertGames(bundle.games)
                dao.insertSessions(bundle.sessions)
                dao.addGamesToList(bundle.crossRefs)
                bundle.challenges.forEach { dao.upsertDailyChallenge(it) }
                prefsRepo.updateProfile(
                    bundle.playerName,
                    bundle.playerTitle,
                    bundle.avatarId,
                    uiState.value.prefs.avatarUri,
                    uiState.value.prefs.showcasedBadges
                )
                prefsRepo.setWeeklyGoalMinutes(bundle.weeklyGoalMinutes)
                emitToast(if (isArabic()) "تم استيراد النسخة الاحتياطية بنجاح!" else "Backup imported successfully!")
            }.onFailure {
                emitToast(if (isArabic()) "ملف النسخة الاحتياطية غير صالح" else "Invalid backup JSON file")
            }
        }
    }

    fun syncUpToCloud() {
        viewModelScope.launch {
            _cloudSyncLoading.value = true
            val state = uiState.value
            val res = cloudRepo.uploadBackup(state.prefs, state.levelProgress.totalXp, state.games)
            res.onSuccess { sync ->
                emitToast(
                    if (isArabic()) "تمت مزامنة ${sync.uploadedCount} لعبة إلى السحابة"
                    else "Backed up ${sync.uploadedCount} games to cloud"
                )
            }.onFailure { err ->
                emitToast(err.localizedMessage ?: "Cloud backup failed")
            }
            _cloudSyncLoading.value = false
        }
    }

    fun restoreFromCloud() {
        viewModelScope.launch {
            _cloudSyncLoading.value = true
            val res = cloudRepo.restoreBackup()
            res.onSuccess { sync ->
                if (sync.restoredGames.isNotEmpty()) {
                    dao.upsertGames(sync.restoredGames)
                    sync.restoredGames.forEach { syncBuiltInListMembership(it) }
                }
                if (!sync.restoredPlayerName.isNullOrBlank()) {
                    prefsRepo.updateProfile(
                        sync.restoredPlayerName,
                        sync.restoredPlayerTitle ?: uiState.value.prefs.playerTitle,
                        uiState.value.prefs.avatarId,
                        uiState.value.prefs.avatarUri,
                        uiState.value.prefs.showcasedBadges
                    )
                }
                emitToast(
                    if (isArabic()) "تمت استعادة ${sync.restoredGames.size} لعبة من السحابة"
                    else "Restored ${sync.restoredGames.size} games from cloud"
                )
            }.onFailure { err ->
                emitToast(err.localizedMessage ?: "Cloud restore failed")
            }
            _cloudSyncLoading.value = false
        }
    }

    fun emitToast(msg: String) {
        _toastMessage.tryEmit(msg)
    }

    private fun isArabic(): Boolean = uiState.value.prefs.language == AppLanguage.AR

    private fun triggerGentleVibration() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(60L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(60L)
            }
        } catch (_: Exception) {
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }

    private data class CoreDataSnapshot(
        val prefs: UserPrefs,
        val games: List<GameEntity>,
        val sessions: List<PlaySessionEntity>,
        val lists: List<GameListEntity>,
        val refs: List<GameListCrossRef>
    )

    private data class ExtraDataSnapshot(
        val chat: List<ChatMessageEntity>,
        val challenges: List<DailyChallengeEntity>,
        val timer: ActivePlayTimerState,
        val chatState: AiOpState,
        val fillState: AiOpState
    )
}
