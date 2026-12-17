package com.example.data.backup

import com.example.data.local.DailyChallengeEntity
import com.example.data.local.GameEntity
import com.example.data.local.GameListCrossRef
import com.example.data.local.GameListEntity
import com.example.data.local.PlaySessionEntity
import com.example.data.local.UserPrefs
import org.json.JSONArray
import org.json.JSONObject

data class BackupBundle(
    val playerName: String,
    val playerTitle: String,
    val avatarId: String,
    val weeklyGoalMinutes: Int,
    val games: List<GameEntity>,
    val sessions: List<PlaySessionEntity>,
    val lists: List<GameListEntity>,
    val crossRefs: List<GameListCrossRef>,
    val challenges: List<DailyChallengeEntity>
)

object JsonBackupManager {

    fun exportToJson(
        prefs: UserPrefs,
        games: List<GameEntity>,
        sessions: List<PlaySessionEntity>,
        lists: List<GameListEntity>,
        crossRefs: List<GameListCrossRef>,
        challenges: List<DailyChallengeEntity>
    ): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        root.put("profile", JSONObject().apply {
            put("playerName", prefs.playerName)
            put("playerTitle", prefs.playerTitle)
            put("avatarId", prefs.avatarId)
            put("weeklyGoalMinutes", prefs.weeklyGoalMinutes)
        })

