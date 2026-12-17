package com.example.sharing

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.local.GameEntity
import com.example.data.local.UserPrefs
import com.example.domain.BadgeState
import com.example.domain.LevelProgress
import java.io.File
import java.io.FileOutputStream

enum class ShareCardType {
    LIBRARY,
    PROFILE,
    SINGLE_GAME
}

enum class ShareAspect {
    POST_SQUARE, // 1080x1080
    STORY_TALL   // 1080x1920
}

object ShareCardGenerator {

    fun generateBitmap(
        type: ShareCardType,
        aspect: ShareAspect,
        prefs: UserPrefs,
        levelProgress: LevelProgress,
        totalHours: Double,
        games: List<GameEntity>,
        unlockedBadges: List<BadgeState>,
        selectedGame: GameEntity?,
        isArabic: Boolean
    ): Bitmap {
        val width = 1080
        val height = if (aspect == ShareAspect.STORY_TALL) 1920 else 1080
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // خلفية داكنة متدرجة
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#07050F"),
                    Color.parseColor("#140B33"),
                    Color.parseColor("#07050F")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // توهجات نيون دائرية خفيفة
        val glowCyan = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(45, 0, 229, 255)
        }
        val glowPurple = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(55, 177, 77, 255)
        }
        canvas.drawCircle(width * 0.85f, height * 0.14f, 260f, glowCyan)
        canvas.drawCircle(width * 0.15f, height * 0.82f, 300f, glowPurple)

        // البطاقة الزجاجية الداخلية
        val pad = 72f
        val cardRect = RectF(pad, pad, width - pad, height - pad)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 18, 12, 40)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            shader = LinearGradient(
                cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                Color.parseColor("#00E5FF"),
                Color.parseColor("#B14DFF"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)
        canvas.drawRoundRect(cardRect, 48f, 48f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F2F0FF")
            textSize = 62f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A79FC9")
            textSize = 36f
            textAlign = Paint.Align.CENTER
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00E5FF")
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F2F0FF")
            textSize = 34f
            textAlign = Paint.Align.CENTER
        }

        val cx = width / 2f
        var y = cardRect.top + 110f

        canvas.drawText("GAMEVAULT", cx, y, accentPaint)
        y += 70f

        when (type) {
            ShareCardType.LIBRARY -> {
                canvas.drawText(prefs.playerName, cx, y, titlePaint)
                y += 52f
                val rank = if (isArabic) levelProgress.titleAr else levelProgress.titleEn
                val lvlStr = if (isArabic) "المستوى ${levelProgress.level} • $rank" else "Level ${levelProgress.level} • $rank"
                canvas.drawText(lvlStr, cx, y, subPaint)
                y += 85f

                val hoursFormatted = String.format("%.1f", totalHours)
                val statLine = if (isArabic) {
                    "${games.size} لعبة  |  $hoursFormatted ساعة لعب  |  ${unlockedBadges.size} شارة"
                } else {
                    "${games.size} Games  |  ${hoursFormatted}h Played  |  ${unlockedBadges.size} Badges"
                }
                canvas.drawText(statLine, cx, y, accentPaint.apply { textSize = 34f })
                y += 90f

                val topTitle = if (isArabic) "أكثر 5 ألعاب لعباً" else "Top 5 Games"
                canvas.drawText(topTitle, cx, y, subPaint)
                y += 56f

                val top5 = games.sortedByDescending { it.playtimeSeconds }.take(5)
                if (top5.isEmpty()) {
                    canvas.drawText(if (isArabic) "مكتبة جديدة جاهزة للانطلاق" else "Fresh vault ready to play", cx, y, bodyPaint)
                } else {
                    top5.forEachIndexed { idx, g ->
                        val hrs = g.playtimeMinutes / 60
                        val mins = g.playtimeMinutes % 60
                        val timeText = if (isArabic) "${hrs}س ${mins}د" else "${hrs}h ${mins}m"
                        canvas.drawText("${idx + 1}. ${g.coverEmoji} ${g.title}  —  $timeText", cx, y, bodyPaint)
                        y += 64f
                    }
                }
            }

            ShareCardType.PROFILE -> {
                canvas.drawText(prefs.playerName, cx, y + 30f, titlePaint)
                y += 90f
                canvas.drawText(prefs.playerTitle, cx, y, subPaint)
                y += 80f
                val lvlStr = if (isArabic) "المستوى ${levelProgress.level}" else "Level ${levelProgress.level}"
                canvas.drawText("$lvlStr • ${levelProgress.totalXp} XP", cx, y, accentPaint)
                y += 90f
                val badgesLabel = if (isArabic) "الشارات المفتوحة (${unlockedBadges.size})" else "Unlocked Badges (${unlockedBadges.size})"
                canvas.drawText(badgesLabel, cx, y, subPaint)
                y += 65f
                unlockedBadges.take(4).forEach { b ->
                    val name = if (isArabic) b.definition.titleAr else b.definition.titleEn
                    canvas.drawText("★ $name", cx, y, bodyPaint)
                    y += 60f
                }
            }

            ShareCardType.SINGLE_GAME -> {
                val game = selectedGame ?: games.firstOrNull()
                if (game != null) {
                    canvas.drawText("${game.coverEmoji} ${game.title}", cx, y + 30f, titlePaint)
                    y += 92f
                    canvas.drawText("${game.genre} • ${game.platform}", cx, y, subPaint)
                    y += 85f
                    val hrs = game.playtimeMinutes / 60
                    val mins = game.playtimeMinutes % 60
                    val playedLabel = if (isArabic) "وقت اللعب: ${hrs}س ${mins}د" else "Playtime: ${hrs}h ${mins}m"
                    canvas.drawText(playedLabel, cx, y, accentPaint)
                    y += 70f
                    val stars = "★".repeat(game.rating.toInt().coerceIn(0, 5))
                    if (stars.isNotEmpty()) {
                        canvas.drawText(stars, cx, y, accentPaint.apply { color = Color.parseColor("#FFC53D") })
                        y += 70f
                    }
                    if (game.description.isNotBlank()) {
                        canvas.drawText(game.description.take(55), cx, y, bodyPaint)
                    }
                }
            }
        }

        // تذييل البطاقة
        canvas.drawText(
            if (isArabic) "تم الإنشاء عبر GameVault" else "Generated with GameVault",
            cx,
            cardRect.bottom - 52f,
            subPaint.apply { textSize = 28f }
        )
        return bmp
    }

    fun saveBitmapToCacheAndGetUri(context: Context, bitmap: Bitmap): Uri {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "gamevault_card_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun shareImage(context: Context, bitmap: Bitmap, caption: String) {
        val uri = saveBitmapToCacheAndGetUri(context, bitmap)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, caption))
    }

    fun saveToGallery(context: Context, bitmap: Bitmap): Boolean {
        return try {
            val filename = "GameVault_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/GameVault")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
