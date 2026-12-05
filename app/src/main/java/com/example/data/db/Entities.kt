package com.example.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "players")
data class PlayerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val avatarEmoji: String,
    val colorHex: Long,
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "group_presets")
data class GroupPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val playerNamesJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_items")
data class CustomItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // word, truth, dare, wkwb, wyr
    val packName: String = "My Party",
    val text: String,
    val secondaryText: String = "", // Used for WYR option B or WKWB choices separated by |
    val tags: String = "",
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "session_results")
data class SessionResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameType: String,
    val timestamp: Long = System.currentTimeMillis(),
    val totalRounds: Int,
    val winnerName: String,
    val winnerScore: Int,
    val mvpTitle: String
)

@Entity(
    tableName = "score_entries",
    foreignKeys = [
        ForeignKey(
            entity = SessionResultEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class ScoreEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val playerName: String,
    val avatarEmoji: String,
    val colorHex: Long,
    val score: Int,
    val correctCount: Int = 0,
    val streak: Int = 0,
    val gameType: String
)

data class AllTimePlayerStat(
    val playerName: String,
    val avatarEmoji: String,
    val colorHex: Long,
    val totalScore: Int,
    val gamesPlayed: Int,
    val bestStreak: Int
)
