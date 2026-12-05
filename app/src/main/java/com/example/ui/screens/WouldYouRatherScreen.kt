package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.data.model.WyrDilemma
import com.example.engine.ScoringEngine
import com.example.ui.PassPlayViewModel
import com.example.ui.components.AutoSizePartyText
import com.example.ui.components.ConfettiBurst
import com.example.ui.components.NeonButton
import com.example.ui.components.PassPhoneOverlay
import com.example.ui.components.PassPlayBackground
import com.example.ui.components.PauseExitDialog
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.PassPlayColors

private enum class WyrPhase { PASS_TO_VOTER, VOTE_PRIVATE, GROUP_QUICK, REVEAL_SPLIT }

@Composable
fun WouldYouRatherScreen(
    viewModel: PassPlayViewModel,
    onExitHome: () -> Unit,
    onFinishToScoreboard: () -> Unit
) {
    val config by viewModel.sessionConfig.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activity = LocalContext.current as? Activity

    val players = config.players
    val totalRounds = if (config.rounds == 0) Int.MAX_VALUE else config.rounds

    var dilemmas by remember { mutableStateOf<List<WyrDilemma>>(emptyList()) }
    var roundIndex by remember { mutableIntStateOf(0) }
    var voterIndex by remember { mutableIntStateOf(0) }
    var phase by remember {
        mutableStateOf(if (config.wyrGroupQuickMode) WyrPhase.GROUP_QUICK else WyrPhase.PASS_TO_VOTER)
    }
    var predictMajorityA by remember { mutableStateOf<Boolean?>(null) }
    var quickVotesA by remember { mutableIntStateOf(0) }
    var quickVotesB by remember { mutableIntStateOf(0) }
    var showPauseDialog by remember { mutableStateOf(false) }
    var confettiKey by remember { mutableIntStateOf(0) }

    val privateVotes = remember { mutableStateMapOf<String, Boolean>() } // true = A, false = B
    val predictions = remember { mutableStateMapOf<String, Boolean>() }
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
        dilemmas = viewModel.container.content.loadWyrDilemmas(
            selectedPacks = config.selectedPacks,
            includeCustom = config.includeCustomItems,
            customOnly = config.customOnly,
            profanityFilter = settings.profanityFilterEnabled
        ).ifEmpty {
            listOf(WyrDilemma("Fly like a bird anywhere", "Breathe underwater in every ocean", "Powers"))
        }
    }

    val dilemma = dilemmas.getOrNull(roundIndex % dilemmas.size.coerceAtLeast(1))
    val currentVoter = players.getOrNull(voterIndex % players.size.coerceAtLeast(1))
    val gradient = PassPlayColors.gameGradientColors(GameType.WOULD_YOU_RATHER)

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
                gameType = GameType.WOULD_YOU_RATHER.id
            )
        }
        viewModel.completeSession(GameType.WOULD_YOU_RATHER, roundIndex + 1, entries, onFinishToScoreboard)
    }

    fun submitPrivateVote(choseA: Boolean) {
        val voter = currentVoter ?: return
        viewModel.feedbackTap()
        privateVotes[voter.name] = choseA
        predictMajorityA?.let { predictions[voter.name] = it }
        predictMajorityA = null

        if (voterIndex + 1 < players.size) {
            voterIndex++
            phase = WyrPhase.PASS_TO_VOTER
        } else {
            val countA = privateVotes.values.count { it }
            val countB = privateVotes.values.count { !it }
            val bonusMap = ScoringEngine.scoreWouldYouRatherPredictions(countA, countB, predictions.toMap())
            bonusMap.forEach { (name, pts) ->
                scores[name] = (scores[name] ?: 0) + pts
            }
            confettiKey++
            viewModel.feedbackFanfare()
            phase = WyrPhase.REVEAL_SPLIT
        }
    }

    BackHandler { showPauseDialog = true }

    PassPlayBackground(accentColors = gradient, showPartyCrowd = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            when (phase) {
                WyrPhase.PASS_TO_VOTER -> {
                    currentVoter?.let { voter ->
                        PassPhoneOverlay(
                            player = voter,
                            subtitle = "Round ${roundIndex + 1} · Pick your side privately!",
                            accentGradient = gradient,
                            onReady = {
                                viewModel.feedbackTap()
                                predictMajorityA = null
                                phase = WyrPhase.VOTE_PRIVATE
                            }
                        )
                    }
                }

                WyrPhase.VOTE_PRIVATE, WyrPhase.GROUP_QUICK -> {
                    val isQuick = phase == WyrPhase.GROUP_QUICK
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.wyr_header),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = PassPlayColors.NeonAmber
                                )
                                Text(
                                    text = if (isQuick) "Round ${roundIndex + 1} · Tap the winning side!"
                                    else "${currentVoter?.avatarEmoji ?: ""} ${currentVoter?.name}'s Private Vote",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PassPlayColors.TextMuted
                                )
                            }
                            IconButton(onClick = { showPauseDialog = true }) {
                                Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = PassPlayColors.TextPrimary)
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Option A Card (Amber)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(26.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(0xFFF59E0B), PassPlayColors.NeonAmber)
                                            )
                                        )
                                        .border(2.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(26.dp))
                                        .clickable {
                                            if (isQuick) {
                                                quickVotesA = (players.size + 1) / 2
                                                quickVotesB = players.size - quickVotesA
                                                players.firstOrNull()?.let { scores[it.name] = (scores[it.name] ?: 0) + 1 }
                                                confettiKey++
                                                viewModel.feedbackFanfare()
                                                phase = WyrPhase.REVEAL_SPLIT
                                            } else {
                                                submitPrivateVote(true)
                                            }
                                        }
                                        .testTag("wyr_option_a_card")
                                        .padding(22.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "OPTION A",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = PassPlayColors.BgDark.copy(alpha = 0.7f)
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        AutoSizePartyText(
                                            text = dilemma?.optionA ?: "",
                                            color = PassPlayColors.BgDark,
                                            maxFontSize = 30.sp,
                                            minFontSize = 20.sp
                                        )
                                    }
                                }

                                // Option B Card (Pink)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(26.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(PassPlayColors.NeonPink, PassPlayColors.NeonViolet)
                                            )
                                        )
                                        .border(2.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(26.dp))
                                        .clickable {
                                            if (isQuick) {
                                                quickVotesB = (players.size + 1) / 2
                                                quickVotesA = players.size - quickVotesB
                                                players.lastOrNull()?.let { scores[it.name] = (scores[it.name] ?: 0) + 1 }
                                                confettiKey++
                                                viewModel.feedbackFanfare()
                                                phase = WyrPhase.REVEAL_SPLIT
                                            } else {
                                                submitPrivateVote(false)
                                            }
                                        }
                                        .testTag("wyr_option_b_card")
                                        .padding(22.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "OPTION B",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White.copy(alpha = 0.8f)
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        AutoSizePartyText(
                                            text = dilemma?.optionB ?: "",
                                            color = Color.White,
                                            maxFontSize = 30.sp,
                                            minFontSize = 20.sp
                                        )
                                    }
                                }
                            }

                            // Glowing VS badge in the middle
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(PassPlayColors.BgDark)
                                    .border(3.dp, PassPlayColors.NeonCyan, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "VS",
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayFontFamily),
                                    color = PassPlayColors.NeonCyan
                                )
                            }
                        }

                        if (!isQuick) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.wyr_predict),
                                style = MaterialTheme.typography.labelLarge,
                                color = PassPlayColors.TextMuted
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FilterChip(
                                    selected = predictMajorityA == true,
                                    onClick = { predictMajorityA = if (predictMajorityA == true) null else true },
                                    label = { Text("Majority picks A") }
                                )
                                FilterChip(
                                    selected = predictMajorityA == false,
                                    onClick = { predictMajorityA = if (predictMajorityA == false) null else false },
                                    label = { Text("Majority picks B") }
                                )
                            }
                        }
                    }
                }

                WyrPhase.REVEAL_SPLIT -> {
                    val countA = if (config.wyrGroupQuickMode) quickVotesA else privateVotes.values.count { it }
                    val countB = if (config.wyrGroupQuickMode) quickVotesB else privateVotes.values.count { !it }
                    val total = (countA + countB).coerceAtLeast(1)
                    val pctA = (countA * 100) / total
                    val pctB = 100 - pctA
                    val animatedFracA by animateFloatAsState(
                        targetValue = (countA.toFloat() / total).coerceIn(0.08f, 0.92f),
                        animationSpec = tween(700),
                        label = "wyr_bar"
                    )
                    val isLast = roundIndex + 1 >= totalRounds

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "The Group Has Spoken!",
                            style = MaterialTheme.typography.headlineLarge,
                            color = PassPlayColors.TextPrimary,
                            textAlign = TextAlign.Center
                        )

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Split bar chart
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .border(1.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(animatedFracA)
                                        .fillMaxHeight()
                                        .background(PassPlayColors.NeonAmber),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$pctA%",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PassPlayColors.BgDark,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f - animatedFracA)
                                        .fillMaxHeight()
                                        .background(PassPlayColors.NeonPink),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$pctB%",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(PassPlayColors.SurfaceCard)
                                    .padding(16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "A ($countA): ${dilemma?.optionA}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PassPlayColors.NeonAmber
                                    )
                                    Text(
                                        text = "B ($countB): ${dilemma?.optionB}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PassPlayColors.NeonPink
                                    )
                                }
                            }
                        }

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
                                text = if (isLast) "See Scoreboard 🏆" else "Next Dilemma →",
                                onClick = {
                                    viewModel.feedbackTap()
                                    if (isLast) finishGame()
                                    else {
                                        roundIndex++
                                        voterIndex = 0
                                        privateVotes.clear()
                                        predictions.clear()
                                        phase = if (config.wyrGroupQuickMode) WyrPhase.GROUP_QUICK else WyrPhase.PASS_TO_VOTER
                                    }
                                },
                                gradient = gradient,
                                modifier = Modifier.weight(1f),
                                testTag = "wyr_next_round_button"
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
