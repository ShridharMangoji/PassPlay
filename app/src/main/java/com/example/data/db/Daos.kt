package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerDao {
    @Query("SELECT * FROM players ORDER BY lastUsedAt DESC")
    fun observePlayers(): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM players ORDER BY lastUsedAt DESC")
    suspend fun getAllPlayersOnce(): List<PlayerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayer(player: PlayerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(players: List<PlayerEntity>)

    @Query("DELETE FROM players WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM players")
    suspend fun clearAll()
}

@Dao
interface GroupPresetDao {
    @Query("SELECT * FROM group_presets ORDER BY updatedAt DESC")
    fun observeGroups(): Flow<List<GroupPresetEntity>>

    @Query("SELECT * FROM group_presets ORDER BY updatedAt DESC LIMIT 1")
    fun observeLatestGroup(): Flow<GroupPresetEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroup(group: GroupPresetEntity): Long

    @Query("DELETE FROM group_presets")
    suspend fun clearAll()
}

@Dao
interface CustomItemDao {
    @Query("SELECT * FROM custom_items ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CustomItemEntity>>

    @Query("SELECT * FROM custom_items WHERE enabled = 1 AND type = :type ORDER BY createdAt DESC")
    suspend fun getEnabledByType(type: String): List<CustomItemEntity>

    @Query("SELECT * FROM custom_items ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<CustomItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CustomItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CustomItemEntity>)

    @Update
    suspend fun update(item: CustomItemEntity)

    @Delete
    suspend fun delete(item: CustomItemEntity)

    @Query("UPDATE custom_items SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM custom_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM custom_items")
    suspend fun clearAll()
}

@Dao
interface ScoreboardDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionResultEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<ScoreEntryEntity>)

    @Query("SELECT * FROM session_results ORDER BY timestamp DESC LIMIT 50")
    fun observeSessions(): Flow<List<SessionResultEntity>>

    @Query("SELECT * FROM score_entries WHERE sessionId = :sessionId ORDER BY score DESC")
    fun observeEntriesForSession(sessionId: Long): Flow<List<ScoreEntryEntity>>

    @Query("SELECT * FROM score_entries WHERE sessionId = (SELECT id FROM session_results ORDER BY timestamp DESC LIMIT 1) ORDER BY score DESC")
    fun observeLatestSessionEntries(): Flow<List<ScoreEntryEntity>>

    @Query("SELECT * FROM session_results ORDER BY timestamp DESC LIMIT 1")
    fun observeLatestSession(): Flow<SessionResultEntity?>

    @Query(
        """
        SELECT playerName,
               MAX(avatarEmoji) as avatarEmoji,
               MAX(colorHex) as colorHex,
               SUM(score) as totalScore,
               COUNT(*) as gamesPlayed,
               MAX(streak) as bestStreak
        FROM score_entries
        GROUP BY playerName
        ORDER BY totalScore DESC
        """
    )
    fun observeAllTimeStats(): Flow<List<AllTimePlayerStat>>

    @Query(
        """
        SELECT playerName,
               MAX(avatarEmoji) as avatarEmoji,
               MAX(colorHex) as colorHex,
               SUM(score) as totalScore,
               COUNT(*) as gamesPlayed,
               MAX(streak) as bestStreak
        FROM score_entries
        WHERE gameType = :gameType
        GROUP BY playerName
        ORDER BY totalScore DESC
        """
    )
    fun observeAllTimeStatsByGame(gameType: String): Flow<List<AllTimePlayerStat>>

    @Query("DELETE FROM score_entries")
    suspend fun clearEntries()

    @Query("DELETE FROM session_results")
    suspend fun clearSessions()
}
