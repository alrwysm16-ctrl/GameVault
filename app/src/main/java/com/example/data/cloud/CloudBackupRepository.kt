package com.example.data.cloud

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.local.GameEntity
import com.example.data.local.GameSourceType
import com.example.data.local.GameStatus
import com.example.data.local.UserPrefs
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class CloudGameDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val genre: String = "",
    val platform: String = "",
    val status: String = GameStatus.BACKLOG.key,
    val playtimeMinutes: Long = 0L,
    val rating: Double = 0.0,
    val favorite: Boolean = false,
    val sourceType: String = GameSourceType.LINK.key,
    val sourceValue: String = "",
    val description: String = "",
    val notes: String = "",
    val coverUrl: String = "",
    val tags: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CloudSyncResult(
    val uploadedCount: Int = 0,
    val restoredGames: List<GameEntity> = emptyList(),
    val restoredPlayerName: String? = null,
    val restoredPlayerTitle: String? = null
)

class CloudBackupRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Must sign in with Google before cloud backup.")

    private fun safeDocId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "game_item" }

    suspend fun uploadBackup(
        prefs: UserPrefs,
        totalXp: Int,
        games: List<GameEntity>
    ): Result<CloudSyncResult> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/vault/summary"
        return try {
            val uid = requireUserId()
            val summaryRef = db.collection("users").document(uid).collection("vault").document("summary")
            currentPath = summaryRef.path

            val totalMins = games.sumOf { (it.playtimeSeconds / 60L).toInt() }
            val existingSummary = summaryRef.get().await()
            if (existingSummary.exists()) {
                summaryRef.update(
                    mapOf(
                        "playerName" to prefs.playerName.take(60).ifBlank { "Player" },
                        "playerTitle" to prefs.playerTitle.take(60),
                        "avatarId" to prefs.avatarId.take(60),
                        "totalXp" to totalXp.coerceAtLeast(0),
                        "weeklyGoalMinutes" to prefs.weeklyGoalMinutes.coerceIn(30, 10080),
                        "gamesCount" to games.size,
                        "totalPlaytimeMinutes" to totalMins.coerceAtLeast(0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                summaryRef.set(
                    mapOf(
                        "userId" to uid,
                        "playerName" to prefs.playerName.take(60).ifBlank { "Player" },
                        "playerTitle" to prefs.playerTitle.take(60),
                        "avatarId" to prefs.avatarId.take(60),
                        "totalXp" to totalXp.coerceAtLeast(0),
                        "weeklyGoalMinutes" to prefs.weeklyGoalMinutes.coerceIn(30, 10080),
                        "gamesCount" to games.size,
                        "totalPlaytimeMinutes" to totalMins.coerceAtLeast(0),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            var uploaded = 0
            for (game in games) {
                val docId = safeDocId(game.id)
                val gameRef = db.collection("users").document(uid).collection("games").document(docId)
                currentPath = gameRef.path
                val statusSafe = GameStatus.fromKey(game.status).key
                val sourceSafe = GameSourceType.fromKey(game.sourceType).key
                val tagsSafe = game.tagList.take(10)
                val existingGame = gameRef.get().await()

                if (existingGame.exists()) {
                    val updateMap = mutableMapOf<String, Any?>(
                        "title" to game.title.take(120).ifBlank { "Game" },
                        "genre" to game.genre.take(60).ifBlank { "Action" },
                        "platform" to game.platform.take(60).ifBlank { "Android" },
                        "status" to statusSafe,
                        "playtimeMinutes" to game.playtimeMinutes.coerceAtLeast(0),
                        "rating" to game.rating.toDouble().coerceIn(0.0, 5.0),
                        "favorite" to game.favorite,
                        "sourceType" to sourceSafe,
                        "sourceValue" to game.sourceValue.take(1000),
                        "description" to game.description.take(2000).ifEmpty { null },
                        "notes" to game.notes.take(4000).ifEmpty { null },
                        "coverUrl" to game.coverUri.take(1000).ifEmpty { null },
                        "tags" to tagsSafe,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    gameRef.update(updateMap).await()
                } else {
                    val createMap = mutableMapOf<String, Any?>(
                        "userId" to uid,
                        "title" to game.title.take(120).ifBlank { "Game" },
                        "genre" to game.genre.take(60).ifBlank { "Action" },
                        "platform" to game.platform.take(60).ifBlank { "Android" },
                        "status" to statusSafe,
                        "playtimeMinutes" to game.playtimeMinutes.coerceAtLeast(0),
                        "rating" to game.rating.toDouble().coerceIn(0.0, 5.0),
                        "favorite" to game.favorite,
                        "sourceType" to sourceSafe,
                        "sourceValue" to game.sourceValue.take(1000),
                        "description" to game.description.take(2000).ifEmpty { null },
                        "notes" to game.notes.take(4000).ifEmpty { null },
                        "coverUrl" to game.coverUri.take(1000).ifEmpty { null },
                        "tags" to tagsSafe,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    gameRef.set(createMap).await()
                }
                uploaded++
            }
            Result.success(CloudSyncResult(uploadedCount = uploaded))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun restoreBackup(): Result<CloudSyncResult> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/games"
        return try {
            val uid = requireUserId()
            val summaryRef = db.collection("users").document(uid).collection("vault").document("summary")
            path = summaryRef.path
            val summarySnap = summaryRef.get().await()
            val playerName = summarySnap.getString("playerName")
            val playerTitle = summarySnap.getString("playerTitle")

            val gamesColl = db.collection("users").document(uid).collection("games")
            path = gamesColl.path
            val gamesSnap = gamesColl.get().await()
            val dtos = gamesSnap.toObjects(
                CloudGameDto::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val restored = dtos.map { dto ->
                GameEntity(
                    id = dto.id,
                    title = dto.title,
                    genre = dto.genre,
                    platform = dto.platform,
                    status = GameStatus.fromKey(dto.status).key,
                    sourceType = GameSourceType.fromKey(dto.sourceType).key,
                    sourceValue = dto.sourceValue,
                    description = dto.description,
                    notes = dto.notes,
                    rating = dto.rating.toFloat(),
                    favorite = dto.favorite,
                    tags = dto.tags.joinToString(", "),
                    coverUri = dto.coverUrl,
                    playtimeSeconds = dto.playtimeMinutes * 60L,
                    addedAt = dto.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            }
            Result.success(
                CloudSyncResult(
                    restoredGames = restored,
                    restoredPlayerName = playerName,
                    restoredPlayerTitle = playerTitle
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }
}
