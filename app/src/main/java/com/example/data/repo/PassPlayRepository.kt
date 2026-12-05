package com.example.data.repo

import com.example.data.content.ContentRepository
import com.example.data.db.AllTimePlayerStat
import com.example.data.db.CustomItemEntity
import com.example.data.db.GroupPresetEntity
import com.example.data.db.PassPlayDatabase
import com.example.data.db.PlayerEntity
import com.example.data.db.ScoreEntryEntity
import com.example.data.db.SessionResultEntity
import com.example.data.model.CustomItemType
import com.example.data.model.GameType
import com.example.data.model.Player
import com.example.data.model.PlayerPalette
import com.example.data.prefs.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class PassPlayRepository(
    private val db: PassPlayDatabase,
    val prefs: PreferencesRepository,
    val content: ContentRepository
) {
    val playersFlow: Flow<List<Player>> = db.playerDao().observePlayers().map { list ->
        list.map { Player(it.id, it.name, it.avatarEmoji, it.colorHex) }
    }

    val latestGroupFlow: Flow<List<Player>> = db.groupPresetDao().observeLatestGroup().map { preset ->
        if (preset == null) emptyList() else parsePlayersJson(preset.playerNamesJson)
    }

    val customItemsFlow: Flow<List<CustomItemEntity>> = db.customItemDao().observeAll()
    val sessionsFlow: Flow<List<SessionResultEntity>> = db.scoreboardDao().observeSessions()
    val latestSessionFlow: Flow<SessionResultEntity?> = db.scoreboardDao().observeLatestSession()
    val latestSessionEntriesFlow: Flow<List<ScoreEntryEntity>> = db.scoreboardDao().observeLatestSessionEntries()
    val allTimeStatsFlow: Flow<List<AllTimePlayerStat>> = db.scoreboardDao().observeAllTimeStats()

    fun observeAllTimeStatsByGame(gameType: GameType): Flow<List<AllTimePlayerStat>> =
        db.scoreboardDao().observeAllTimeStatsByGame(gameType.id)

    suspend fun saveLastGroup(players: List<Player>) {
        val now = System.currentTimeMillis()
        val arr = JSONArray()
        players.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("name", p.name)
                    put("emoji", p.avatarEmoji)
                    put("color", p.colorHex)
                }
            )
        }
        val groupId = db.groupPresetDao().upsertGroup(
            GroupPresetEntity(
                id = 1L,
                name = "Last Group",
                playerNamesJson = arr.toString(),
                updatedAt = now
            )
        )
        prefs.setLastGroupId(groupId)
        db.playerDao().insertAll(
            players.map {
                PlayerEntity(
                    name = it.name,
                    avatarEmoji = it.avatarEmoji,
                    colorHex = it.colorHex,
                    lastUsedAt = now
                )
            }
        )
    }

    suspend fun saveSessionResult(
        gameType: GameType,
        totalRounds: Int,
        scores: List<ScoreEntryEntity>,
        mvpTitle: String
    ): Long {
        val sorted = scores.sortedByDescending { it.score }
        val winner = sorted.firstOrNull()
        val sessionId = db.scoreboardDao().insertSession(
            SessionResultEntity(
                gameType = gameType.id,
                timestamp = System.currentTimeMillis(),
                totalRounds = totalRounds,
                winnerName = winner?.playerName ?: "Everyone",
                winnerScore = winner?.score ?: 0,
                mvpTitle = mvpTitle
            )
        )
        db.scoreboardDao().insertEntries(
            sorted.map { it.copy(sessionId = sessionId) }
        )
        prefs.recordSessionCompleted()
        return sessionId
    }

    suspend fun addOrUpdateCustomItem(item: CustomItemEntity) {
        if (item.id == 0L) db.customItemDao().insert(item)
        else db.customItemDao().update(item)
    }

    suspend fun toggleCustomItem(id: Long, enabled: Boolean) {
        db.customItemDao().setEnabled(id, enabled)
    }

    suspend fun deleteCustomItem(id: Long) {
        db.customItemDao().deleteById(id)
    }

    suspend fun exportCustomItemsJson(): String {
        val items = db.customItemDao().getAllOnce()
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("app", "PassPlay")
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("type", item.type)
                    put("packName", item.packName)
                    put("text", item.text)
                    put("secondaryText", item.secondaryText)
                    put("tags", item.tags)
                    put("enabled", item.enabled)
                }
            )
        }
        root.put("items", arr)
        return root.toString(2)
    }

    suspend fun importCustomItemsJson(raw: String): Int {
        val imported = mutableListOf<CustomItemEntity>()
        val trimmed = raw.trim()
        if (trimmed.startsWith("{")) {
            val root = JSONObject(trimmed)
            val arr = root.optJSONArray("items") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val text = obj.optString("text", "").trim().take(140)
                if (text.isNotEmpty()) {
                    imported.add(
                        CustomItemEntity(
                            type = CustomItemType.fromId(obj.optString("type", "truth")).id,
                            packName = obj.optString("packName", "Imported Pack").take(32),
                            text = text,
                            secondaryText = obj.optString("secondaryText", "").take(140),
                            tags = obj.optString("tags", "").take(60),
                            enabled = obj.optBoolean("enabled", true)
                        )
                    )
                }
            }
        } else {
            // Plain-text fallback: one prompt per line
            trimmed.lines().map { it.trim().take(140) }.filter { it.isNotEmpty() }.forEach { line ->
                imported.add(
                    CustomItemEntity(
                        type = CustomItemType.TRUTH.id,
                        packName = "Imported List",
                        text = line,
                        enabled = true
                    )
                )
            }
        }
        if (imported.isNotEmpty()) {
            db.customItemDao().insertAll(imported)
        }
        return imported.size
    }

    suspend fun resetScoreboard() {
        db.scoreboardDao().clearEntries()
        db.scoreboardDao().clearSessions()
    }

    suspend fun resetAllLocalData() {
        db.scoreboardDao().clearEntries()
        db.scoreboardDao().clearSessions()
        db.customItemDao().clearAll()
        db.groupPresetDao().clearAll()
        db.playerDao().clearAll()
        prefs.resetAllPreferencesPreserveEntitlements()
    }

    private fun parsePlayersJson(raw: String): List<Player> {
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<Player>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(
                    Player(
                        id = i.toLong() + 1L,
                        name = obj.optString("name", "Player ${i + 1}"),
                        avatarEmoji = obj.optString("emoji", PlayerPalette.emojis[i % PlayerPalette.emojis.size]),
                        colorHex = obj.optLong("color", PlayerPalette.colors[i % PlayerPalette.colors.size])
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }
}
