package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.data.model.WkwbQuestion
import com.example.data.model.WkwbQuestionKind
import com.example.engine.ScoringEngine
import com.example.ui.PassPlayViewModel
import com.example.ui.components.ConfettiBurst
import com.example.ui.components.HoldToRevealCard
import com.example.ui.components.NeonButton
import com.example.ui.components.PassPhoneOverlay
import com.example.ui.components.PassPlayBackground
import com.example.ui.components.PauseExitDialog
import com.example.ui.theme.PassPlayColors
import kotlin.math.roundToInt

private enum class WkwbPhase { PASS_TO_STAR, STAR_ANSWER, PASS_TO_GUESSER, GUESSER_PICK, REVEAL }

@Composable
fun WhoKnowsBestScreen(
    viewModel: PassPlayViewModel,
    onExitHome: () -> Unit,
    onFinishToScoreboard: () -> Unit
) {
    val config by viewModel.sessionConfig.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activity = LocalContext.current as? Activity

    val players = config.players
    val totalRounds = if (config.rounds == 0) Int.MAX_VALUE else config.rounds

    var questions by remember { mutableStateOf<List<WkwbQuestion>>(emptyList()) }
    var roundIndex by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf(WkwbPhase.PASS_TO_STAR) }
    var guesserPos by remember { mutableIntStateOf(0) }
    var starAnswer by remember { mutableStateOf("") }
    var sliderDraft by remember { mutableFloatStateOf(5f) }
    var showPauseDialog by remember { mutableStateOf(false) }
    var confettiKey by remember { mutableIntStateOf(0) }

    val guesses = remember { mutableStateMapOf<String, String>() }
    val scores = remember { mutableMapOf<String, Int>().apply { players.forEach { put(it.name, 0) } } }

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
        questions = viewModel.container.content.loadWkwbQuestions(
            selectedPacks = config.selectedPacks,
            includeCustom = config.includeCustomItems,
            customOnly = config.customOnly,
            profanityFilter = settings.profanityFilterEnabled
        ).ifEmpty {
            listOf(
                WkwbQuestion(
                    prompt = "What is {STAR}'s favorite Sunday activity?",
                    kind = WkwbQuestionKind.CHOICE,
                    options = listOf("Sleep all day", "Movie marathon", "Food trip", "Outdoor walk")
                )
            )
        }
    }

    val starIndex = roundIndex % players.size.coerceAtLeast(1)
    val starPlayer = players.getOrNull(starIndex)
    val guessers = remember(players, starIndex) { players.filterIndexed { i, _ -> i != starIndex } }
    val currentGuesser = guessers.getOrNull(guesserPos)
    val question = questions.getOrNull(roundIndex % questions.size.coerceAtLeast(1))
    val formattedPrompt = question?.prompt?.replace("{STAR}", starPlayer?.name ?: "the Star") ?: ""

    fun finishGame() {
        val entries = players.map { p ->
            ScoreEntryEntity(
                sessionId = 0L,
                playerName = p.name,
                avatarEmoji = p.avatarEmoji,
                colorHex = p.colorHex,
                score = scores[p.name] ?: 0,
                correctCount = scores[p.name] ?: 0,
                streak = 0,
                gameType = GameType.WHO_KNOWS_BEST.id
            )
        }
        viewModel.completeSession(GameType.WHO_KNOWS_BEST, roundIndex + 1, entries, onFinishToScoreboard)
    }

    fun submitGuess(answer: String) {
        val guesser = currentGuesser ?: return
        viewModel.feedbackTap()
        guesses[guesser.name] = answer
        if (guesserPos + 1 < guessers.size) {
            guesserPos++
            phase = WkwbPhase.PASS_TO_GUESSER
        } else {
            // Score everyone
            var matchCount = 0
            guessers.forEach { g ->
                if (guesses[g.name] == starAnswer) {
                    scores[g.name] = (scores[g.name] ?: 0) + ScoringEngine.WKWB_CORRECT_GUESS_POINTS
                    matchCount++
                }
            }
            if (starPlayer != null && matchCount > 0) {
                scores[starPlayer.name] = (scores[starPlayer.name] ?: 0) + matchCount
                confettiKey++
                viewModel.feedbackFanfare()
            }
            phase = WkwbPhase.REVEAL
        }
    }

    BackHandler { showPauseDialog = true }

    val gradient = PassPlayColors.gameGradientColors(GameType.WHO_KNOWS_BEST)

    PassPlayBackground(accentColors = gradient, showPartyCrowd = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            when (phase) {
                WkwbPhase.PASS_TO_STAR -> {
                    starPlayer?.let { star ->
                        PassPhoneOverlay(
                            player = star,
                            subtitle = "You are the Star! Answer a secret question about yourself.",
                            accentGradient = gradient,
                            onReady = {
                                viewModel.feedbackTap()
                                starAnswer = ""
                                guesses.clear()
                                guesserPos = 0
                                sliderDraft = ((question?.sliderMin ?: 1) + (question?.sliderMax ?: 10)) / 2f
                                phase = WkwbPhase.STAR_ANSWER
                            }
                        )
                    }
                }

                WkwbPhase.STAR_ANSWER -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        WkwbTopBar(
                            starName = starPlayer?.name ?: "",
                            stepLabel = "Round ${roundIndex + 1} · Secret Answer",
                            onPause = { showPauseDialog = true }
                        )

                        HoldToRevealCard(
                            hiddenPrompt = "Hold to view your question",
                            warningText = "Only ${starPlayer?.name ?: "the Star"} should look!",
                            accentGradient = gradient
                        ) {
                            Text(
                                text = formattedPrompt,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (question != null) {
                            WkwbAnswerInput(
                                question = question,
                                sliderValue = sliderDraft,
                                onSliderChange = { sliderDraft = it },
                                gradient = gradient,
                                onPick = { picked ->
                                    viewModel.feedbackSuccess()
                                    starAnswer = picked
                                    guesserPos = 0
                                    sliderDraft = ((question.sliderMin + question.sliderMax) / 2f)
                                    phase = WkwbPhase.PASS_TO_GUESSER
                                }
                            )
                        }
                    }
                }

                WkwbPhase.PASS_TO_GUESSER -> {
                    currentGuesser?.let { guesser ->
                        PassPhoneOverlay(
                            player = guesser,
                            subtitle = stringResource(R.string.wkwb_guess_prompt, starPlayer?.name ?: ""),
                            accentGradient = gradient,
                            onReady = {
                                viewModel.feedbackTap()
                                sliderDraft = ((question?.sliderMin ?: 1) + (question?.sliderMax ?: 10)) / 2f
                                phase = WkwbPhase.GUESSER_PICK
                            }
                        )
                    }
                }

                WkwbPhase.GUESSER_PICK -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        WkwbTopBar(
                            starName = starPlayer?.name ?: "",
                            stepLabel = "${currentGuesser?.name ?: ""}'s Guess (${guesserPos + 1}/${guessers.size})",
                            onPause = { showPauseDialog = true }
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(PassPlayColors.SurfaceCard)
                                .border(1.5.dp, gradient.first().copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                                .padding(22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = formattedPrompt,
                                style = MaterialTheme.typography.headlineMedium,
                                color = PassPlayColors.TextPrimary,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (question != null) {
                            WkwbAnswerInput(
                                question = question,
                                sliderValue = sliderDraft,
                                onSliderChange = { sliderDraft = it },
                                gradient = gradient,
                                onPick = { submitGuess(it) }
                            )
                        }
                    }
                }

                WkwbPhase.REVEAL -> {
                    val isLastRound = roundIndex + 1 >= totalRounds
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${starPlayer?.avatarEmoji ?: "⭐"} ${starPlayer?.name}'s Answer",
                            style = MaterialTheme.typography.titleLarge,
                            color = PassPlayColors.NeonCyan
                        )
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(Brush.linearGradient(gradient))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = starAnswer,
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(Modifier.height(16.dp))

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(guessers) { g ->
                                val picked = guesses[g.name] ?: "-"
                                val right = picked == starAnswer
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(PassPlayColors.SurfaceCard)
                                        .border(
                                            1.dp,
                                            if (right) PassPlayColors.NeonLime else PassPlayColors.OutlineGlow,
                                            RoundedCornerShape(16.dp)
                                        )
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${g.avatarEmoji} ${g.name}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PassPlayColors.TextPrimary
                                        )
                                        Text(
                                            text = "Guessed: $picked",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = PassPlayColors.TextMuted
                                        )
                                    }
                                    if (right) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Correct", tint = PassPlayColors.NeonLime)
                                            Text(" +1", color = PassPlayColors.NeonLime, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                                text = if (isLastRound) "See Scoreboard 🏆" else "Next Star →",
                                onClick = {
                                    viewModel.feedbackTap()
                                    if (isLastRound) finishGame()
                                    else {
                                        roundIndex++
                                        phase = WkwbPhase.PASS_TO_STAR
                                    }
                                },
                                gradient = gradient,
                                modifier = Modifier.weight(1f),
                                testTag = "wkwb_next_round_button"
                            )
                        }
                    }
                }
            }

            ConfettiBurst(triggerKey = confettiKey)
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

