package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

enum class GameStatus(val key: String) {
    PLAYING("PLAYING"),
    COMPLETED("COMPLETED"),
    BACKLOG("BACKLOG"),
    DROPPED("DROPPED");

    companion object {
        fun fromKey(raw: String?): GameStatus =
            entries.firstOrNull { it.key == raw } ?: BACKLOG
    }
}

enum class GameSourceType(val key: String) {
    LINK("LINK"),
    FILE("FILE"),
    APP("APP");

    companion object {
        fun fromKey(raw: String?): GameSourceType =
            entries.firstOrNull { it.key == raw } ?: LINK
    }
}

// جدول الألعاب الرئيسي في قاعدة البيانات المحلية
@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val genre: String,
    val platform: String,
    val status: String = GameStatus.BACKLOG.key,
    val sourceType: String = GameSourceType.LINK.key,
    val sourceValue: String = "",
    val description: String = "",
    val notes: String = "",
    val rating: Float = 0f,
    val favorite: Boolean = false,
    val tags: String = "", // مفصولة بفاصلة
    val coverUri: String = "",
    val coverColorStart: Long = 0xFF00E5FF,
    val coverColorEnd: Long = 0xFFB14DFF,
    val coverEmoji: String = "🎮",
    val playtimeSeconds: Long = 0L,
    val lastPlayedAt: Long = 0L,
    val addedAt: Long = System.currentTimeMillis(),
    val isSample: Boolean = false
) {
    val playtimeMinutes: Int get() = (playtimeSeconds / 60L).toInt()
    val tagList: List<String> get() = tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

// جدول جلسات اللعب لتتبّع الوقت والرسوم البيانية والخريطة الحرارية
@Entity(
    tableName = "play_sessions",
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["gameId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("gameId"), Index("startedAt")]
)
data class PlaySessionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val gameId: String,
    val startedAt: Long,
    val durationSeconds: Long,
    val isSample: Boolean = false
)

// جدول القوائم المخصصة والجاهزة
@Entity(tableName = "game_lists")
data class GameListEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val nameAr: String,
    val nameEn: String,
    val colorHex: Long = 0xFF00E5FF,
    val iconKey: String = "folder",
    val sortOrder: Int = 0,
    val builtInType: String = "" // "" لقائمة مخصصة، أو PLAYING/FAVORITE/COMPLETED/BACKLOG/DROPPED
)

// جدول الربط المتعدد بين الألعاب والقوائم
@Entity(
    tableName = "game_list_cross_ref",
    primaryKeys = ["listId", "gameId"],
    foreignKeys = [
        ForeignKey(
            entity = GameListEntity::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["gameId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("gameId")]
)
data class GameListCrossRef(
    val listId: String,
    val gameId: String
)

// جدول سجل المحادثات مع المساعد الذكي
@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val role: String, // "user" or "assistant"
    val text: String,
    val suggestedGameIds: String = "", // مفصولة بفاصلة
    val suggestedReasons: String = "", // مفصولة بـ "||"
    val createdAt: Long = System.currentTimeMillis()
)

// جدول التحديات اليومية المكتملة
@Entity(tableName = "daily_challenges")
data class DailyChallengeEntity(
    @PrimaryKey val dateKey: String, // yyyy-MM-dd
    val gameId: String,
    val gameTitle: String,
    val targetMinutes: Int = 20,
    val progressSeconds: Long = 0L,
    val completed: Boolean = false,
    val swappedToday: Boolean = false,
    val xpReward: Int = 150
)
