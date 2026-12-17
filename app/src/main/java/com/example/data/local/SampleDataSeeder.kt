package com.example.data.local

import java.util.Calendar
import java.util.UUID

// بذر القوائم الافتراضية والبيانات التجريبية (8 ألعاب + جلسات 12 أسبوعاً)
object SampleDataSeeder {

    fun defaultBuiltInLists(): List<GameListEntity> = listOf(
        GameListEntity(
            id = "builtin_backlog",
            nameAr = "للعب لاحقاً",
            nameEn = "Play Later",
            colorHex = 0xFF00E5FF,
            iconKey = "bookmark",
            sortOrder = 0,
            builtInType = "BACKLOG"
        ),
        GameListEntity(
            id = "builtin_favorites",
            nameAr = "المفضلة",
            nameEn = "Favorites",
            colorHex = 0xFFFF3DA5,
            iconKey = "favorite",
            sortOrder = 1,
            builtInType = "FAVORITE"
        ),
        GameListEntity(
            id = "builtin_completed",
            nameAr = "أنهيتها",
            nameEn = "Completed",
            colorHex = 0xFF2EE59D,
            iconKey = "check",
            sortOrder = 2,
            builtInType = "COMPLETED"
        ),
        GameListEntity(
            id = "builtin_playing",
            nameAr = "قيد اللعب",
            nameEn = "Playing",
            colorHex = 0xFFB14DFF,
            iconKey = "play",
            sortOrder = 3,
            builtInType = "PLAYING"
        ),
        GameListEntity(
            id = "builtin_dropped",
            nameAr = "المهجورة",
            nameEn = "Dropped",
            colorHex = 0xFFA79FC9,
            iconKey = "archive",
            sortOrder = 4,
            builtInType = "DROPPED"
        )
    )

    suspend fun ensureBuiltInLists(dao: GameVaultDao) {
        val existing = dao.getListsOnce()
        val existingIds = existing.map { it.id }.toSet()
        val missing = defaultBuiltInLists().filter { it.id !in existingIds }
        if (missing.isNotEmpty()) {
            dao.upsertLists(missing)
        }
    }

