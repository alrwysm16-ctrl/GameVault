package com.example.domain

import com.example.data.local.DailyChallengeEntity
import com.example.data.local.GameEntity
import com.example.data.local.GameListEntity
import com.example.data.local.GameSourceType
import com.example.data.local.GameStatus
import com.example.data.local.PlaySessionEntity
import java.util.Calendar

data class BadgeDefinition(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val conditionAr: String,
    val conditionEn: String,
    val iconKey: String,
    val accentHex: Long
)

data class BadgeState(
    val definition: BadgeDefinition,
    val unlocked: Boolean
)

// كتالوج من 32 شارة إنجاز متكاملة
object BadgeCatalog {

    val allBadges: List<BadgeDefinition> = listOf(
        BadgeDefinition("first_game", "أول لعبة", "First Game", "أضف أول لعبة إلى مكتبتك", "Add your first game", "gamepad", 0xFFFFC53D),
        BadgeDefinition("collector_5", "جامع ناشئ", "Starter Vault", "أضف 5 ألعاب للمكتبة", "Collect 5 games", "inventory", 0xFF00E5FF),
        BadgeDefinition("collector_10", "10 ألعاب", "10 Games", "أضف 10 ألعاب للمكتبة", "Collect 10 games", "library", 0xFF00E5FF),
        BadgeDefinition("collector_25", "أمين الخزنة", "Vault Keeper", "أضف 25 لعبة للمكتبة", "Collect 25 games", "vault", 0xFFB14DFF),
        BadgeDefinition("collector_50", "المكتبة الكبرى", "Grand Archive", "أضف 50 لعبة للمكتبة", "Collect 50 games", "crown", 0xFFFFC53D),

        BadgeDefinition("play_1h", "ساعة أولى", "First Hour", "العب لمدة ساعة إجمالاً", "Play 1 total hour", "timer", 0xFF2EE59D),
        BadgeDefinition("play_10h", "10 ساعات", "10 Hours", "العب لمدة 10 ساعات إجمالاً", "Play 10 total hours", "hourglass", 0xFF00E5FF),
        BadgeDefinition("play_25h", "25 ساعة", "25 Hours", "العب لمدة 25 ساعة إجمالاً", "Play 25 total hours", "bolt", 0xFFB14DFF),
        BadgeDefinition("play_50h", "50 ساعة", "50 Hours", "العب لمدة 50 ساعة إجمالاً", "Play 50 total hours", "flame", 0xFFFF3DA5),
        BadgeDefinition("play_100h", "100 ساعة", "100 Hours", "العب لمدة 100 ساعة إجمالاً", "Play 100 total hours", "star", 0xFFFF3DA5),

        BadgeDefinition("streak_3", "بداية الحماس", "3-Day Streak", "العب 3 أيام متتالية", "Play 3 days in a row", "flame", 0xFFFFC53D),
        BadgeDefinition("streak_7", "سلسلة 7 أيام", "7-Day Streak", "العب 7 أيام متتالية", "Play 7 days in a row", "flame", 0xFF00E5FF),
        BadgeDefinition("streak_14", "التزام حديدي", "14-Day Streak", "العب 14 يوماً متتالياً", "Play 14 days in a row", "shield", 0xFFB14DFF),
        BadgeDefinition("streak_30", "سلسلة شهر", "30-Day Streak", "العب 30 يوماً متتالياً", "Play 30 days in a row", "trophy", 0xFFFFC53D),

        BadgeDefinition("night_owl", "بومة الليل", "Night Owl", "العب جلسة بعد منتصف الليل أو 11 مساءً", "Play a late-night session", "moon", 0xFFFFC53D),
        BadgeDefinition("early_bird", "نشيط الفجر", "Early Bird", "العب جلسة في الصباح الباكر", "Play an early morning session", "sun", 0xFF2EE59D),
        BadgeDefinition("marathon_1h", "عدّاء الماراثون", "Marathoner", "أكمل جلسة واحدة لمدة 60 دقيقة+", "Complete a 60m+ session", "bolt", 0xFF00E5FF),
        BadgeDefinition("marathon_2h", "ماراثون أسطوري", "Ultra Marathon", "أكمل جلسة واحدة لمدة 120 دقيقة+", "Complete a 120m+ session", "flame", 0xFFFF3DA5),

        BadgeDefinition("complete_1", "خاتم البداية", "Finisher", "أنهِ لعبتك الأولى", "Complete 1 game", "check", 0xFF2EE59D),
        BadgeDefinition("complete_5", "صائد النهايات", "5 Completed", "أنهِ 5 ألعاب", "Complete 5 games", "medal", 0xFF00E5FF),
        BadgeDefinition("complete_10", "ساحق الألعاب", "10 Completed", "أنهِ 10 ألعاب", "Complete 10 games", "trophy", 0xFFFFC53D),

        BadgeDefinition("critic_1", "ناقد ناشئ", "First Review", "قيّم لعبة ودوّن ملاحظة", "Rate and add a note", "edit", 0xFFA79FC9),
        BadgeDefinition("critic_5", "ناقد محترف", "Pro Critic", "قيّم 5 ألعاب مختلفة", "Rate 5 games", "star", 0xFFFFC53D),
        BadgeDefinition("perfectionist", "عشق الكمال", "Perfectionist", "امنح لعبة تقييم 5 نجوم", "Give a 5-star rating", "heart", 0xFFFF3DA5),
        BadgeDefinition("favoriter_3", "قلوب النيون", "Fan Favorite", "أضف 3 ألعاب إلى المفضلة", "Favorite 3 games", "heart", 0xFFFF3DA5),

        BadgeDefinition("genre_explorer", "مستكشف الأنواع", "Genre Explorer", "العب 4 أنواع ألعاب مختلفة", "Have 4+ game genres", "explore", 0xFF00E5FF),
        BadgeDefinition("platform_hopper", "متعدّد المنصات", "Platform Hopper", "امتلك ألعاباً على 3 منصات+", "Use 3+ platforms", "devices", 0xFFB14DFF),
        BadgeDefinition("list_architect", "منظّم القوائم", "List Architect", "أنشئ قائمتين مخصصتين", "Create 2 custom lists", "folder", 0xFF2EE59D),
        BadgeDefinition("tag_master", "سيد الوسوم", "Tag Master", "أضف وسوماً لـ 5 ألعاب", "Tag 5+ games", "tag", 0xFF00E5FF),

        BadgeDefinition("daily_1", "تحدي اليوم", "Daily Winner", "أكمل أول تحدٍ يومي", "Complete 1 daily challenge", "target", 0xFF2EE59D),
        BadgeDefinition("daily_7", "بطل التحديات", "Challenge Pro", "أكمل 7 تحديات يومية", "Complete 7 daily challenges", "target", 0xFFFFC53D),
        BadgeDefinition("ai_buddy", "صديق الذكاء", "AI Companion", "استشر المساعد الذكي 3 مرات", "Ask AI Assistant 3+ times", "sparkle", 0xFFB14DFF),
        BadgeDefinition("vault_legend", "أسطورة الخزنة", "Vault Legend", "بلوغ المستوى 20 في الخزنة", "Reach Vault Level 20", "crown", 0xFFFFC53D)
    )

