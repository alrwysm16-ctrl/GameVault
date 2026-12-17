package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        GameEntity::class,
        PlaySessionEntity::class,
        GameListEntity::class,
        GameListCrossRef::class,
        ChatMessageEntity::class,
        DailyChallengeEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GameVaultDatabase : RoomDatabase() {
    abstract fun dao(): GameVaultDao

    companion object {
        @Volatile
        private var INSTANCE: GameVaultDatabase? = null

        fun getInstance(context: Context): GameVaultDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GameVaultDatabase::class.java,
                    "gamevault_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