    suspend fun loadSampleData(dao: GameVaultDao) {
        ensureBuiltInLists(dao)
        val now = System.currentTimeMillis()
        val hourMs = 3_600_000L
        val dayMs = 86_400_000L

        val games = listOf(
            GameEntity(
                id = "sample_neon_racer",
                title = "Neon Racer",
                genre = "سباقات",
                platform = "ويب HTML5",
                status = GameStatus.PLAYING.key,
                sourceType = GameSourceType.LINK.key,
                sourceValue = "builtin://neon_dodge",
                description = "سباق نيون سريع الإيقاع مع تفادي العقبات وجمع نقاط الطاقة في مسار رقمي متوهّج.",
                notes = "أفضل رقم قياسي لي هو 2,450 نقطة! جرّب المسار الليلي.",
                rating = 4.8f,
                favorite = true,
                tags = "نيون, سباق, سريع",
                coverColorStart = 0xFFB14DFF,
                coverColorEnd = 0xFFFF3DA5,
                coverEmoji = "🏎️",
                playtimeSeconds = 12 * 3600L + 30 * 60L,
                lastPlayedAt = now - 2 * hourMs,
                addedAt = now - 21 * dayMs,
                isSample = true
            ),
            GameEntity(
                id = "sample_pixel_quest",
                title = "Pixel Quest",
                genre = "مغامرات",
                platform = "ويب HTML5",
                status = GameStatus.PLAYING.key,
                sourceType = GameSourceType.LINK.key,
                sourceValue = "builtin://snake_neon",
                description = "رحلة بكسل كلاسيكية في متاهة نيون مع أسلوب لعب سريع وتحديات متصاعدة.",
                notes = "ممتعة جداً في الجلسات القصيرة قبل النوم.",
                rating = 4.5f,
                favorite = true,
                tags = "بكسل, مغامرة, كلاسيك",
                coverColorStart = 0xFF00E5FF,
                coverColorEnd = 0xFF0066FF,
                coverEmoji = "👾",
                playtimeSeconds = 8 * 3600L + 5 * 60L,
                lastPlayedAt = now - 5 * hourMs,
                addedAt = now - 18 * dayMs,
                isSample = true
            ),
            GameEntity(
                id = "sample_word_master",
                title = "Word Master",
                genre = "ألغاز",
                platform = "أندرويد",
                status = GameStatus.COMPLETED.key,
                sourceType = GameSourceType.LINK.key,
                sourceValue = "builtin://memory_matrix",
                description = "تحدي ذاكرة وذكاء بصري لربط الأنماط المتشابهة في أقل عدد من الحركات.",
                notes = "أنهيت جميع المستويات الأولى بتقييم 3 نجوم.",
                rating = 4.6f,
                favorite = false,
                tags = "ألغاز, ذكاء, هادئ",
                coverColorStart = 0xFF2EE59D,
                coverColorEnd = 0xFF00B8D4,
                coverEmoji = "🧩",
                playtimeSeconds = 3 * 3600L + 12 * 60L,
                lastPlayedAt = now - 1 * dayMs,
                addedAt = now - 15 * dayMs,
                isSample = true
            ),
            GameEntity(
                id = "sample_retro_arena",
                title = "Retro Arena",
                genre = "أكشن",
                platform = "أركيد",
                status = GameStatus.PLAYING.key,
                sourceType = GameSourceType.LINK.key,
                sourceValue = "builtin://neon_pong",
                description = "مواجهة أركيد سريعة ضد الذكاء الاصطناعي في حلبة ارتداد نيون حماسية.",
                notes = "تحتاج تركيزاً عالياً مع زيادة سرعة الكرة!",
                rating = 4.4f,
                favorite = true,
                tags = "أركيد, تحدي, حماس",
                coverColorStart = 0xFFFFC53D,
                coverColorEnd = 0xFFFF3DA5,
                coverEmoji = "⚡",
                playtimeSeconds = 5 * 3600L + 40 * 60L,
                lastPlayedAt = now - 2 * dayMs,
                addedAt = now - 12 * dayMs,
                isSample = true
            ),
            GameEntity(
                id = "sample_cyber_2048",
                title = "Cyber 2048",
                genre = "ألغاز",
                platform = "ويب HTML5",
                status = GameStatus.PLAYING.key,
                sourceType = GameSourceType.LINK.key,
                sourceValue = "builtin://neon_2048",
                description = "ادمج الأرقام المضيئة للوصول إلى بلاطة 2048 بأسلوب سايبربانك مريح.",
                notes = "مثالية لوقت الاستراحة القصير (10 دقائق).",
                rating = 4.7f,
                favorite = false,
                tags = "أرقام, هادئ, استراتيجية",
                coverColorStart = 0xFF7B2CBF,
                coverColorEnd = 0xFF00E5FF,
                coverEmoji = "🔢",
                playtimeSeconds = 4 * 3600L + 20 * 60L,
                lastPlayedAt = now - 3 * dayMs,
                addedAt = now - 25 * dayMs,
                isSample = true
            ),
            GameEntity(
                id = "sample_space_drift",
                title = "Space Drift",
                genre = "أكشن",
                platform = "كمبيوتر",
                status = GameStatus.COMPLETED.key,
                sourceType = GameSourceType.LINK.key,
                sourceValue = "builtin://color_pulse",
                description = "اختبار سرعة البديهة بين الأضواء النيون المتسارعة في الفضاء العميق.",
                notes = "المؤثرات البصرية مذهلة!",
                rating = 4.9f,
                favorite = true,
                tags = "فضاء, سرعة, نيون",
                coverColorStart = 0xFF1A1040,
                coverColorEnd = 0xFF00E5FF,
                coverEmoji = "🚀",
                playtimeSeconds = 6 * 3600L + 50 * 60L,
                lastPlayedAt = now - 4 * dayMs,
                addedAt = now - 30 * dayMs,
                isSample = true
            ),
            GameEntity(
                id = "sample_chess_rush",
                title = "Chess Rush",
                genre = "استراتيجية",
                platform = "أندرويد",
                status = GameStatus.BACKLOG.key,
                sourceType = GameSourceType.LINK.key,
                sourceValue = "builtin://tic_tac_neon",
                description = "تحدي تكتيكي سريع لقراءة تحركات الخصم وتحقيق الفوز في جولات خاطفة.",
                notes = "أخطط للتركيز عليها نهاية هذا الأسبوع.",
                rating = 4.2f,
                favorite = false,
                tags = "استراتيجية, هادئ, تفكير",
                coverColorStart = 0xFF2B2D42,
                coverColorEnd = 0xFFB14DFF,
                coverEmoji = "♟️",
                playtimeSeconds = 1 * 3600L + 45 * 60L,
                lastPlayedAt = now - 6 * dayMs,
                addedAt = now - 8 * dayMs,
                isSample = true
            ),
            GameEntity(
                id = "sample_shadow_maze",
                title = "Shadow Maze",
                genre = "تقمص أدوار",
                platform = "محاكي",
                status = GameStatus.DROPPED.key,
                sourceType = GameSourceType.LINK.key,
                sourceValue = "builtin://memory_matrix",
                description = "استكشاف زنزانات غامضة وألغاز قديمة في عالم مظلم مليء بالأسرار.",
                notes = "صعبة جداً في المرحلة الرابعة، قد أعود لها لاحقاً.",
                rating = 3.8f,
                favorite = false,
                tags = "غامض, تقمص, صعب",
                coverColorStart = 0xFF3C096C,
                coverColorEnd = 0xFF10002B,
                coverEmoji = "🗡️",
                playtimeSeconds = 2 * 3600L + 15 * 60L,
                lastPlayedAt = now - 14 * dayMs,
                addedAt = now - 40 * dayMs,
                isSample = true
            )
        )

        dao.upsertGames(games)

        // إنشاء جلسات لعب موزعة على آخر 60 يوماً لتشغيل الرسوم البيانية والخريطة الحرارية والسلسلة فوراً
        val sessions = mutableListOf<PlaySessionEntity>()
        val gameIds = games.map { it.id }
        val cal = Calendar.getInstance()
        val patternMinutes = listOf(45, 70, 30, 95, 55, 110, 65, 40, 80, 25, 0, 60, 85, 50)
        for (daysAgo in 0 until 60) {
            val mins = patternMinutes[daysAgo % patternMinutes.size]
            if (mins == 0 && daysAgo > 8) continue // نحافظ على سلسلة 9 أيام متصلة في آخر الأيام!
            val actualMins = if (daysAgo < 9 && mins == 0) 35 else mins
            cal.timeInMillis = now - daysAgo * dayMs
            cal.set(Calendar.HOUR_OF_DAY, if (daysAgo % 3 == 0) 23 else 19)
            cal.set(Calendar.MINUTE, 15)
            sessions.add(
                PlaySessionEntity(
                    id = "sample_session_${daysAgo}_${UUID.nameUUIDFromBytes("s$daysAgo".toByteArray())}",
                    gameId = gameIds[daysAgo % gameIds.size],
                    startedAt = cal.timeInMillis,
                    durationSeconds = actualMins * 60L,
                    isSample = true
                )
            )
        }
        dao.insertSessions(sessions)

        // ربط بعض الألعاب بالقوائم
        val refs = listOf(
            GameListCrossRef("builtin_playing", "sample_neon_racer"),
            GameListCrossRef("builtin_favorites", "sample_neon_racer"),
            GameListCrossRef("builtin_playing", "sample_pixel_quest"),
            GameListCrossRef("builtin_favorites", "sample_pixel_quest"),
            GameListCrossRef("builtin_completed", "sample_word_master"),
            GameListCrossRef("builtin_playing", "sample_retro_arena"),
            GameListCrossRef("builtin_favorites", "sample_retro_arena"),
            GameListCrossRef("builtin_playing", "sample_cyber_2048"),
            GameListCrossRef("builtin_completed", "sample_space_drift"),
            GameListCrossRef("builtin_favorites", "sample_space_drift"),
            GameListCrossRef("builtin_backlog", "sample_chess_rush"),
            GameListCrossRef("builtin_dropped", "sample_shadow_maze")
        )
        dao.addGamesToList(refs)
    }

    suspend fun clearSampleData(dao: GameVaultDao) {
        dao.deleteSampleSessions()
        dao.deleteSampleGames()
    }
}
