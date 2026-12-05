package com.example.ui.screens

import android.app.Activity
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.PassPlayViewModel
import com.example.ui.components.ConfettiBurst
import com.example.ui.components.NeonButton
import com.example.ui.components.PassPlayBackground
import com.example.ui.components.PipMascot
import com.example.ui.components.PipMood
import com.example.ui.components.PodiumView
import com.example.ui.theme.PassPlayColors
import com.google.android.play.core.review.ReviewManagerFactory

@Composable
fun ScoreboardScreen(
    viewModel: PassPlayViewModel,
    onBack: () -> Unit,
    onPlayAgain: () -> Unit,
    onShareScore: () -> Unit,
    onGoHome: () -> Unit
) {
    val latestSession by viewModel.latestSession.collectAsStateWithLifecycle()
    val latestEntries by viewModel.latestEntries.collectAsStateWithLifecycle()
    val allTimeStats by viewModel.allTimeStats.collectAsStateWithLifecycle()
    val flags by viewModel.flags.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = context as? Activity

    var selectedTab by remember { mutableIntStateOf(0) }
    var showResetDialog by remember { mutableStateOf(false) }
    var confettiKey by remember { mutableIntStateOf(0) }

    // Trigger celebratory confetti and optional polite In-App Review (max 1 per 30 days)
    LaunchedEffect(latestSession?.id) {
        if (latestSession != null) {
            confettiKey++
            val thirtyDaysMs = 30L * 24L * 60L * 60L * 1000L
            val now = System.currentTimeMillis()
            if (activity != null && flags.completedSessionsCount >= 2 && (now - flags.lastReviewPromptTime) >= thirtyDaysMs) {
                viewModel.recordReviewPrompted()
                runCatching {
                    val manager = ReviewManagerFactory.create(activity)
                    manager.requestReviewFlow().addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            manager.launchReviewFlow(activity, task.result)
                        }
                    }
                }
            }
        }
    }

    PassPlayBackground(showPartyCrowd = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PassPlayColors.TextPrimary)
                        }
                        Text(
                            text = stringResource(R.string.score_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = PassPlayColors.TextPrimary
                        )
                    }
                    IconButton(
                        onClick = { showResetDialog = true },
                        modifier = Modifier.size(48.dp).testTag("scoreboard_reset_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.score_reset), tint = PassPlayColors.TextMuted)
                    }
                }

                // Tabs
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = PassPlayColors.NeonAmber,
                    indicator = { positions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                            color = PassPlayColors.NeonAmber
                        )
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(stringResource(R.string.score_this_game), fontWeight = FontWeight.Bold) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(stringResource(R.string.score_all_time), fontWeight = FontWeight.Bold) }
                    )
                }

                Spacer(Modifier.height(12.dp))

                val displayedEntries: List<ScoreEntryEntity> = if (selectedTab == 0) {
                    latestEntries
                } else {
                    allTimeStats.mapIndexed { idx, stat ->
                        ScoreEntryEntity(
                            id = idx.toLong(),
                            sessionId = 0L,
                            playerName = stat.playerName,
                            avatarEmoji = stat.avatarEmoji,
                            colorHex = stat.colorHex,
                            score = stat.totalScore,
                            correctCount = stat.gamesPlayed,
                            streak = stat.bestStreak,
                            gameType = "all"
                        )
                    }
                }

                if (displayedEntries.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        PipMascot(size = 112.dp, mood = PipMood.WAVING)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "No games played yet! Start a party game to crown your first MVP.",
                            style = MaterialTheme.typography.titleMedium,
                            color = PassPlayColors.TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (selectedTab == 0 && latestSession != null) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(PassPlayColors.NeonAmber.copy(alpha = 0.2f))
                                            .border(1.dp, PassPlayColors.NeonAmber, RoundedCornerShape(14.dp))
                                            .padding(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "🏆 ${stringResource(R.string.score_mvp)}: ${latestSession?.mvpTitle ?: "Party Star"}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = PassPlayColors.NeonAmber
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(Modifier.height(4.dp))
                            PodiumView(entries = displayedEntries.take(3))
                            Spacer(Modifier.height(8.dp))
                        }

                        itemsIndexed(displayedEntries) { index, entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(PassPlayColors.SurfaceCard)
                                    .border(
                                        1.dp,
                                        if (index == 0) PassPlayColors.NeonAmber else PassPlayColors.OutlineGlow,
                                        RoundedCornerShape(18.dp)
                                    )
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Color(entry.colorHex).copy(alpha = 0.3f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = PassPlayColors.TextPrimary
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(text = entry.avatarEmoji, fontSize = 22.sp)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = entry.playerName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PassPlayColors.TextPrimary
                                        )
                                        if (selectedTab == 1) {
                                            Text(
                                                text = "${entry.correctCount} games · Best streak ${entry.streak}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PassPlayColors.TextMuted
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${entry.score} pts",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PassPlayColors.NeonCyan
                                )
                            }
                        }

                        item { Spacer(Modifier.height(8.dp)) }
                    }
                }

                // Bottom actions
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeonButton(
                        text = stringResource(R.string.btn_play_again),
                        onClick = {
                            viewModel.feedbackTap()
                            val lastType = latestSession?.gameType?.let { GameType.fromId(it) } ?: GameType.GUESS_WORD
                            viewModel.prepareGame(lastType)
                            onPlayAgain()
                        },
                        gradient = listOf(PassPlayColors.NeonAmber, Color(0xFFF59E0B)),
                        textColor = PassPlayColors.BgDark,
                        icon = Icons.Rounded.Replay,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "scoreboard_play_again_button"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeonButton(
                            text = stringResource(R.string.btn_share_score),
                            onClick = {
                                viewModel.feedbackTap()
                                onShareScore()
                            },
                            gradient = listOf(PassPlayColors.NeonViolet, PassPlayColors.NeonPink),
                            icon = Icons.Rounded.Share,
                            enabled = latestEntries.isNotEmpty(),
                            modifier = Modifier.weight(1f),
                            testTag = "scoreboard_share_button"
                        )
                        NeonButton(
                            text = stringResource(R.string.btn_home),
                            onClick = {
                                viewModel.feedbackTap()
                                onGoHome()
                            },
                            gradient = listOf(PassPlayColors.SurfaceCardLight, PassPlayColors.SurfaceCard),
                            icon = Icons.Rounded.Home,
                            modifier = Modifier.weight(0.75f),
                            testTag = "scoreboard_home_button"
                        )
                    }
                }
            }

            ConfettiBurst(triggerKey = confettiKey)
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = PassPlayColors.SurfaceCard,
            titleContentColor = PassPlayColors.TextPrimary,
            textContentColor = PassPlayColors.TextMuted,
            title = { Text(stringResource(R.string.score_reset)) },
            text = { Text(stringResource(R.string.score_reset_confirm)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetScoreboard()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PassPlayColors.Danger)
                ) {
                    Text(stringResource(R.string.btn_confirm), color = PassPlayColors.BgDark, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.btn_cancel), color = PassPlayColors.TextMuted)
                }
            }
        )
    }
}
