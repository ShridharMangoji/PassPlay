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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Masks
import androidx.compose.material.icons.rounded.Pause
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
import com.example.data.model.SecretIdentityPair
import com.example.engine.ScoringEngine
import com.example.engine.SecretIdentityResolution
import com.example.ui.PassPlayViewModel
import com.example.ui.components.ConfettiBurst
import com.example.ui.components.HoldToRevealCard
import com.example.ui.components.NeonButton
import com.example.ui.components.PassPhoneOverlay
import com.example.ui.components.PassPlayBackground
import com.example.ui.components.PauseExitDialog
import com.example.ui.components.PipMascot
import com.example.ui.components.PipMood
import com.example.ui.components.TimerRing
import com.example.ui.theme.PassPlayColors
import kotlinx.coroutines.delay

private enum class SecretPhase {
    PASS_TO_REVEAL,
    HOLD_REVEAL,
    CLUE_ORDER,
    DISCUSS_TIMER,
    PASS_TO_VOTE,
    VOTE_PICK,
    REVEAL_IMPOSTER
}

@Composable
fun SecretIdentityScreen(
    viewModel: PassPlayViewModel,
    onExitHome: () -> Unit,
    onFinishToScoreboard: () -> Unit
) {
    val config by viewModel.sessionConfig.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activity = LocalContext.current as? Activity

    val players = config.players
    val totalRounds = if (config.rounds == 0) Int.MAX_VALUE else config.rounds

    var pairs by remember { mutableStateOf<List<SecretIdentityPair>>(emptyList()) }
    var roundIndex by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf(SecretPhase.PASS_TO_REVEAL) }
    var cursor by remember { mutableIntStateOf(0) }
    var revealedCurrent by remember { mutableStateOf(false) }
    var imposterNames by remember { mutableStateOf<Set<String>>(emptySet()) }
    var discussSeconds by remember { mutableIntStateOf(config.secretDiscussionMinutes * 60) }
    var resolution by remember { mutableStateOf<SecretIdentityResolution?>(null) }
    var showPauseDialog by remember { mutableStateOf(false) }
    var confettiTrigger by remember { mutableIntStateOf(0) }

    val votes = remember { mutableStateMapOf<String, String>() }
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

    fun assignImposters() {
        val count = config.secretImposterCount.coerceIn(1, (players.size - 1).coerceAtLeast(1))
        imposterNames = players.shuffled().take(count).map { it.name }.toSet()
        votes.clear()
        cursor = 0
        revealedCurrent = false
        discussSeconds = config.secretDiscussionMinutes * 60
        resolution = null
    }

    LaunchedEffect(config) {
        pairs = viewModel.container.content.loadSecretIdentities(config.selectedPacks).ifEmpty {
            listOf(SecretIdentityPair("Coffee", "Tea", "Drinks"))
        }
        assignImposters()
    }

    LaunchedEffect(phase, discussSeconds, showPauseDialog) {
        if (phase == SecretPhase.DISCUSS_TIMER && !showPauseDialog) {
            if (discussSeconds > 0) {
                delay(1000L)
                discussSeconds--
                if (discussSeconds in 1..5) viewModel.feedbackTick()
            } else {
                viewModel.feedbackFanfare()
                cursor = 0
                phase = SecretPhase.PASS_TO_VOTE
            }
        }
    }

    val currentPair = pairs.getOrNull(roundIndex % pairs.size.coerceAtLeast(1))
    val activePlayer = players.getOrNull(cursor % players.size.coerceAtLeast(1))
    val gradient = PassPlayColors.gameGradientColors(GameType.SECRET_IDENTITY)

    fun finishGame() {
        val entries = players.map { p ->
            ScoreEntryEntity(
                sessionId = 0L,
                playerName = p.name,
                avatarEmoji = p.avatarEmoji,
                colorHex = p.colorHex,
                score = scores[p.name] ?: 0,
                correctCount = 0,
                streak = 0,
                gameType = GameType.SECRET_IDENTITY.id
            )
        }
        viewModel.completeSession(GameType.SECRET_IDENTITY, roundIndex + 1, entries, onFinishToScoreboard)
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
                SecretPhase.PASS_TO_REVEAL -> {
                    activePlayer?.let { p ->
                        PassPhoneOverlay(
                            player = p,
                            subtitle = "Player ${cursor + 1} of ${players.size} · Peek at your secret role!",
                            accentGradient = gradient,
                            onReady = {
                                viewModel.feedbackTap()
                                revealedCurrent = false
                                phase = SecretPhase.HOLD_REVEAL
                            }
                        )
                    }
                }

                SecretPhase.HOLD_REVEAL -> {
                    val isImposter = activePlayer?.name in imposterNames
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
                                text = "Player ${cursor + 1} of ${players.size} · ${activePlayer?.name ?: ""}",
                                style = MaterialTheme.typography.titleMedium,
                                color = PassPlayColors.TextPrimary
                            )
                            IconButton(onClick = { showPauseDialog = true }) {
                                Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = PassPlayColors.TextPrimary)
                            }
                        }

                        PipMascot(size = 96.dp, mood = PipMood.MYSTERIOUS)

                        HoldToRevealCard(
                            hiddenPrompt = "Hold to reveal your secret word",
                            warningText = stringResource(R.string.dont_let_peek),
                            accentGradient = if (isImposter) listOf(PassPlayColors.Danger, PassPlayColors.NeonAmber) else gradient,
                            onRevealedOnce = {
                                revealedCurrent = true
                                viewModel.feedbackTap()
                            }
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (isImposter) "🕵️ ${stringResource(R.string.secret_imposter)}" else "✨ ${stringResource(R.string.secret_crew)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PassPlayColors.BgDark,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = if (isImposter) (currentPair?.decoyWord ?: "Blend in!") else (currentPair?.secretWord ?: ""),
                                    style = MaterialTheme.typography.displayLarge,
                                    color = PassPlayColors.BgDark,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = if (isImposter) {
                                        "Category: ${currentPair?.category ?: ""} · Blend in without getting caught!"
                                    } else {
                                        "Category: ${currentPair?.category ?: ""} · Give clever clues!"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PassPlayColors.BgDark.copy(alpha = 0.85f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        NeonButton(
                            text = if (cursor + 1 < players.size) "Done · Pass Phone →" else "Start One-Word Clues →",
                            onClick = {
                                viewModel.feedbackTap()
                                if (cursor + 1 < players.size) {
                                    cursor++
                                    phase = SecretPhase.PASS_TO_REVEAL
                                } else {
                                    phase = SecretPhase.CLUE_ORDER
                                }
                            },
                            gradient = gradient,
                            textColor = PassPlayColors.BgDark,
                            enabled = revealedCurrent,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "secret_next_after_reveal"
                        )
                    }
                }

                SecretPhase.CLUE_ORDER -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.secret_clue_phase),
                                style = MaterialTheme.typography.headlineMedium,
                                color = PassPlayColors.NeonLime
                            )
                            IconButton(onClick = { showPauseDialog = true }) {
                                Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = PassPlayColors.TextPrimary)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Go around the circle in this order. Each player says ONE word describing their secret!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = PassPlayColors.TextMuted
                        )
                        Spacer(Modifier.height(16.dp))
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(players) { idx, p ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(PassPlayColors.SurfaceCard)
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${idx + 1}.  ${p.avatarEmoji} ${p.name}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PassPlayColors.TextPrimary
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        NeonButton(
                            text = "Start Discussion Timer ⏱",
                            onClick = {
                                viewModel.feedbackTap()
                                phase = SecretPhase.DISCUSS_TIMER
                            },
                            gradient = gradient,
                            textColor = PassPlayColors.BgDark,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "secret_start_discussion_button"
                        )
                    }
                }

                SecretPhase.DISCUSS_TIMER -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.secret_discuss_phase),
                                style = MaterialTheme.typography.headlineMedium,
                                color = PassPlayColors.NeonCyan
                            )
                            IconButton(onClick = { showPauseDialog = true }) {
                                Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = PassPlayColors.TextPrimary)
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            TimerRing(
                                remainingSeconds = discussSeconds,
                                totalSeconds = config.secretDiscussionMinutes * 60,
                                size = 156.dp,
                                accentColor = PassPlayColors.NeonLime
                            )
                            Spacer(Modifier.height(20.dp))
                            Text(
                                text = "Debate who sounded suspicious! Who had the decoy word?",
                                style = MaterialTheme.typography.bodyLarge,
                                color = PassPlayColors.TextMuted,
                                textAlign = TextAlign.Center
                            )
                        }

                        NeonButton(
                            text = "Ready to Vote →",
                            onClick = {
                                viewModel.feedbackTap()
                                cursor = 0
                                phase = SecretPhase.PASS_TO_VOTE
                            },
                            gradient = gradient,
                            textColor = PassPlayColors.BgDark,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "secret_go_to_vote_button"
                        )
                    }
                }

                SecretPhase.PASS_TO_VOTE -> {
                    activePlayer?.let { voter ->
                        PassPhoneOverlay(
                            player = voter,
                            subtitle = stringResource(R.string.secret_vote_phase),
                            accentGradient = gradient,
                            onReady = {
                                viewModel.feedbackTap()
                                phase = SecretPhase.VOTE_PICK
                            }
                        )
                    }
                }

                SecretPhase.VOTE_PICK -> {
                    val voter = activePlayer
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${voter?.avatarEmoji ?: ""} ${voter?.name}'s Private Vote",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PassPlayColors.TextPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Tap the player you suspect is the Imposter:",
                            style = MaterialTheme.typography.bodyLarge,
                            color = PassPlayColors.TextMuted
                        )
                        Spacer(Modifier.height(16.dp))
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val candidates = players.filter { it.name != voter?.name }
                            itemsIndexed(candidates) { idx, suspect ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(PassPlayColors.SurfaceCardLight)
                                        .border(1.5.dp, Color(suspect.colorHex), RoundedCornerShape(18.dp))
                                        .clickable {
                                            if (voter != null) {
                                                viewModel.feedbackTap()
                                                votes[voter.name] = suspect.name
                                                if (cursor + 1 < players.size) {
                                                    cursor++
                                                    phase = SecretPhase.PASS_TO_VOTE
                                                } else {
                                                    val res = ScoringEngine.scoreSecretIdentityRound(
                                                        playerNames = players.map { it.name },
                                                        imposterNames = imposterNames,
                                                        votesByVoter = votes.toMap()
                                                    )
                                                    res.pointsAwarded.forEach { (name, pts) ->
                                                        scores[name] = (scores[name] ?: 0) + pts
                                                    }
                                                    resolution = res
                                                    confettiTrigger++
                                                    viewModel.feedbackFanfare()
                                                    phase = SecretPhase.REVEAL_IMPOSTER
                                                }
                                            }
                                        }
                                        .testTag("secret_vote_candidate_$idx")
                                        .padding(16.dp)
                                ) {
                                    Text(
                                        text = "${suspect.avatarEmoji}  ${suspect.name}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = PassPlayColors.TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                SecretPhase.REVEAL_IMPOSTER -> {
                    val res = resolution
                    val isLastRound = roundIndex + 1 >= totalRounds
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Spacer(Modifier.height(8.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Masks,
                                contentDescription = null,
                                tint = if (res?.imposterCaught == true) PassPlayColors.NeonLime else PassPlayColors.Danger,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = if (res?.imposterCaught == true) "IMPOSTER CAUGHT! 🎉" else "IMPOSTER ESCAPED! 🕵️",
                                style = MaterialTheme.typography.headlineLarge,
                                color = if (res?.imposterCaught == true) PassPlayColors.NeonLime else PassPlayColors.Danger,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(PassPlayColors.SurfaceCard)
                                    .border(1.5.dp, PassPlayColors.NeonCyan, RoundedCornerShape(24.dp))
                                    .padding(20.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Imposter(s): ${imposterNames.joinToString(", ")}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = PassPlayColors.NeonAmber
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "Secret Word: ${currentPair?.secretWord}  ·  Decoy: ${currentPair?.decoyWord}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = PassPlayColors.TextPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = if (res?.imposterCaught == true) {
                                            "Group wins! +2 points for every crew member."
                                        } else {
                                            "Most voted: ${res?.accusedName ?: "Tie!"} · +3 points for the Imposter!"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PassPlayColors.TextMuted,
                                        textAlign = TextAlign.Center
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
                                text = if (isLastRound) "See Scoreboard 🏆" else "Next Round →",
                                onClick = {
                                    viewModel.feedbackTap()
                                    if (isLastRound) {
                                        finishGame()
                                    } else {
                                        roundIndex++
                                        assignImposters()
                                        phase = SecretPhase.PASS_TO_REVEAL
                                    }
                                },
                                gradient = gradient,
                                textColor = PassPlayColors.BgDark,
                                modifier = Modifier.weight(1f),
                                testTag = "secret_next_round_button"
                            )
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
