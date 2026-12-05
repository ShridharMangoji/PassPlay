package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.db.ScoreEntryEntity
import com.example.data.model.GameType
import com.example.data.model.WordCard
import com.example.engine.ScoringEngine
import com.example.engine.TiltAction
import com.example.engine.TiltStateMachine
import com.example.ui.PassPlayViewModel
import com.example.ui.components.AutoSizePartyText
import com.example.ui.components.ConfettiBurst
import com.example.ui.components.NeonButton
import com.example.ui.components.PassPhoneOverlay
import com.example.ui.components.PassPlayBackground
import com.example.ui.components.PauseExitDialog
import com.example.ui.components.TimerRing
import com.example.ui.theme.PassPlayColors
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.sqrt

private enum class GuessPhase { PASS_PHONE, CALIBRATE, PLAYING, TURN_RECAP }

private data class WordTurnResult(val word: String, val correct: Boolean)

@Composable
fun GuessTheWordScreen(
    viewModel: PassPlayViewModel,
    onExitHome: () -> Unit,
    onFinishToScoreboard: () -> Unit
) {
    val config by viewModel.sessionConfig.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity

    val players = config.players
    val totalTurns = if (config.rounds == 0) Int.MAX_VALUE else config.rounds * players.size

    var deck by remember { mutableStateOf<List<WordCard>>(emptyList()) }
    var deckIndex by remember { mutableIntStateOf(0) }
    var currentTurnIndex by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf(GuessPhase.PASS_PHONE) }
    var secondsLeft by remember { mutableIntStateOf(config.guessTimerSeconds) }
    var showPauseDialog by remember { mutableStateOf(false) }
    var confettiCounter by remember { mutableIntStateOf(0) }
    var flashBanner by remember { mutableStateOf<String?>(null) }

    val scores = remember { mutableMapOf<String, Int>().apply { players.forEach { put(it.name, 0) } } }
    val turnLog = remember { mutableStateListOf<WordTurnResult>() }
    val tiltMachine = remember { TiltStateMachine() }
    var latestPitchRad by remember { mutableStateOf(0f) }

    // Keep screen awake & mark gameplay active (no ads!)
    DisposableEffect(settings.keepScreenAwake) {
        viewModel.adsManager.isInGameplay = true
        if (settings.keepScreenAwake) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            viewModel.adsManager.isInGameplay = false
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(config) {
        deck = viewModel.container.content.loadWords(
            selectedPacks = config.selectedPacks,
            language = settings.languageCode,
            includeLocalized = settings.localizedContentEnabled,
            includeCustom = config.includeCustomItems,
            customOnly = config.customOnly,
            profanityFilter = settings.profanityFilterEnabled,
            categoryFilter = config.guessCategory
        ).ifEmpty { listOf(WordCard("Penguin", "Animals"), WordCard("Pizza", "Food"), WordCard("Rainbow", "Nature")) }
    }

    val activePlayer = players.getOrNull(currentTurnIndex % players.size.coerceAtLeast(1))
    val currentRound = (currentTurnIndex / players.size.coerceAtLeast(1)) + 1
    val currentCard = deck.getOrNull(deckIndex % deck.size.coerceAtLeast(1))

    fun recordOutcome(correct: Boolean) {
        val card = currentCard ?: return
        turnLog.add(WordTurnResult(card.word, correct))
        if (correct) {
            activePlayer?.let { p ->
                scores[p.name] = (scores[p.name] ?: 0) + ScoringEngine.GUESS_CORRECT_POINTS
            }
            viewModel.feedbackSuccess()
            confettiCounter++
            flashBanner = "CORRECT! +1"
        } else {
            viewModel.feedbackSkip()
            flashBanner = "PASSED"
        }
        deckIndex++
    }

    // Clear flash feedback quickly
    LaunchedEffect(flashBanner) {
        if (flashBanner != null) {
            delay(480L)
            flashBanner = null
        }
    }

    // Countdown timer
    LaunchedEffect(phase, secondsLeft, showPauseDialog) {
        if (phase == GuessPhase.PLAYING && !showPauseDialog) {
            if (secondsLeft > 0) {
                delay(1000L)
                secondsLeft--
                if (secondsLeft in 1..5) viewModel.feedbackTick()
            } else {
                viewModel.feedbackFanfare()
                phase = GuessPhase.TURN_RECAP
            }
        }
    }

    // Gravity / Accelerometer tilt listener when playing and tilt controls enabled
    DisposableEffect(phase, settings.tiltControlsEnabled, showPauseDialog) {
        if (!settings.tiltControlsEnabled || (phase != GuessPhase.CALIBRATE && phase != GuessPhase.PLAYING) || showPauseDialog) {
            return@DisposableEffect onDispose {}
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val pitch = atan2(z.toDouble(), sqrt((x * x + y * y).toDouble())).toFloat()
                latestPitchRad = pitch
                if (phase == GuessPhase.PLAYING && tiltMachine.isCalibrated) {
                    when (tiltMachine.onSample(pitch, System.currentTimeMillis())) {
                        TiltAction.CORRECT -> recordOutcome(true)
                        TiltAction.PASS -> recordOutcome(false)
                        TiltAction.NONE -> Unit
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensor != null) {
            sensorManager?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    fun finishGame() {
        val entries = players.map { p ->
            val pts = scores[p.name] ?: 0
            ScoreEntryEntity(
                sessionId = 0L,
                playerName = p.name,
                avatarEmoji = p.avatarEmoji,
                colorHex = p.colorHex,
                score = pts,
                correctCount = pts,
                streak = pts,
                gameType = GameType.GUESS_WORD.id
            )
        }
        viewModel.completeSession(GameType.GUESS_WORD, currentRound, entries, onFinishToScoreboard)
    }

    BackHandler { showPauseDialog = true }

    val gradient = PassPlayColors.gameGradientColors(GameType.GUESS_WORD)

    PassPlayBackground(accentColors = gradient, showPartyCrowd = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            when (phase) {
                GuessPhase.PASS_PHONE -> {
                    activePlayer?.let { player ->
                        PassPhoneOverlay(
                            player = player,
                            subtitle = "Round $currentRound · Hold the phone up and let friends give clues!",
                            accentGradient = gradient,
                            onReady = {
                                viewModel.feedbackTap()
                                turnLog.clear()
                                secondsLeft = config.guessTimerSeconds
                                tiltMachine.reset()
                                phase = if (settings.tiltControlsEnabled) GuessPhase.CALIBRATE else GuessPhase.PLAYING
                            }
                        )
                    }
                }

                GuessPhase.CALIBRATE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ScreenRotation,
                            contentDescription = null,
                            tint = PassPlayColors.NeonAmber,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.guess_calibrate),
                            style = MaterialTheme.typography.headlineMedium,
                            color = PassPlayColors.TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.guess_tilt_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = PassPlayColors.TextMuted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(32.dp))
                        NeonButton(
                            text = "Calibrate & Start!",
                            onClick = {
                                viewModel.feedbackSuccess()
                                tiltMachine.calibrate(latestPitchRad)
                                phase = GuessPhase.PLAYING
                            },
                            gradient = gradient,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "guess_calibrate_start_button"
                        )
                    }
                }

                GuessPhase.PLAYING -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top bar: Round + Player + Pause
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Round $currentRound · ${activePlayer?.name ?: ""}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PassPlayColors.TextPrimary
                                )
                                Text(
                                    text = "${turnLog.count { it.correct }} correct this turn",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PassPlayColors.NeonLime
                                )
                            }
                            IconButton(
                                onClick = { showPauseDialog = true },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = PassPlayColors.TextPrimary)
                            }
                        }

                        TimerRing(
                            remainingSeconds = secondsLeft,
                            totalSeconds = config.guessTimerSeconds,
                            accentColor = PassPlayColors.NeonAmber
                        )

                        // Giant Word Card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(vertical = 18.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .background(
                                    when (flashBanner) {
                                        "CORRECT! +1" -> Brush.linearGradient(listOf(Color(0xFF16A34A), PassPlayColors.NeonLime))
                                        "PASSED" -> Brush.linearGradient(listOf(Color(0xFFEA580C), PassPlayColors.NeonAmber))
                                        else -> Brush.linearGradient(gradient)
                                    }
                                )
                                .border(2.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.Black.copy(alpha = 0.28f))
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = currentCard?.category ?: "Classic",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                                Spacer(Modifier.height(22.dp))
                                AutoSizePartyText(
                                    text = flashBanner ?: (currentCard?.word ?: ""),
                                    color = Color.White,
                                    maxFontSize = 44.sp
                                )
                            }
                        }

                        if (settings.tiltControlsEnabled) {
                            Text(
                                text = stringResource(R.string.guess_tilt_hint),
                                style = MaterialTheme.typography.labelMedium,
                                color = PassPlayColors.TextMuted
                            )
                            Spacer(Modifier.height(10.dp))
                        }

                        // Big fallback Correct & Pass buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            NeonButton(
                                text = stringResource(R.string.guess_pass),
                                onClick = { recordOutcome(false) },
                                gradient = listOf(Color(0xFFEA580C), PassPlayColors.NeonAmber),
                                textColor = PassPlayColors.BgDark,
                                icon = Icons.Rounded.ArrowUpward,
                                modifier = Modifier.weight(1f),
                                testTag = "guess_pass_button"
                            )
                            NeonButton(
                                text = stringResource(R.string.guess_correct),
                                onClick = { recordOutcome(true) },
                                gradient = listOf(Color(0xFF16A34A), PassPlayColors.NeonLime),
                                textColor = PassPlayColors.BgDark,
                                icon = Icons.Rounded.Check,
                                modifier = Modifier.weight(1f),
                                testTag = "guess_correct_button"
                            )
                        }
                    }
                }

                GuessPhase.TURN_RECAP -> {
                    val correctCount = turnLog.count { it.correct }
                    val isLastTurn = currentTurnIndex + 1 >= totalTurns
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${activePlayer?.avatarEmoji ?: "🎉"} ${activePlayer?.name ?: ""}'s Turn Over!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PassPlayColors.TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "+$correctCount points · Total: ${scores[activePlayer?.name] ?: 0}",
                            style = MaterialTheme.typography.titleLarge,
                            color = PassPlayColors.NeonLime
                        )
                        Spacer(Modifier.height(16.dp))

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(turnLog) { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(PassPlayColors.SurfaceCard)
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.word,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PassPlayColors.TextPrimary
                                    )
                                    Icon(
                                        imageVector = if (item.correct) Icons.Rounded.Check else Icons.Rounded.Close,
                                        contentDescription = if (item.correct) "Correct" else "Passed",
                                        tint = if (item.correct) PassPlayColors.NeonLime else PassPlayColors.Danger
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (config.rounds == 0) {
                                NeonButton(
                                    text = "Finish",
                                    onClick = { finishGame() },
                                    gradient = listOf(PassPlayColors.SurfaceCardLight, PassPlayColors.SurfaceCard),
                                    modifier = Modifier.weight(0.45f)
                                )
                            }
                            NeonButton(
                                text = if (isLastTurn) "See Scoreboard 🏆" else "Next Player →",
                                onClick = {
                                    viewModel.feedbackTap()
                                    if (isLastTurn) {
                                        finishGame()
                                    } else {
                                        currentTurnIndex++
                                        phase = GuessPhase.PASS_PHONE
                                    }
                                },
                                gradient = gradient,
                                modifier = Modifier.weight(1f),
                                testTag = "guess_next_turn_button"
                            )
                        }
                    }
                }
            }

            ConfettiBurst(triggerKey = confettiCounter)
        }
    }

    if (showPauseDialog) {
        PauseExitDialog(
            onDismiss = { showPauseDialog = false },
            onExit = {
                showPauseDialog = false
                onExitHome()
            }
        )
    }
}
