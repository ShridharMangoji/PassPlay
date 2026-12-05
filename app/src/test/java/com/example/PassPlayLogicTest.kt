package com.example

import com.example.data.model.ChallengeCode
import com.example.data.model.GameType
import com.example.data.model.PlayerPalette
import com.example.engine.AppOpenAdPolicy
import com.example.engine.ScoringEngine
import com.example.engine.TiltAction
import com.example.engine.TiltStateMachine
import com.example.engine.TodOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PassPlayLogicTest {

    @Test
    fun `truth or dare scoring handles done, skip, chicken out and streaks`() {
        val (s1, st1) = ScoringEngine.applyTruthOrDareOutcome(0, 0, TodOutcome.DONE)
        assertEquals(2, s1)
        assertEquals(1, st1)

        val (s2, st2) = ScoringEngine.applyTruthOrDareOutcome(s1, st1, TodOutcome.DONE)
        assertEquals(4, s2)
        assertEquals(2, st2)

        val (s3, st3) = ScoringEngine.applyTruthOrDareOutcome(s2, st2, TodOutcome.SKIP)
        assertEquals(3, s3)
        assertEquals(0, st3)

        val (s4, st4) = ScoringEngine.applyTruthOrDareOutcome(s3, 1, TodOutcome.CHICKEN_OUT)
        assertEquals(3, s4)
        assertEquals(0, st4)
    }

    @Test
    fun `secret identity scoring awards crew when imposter caught and imposter when escaped`() {
        val players = listOf("Alex", "Riya", "Sam", "Dev")
        val caught = ScoringEngine.scoreSecretIdentityRound(
            playerNames = players,
            imposterNames = setOf("Sam"),
            votesByVoter = mapOf("Alex" to "Sam", "Riya" to "Sam", "Dev" to "Alex", "Sam" to "Alex")
        )
        // Tie (2 vs 2) -> imposter escapes
        assertFalse(caught.imposterCaught)
        assertEquals(3, caught.pointsAwarded["Sam"])
        assertEquals(0, caught.pointsAwarded["Alex"])

        val unanimous = ScoringEngine.scoreSecretIdentityRound(
            playerNames = players,
            imposterNames = setOf("Sam"),
            votesByVoter = mapOf("Alex" to "Sam", "Riya" to "Sam", "Dev" to "Sam", "Sam" to "Riya")
        )
        assertTrue(unanimous.imposterCaught)
        assertEquals("Sam", unanimous.accusedName)
        assertEquals(2, unanimous.pointsAwarded["Alex"])
        assertEquals(0, unanimous.pointsAwarded["Sam"])
    }

    @Test
    fun `would you rather majority prediction bonus awards +1 to accurate predictors`() {
        val bonus = ScoringEngine.scoreWouldYouRatherPredictions(
            votesA = 4,
            votesB = 1,
            predictionsByPlayer = mapOf("Alex" to true, "Riya" to false, "Sam" to true)
        )
        assertEquals(1, bonus["Alex"])
        assertEquals(0, bonus["Riya"])
        assertEquals(1, bonus["Sam"])
    }

    @Test
    fun `tilt state machine enforces calibration, hysteresis reset, and debounce`() {
        val machine = TiltStateMachine(
            triggerDeltaRad = 0.55f,
            neutralResetDeltaRad = 0.24f,
            debounceMillis = 900L
        )
        // Before calibration -> NONE
        assertEquals(TiltAction.NONE, machine.onSample(1.0f, 1000L))

        machine.calibrate(0.0f)
        // Tilt down -> CORRECT
        assertEquals(TiltAction.CORRECT, machine.onSample(0.65f, 1000L))
        // Still tilted down -> NONE (must return to neutral)
        assertEquals(TiltAction.NONE, machine.onSample(0.70f, 2500L))
        // Return to neutral to re-arm
        assertEquals(TiltAction.NONE, machine.onSample(0.05f, 2600L))
        // Tilt up after cooldown -> PASS
        assertEquals(TiltAction.PASS, machine.onSample(-0.62f, 2700L))
        // Return to neutral, try triggering within 900ms debounce -> NONE
        assertEquals(TiltAction.NONE, machine.onSample(0.0f, 2800L))
        assertEquals(TiltAction.NONE, machine.onSample(0.65f, 3000L))
        // After cooldown -> CORRECT
        assertEquals(TiltAction.CORRECT, machine.onSample(0.65f, 3700L))
    }

    @Test
    fun `app open ad policy enforces cooldown, gameplay protection, and remove-ads bypass`() {
        // Never on first launch
        assertFalse(
            AppOpenAdPolicy.canShowAppOpen(
                adsRemoved = false, launchCount = 1, isInGameplay = false,
                isOnboardingOrSplash = false, lastAppOpenTimeMs = 0L,
                adLoadedTimeMs = 1000L, nowMs = 2000L
            )
        )
        // Never during active gameplay
        assertFalse(
            AppOpenAdPolicy.canShowAppOpen(
                adsRemoved = false, launchCount = 3, isInGameplay = true,
                isOnboardingOrSplash = false, lastAppOpenTimeMs = 0L,
                adLoadedTimeMs = 1000L, nowMs = 2000L
            )
        )
        // Never for Remove Ads users
        assertFalse(
            AppOpenAdPolicy.canShowAppOpen(
                adsRemoved = true, launchCount = 3, isInGameplay = false,
                isOnboardingOrSplash = false, lastAppOpenTimeMs = 0L,
                adLoadedTimeMs = 1000L, nowMs = 2000L
            )
        )
        // Enforces 4-hour cooldown
        assertFalse(
            AppOpenAdPolicy.canShowAppOpen(
                adsRemoved = false, launchCount = 3, isInGameplay = false,
                isOnboardingOrSplash = false, lastAppOpenTimeMs = 1000L,
                adLoadedTimeMs = 1000L, nowMs = 2_000_000L
            )
        )
        // Allowed on return launch with fresh ad and cooldown elapsed
        assertTrue(
            AppOpenAdPolicy.canShowAppOpen(
                adsRemoved = false, launchCount = 2, isInGameplay = false,
                isOnboardingOrSplash = false, lastAppOpenTimeMs = 0L,
                adLoadedTimeMs = 1000L, nowMs = 2000L
            )
        )
    }

    @Test
    fun `challenge code generation, parsing and duplicate player suffixing work`() {
        val code = ChallengeCode.generate(GameType.GUESS_WORD, 12)
        assertEquals("PP-GUESS-12", code)

        val parsed = ChallengeCode.parse("pp-guess-12")
        assertNotNull(parsed)
        assertEquals(GameType.GUESS_WORD, parsed?.gameType)
        assertEquals(12, parsed?.targetScore)
        assertNull(ChallengeCode.parse("INVALID"))

        assertEquals("Alex 2", PlayerPalette.makeUniqueName("Alex", listOf("Alex", "Riya")))
        assertEquals("Alex 3", PlayerPalette.makeUniqueName("Alex", listOf("Alex", "Alex 2")))
    }
}
