package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GameVaultDao {
    // الألعاب
    @Query("SELECT * FROM games ORDER BY addedAt DESC")
    fun observeGames(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games WHERE id = :gameId")
    fun observeGame(gameId: String): Flow<GameEntity?>

    @Query("SELECT * FROM games ORDER BY addedAt DESC")
    suspend fun getAllGamesOnce(): List<GameEntity>

    @Query("SELECT * FROM games WHERE id = :gameId")
    suspend fun getGameOnce(gameId: String): GameEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGame(game: GameEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGames(games: List<GameEntity>)

    @Update
    suspend fun updateGame(game: GameEntity)

    @Query("DELETE FROM games WHERE id = :gameId")
    suspend fun deleteGameById(gameId: String)

    @Query("DELETE FROM games WHERE id IN (:gameIds)")
    suspend fun deleteGamesByIds(gameIds: List<String>)

    @Query("DELETE FROM games WHERE isSample = 1")
    suspend fun deleteSampleGames()

    // الجلسات
    @Query("SELECT * FROM play_sessions ORDER BY startedAt DESC")
    fun observeSessions(): Flow<List<PlaySessionEntity>>

    @Query("SELECT * FROM play_sessions WHERE gameId = :gameId ORDER BY startedAt DESC")
    fun observeSessionsForGame(gameId: String): Flow<List<PlaySessionEntity>>

    @Query("SELECT * FROM play_sessions ORDER BY startedAt DESC")
    suspend fun getAllSessionsOnce(): List<PlaySessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: PlaySessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<PlaySessionEntity>)

    @Query("DELETE FROM play_sessions WHERE isSample = 1")
    suspend fun deleteSampleSessions()

    // القوائم
    @Query("SELECT * FROM game_lists ORDER BY sortOrder ASC")
    fun observeLists(): Flow<List<GameListEntity>>

    @Query("SELECT * FROM game_lists ORDER BY sortOrder ASC")
    suspend fun getListsOnce(): List<GameListEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertList(list: GameListEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLists(lists: List<GameListEntity>)

    @Query("DELETE FROM game_lists WHERE id = :listId AND builtInType = ''")
    suspend fun deleteCustomList(listId: String)

    // الربط بين القوائم والألعاب
    @Query("SELECT * FROM game_list_cross_ref")
    fun observeListCrossRefs(): Flow<List<GameListCrossRef>>

    @Query("SELECT * FROM game_list_cross_ref")
    suspend fun getListCrossRefsOnce(): List<GameListCrossRef>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addGameToList(ref: GameListCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addGamesToList(refs: List<GameListCrossRef>)

    @Query("DELETE FROM game_list_cross_ref WHERE listId = :listId AND gameId = :gameId")
    suspend fun removeGameFromList(listId: String, gameId: String)

    // المحادثة
    @Query("SELECT * FROM chat_messages ORDER BY createdAt ASC")
    fun observeChatMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearChatMessages()

    // التحديات اليومية
    @Query("SELECT * FROM daily_challenges ORDER BY dateKey DESC")
    fun observeDailyChallenges(): Flow<List<DailyChallengeEntity>>

    @Query("SELECT * FROM daily_challenges WHERE dateKey = :dateKey")
    fun observeDailyChallenge(dateKey: String): Flow<DailyChallengeEntity?>

    @Query("SELECT * FROM daily_challenges WHERE dateKey = :dateKey")
    suspend fun getDailyChallengeOnce(dateKey: String): DailyChallengeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyChallenge(challenge: DailyChallengeEntity)

    @Transaction
    suspend fun wipeAllData() {
        clearChatMessages()
        deleteAllDailyChallenges()
        deleteAllCrossRefs()
        deleteAllSessions()
        deleteAllGames()
        deleteAllLists()
    }

    @Query("DELETE FROM daily_challenges")
    suspend fun deleteAllDailyChallenges()

    @Query("DELETE FROM game_list_cross_ref")
    suspend fun deleteAllCrossRefs()

    @Query("DELETE FROM play_sessions")
    suspend fun deleteAllSessions()

    @Query("DELETE FROM games")
    suspend fun deleteAllGames()

    @Query("DELETE FROM game_lists")
    suspend fun deleteAllLists()
}