        root.put("games", JSONArray().apply {
            games.forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("title", g.title)
                    put("genre", g.genre)
                    put("platform", g.platform)
                    put("status", g.status)
                    put("sourceType", g.sourceType)
                    put("sourceValue", g.sourceValue)
                    put("description", g.description)
                    put("notes", g.notes)
                    put("rating", g.rating.toDouble())
                    put("favorite", g.favorite)
                    put("tags", g.tags)
                    put("coverUri", g.coverUri)
                    put("coverColorStart", g.coverColorStart)
                    put("coverColorEnd", g.coverColorEnd)
                    put("coverEmoji", g.coverEmoji)
                    put("playtimeSeconds", g.playtimeSeconds)
                    put("lastPlayedAt", g.lastPlayedAt)
                    put("addedAt", g.addedAt)
                    put("isSample", g.isSample)
                })
            }
        })

        root.put("sessions", JSONArray().apply {
            sessions.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("gameId", s.gameId)
                    put("startedAt", s.startedAt)
                    put("durationSeconds", s.durationSeconds)
                    put("isSample", s.isSample)
                })
            }
        })

        root.put("lists", JSONArray().apply {
            lists.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("nameAr", l.nameAr)
                    put("nameEn", l.nameEn)
                    put("colorHex", l.colorHex)
                    put("iconKey", l.iconKey)
                    put("sortOrder", l.sortOrder)
                    put("builtInType", l.builtInType)
                })
            }
        })

        root.put("crossRefs", JSONArray().apply {
            crossRefs.forEach { r ->
                put(JSONObject().apply {
                    put("listId", r.listId)
                    put("gameId", r.gameId)
                })
            }
        })

        root.put("challenges", JSONArray().apply {
            challenges.forEach { c ->
                put(JSONObject().apply {
                    put("dateKey", c.dateKey)
                    put("gameId", c.gameId)
                    put("gameTitle", c.gameTitle)
                    put("targetMinutes", c.targetMinutes)
                    put("progressSeconds", c.progressSeconds)
                    put("completed", c.completed)
                    put("swappedToday", c.swappedToday)
                    put("xpReward", c.xpReward)
                })
            }
        })

        return root.toString(2)
    }

    fun parseFromJson(rawJson: String): Result<BackupBundle> {
        return try {
            val root = JSONObject(rawJson)
            val profile = root.optJSONObject("profile")
            val playerName = profile?.optString("playerName", "لاعب الخزنة") ?: "لاعب الخزنة"
            val playerTitle = profile?.optString("playerTitle", "مستكشف الألعاب") ?: "مستكشف الألعاب"
            val avatarId = profile?.optString("avatarId", "neon_controller") ?: "neon_controller"
            val weeklyGoal = profile?.optInt("weeklyGoalMinutes", 600) ?: 600

            val gamesArr = root.optJSONArray("games") ?: JSONArray()
            val games = (0 until gamesArr.length()).mapNotNull { i ->
                val o = gamesArr.optJSONObject(i) ?: return@mapNotNull null
                GameEntity(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    genre = o.optString("genre", "Action"),
                    platform = o.optString("platform", "Android"),
                    status = o.optString("status", "BACKLOG"),
                    sourceType = o.optString("sourceType", "LINK"),
                    sourceValue = o.optString("sourceValue", ""),
                    description = o.optString("description", ""),
                    notes = o.optString("notes", ""),
                    rating = o.optDouble("rating", 0.0).toFloat(),
                    favorite = o.optBoolean("favorite", false),
                    tags = o.optString("tags", ""),
                    coverUri = o.optString("coverUri", ""),
                    coverColorStart = o.optLong("coverColorStart", 0xFF00E5FF),
                    coverColorEnd = o.optLong("coverColorEnd", 0xFFB14DFF),
                    coverEmoji = o.optString("coverEmoji", "🎮"),
                    playtimeSeconds = o.optLong("playtimeSeconds", 0L),
                    lastPlayedAt = o.optLong("lastPlayedAt", 0L),
                    addedAt = o.optLong("addedAt", System.currentTimeMillis()),
                    isSample = o.optBoolean("isSample", false)
                )
            }

            val sessionsArr = root.optJSONArray("sessions") ?: JSONArray()
            val sessions = (0 until sessionsArr.length()).mapNotNull { i ->
                val o = sessionsArr.optJSONObject(i) ?: return@mapNotNull null
                PlaySessionEntity(
                    id = o.getString("id"),
                    gameId = o.getString("gameId"),
                    startedAt = o.optLong("startedAt", System.currentTimeMillis()),
                    durationSeconds = o.optLong("durationSeconds", 0L),
                    isSample = o.optBoolean("isSample", false)
                )
            }

            val listsArr = root.optJSONArray("lists") ?: JSONArray()
            val lists = (0 until listsArr.length()).mapNotNull { i ->
                val o = listsArr.optJSONObject(i) ?: return@mapNotNull null
                GameListEntity(
                    id = o.getString("id"),
                    nameAr = o.optString("nameAr", ""),
                    nameEn = o.optString("nameEn", ""),
                    colorHex = o.optLong("colorHex", 0xFF00E5FF),
                    iconKey = o.optString("iconKey", "folder"),
                    sortOrder = o.optInt("sortOrder", i),
                    builtInType = o.optString("builtInType", "")
                )
            }

            val refsArr = root.optJSONArray("crossRefs") ?: JSONArray()
            val refs = (0 until refsArr.length()).mapNotNull { i ->
                val o = refsArr.optJSONObject(i) ?: return@mapNotNull null
                GameListCrossRef(
                    listId = o.getString("listId"),
                    gameId = o.getString("gameId")
                )
            }

            val chalArr = root.optJSONArray("challenges") ?: JSONArray()
            val challenges = (0 until chalArr.length()).mapNotNull { i ->
                val o = chalArr.optJSONObject(i) ?: return@mapNotNull null
                DailyChallengeEntity(
                    dateKey = o.getString("dateKey"),
                    gameId = o.getString("gameId"),
                    gameTitle = o.optString("gameTitle", ""),
                    targetMinutes = o.optInt("targetMinutes", 20),
                    progressSeconds = o.optLong("progressSeconds", 0L),
                    completed = o.optBoolean("completed", false),
                    swappedToday = o.optBoolean("swappedToday", false),
                    xpReward = o.optInt("xpReward", 150)
                )
            }

            Result.success(
                BackupBundle(
                    playerName = playerName,
                    playerTitle = playerTitle,
                    avatarId = avatarId,
                    weeklyGoalMinutes = weeklyGoal,
                    games = games,
                    sessions = sessions,
                    lists = lists,
                    crossRefs = refs,
                    challenges = challenges
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
