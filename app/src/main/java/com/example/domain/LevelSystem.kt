package com.example.domain

import com.example.data.local.DailyChallengeEntity
import com.example.data.local.GameEntity
import com.example.data.local.GameStatus
import kotlin.math.floor
import kotlin.math.sqrt

data class LevelProgress(
    val totalXp: Int,
    val level: Int,
    val titleAr: String,
    val titleEn: String,
    val currentLevelXp: Int,
    val nextLevelXp: Int,
    val progressFraction: Float
)

object LevelSystem {

    fun xpForLevel(level: Int): Int {
        val clamped = level.coerceIn(1, 100)
        if (clamped <= 1) return 0
        return (clamped - 1) * (clamped - 1) * 50
    }

    fun titleForLevel(level: Int, isArabic: Boolean): String = when {
        level >= 90 -> if (isArabic) "سيّد الخزنة الخالد" else "Immortal Vault Master"
        level >= 75 -> if (isArabic) "أسطورة النيون" else "Neon Legend"
        level >= 60 -> if (isArabic) "نخبة اللاعبين" else "Elite Gamer"
        level >= 45 -> if (isArabic) "بطل الساحات" else "Arena Champion"
        level >= 30 -> if (isArabic) "خبير استراتيجي" else "Master Tactician"
        level >= 20 -> if (isArabic) "مخضرم" else "Veteran"
        level >= 12 -> if (isArabic) "محترف" else "Pro Gamer"
        level >= 7 -> if (isArabic) "لاعب متقدّم" else "Skilled Player"
        level >= 3 -> if (isArabic) "لاعب نشط" else "Active Player"
        else -> if (isArabic) "مبتدئ" else "Rookie"
    }

    fun calculateTotalXp(
        games: List<GameEntity>,
        challenges: List<DailyChallengeEntity>,
        currentStreakDays: Int,
        chatMessageCount: Int
    ): Int {
        val playtimeXp = games.sumOf { (it.playtimeSeconds / 60L).toInt() } // 1 XP لكل دقيقة لعب
        val gamesAddedXp = games.size * 25
        val completedGamesXp = games.count { it.status == GameStatus.COMPLETED.key } * 100
        val challengeXp = challenges.count { it.completed } * 150
        val streakXp = currentStreakDays * 50
        val aiXp = (chatMessageCount.coerceAtMost(10)) * 10
        return (playtimeXp + gamesAddedXp + completedGamesXp + challengeXp + streakXp + aiXp).coerceAtLeast(0)
    }

    fun computeProgress(totalXp: Int): LevelProgress {
        val rawLevel = floor(sqrt(totalXp / 50.0)).toInt() + 1
        val level = rawLevel.coerceIn(1, 100)
        val startXp = xpForLevel(level)
        val nextXp = if (level >= 100) startXp + 5000 else xpForLevel(level + 1)
        val span = (nextXp - startXp).coerceAtLeast(1)
        val fraction = ((totalXp - startXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        return LevelProgress(
            totalXp = totalXp,
            level = level,
            titleAr = titleForLevel(level, true),
            titleEn = titleForLevel(level, false),
            currentLevelXp = totalXp - startXp,
            nextLevelXp = span,
            progressFraction = fraction
        )
    }
}