    fun evaluate(
        games: List<GameEntity>,
        sessions: List<PlaySessionEntity>,
        lists: List<GameListEntity>,
        challenges: List<DailyChallengeEntity>,
        streakDays: Int,
        level: Int,
        userChatCount: Int
    ): List<BadgeState> {
        val totalMinutes = games.sumOf { it.playtimeSeconds } / 60L
        val completedCount = games.count { it.status == GameStatus.COMPLETED.key }
        val ratedCount = games.count { it.rating > 0f }
        val favCount = games.count { it.favorite }
        val uniqueGenres = games.map { it.genre.trim().lowercase() }.filter { it.isNotEmpty() }.distinct().size
        val uniquePlatforms = games.map { it.platform.trim().lowercase() }.filter { it.isNotEmpty() }.distinct().size
        val customListsCount = lists.count { it.builtInType.isEmpty() }
        val taggedGamesCount = games.count { it.tagList.isNotEmpty() }
        val completedChallenges = challenges.count { it.completed }
        val longestSessionMinutes = (sessions.maxOfOrNull { it.durationSeconds } ?: 0L) / 60L

        val cal = Calendar.getInstance()
        var hasNightSession = false
        var hasMorningSession = false
        for (s in sessions) {
            cal.timeInMillis = s.startedAt
            val h = cal.get(Calendar.HOUR_OF_DAY)
            if (h >= 23 || h < 5) hasNightSession = true
            if (h in 5..8) hasMorningSession = true
        }

        val unlockedSet = buildSet {
            if (games.isNotEmpty()) add("first_game")
            if (games.size >= 5) add("collector_5")
            if (games.size >= 10) add("collector_10")
            if (games.size >= 25) add("collector_25")
            if (games.size >= 50) add("collector_50")

            if (totalMinutes >= 60) add("play_1h")
            if (totalMinutes >= 600) add("play_10h")
            if (totalMinutes >= 1500) add("play_25h")
            if (totalMinutes >= 3000) add("play_50h")
            if (totalMinutes >= 6000) add("play_100h")

            if (streakDays >= 3) add("streak_3")
            if (streakDays >= 7) add("streak_7")
            if (streakDays >= 14) add("streak_14")
            if (streakDays >= 30) add("streak_30")

            if (hasNightSession) add("night_owl")
            if (hasMorningSession) add("early_bird")
            if (longestSessionMinutes >= 60) add("marathon_1h")
            if (longestSessionMinutes >= 120) add("marathon_2h")

            if (completedCount >= 1) add("complete_1")
            if (completedCount >= 5) add("complete_5")
            if (completedCount >= 10) add("complete_10")

            if (games.any { it.rating > 0f && it.notes.isNotBlank() }) add("critic_1")
            if (ratedCount >= 5) add("critic_5")
            if (games.any { it.rating >= 4.9f }) add("perfectionist")
            if (favCount >= 3) add("favoriter_3")

            if (uniqueGenres >= 4) add("genre_explorer")
            if (uniquePlatforms >= 3) add("platform_hopper")
            if (customListsCount >= 2) add("list_architect")
            if (taggedGamesCount >= 5) add("tag_master")

            if (completedChallenges >= 1) add("daily_1")
            if (completedChallenges >= 7) add("daily_7")
            if (userChatCount >= 3) add("ai_buddy")
            if (level >= 20) add("vault_legend")
        }

        return allBadges.map { def -> BadgeState(def, def.id in unlockedSet) }
    }
}
