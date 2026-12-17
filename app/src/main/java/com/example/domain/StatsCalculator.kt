package com.example.domain

import com.example.data.local.GameEntity
import com.example.data.local.PlaySessionEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class DayBarPoint(
    val dayKey: String,
    val labelAr: String,
    val labelEn: String,
    val minutes: Int
)

data class GenreSlice(
    val genre: String,
    val minutes: Int,
    val fraction: Float
)

data class HeatmapDay(
    val dateKey: String,
    val minutes: Int,
    val level: Int // 0..4
)

data class VaultStats(
    val totalPlaytimeSeconds: Long,
    val thisWeekSeconds: Long,
    val todaySeconds: Long,
    val thisMonthSeconds: Long,
    val avgSessionSeconds: Long,
    val longestSessionSeconds: Long,
    val currentStreakDays: Int,
    val weeklyBars: List<DayBarPoint>,
    val monthlyLineMinutes: List<Int>, // آخر 30 يوماً
    val genreDistribution: List<GenreSlice>,
    val topGames: List<GameEntity>,
    val heatmap84Days: List<HeatmapDay> // 12 أسبوعاً × 7 أيام
)

object StatsCalculator {

    private val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun dateKeyFor(timeMs: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timeMs }
        return dayFmt.format(cal.time)
    }

    fun calculate(games: List<GameEntity>, sessions: List<PlaySessionEntity>): VaultStats {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()

        val todayKey = dayFmt.format(cal.time)

        // بداية الأسبوع (آخر 7 أيام) والشهر (آخر 30 يوماً)
        val weekStartCal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -6)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val monthStartCal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -29)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val sessionsTotal = sessions.sumOf { it.durationSeconds }
        val gamesTotal = games.sumOf { it.playtimeSeconds }
        val totalPlaytimeSeconds = maxOf(gamesTotal, sessionsTotal)

        val secondsByDay = mutableMapOf<String, Long>()
        var todaySeconds = 0L
        var thisWeekSeconds = 0L
        var thisMonthSeconds = 0L
        var longestSessionSeconds = 0L

        for (s in sessions) {
            val key = dateKeyFor(s.startedAt)
            secondsByDay[key] = (secondsByDay[key] ?: 0L) + s.durationSeconds
            if (key == todayKey) todaySeconds += s.durationSeconds
            if (s.startedAt >= weekStartCal.timeInMillis) thisWeekSeconds += s.durationSeconds
            if (s.startedAt >= monthStartCal.timeInMillis) thisMonthSeconds += s.durationSeconds
            if (s.durationSeconds > longestSessionSeconds) longestSessionSeconds = s.durationSeconds
        }

        val avgSessionSeconds = if (sessions.isNotEmpty()) sessionsTotal / sessions.size else 0L

        // حساب سلسلة الأيام المتتالية (Streak)
        var streak = 0
        val checkCal = Calendar.getInstance()
        val todayHasPlay = (secondsByDay[todayKey] ?: 0L) > 0L
        if (!todayHasPlay) {
            checkCal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (true) {
            val k = dayFmt.format(checkCal.time)
            if ((secondsByDay[k] ?: 0L) > 0L) {
                streak++
                checkCal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }

        // أعمدة آخر 7 أيام
        val arDays = mapOf(
            Calendar.SATURDAY to "سبت",
            Calendar.SUNDAY to "أحد",
            Calendar.MONDAY to "إثن",
            Calendar.TUESDAY to "ثلا",
            Calendar.WEDNESDAY to "أرب",
            Calendar.THURSDAY to "خمي",
            Calendar.FRIDAY to "جمع"
        )
        val enDays = mapOf(
            Calendar.SATURDAY to "Sat",
            Calendar.SUNDAY to "Sun",
            Calendar.MONDAY to "Mon",
            Calendar.TUESDAY to "Tue",
            Calendar.WEDNESDAY to "Wed",
            Calendar.THURSDAY to "Thu",
            Calendar.FRIDAY to "Fri"
        )
        val weeklyBars = (6 downTo 0).map { offset ->
            val c = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            val key = dayFmt.format(c.time)
            val dow = c.get(Calendar.DAY_OF_WEEK)
            val mins = ((secondsByDay[key] ?: 0L) / 60L).toInt()
            DayBarPoint(
                dayKey = key,
                labelAr = arDays[dow] ?: "",
                labelEn = enDays[dow] ?: "",
                minutes = mins
            )
        }

        // اتجاه 30 يوماً للرسم الخطي
        val monthlyLineMinutes = (29 downTo 0).map { offset ->
            val c = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            val key = dayFmt.format(c.time)
            ((secondsByDay[key] ?: 0L) / 60L).toInt()
        }

        // توزيع الأنواع
        val genreSums = games.groupBy { it.genre.ifBlank { "أخرى" } }
            .mapValues { (_, list) -> list.sumOf { (it.playtimeSeconds / 60L).toInt().coerceAtLeast(10) } }
        val genreGrand = genreSums.values.sum().coerceAtLeast(1)
        val genreDistribution = genreSums.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { (genre, mins) ->
                GenreSlice(
                    genre = genre,
                    minutes = mins,
                    fraction = mins.toFloat() / genreGrand.toFloat()
                )
            }

        val topGames = games.sortedByDescending { it.playtimeSeconds }.take(5)

        // خريطة حرارية 12 أسبوعاً (84 يوماً)
        val heatmap = (83 downTo 0).map { offset ->
            val c = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            val key = dayFmt.format(c.time)
            val mins = ((secondsByDay[key] ?: 0L) / 60L).toInt()
            val level = when {
                mins <= 0 -> 0
                mins < 20 -> 1
                mins < 45 -> 2
                mins < 90 -> 3
                else -> 4
            }
            HeatmapDay(dateKey = key, minutes = mins, level = level)
        }

        return VaultStats(
            totalPlaytimeSeconds = totalPlaytimeSeconds,
            thisWeekSeconds = thisWeekSeconds,
            todaySeconds = todaySeconds,
            thisMonthSeconds = thisMonthSeconds,
            avgSessionSeconds = avgSessionSeconds,
            longestSessionSeconds = longestSessionSeconds,
            currentStreakDays = streak,
            weeklyBars = weeklyBars,
            monthlyLineMinutes = monthlyLineMinutes,
            genreDistribution = genreDistribution,
            topGames = topGames,
            heatmap84Days = heatmap
        )
    }
}
