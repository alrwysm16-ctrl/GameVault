package com.example.ai

import android.util.Log
import com.example.data.local.GameEntity
import com.example.domain.VaultStats
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GameVaultAi"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AutoFillGameResult(
    val title: String,
    val genre: String,
    val platform: String,
    val description: String,
    val tags: String,
    val emoji: String,
    val colorStartHex: Long,
    val colorEndHex: Long
)

data class AssistantSuggestion(
    val gameId: String,
    val gameTitle: String,
    val reason: String
)

data class AssistantReply(
    val replyText: String,
    val suggestions: List<AssistantSuggestion>,
    val isOfflineFallback: Boolean = false
)

class GameVaultAiRepository {

    private val autoFillSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Clean game title"),
            "genre" to Schema.string(description = "Game genre in the requested language"),
            "platform" to Schema.string(description = "Primary platform name"),
            "description" to Schema.string(description = "Short 1-2 sentence game summary"),
            "tags" to Schema.string(description = "3 comma-separated tags"),
            "emoji" to Schema.string(description = "Single fitting emoji for the game cover"),
            "paletteIndex" to Schema.integer(description = "Integer 0 to 5 for cover gradient theme")
        )
    )

    private val assistantSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(description = "Friendly concise response answering the user in requested language"),
            "picks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "gameId" to Schema.string(description = "Exact ID of a game from user library"),
                        "reason" to Schema.string(description = "Short 4-8 word reason why this game fits")
                    )
                ),
                description = "Up to 3 suggested games from the user library"
            )
        ),
        optionalProperties = listOf("picks")
    )

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private fun createAutoFillModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = autoFillSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private fun createAssistantModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = assistantSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryTextModel by lazy { createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackTextModel by lazy { createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val primaryAutoFillModel by lazy { createAutoFillModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackAutoFillModel by lazy { createAutoFillModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val primaryAssistantModel by lazy { createAssistantModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackAssistantModel by lazy { createAssistantModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun autoFillGame(queryOrUrl: String, isArabic: Boolean): Result<AutoFillGameResult> {
        return try {
            val langLabel = if (isArabic) "Arabic" else "English"
            val prompt = """
                Identify or infer game metadata for this game title or URL: "$queryOrUrl".
                Respond in $langLabel.
                Return clean title, concise genre (1-2 words), platform (e.g. ويب HTML5 / أندرويد / كمبيوتر / محاكي or English equivalents),
                a crisp 1-2 sentence description, 3 comma-separated tags, a single fitting emoji, and paletteIndex (0..5).
            """.trimIndent()

            val jsonStr = runWithFallback(primaryAutoFillModel, fallbackAutoFillModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("Model returned empty JSON"))
            }
            val obj = JSONObject(jsonStr)
            val palette = paletteByIndex(obj.optInt("paletteIndex", 0))
            Result.success(
                AutoFillGameResult(
                    title = obj.optString("title", queryOrUrl).ifBlank { queryOrUrl },
                    genre = obj.optString("genre", if (isArabic) "مغامرات" else "Adventure"),
                    platform = obj.optString("platform", if (isArabic) "ويب HTML5" else "Web HTML5"),
                    description = obj.optString("description", ""),
                    tags = obj.optString("tags", ""),
                    emoji = obj.optString("emoji", "🎮").ifBlank { "🎮" },
                    colorStartHex = palette.first,
                    colorEndHex = palette.second
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "autoFillGame failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateWeeklySummary(
        stats: VaultStats,
        games: List<GameEntity>,
        isArabic: Boolean
    ): Result<String> {
        return try {
            val topTitle = stats.topGames.firstOrNull()?.title ?: "-"
            val weekMins = (stats.thisWeekSeconds / 60L).toInt()
            val totalHours = (stats.totalPlaytimeSeconds / 3600.0)
            val langLabel = if (isArabic) "Arabic" else "English"
            val prompt = """
                Write an encouraging, friendly 2-sentence weekly gaming summary in $langLabel.
                User stats: played $weekMins minutes this week, ${String.format("%.1f", totalHours)} total hours across ${games.size} games,
                current streak ${stats.currentStreakDays} days, top game "$topTitle".
                Keep it concise, natural, and personal. No markdown.
            """.trimIndent()

            val text = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) sb.append(delta)
                }
                sb.toString().trim()
            }
            if (text.isBlank()) {
                Result.failure(IllegalStateException("Empty summary"))
            } else {
                Result.success(text)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "generateWeeklySummary failed", e)
            Result.failure(e)
        }
    }

    suspend fun askAssistant(
        userMessage: String,
        history: List<Pair<String, String>>, // role to text
        games: List<GameEntity>,
        stats: VaultStats,
        isArabic: Boolean
    ): Result<AssistantReply> {
        return try {
            val gamesSummary = games.take(30).joinToString("\n") { g ->
                "- id=${g.id} | title=${g.title} | genre=${g.genre} | platform=${g.platform} | status=${g.status} | mins=${g.playtimeMinutes} | fav=${g.favorite} | rating=${g.rating} | tags=${g.tags}"
            }
            val langLabel = if (isArabic) "Arabic" else "English"
            val systemContext = """
                You are GameVault's friendly gaming assistant. Always reply in $langLabel.
                Use ONLY the user's actual library and stats below when recommending games or answering playtime questions.
                Stats: totalGames=${games.size}, totalMinutes=${stats.totalPlaytimeSeconds / 60}, thisWeekMinutes=${stats.thisWeekSeconds / 60}, thisMonthMinutes=${stats.thisMonthSeconds / 60}, todayMinutes=${stats.todaySeconds / 60}, streakDays=${stats.currentStreakDays}, completed=${games.count { it.status == "COMPLETED" }}.
                Library:
                $gamesSummary
                If recommending games, pick up to 3 exact gameId entries from Library above with a crisp reason.
            """.trimIndent()

            val chatHistory = mutableListOf<Content>()
            chatHistory.add(content("user") { text(systemContext) })
            chatHistory.add(content("model") { text("{\"reply\":\"Ready\",\"picks\":[]}") })
            history.takeLast(6).forEach { (role, msg) ->
                val mappedRole = if (role == "user") "user" else "model"
                chatHistory.add(content(mappedRole) { text(msg) })
            }

            val jsonStr = runWithFallback(primaryAssistantModel, fallbackAssistantModel) { model ->
                val chat = model.startChat(history = chatHistory)
                val sb = StringBuilder()
                chat.sendMessageStream(userMessage).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("Empty AI reply"))
            }
            val obj = JSONObject(jsonStr)
            val replyText = obj.optString("reply", "").trim()
            val picksArr = obj.optJSONArray("picks")
            val gameMap = games.associateBy { it.id }
            val suggestions = buildList {
                if (picksArr != null) {
                    for (i in 0 until picksArr.length()) {
                        val item = picksArr.optJSONObject(i) ?: continue
                        val gid = item.optString("gameId")
                        val g = gameMap[gid] ?: continue
                        add(
                            AssistantSuggestion(
                                gameId = g.id,
                                gameTitle = g.title,
                                reason = item.optString("reason", g.genre)
                            )
                        )
                    }
                }
            }.take(3)

            Result.success(AssistantReply(replyText = replyText, suggestions = suggestions))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "askAssistant failed", e)
            Result.failure(e)
        }
    }

    // بديل محلي ذكي يعمل أوفلاين عند تعذر الاتصال بالإنترنت
    fun localAutoFillFallback(queryOrUrl: String, isArabic: Boolean): AutoFillGameResult {
        val clean = queryOrUrl
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore("?")
            .replace("-", " ")
            .replace("_", " ")
            .trim()
            .ifBlank { if (isArabic) "لعبة جديدة" else "New Game" }
            .split(" ")
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }

        val lower = queryOrUrl.lowercase()
        val (genre, emoji, idx) = when {
            "race" in lower || "drift" in lower || "car" in lower -> Triple(if (isArabic) "سباقات" else "Racing", "🏎️", 1)
            "puzzle" in lower || "word" in lower || "2048" in lower || "chess" in lower -> Triple(if (isArabic) "ألغاز" else "Puzzle", "🧩", 2)
            "rpg" in lower || "quest" in lower || "maze" in lower -> Triple(if (isArabic) "مغامرات" else "Adventure", "⚔️", 0)
            else -> Triple(if (isArabic) "أكشن" else "Action", "🎮", 3)
        }
        val palette = paletteByIndex(idx)
        val platform = if (queryOrUrl.startsWith("http", ignoreCase = true)) {
            if (isArabic) "ويب HTML5" else "Web HTML5"
        } else {
            if (isArabic) "أندرويد" else "Android"
        }
        val desc = if (isArabic) {
            "تم إعداد بطاقة $clean محلياً في وضع عدم الاتصال ويمكنك تعديل كافة التفاصيل بحرية."
        } else {
            "Prepared offline metadata card for $clean. You can edit any detail freely."
        }
        return AutoFillGameResult(
            title = clean,
            genre = genre,
            platform = platform,
            description = desc,
            tags = if (isArabic) "$genre, نيون, محلي" else "$genre, Neon, Local",
            emoji = emoji,
            colorStartHex = palette.first,
            colorEndHex = palette.second
        )
    }

    fun localWeeklySummaryFallback(stats: VaultStats, games: List<GameEntity>, isArabic: Boolean): String {
        val weekMins = (stats.thisWeekSeconds / 60L).toInt()
        val hrs = weekMins / 60
        val mins = weekMins % 60
        val top = stats.topGames.firstOrNull()?.title
        return if (isArabic) {
            val timeStr = if (hrs > 0) "$hrs ساعة و$mins دقيقة" else "$mins دقيقة"
            val topPart = if (top != null) "وكانت لعبتك الأبرز هي $top." else "أضف ألعاباً لبدء رحلتك."
            "لعبت هذا الأسبوع $timeStr عبر ${games.size} لعبة مع سلسلة ${stats.currentStreakDays} أيام متتالية. $topPart"
        } else {
            val timeStr = if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m"
            val topPart = if (top != null) "Your top title was $top." else "Add games to start tracking."
            "You played $timeStr this week across ${games.size} games with a ${stats.currentStreakDays}-day streak. $topPart"
        }
    }

    fun localAssistantFallback(
        userMessage: String,
        games: List<GameEntity>,
        stats: VaultStats,
        isArabic: Boolean
    ): AssistantReply {
        val lower = userMessage.lowercase()
        if (games.isEmpty()) {
            return AssistantReply(
                replyText = if (isArabic) "مكتبتك فارغة حالياً! أضف لعبة أولاً أو حمّل البيانات التجريبية لأقترح لك ألعاباً رائعة."
                else "Your library is empty right now! Add a game or load sample data first.",
                suggestions = emptyList(),
                isOfflineFallback = true
            )
        }

        // أسئلة الإحصائيات المحلية
        if ("كم" in lower || "ساع" in lower || "شهر" in lower || "أسبوع" in lower || "اليوم" in lower || "month" in lower || "week" in lower || "today" in lower || "how much" in lower) {
            val todayM = (stats.todaySeconds / 60L).toInt()
            val monthM = (stats.thisMonthSeconds / 60L).toInt()
            val top = stats.topGames.firstOrNull()
            val text = if (isArabic) {
                "لعبت اليوم $todayM دقيقة، وخلال هذا الشهر ${monthM / 60} ساعة و${monthM % 60} دقيقة. " +
                    (top?.let { "أكثر لعبة لعباً هي ${it.title} بـ ${it.playtimeMinutes / 60} س." } ?: "")
            } else {
                "You played ${todayM}m today and ${monthM / 60}h ${monthM % 60}m this month. " +
                    (top?.let { "Your top game is ${it.title}." } ?: "")
            }
            return AssistantReply(
                replyText = text,
                suggestions = top?.let {
                    listOf(AssistantSuggestion(it.id, it.title, if (isArabic) "الأكثر لعباً في مكتبتك" else "Most played in your vault"))
                } ?: emptyList(),
                isOfflineFallback = true
            )
        }

        val filtered = when {
            "10" in lower || "قصير" in lower || "سريع" in lower || "quick" in lower ->
                games.sortedBy { it.playtimeSeconds }
            "هادئ" in lower || "استرخ" in lower || "chill" in lower || "calm" in lower ->
                games.sortedByDescending { ("ألغاز" in it.genre || "هادئ" in it.tags || "استراتيجية" in it.genre) }
            "تحدي" in lower || "حماس" in lower || "challenge" in lower ->
                games.sortedByDescending { ("أكشن" in it.genre || "سباقات" in it.genre || it.rating >= 4f) }
            else -> games.sortedByDescending { it.favorite }
        }.take(3)

        val suggestions = filtered.map { g ->
            AssistantSuggestion(
                gameId = g.id,
                gameTitle = g.title,
                reason = if (isArabic) "${g.genre} • ${g.playtimeMinutes / 60} س ${g.playtimeMinutes % 60} د"
                else "${g.genre} • ${g.playtimeMinutes / 60}h ${g.playtimeMinutes % 60}m"
            )
        }
        val reply = if (isArabic) {
            "إليك 3 ترشيحات ذكية من مكتبتك (تحليل محلي بدون إنترنت):"
        } else {
            "Here are 3 smart picks from your library (offline mode):"
        }
        return AssistantReply(replyText = reply, suggestions = suggestions, isOfflineFallback = true)
    }

    companion object {
        fun paletteByIndex(index: Int): Pair<Long, Long> = when (index % 6) {
            0 -> 0xFF00E5FF to 0xFFB14DFF
            1 -> 0xFFB14DFF to 0xFFFF3DA5
            2 -> 0xFF2EE59D to 0xFF00B8D4
            3 -> 0xFFFFC53D to 0xFFFF3DA5
            4 -> 0xFF7B2CBF to 0xFF00E5FF
            else -> 0xFF1A1040 to 0xFF00E5FF
        }
    }
}