@Composable
private fun WkwbTopBar(
    starName: String,
    stepLabel: String,
    onPause: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = PassPlayColors.NeonAmber, modifier = Modifier.size(20.dp))
                Text(
                    text = " " + stringResource(R.string.wkwb_star, starName),
                    style = MaterialTheme.typography.titleMedium,
                    color = PassPlayColors.NeonAmber
                )
            }
            Text(text = stepLabel, style = MaterialTheme.typography.bodyMedium, color = PassPlayColors.TextMuted)
        }
        IconButton(onClick = onPause) {
            Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = PassPlayColors.TextPrimary)
        }
    }
}

@Composable
private fun WkwbAnswerInput(
    question: WkwbQuestion,
    sliderValue: Float,
    onSliderChange: (Float) -> Unit,
    gradient: List<Color>,
    onPick: (String) -> Unit
) {
    if (question.kind == WkwbQuestionKind.SLIDER) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(PassPlayColors.SurfaceCard)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "${sliderValue.roundToInt()}",
                style = MaterialTheme.typography.displayLarge,
                color = PassPlayColors.NeonCyan
            )
            Slider(
                value = sliderValue,
                onValueChange = onSliderChange,
                valueRange = question.sliderMin.toFloat()..question.sliderMax.toFloat(),
                steps = (question.sliderMax - question.sliderMin - 1).coerceAtLeast(0),
                colors = SliderDefaults.colors(
                    thumbColor = PassPlayColors.NeonCyan,
                    activeTrackColor = PassPlayColors.NeonViolet
                )
            )
            Spacer(Modifier.height(12.dp))
            NeonButton(
                text = "Lock Answer (${sliderValue.roundToInt()})",
                onClick = { onPick(sliderValue.roundToInt().toString()) },
                gradient = gradient,
                modifier = Modifier.fillMaxWidth(),
                testTag = "wkwb_lock_slider_button"
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            question.options.forEachIndexed { idx, opt ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(PassPlayColors.SurfaceCardLight)
                        .border(1.5.dp, gradient.first().copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                        .clickable { onPick(opt) }
                        .testTag("wkwb_option_$idx")
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = opt,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                        color = PassPlayColors.TextPrimary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
