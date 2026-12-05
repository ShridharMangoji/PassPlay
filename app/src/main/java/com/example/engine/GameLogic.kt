package com.example.engine

import com.example.data.model.GameType
import kotlin.math.abs

enum class TiltAction {
    NONE,
    CORRECT,
    PASS
}

/**
 * Pure Kotlin tilt state machine for Guess the Word (forehead mode).
 * Uses calibration baseline, trigger threshold, neutral hysteresis reset band, and debounce cooldown.
 */
class TiltStateMachine(
    private val triggerDeltaRad: Float = 0.55f,
    private val neutralResetDeltaRad: Float = 0.24f,
    private val debounceMillis: Long = 900L
) {
    private var baselinePitchRad: Float? = null
    private var armed: Boolean = true
    private var lastTriggerTimeMs: Long = 0L

    val isCalibrated: Boolean get() = baselinePitchRad != null

    fun calibrate(currentPitchRad: Float) {
        baselinePitchRad = currentPitchRad
        armed = true
        lastTriggerTimeMs = 0L
    }

    fun reset() {
        baselinePitchRad = null
        armed = true
        lastTriggerTimeMs = 0L
    }

    /**
     * Feed pitch in radians (e.g., atan2(z, sqrt(x^2 + y^2)) when held upright on forehead).
     * Positive delta = tilted forward/down -> CORRECT.
     * Negative delta = tilted backward/up -> PASS.
     */
    fun onSample(pitchRad: Float, nowMillis: Long): TiltAction {
        val baseline = baselinePitchRad ?: return TiltAction.NONE
        val delta = pitchRad - baseline

        if (!armed) {
            if (abs(delta) <= neutralResetDeltaRad) {
                armed = true
            }
            return TiltAction.NONE
        }

        if (nowMillis - lastTriggerTimeMs < debounceMillis) {
            return TiltAction.NONE
        }

        return when {
            delta >= triggerDeltaRad -> {
                armed = false
                lastTriggerTimeMs = nowMillis
                TiltAction.CORRECT
            }
            delta <= -triggerDeltaRad -> {
                armed = false
                lastTriggerTimeMs = nowMillis
                TiltAction.PASS
            }
            else -> TiltAction.NONE
        }
    }
}

object ScoringEngine {
    const val TOD_DONE_POINTS = 2
    const val TOD_SKIP_POINTS = -1
    const val TOD_CHICKEN_POINTS = 0

    const val GUESS_CORRECT_POINTS = 1
    const val WKWB_CORRECT_GUESS_POINTS = 1
    const val SECRET_CREW_WIN_POINTS = 2
    const val SECRET_IMPOSTER_WIN_POINTS = 3
    const val WYR_MAJORITY_PREDICT_POINTS = 1

    fun applyTruthOrDareOutcome(
        currentScore: Int,
        currentStreak: Int,
        outcome: TodOutcome
    ): Pair<Int, Int> {
        return when (outcome) {
            TodOutcome.DONE -> (currentScore + TOD_DONE_POINTS) to (currentStreak + 1)
            TodOutcome.SKIP -> (currentScore + TOD_SKIP_POINTS) to 0
            TodOutcome.CHICKEN_OUT -> (currentScore + TOD_CHICKEN_POINTS) to 0
        }
    }

    fun scoreSecretIdentityRound(
        playerNames: List<String>,
        imposterNames: Set<String>,
        votesByVoter: Map<String, String>
    ): SecretIdentityResolution {
        val voteCounts = mutableMapOf<String, Int>()
        votesByVoter.values.forEach { suspect ->
            voteCounts[suspect] = (voteCounts[suspect] ?: 0) + 1
        }
        val topCount = voteCounts.values.maxOrNull() ?: 0
        val topVoted = voteCounts.filterValues { it == topCount }.keys
        val accused = if (topVoted.size == 1 && topCount > 0) topVoted.first() else null
        val imposterCaught = accused != null && accused in imposterNames

        val pointsAwarded = playerNames.associateWith { name ->
            if (imposterCaught) {
                if (name in imposterNames) 0 else SECRET_CREW_WIN_POINTS
            } else {
                if (name in imposterNames) SECRET_IMPOSTER_WIN_POINTS else 0
            }
        }
        return SecretIdentityResolution(
            accusedName = accused,
            imposterCaught = imposterCaught,
            voteCounts = voteCounts,
            pointsAwarded = pointsAwarded
        )
    }

    fun scoreWouldYouRatherPredictions(
        votesA: Int,
        votesB: Int,
        predictionsByPlayer: Map<String, Boolean> // true = predicted A, false = predicted B
    ): Map<String, Int> {
        if (votesA == votesB) return predictionsByPlayer.keys.associateWith { 0 }
        val majorityIsA = votesA > votesB
        return predictionsByPlayer.mapValues { (_, predictedA) ->
            if (predictedA == majorityIsA) WYR_MAJORITY_PREDICT_POINTS else 0
        }
    }

    fun pickMvpTitle(gameType: GameType, topScore: Int): String {
        return when (gameType) {
            GameType.GUESS_WORD -> if (topScore >= 10) "Word Wizard" else "Clue Master"
            GameType.TRUTH_OR_DARE -> if (topScore >= 6) "Master of Chaos" else "Bold Spirit"
            GameType.WHO_KNOWS_BEST -> "Mind Reader"
            GameType.SECRET_IDENTITY -> "Master Detective"
            GameType.WOULD_YOU_RATHER -> "Oracle of the Crowd"
            GameType.CUSTOM_QUESTIONS -> "Party Legend"
        }
    }
}

enum class TodOutcome { DONE, SKIP, CHICKEN_OUT }

data class SecretIdentityResolution(
    val accusedName: String?,
    val imposterCaught: Boolean,
    val voteCounts: Map<String, Int>,
    val pointsAwarded: Map<String, Int>
)

object AppOpenAdPolicy {
    const val APP_OPEN_COOLDOWN_MS = 4L * 60L * 60L * 1000L // 4 hours

    fun canShowAppOpen(
        adsRemoved: Boolean,
        launchCount: Int,
        isInGameplay: Boolean,
        isOnboardingOrSplash: Boolean,
        lastAppOpenTimeMs: Long,
        adLoadedTimeMs: Long,
        nowMs: Long
    ): Boolean {
        if (adsRemoved) return false
        if (launchCount <= 1) return false
        if (isInGameplay || isOnboardingOrSplash) return false
        if (adLoadedTimeMs <= 0L || (nowMs - adLoadedTimeMs) >= APP_OPEN_COOLDOWN_MS) return false
        if (lastAppOpenTimeMs > 0L && (nowMs - lastAppOpenTimeMs) < APP_OPEN_COOLDOWN_MS) return false
        return true
    }
}
