package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.data.model.TruthOrDarePrompt
import com.example.engine.ScoringEngine
import com.example.engine.TodOutcome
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
import kotlinx.coroutines.launch
import kotlin.random.Random

private enum class TodPhase { SPIN, PASS_PHONE, CHOOSE_TYPE, PROMPT_CARD }

@Composable
fun TruthOrDareScreen(
    viewModel: PassPlayViewModel,
    onExitHome: () -> Unit,
    onFinishToScoreboard: () -> Unit
) {
    val config by viewModel.sessionConfig.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activity = LocalContext.current as? Activity
    val scope = rememberCoroutineScope()

    val players = config.players
    val totalTurns = if (config.rounds == 0) Int.MAX_VALUE else config.rounds * players.size

    var truths by remember { mutableStateOf<List<TruthOrDarePrompt>>(emptyList()) }
    var dares by remember { mutableStateOf<List<TruthOrDarePrompt>>(emptyList()) }
    var truthIdx by remember { mutableIntStateOf(0) }
    var dareIdx by remember { mutableIntStateOf(0) }

    var phase by remember { mutableStateOf(TodPhase.SPIN) }
    var spinMode by remember { mutableStateOf(true) }
    var turnCount by remember { mutableIntStateOf(0) }
    var activePlayerIndex by remember { mutableIntStateOf(0) }
    var wheelRotation by remember { mutableFloatStateOf(0f) }
    var isSpinning by remember { mutableStateOf(false) }

    var currentPrompt by remember { mutableStateOf<TruthOrDarePrompt?>(null) }
    var cardFlipped by remember { mutableStateOf(false) }
    var dareTimerSec by remember { mutableIntStateOf(0) }
    var dareTimerRunning by remember { mutableStateOf(false) }
    var showPauseDialog by remember { mutableStateOf(false) }
    var confettiTrigger by remember { mutableIntStateOf(0) }

    val scores = remember { mutableMapOf<String, Int>().apply { players.forEach { put(it.name, 0) } } }
    val streaks = remember { mutableMapOf<String, Int>().apply { players.forEach { put(it.name, 0) } } }
    val bestStreaks = remember { mutableMapOf<String, Int>().apply { players.forEach { put(it.name, 0) } } }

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
        val (t, d) = viewModel.container.content.loadTruthsAndDares(
            selectedPacks = config.selectedPacks,
            vibeLevel = config.vibeLevel,
            language = settings.languageCode,
            includeLocalized = settings.localizedContentEnabled,
            includeCustom = config.includeCustomItems,
            customOnly = config.customOnly,
            profanityFilter = settings.profanityFilterEnabled
        )
        truths = t.ifEmpty { listOf(TruthOrDarePrompt("What is your funniest memory?", false)) }
        dares = d.ifEmpty { listOf(TruthOrDarePrompt("Do a 15-second victory dance!", true, timerSeconds = 15)) }
    }

    LaunchedEffect(dareTimerRunning, dareTimerSec) {
        if (dareTimerRunning && dareTimerSec > 0) {
            delay(1000L)
            dareTimerSec--
            if (dareTimerSec in 1..3) viewModel.feedbackTick()
            if (dareTimerSec == 0) {
                dareTimerRunning = false
                viewModel.feedbackFanfare()
            }
        }
    }

    val animatedWheel by animateFloatAsState(
        targetValue = wheelRotation,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "tod_wheel"
    )

    val cardFlipRotation by animateFloatAsState(
        targetValue = if (cardFlipped) 0f else 90f,
        animationSpec = tween(durationMillis = 360),
        label = "tod_card_flip"
    )

    val activePlayer = players.getOrNull(activePlayerIndex % players.size.coerceAtLeast(1))
    val currentRound = (turnCount / players.size.coerceAtLeast(1)) + 1

    fun finishGame() {
        val entries = players.map { p ->
            ScoreEntryEntity(
                sessionId = 0L,
                playerName = p.name,
                avatarEmoji = p.avatarEmoji,
                colorHex = p.colorHex,
                score = scores[p.name] ?: 0,
                correctCount = 0,
                streak = bestStreaks[p.name] ?: 0,
                gameType = GameType.TRUTH_OR_DARE.id
            )
        }
        viewModel.completeSession(GameType.TRUTH_OR_DARE, currentRound, entries, onFinishToScoreboard)
    }

    fun pickPrompt(isDare: Boolean) {
        viewModel.feedbackTap()
        val chosen = if (isDare) {
            val item = dares[dareIdx % dares.size]
            dareIdx++
            item
        } else {
            val item = truths[truthIdx % truths.size]
            truthIdx++
            item
        }
        currentPrompt = chosen
        dareTimerSec = chosen.timerSeconds
        dareTimerRunning = false
        cardFlipped = false
        phase = TodPhase.PROMPT_CARD
        scope.launch {
            delay(40L)
            cardFlipped = true
        }
    }

    fun resolveOutcome(outcome: TodOutcome) {
        val player = activePlayer ?: return
        val (newScore, newStreak) = ScoringEngine.applyTruthOrDareOutcome(
            currentScore = scores[player.name] ?: 0,
            currentStreak = streaks[player.name] ?: 0,
            outcome = outcome
        )
        scores[player.name] = newScore
        streaks[player.name] = newStreak
        bestStreaks[player.name] = maxOf(bestStreaks[player.name] ?: 0, newStreak)

        if (outcome == TodOutcome.DONE) {
            viewModel.feedbackSuccess()
            confettiTrigger++
        } else {
            viewModel.feedbackSkip()
        }

        turnCount++
        if (turnCount >= totalTurns) {
            finishGame()
        } else {
            if (!spinMode) {
                activePlayerIndex = turnCount % players.size
                phase = TodPhase.PASS_PHONE
            } else {
                phase = TodPhase.SPIN
            }
        }
    }

    BackHandler { showPauseDialog = true }

    val gradient = PassPlayColors.gameGradientColors(GameType.TRUTH_OR_DARE)

    PassPlayBackground(accentColors = gradient, showPartyCrowd = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            when (phase) {
                TodPhase.SPIN -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Round $currentRound",
                                style = MaterialTheme.typography.titleLarge,
                                color = PassPlayColors.TextPrimary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { spinMode = !spinMode }) {
                                    Text(
                                        text = if (spinMode) "Mode: Spin" else "Mode: In Order",
                                        color = PassPlayColors.NeonAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(onClick = { showPauseDialog = true }) {
                                    Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = PassPlayColors.TextPrimary)
                                }
                            }
                        }

                        // Spinning neon bottle wheel
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(260.dp)) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sliceAngle = 360f / players.size.coerceAtLeast(1)
                                players.forEachIndexed { idx, p ->
                                    drawArc(
                                        color = Color(p.colorHex).copy(alpha = 0.72f),
                                        startAngle = idx * sliceAngle - 90f,
                                        sweepAngle = sliceAngle - 2f,
                                        useCenter = true
                                    )
                                }
                                drawCircle(color = PassPlayColors.BgDark, radius = size.minDimension * 0.18f)
                            }
                            // Spinning pointer arrow
                            Box(
                                modifier = Modifier
                                    .size(160.dp)
                                    .rotate(animatedWheel),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 16.dp, height = 74.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(PassPlayColors.NeonAmber)
                                        .border(2.dp, Color.White, RoundedCornerShape(10.dp))
                                )
                            }
                            Text(text = "🍾", fontSize = 36.sp, modifier = Modifier.rotate(animatedWheel))
                        }

                        Text(
                            text = if (isSpinning) "Spinning…" else "Who's next in the hot seat?",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PassPlayColors.TextPrimary,
                            textAlign = TextAlign.Center
                        )

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NeonButton(
                                text = stringResource(R.string.tod_spin),
                                onClick = {
                                    if (!isSpinning) {
                                        viewModel.feedbackTap()
                                        isSpinning = true
                                        val picked = Random.nextInt(players.size)
                                        val slice = 360f / players.size.coerceAtLeast(1)
                                        wheelRotation += 1080f + picked * slice + slice / 2f
                                        scope.launch {
                                            delay(1250L)
                                            activePlayerIndex = picked
                                            isSpinning = false
                                            viewModel.feedbackSuccess()
                                            phase = TodPhase.PASS_PHONE
                                        }
                                    }
                                },
                                gradient = gradient,
                                enabled = !isSpinning,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "tod_spin_button"
                            )
                            if (config.rounds == 0 && turnCount > 0) {
                                TextButton(
                                    onClick = { finishGame() },
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Text("Finish & View Scoreboard", color = PassPlayColors.NeonCyan)
                                }
                            }
                        }
                    }
                }

                TodPhase.PASS_PHONE -> {
                    activePlayer?.let { player ->
                        PassPhoneOverlay(
                            player = player,
                            subtitle = "Score: ${scores[player.name] ?: 0} · Streak: 🔥 ${streaks[player.name] ?: 0}",
                            accentGradient = gradient,
                            onReady = {
                                viewModel.feedbackTap()
                                phase = TodPhase.CHOOSE_TYPE
                            }
                        )
                    }
                }

                TodPhase.CHOOSE_TYPE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${activePlayer?.avatarEmoji ?: ""} ${activePlayer?.name ?: ""}'s Turn",
                                style = MaterialTheme.typography.headlineMedium,
                                color = PassPlayColors.TextPrimary
                            )
                            IconButton(onClick = { showPauseDialog = true }) {
                                Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = PassPlayColors.TextPrimary)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(vertical = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(260.dp)
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFF2563EB), PassPlayColors.NeonCyan)))
                                    .border(2.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(26.dp))
                                    .clickable { pickPrompt(isDare = false) }
                                    .testTag("tod_choose_truth"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Rounded.QuestionAnswer, contentDescription = null, tint = Color.White, modifier = Modifier.size(48.dp))
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = stringResource(R.string.tod_truth),
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = Color.White
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(260.dp)
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(Brush.linearGradient(gradient))
                                    .border(2.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(26.dp))
                                    .clickable { pickPrompt(isDare = true) }
                                    .testTag("tod_choose_dare"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color.White, modifier = Modifier.size(48.dp))
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = stringResource(R.string.tod_dare),
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        NeonButton(
                            text = stringResource(R.string.tod_random),
                            onClick = { pickPrompt(isDare = Random.nextBoolean()) },
                            gradient = listOf(PassPlayColors.NeonViolet, PassPlayColors.NeonPink),
                            icon = Icons.Rounded.Casino,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "tod_choose_random"
                        )
                    }
                }

                TodPhase.PROMPT_CARD -> {
                    val prompt = currentPrompt
                    val cardColors = if (prompt?.isDare == true) gradient else listOf(Color(0xFF2563EB), PassPlayColors.NeonCyan)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${activePlayer?.avatarEmoji ?: ""} ${activePlayer?.name ?: ""}",
                                style = MaterialTheme.typography.titleLarge,
                                color = PassPlayColors.TextPrimary
                            )
                            IconButton(onClick = { showPauseDialog = true }) {
                                Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = PassPlayColors.TextPrimary)
                            }
                        }

                        // 3D Flipping Prompt Card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(vertical = 18.dp)
                                .graphicsLayer {
                                    rotationY = cardFlipRotation
                                    cameraDistance = 12f * density
                                }
                                .clip(RoundedCornerShape(28.dp))
                                .background(Brush.linearGradient(cardColors))
                                .border(2.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.Black.copy(alpha = 0.3f))
                                        .padding(horizontal = 18.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (prompt?.isDare == true) stringResource(R.string.tod_dare) else stringResource(R.string.tod_truth),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Spacer(Modifier.height(22.dp))
                                AutoSizePartyText(
                                    text = prompt?.text ?: "",
                                    color = Color.White,
                                    maxFontSize = 32.sp,
                                    minFontSize = 20.sp
                                )
                                if (prompt?.isDare == true && prompt.timerSeconds > 0) {
                                    Spacer(Modifier.height(22.dp))
                                    if (dareTimerRunning || dareTimerSec < prompt.timerSeconds) {
                                        TimerRing(
                                            remainingSeconds = dareTimerSec,
                                            totalSeconds = prompt.timerSeconds,
                                            size = 76.dp,
                                            accentColor = Color.White
                                        )
                                    } else {
                                        TextButton(
                                            onClick = { dareTimerRunning = true },
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(Color.Black.copy(alpha = 0.25f))
                                        ) {
                                            Text("⏱ Start ${prompt.timerSeconds}s Timer", color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            NeonButton(
                                text = stringResource(R.string.tod_done),
                                onClick = { resolveOutcome(TodOutcome.DONE) },
                                gradient = listOf(Color(0xFF16A34A), PassPlayColors.NeonLime),
                                textColor = PassPlayColors.BgDark,
                                icon = Icons.Rounded.Check,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "tod_done_button"
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                NeonButton(
                                    text = stringResource(R.string.tod_skip),
                                    onClick = { resolveOutcome(TodOutcome.SKIP) },
                                    gradient = listOf(Color(0xFFE11D48), PassPlayColors.Danger),
                                    icon = Icons.Rounded.Close,
                                    modifier = Modifier.weight(1f),
                                    testTag = "tod_skip_button"
                                )
                                NeonButton(
                                    text = stringResource(R.string.tod_chicken),
                                    onClick = { resolveOutcome(TodOutcome.CHICKEN_OUT) },
                                    gradient = listOf(PassPlayColors.SurfaceCardLight, PassPlayColors.SurfaceCard),
                                    modifier = Modifier.weight(1f),
                                    testTag = "tod_chicken_button"
                                )
                            }
                        }
                    }
                }
            }

            ConfettiBurst(triggerKey = confettiTrigger)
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
