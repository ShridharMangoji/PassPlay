package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.billing.BillingUiState
import com.example.data.content.PackPreviewSummary
import com.example.data.db.AllTimePlayerStat
import com.example.data.db.CustomItemEntity
import com.example.data.db.ScoreEntryEntity
import com.example.data.db.SessionResultEntity
import com.example.data.model.ChallengeCode
import com.example.data.model.GameSessionConfig
import com.example.data.model.GameType
import com.example.data.model.PackId
import com.example.data.model.Player
import com.example.data.model.PlayerPalette
import com.example.data.model.VibeLevel
import com.example.data.prefs.AppFlags
import com.example.data.prefs.AppSettings
import com.example.data.prefs.Entitlements
import com.example.engine.ScoringEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PassPlayViewModel(val container: AppContainer) : ViewModel() {

    private val repo = container.repository
    val adsManager = container.adsManager
    val billingManager = container.billingManager
    val feedback = container.feedback

    val settings: StateFlow<AppSettings> = repo.prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val flags: StateFlow<AppFlags> = repo.prefs.flagsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppFlags())

    val entitlements: StateFlow<Entitlements> = repo.prefs.entitlementsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, Entitlements())

    val latestGroup: StateFlow<List<Player>> = repo.latestGroupFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customItems: StateFlow<List<CustomItemEntity>> = repo.customItemsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestSession: StateFlow<SessionResultEntity?> = repo.latestSessionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val latestEntries: StateFlow<List<ScoreEntryEntity>> = repo.latestSessionEntriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTimeStats: StateFlow<List<AllTimePlayerStat>> = repo.allTimeStatsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val billingState: StateFlow<BillingUiState> = billingManager.uiState
    val adsInitialized: StateFlow<Boolean> = adsManager.adsInitialized
    val isPrivacyOptionsRequired: StateFlow<Boolean> = adsManager.isPrivacyOptionsRequired

    private val _sessionConfig = MutableStateFlow(
        GameSessionConfig(
            players = listOf(
                Player(1L, "Alex", PlayerPalette.emojis[0], PlayerPalette.colors[0]),
                Player(2L, "Riya", PlayerPalette.emojis[1], PlayerPalette.colors[1]),
                Player(3L, "Sam", PlayerPalette.emojis[2], PlayerPalette.colors[2])
            )
        )
    )
    val sessionConfig: StateFlow<GameSessionConfig> = _sessionConfig.asStateFlow()

    private val _packPreviews = MutableStateFlow<Map<PackId, PackPreviewSummary>>(emptyMap())
    val packPreviews: StateFlow<Map<PackId, PackPreviewSummary>> = _packPreviews.asStateFlow()

    init {
        viewModelScope.launch {
            repo.prefs.incrementLaunchCount()
        }
        viewModelScope.launch {
            val map = mutableMapOf<PackId, PackPreviewSummary>()
            PackId.PREMIUM_PACKS.forEach { pack ->
                map[pack] = repo.content.getPackPreview(pack)
            }
            _packPreviews.value = map
        }
        billingManager.startConnection()
    }

    fun prepareGame(gameType: GameType, useLastGroup: Boolean = true, challenge: ChallengeCode? = null) {
        val saved = latestGroup.value
        val players = if (useLastGroup && saved.size >= 2) saved else _sessionConfig.value.players
        val minPlayers = if (gameType == GameType.SECRET_IDENTITY) 3 else 2
        val adjustedPlayers = if (players.size < minPlayers) {
            val mutable = players.toMutableList()
            while (mutable.size < minPlayers) {
                val idx = mutable.size
                mutable.add(
                    Player(
                        id = idx.toLong() + 1L,
                        name = PlayerPalette.makeUniqueName("Player ${idx + 1}", mutable.map { it.name }),
                        avatarEmoji = PlayerPalette.emojis[idx % PlayerPalette.emojis.size],
                        colorHex = PlayerPalette.colors[idx % PlayerPalette.colors.size]
                    )
                )
            }
            mutable
        } else {
            players
        }

        _sessionConfig.update {
            it.copy(
                gameType = gameType,
                players = adjustedPlayers,
                vibeLevel = settings.value.defaultVibeLevel.let { lvl ->
                    if (lvl == VibeLevel.SPICY && (!entitlements.value.hasPack(PackId.SPICY) || !flags.value.spicyConfirmed)) {
                        VibeLevel.CHILL
                    } else lvl
                },
                challengeTargetScore = challenge?.targetScore
            )
        }
    }

    fun updateSessionConfig(transform: (GameSessionConfig) -> GameSessionConfig) {
        _sessionConfig.update(transform)
    }

    fun persistCurrentGroup() {
        val players = _sessionConfig.value.players
        if (players.size >= 2) {
            viewModelScope.launch {
                repo.saveLastGroup(players)
            }
        }
    }

    fun completeSession(
        gameType: GameType,
        totalRounds: Int,
        entries: List<ScoreEntryEntity>,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val topScore = entries.maxOfOrNull { it.score } ?: 0
            val mvpTitle = ScoringEngine.pickMvpTitle(gameType, topScore)
            repo.saveSessionResult(gameType, totalRounds, entries, mvpTitle)
            onSaved()
        }
    }

    // Onboarding & Gates
    fun markOnboardingDone() = viewModelScope.launch { repo.prefs.markOnboardingDone() }
    fun markAgeConfirmed() = viewModelScope.launch { repo.prefs.markAgeConfirmed() }
    fun markSpicyConfirmed() = viewModelScope.launch { repo.prefs.markSpicyConfirmed() }

    // Custom Questions
    fun saveCustomItem(item: CustomItemEntity) = viewModelScope.launch { repo.addOrUpdateCustomItem(item) }
    fun toggleCustomItem(id: Long, enabled: Boolean) = viewModelScope.launch { repo.toggleCustomItem(id, enabled) }
    fun deleteCustomItem(id: Long) = viewModelScope.launch { repo.deleteCustomItem(id) }
    suspend fun exportCustomJson(): String = repo.exportCustomItemsJson()
    suspend fun importCustomJson(raw: String): Int = repo.importCustomItemsJson(raw)

    // Scoreboard & Settings
    fun resetScoreboard() = viewModelScope.launch { repo.resetScoreboard() }
    fun resetAllData() = viewModelScope.launch { repo.resetAllLocalData() }

    fun setSound(enabled: Boolean) = viewModelScope.launch { repo.prefs.setSoundEnabled(enabled) }
    fun setVibration(enabled: Boolean) = viewModelScope.launch { repo.prefs.setVibrationEnabled(enabled) }
    fun setTilt(enabled: Boolean) = viewModelScope.launch { repo.prefs.setTiltEnabled(enabled) }
    fun setLanguage(code: String) = viewModelScope.launch { repo.prefs.setLanguageCode(code) }
    fun setAnimations(enabled: Boolean) = viewModelScope.launch { repo.prefs.setAnimationsEnabled(enabled) }
    fun setKeepAwake(enabled: Boolean) = viewModelScope.launch { repo.prefs.setKeepScreenAwake(enabled) }
    fun setDefaultVibe(level: VibeLevel) = viewModelScope.launch { repo.prefs.setDefaultVibeLevel(level) }
    fun setProfanityFilter(enabled: Boolean) = viewModelScope.launch { repo.prefs.setProfanityFilter(enabled) }
    fun setLocalizedContent(enabled: Boolean) = viewModelScope.launch { repo.prefs.setLocalizedContentEnabled(enabled) }

    fun recordReviewPrompted() = viewModelScope.launch {
        repo.prefs.recordReviewPrompted(System.currentTimeMillis())
    }

    fun feedbackSuccess() = feedback.playSuccess(settings.value.soundEnabled, settings.value.vibrationEnabled)
    fun feedbackSkip() = feedback.playSkip(settings.value.soundEnabled, settings.value.vibrationEnabled)
    fun feedbackTick() = feedback.playTick(settings.value.soundEnabled, settings.value.vibrationEnabled)
    fun feedbackFanfare() = feedback.playFanfare(settings.value.soundEnabled, settings.value.vibrationEnabled)
    fun feedbackTap() = feedback.playTap(settings.value.soundEnabled, settings.value.vibrationEnabled)

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PassPlayViewModel(container) as T
        }
    }
}
