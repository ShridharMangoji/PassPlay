package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.GameType
import com.example.data.model.PackId
import com.example.data.model.Player
import com.example.data.model.PlayerPalette
import com.example.data.model.VibeLevel
import com.example.ui.PassPlayViewModel
import com.example.ui.components.NeonButton
import com.example.ui.components.PassPlayBackground
import com.example.ui.components.PipMascot
import com.example.ui.components.PipMood
import com.example.ui.theme.PassPlayColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerSetupScreen(
    viewModel: PassPlayViewModel,
    onBack: () -> Unit,
    onOpenPacks: () -> Unit,
    onLaunchGame: (GameType) -> Unit
) {
    val config by viewModel.sessionConfig.collectAsStateWithLifecycle()
    val entitlements by viewModel.entitlements.collectAsStateWithLifecycle()
    val flags by viewModel.flags.collectAsStateWithLifecycle()

    var newPlayerName by remember { mutableStateOf("") }
    var showRulesCard by remember { mutableStateOf(false) }
    var showSpicyGate by remember { mutableStateOf(false) }
    var wordCategories by remember { mutableStateOf(listOf("All")) }

    val minPlayers = if (config.gameType == GameType.SECRET_IDENTITY) 3 else 2
    val accentGradient = PassPlayColors.gameGradientColors(config.gameType)

    LaunchedEffect(config.selectedPacks) {
        if (config.gameType == GameType.GUESS_WORD) {
            wordCategories = viewModel.container.content.getWordCategories(config.selectedPacks)
        }
    }

    PassPlayBackground(accentColors = accentGradient) {
        if (showRulesCard) {
            RulesIntroCard(
                gameType = config.gameType,
                challengeTarget = config.challengeTargetScore,
                accentGradient = accentGradient,
                onBack = { showRulesCard = false },
                onGotIt = {
                    viewModel.feedbackSuccess()
                    viewModel.persistCurrentGroup()
                    onLaunchGame(config.gameType)
                }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back),
                            tint = PassPlayColors.TextPrimary
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.setup_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = PassPlayColors.TextPrimary
                        )
                        Text(
                            text = gameTitleFor(config.gameType),
                            style = MaterialTheme.typography.labelLarge,
                            color = accentGradient.first()
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (config.challengeTargetScore != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(PassPlayColors.NeonAmber.copy(alpha = 0.18f))
                                .border(1.dp, PassPlayColors.NeonAmber, RoundedCornerShape(18.dp))
                                .padding(14.dp)
                        ) {
                            Text(
                                text = "🏆 Challenge Active: Beat ${config.challengeTargetScore} points!",
                                style = MaterialTheme.typography.titleMedium,
                                color = PassPlayColors.NeonAmber
                            )
                        }
                    }

                    // Players Section
                    SectionCard(title = "${stringResource(R.string.setup_players)} · ${config.players.size}/12") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newPlayerName,
                                onValueChange = { if (it.length <= 20) newPlayerName = it },
                                placeholder = { Text(stringResource(R.string.setup_add_player)) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = accentGradient.first(),
                                    unfocusedBorderColor = PassPlayColors.OutlineGlow,
                                    focusedTextColor = PassPlayColors.TextPrimary,
                                    unfocusedTextColor = PassPlayColors.TextPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("setup_player_name_input")
                            )
                            IconButton(
                                onClick = {
                                    if (config.players.size < 12) {
                                        viewModel.feedbackTap()
                                        val idx = config.players.size
                                        val unique = PlayerPalette.makeUniqueName(
                                            newPlayerName.ifBlank { "Player ${idx + 1}" },
                                            config.players.map { it.name }
                                        )
                                        val nextPlayer = Player(
                                            id = System.currentTimeMillis() + idx,
                                            name = unique,
                                            avatarEmoji = PlayerPalette.emojis[idx % PlayerPalette.emojis.size],
                                            colorHex = PlayerPalette.colors[idx % PlayerPalette.colors.size]
                                        )
                                        viewModel.updateSessionConfig { it.copy(players = it.players + nextPlayer) }
                                        newPlayerName = ""
                                    }
                                },
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(accentGradient.first())
                                    .testTag("setup_add_player_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add player", tint = Color.White)
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 4, 6).forEach { count ->
                                TextButton(
                                    onClick = {
                                        viewModel.feedbackTap()
                                        val list = List(count.coerceAtLeast(minPlayers)) { i ->
                                            Player(
                                                id = i.toLong() + 1L,
                                                name = "Player ${i + 1}",
                                                avatarEmoji = PlayerPalette.emojis[i % PlayerPalette.emojis.size],
                                                colorHex = PlayerPalette.colors[i % PlayerPalette.colors.size]
                                            )
                                        }
                                        viewModel.updateSessionConfig { it.copy(players = list) }
                                    }
                                ) {
                                    Text(
                                        text = "${stringResource(R.string.setup_quick_add)} ${count.coerceAtLeast(minPlayers)}",
                                        color = PassPlayColors.NeonCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        config.players.forEachIndexed { index, player ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(PassPlayColors.BgMid)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color(player.colorHex).copy(alpha = 0.25f))
                                        .border(1.5.dp, Color(player.colorHex), CircleShape)
                                        .clickable {
                                            val currentIdx = PlayerPalette.emojis.indexOf(player.avatarEmoji)
                                            val nextEmoji = PlayerPalette.emojis[(currentIdx + 1) % PlayerPalette.emojis.size]
                                            val updated = config.players.toMutableList()
                                            updated[index] = player.copy(avatarEmoji = nextEmoji)
                                            viewModel.updateSessionConfig { it.copy(players = updated) }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = player.avatarEmoji, fontSize = 20.sp)
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = player.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PassPlayColors.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (index > 0) {
                                    IconButton(
                                        onClick = {
                                            val list = config.players.toMutableList()
                                            val tmp = list[index - 1]
                                            list[index - 1] = list[index]
                                            list[index] = tmp
                                            viewModel.updateSessionConfig { it.copy(players = list) }
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = PassPlayColors.TextMuted)
                                    }
                                }
                                if (index < config.players.lastIndex) {
                                    IconButton(
                                        onClick = {
                                            val list = config.players.toMutableList()
                                            val tmp = list[index + 1]
                                            list[index + 1] = list[index]
                                            list[index] = tmp
                                            viewModel.updateSessionConfig { it.copy(players = list) }
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = PassPlayColors.TextMuted)
                                    }
                                }
                                if (config.players.size > minPlayers) {
                                    IconButton(
                                        onClick = {
                                            val list = config.players.toMutableList().apply { removeAt(index) }
                                            viewModel.updateSessionConfig { it.copy(players = list) }
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = PassPlayColors.Danger)
                                    }
                                }
                            }
                        }
                    }

                    // Rounds selector
                    SectionCard(title = stringResource(R.string.setup_rounds)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3 to "3", 5 to "5", 10 to "10", 0 to "Endless").forEach { (value, label) ->
                                FilterChip(
                                    selected = config.rounds == value,
                                    onClick = {
                                        viewModel.feedbackTap()
                                        viewModel.updateSessionConfig { it.copy(rounds = value) }
                                    },
                                    label = { Text(label, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accentGradient.first(),
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }

                    // Game-specific options
                    when (config.gameType) {
                        GameType.GUESS_WORD -> {
                            SectionCard(title = "Timer & Word Deck") {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(60, 90, 120).forEach { sec ->
                                        FilterChip(
                                            selected = config.guessTimerSeconds == sec,
                                            onClick = { viewModel.updateSessionConfig { it.copy(guessTimerSeconds = sec) } },
                                            label = { Text("${sec}s") }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    wordCategories.take(12).forEach { cat ->
                                        FilterChip(
                                            selected = config.guessCategory == cat,
                                            onClick = { viewModel.updateSessionConfig { it.copy(guessCategory = cat) } },
                                            label = { Text(cat) }
                                        )
                                    }
                                }
                            }
                        }
                        GameType.TRUTH_OR_DARE -> {
                            SectionCard(title = stringResource(R.string.setup_difficulty)) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    VibeLevel.entries.forEach { level ->
                                        val locked = level == VibeLevel.SPICY && !entitlements.hasPack(PackId.SPICY)
                                        FilterChip(
                                            selected = config.vibeLevel == level,
                                            onClick = {
                                                if (locked) {
                                                    onOpenPacks()
                                                } else if (level == VibeLevel.SPICY && !flags.spicyConfirmed) {
                                                    showSpicyGate = true
                                                } else {
                                                    viewModel.updateSessionConfig { it.copy(vibeLevel = level) }
                                                }
                                            },
                                            label = { Text(level.label) },
                                            trailingIcon = if (locked) {
                                                { Icon(Icons.Rounded.Lock, contentDescription = "Locked", modifier = Modifier.size(16.dp)) }
                                            } else null
                                        )
                                    }
                                }
                            }
                        }
                        GameType.SECRET_IDENTITY -> {
                            SectionCard(title = "Imposters & Discussion") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(1, 2).forEach { imp ->
                                        val enabled = imp == 1 || config.players.size >= 5
                                        FilterChip(
                                            selected = config.secretImposterCount == imp,
                                            enabled = enabled,
                                            onClick = { viewModel.updateSessionConfig { it.copy(secretImposterCount = imp) } },
                                            label = { Text("$imp Imposter${if (imp > 1) "s" else ""}") }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(1, 2, 3, 5).forEach { mins ->
                                        FilterChip(
                                            selected = config.secretDiscussionMinutes == mins,
                                            onClick = { viewModel.updateSessionConfig { it.copy(secretDiscussionMinutes = mins) } },
                                            label = { Text("${mins}m Discuss") }
                                        )
                                    }
                                }
                            }
                        }
                        GameType.WOULD_YOU_RATHER -> {
                            SectionCard(title = "Voting Style") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = !config.wyrGroupQuickMode,
                                        onClick = { viewModel.updateSessionConfig { it.copy(wyrGroupQuickMode = false) } },
                                        label = { Text(stringResource(R.string.wyr_private_mode)) }
                                    )
                                    FilterChip(
                                        selected = config.wyrGroupQuickMode,
                                        onClick = { viewModel.updateSessionConfig { it.copy(wyrGroupQuickMode = true) } },
                                        label = { Text(stringResource(R.string.wyr_group_mode)) }
                                    )
                                }
                            }
                        }
                        else -> Unit
                    }

                    // Content Packs
                    SectionCard(title = stringResource(R.string.setup_packs)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PackId.entries.forEach { pack ->
                                val owned = entitlements.hasPack(pack)
                                val selected = config.selectedPacks.contains(pack.id)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (!owned) {
                                            onOpenPacks()
                                        } else if (pack.isSpicy && !flags.spicyConfirmed) {
                                            showSpicyGate = true
                                        } else {
                                            val next = if (selected && config.selectedPacks.size > 1) {
                                                config.selectedPacks - pack.id
                                            } else {
                                                config.selectedPacks + pack.id
                                            }
                                            viewModel.updateSessionConfig { it.copy(selectedPacks = next) }
                                        }
                                    },
                                    label = { Text(pack.displayName) },
                                    trailingIcon = if (!owned) {
                                        { Icon(Icons.Rounded.Lock, contentDescription = "Locked", modifier = Modifier.size(16.dp)) }
                                    } else null
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Custom Questions Only",
                                style = MaterialTheme.typography.bodyLarge,
                                color = PassPlayColors.TextPrimary
                            )
                            Switch(
                                checked = config.customOnly,
                                onCheckedChange = { checked ->
                                    viewModel.updateSessionConfig { it.copy(customOnly = checked) }
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    NeonButton(
                        text = stringResource(R.string.setup_start_game),
                        onClick = {
                            viewModel.feedbackTap()
                            showRulesCard = true
                        },
                        gradient = accentGradient,
                        icon = Icons.Rounded.PlayArrow,
                        enabled = config.players.size >= minPlayers,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "setup_start_game_button"
                    )
                }
            }
        }
    }

    if (showSpicyGate) {
        AlertDialog(
            onDismissRequest = { showSpicyGate = false },
            containerColor = PassPlayColors.SurfaceCard,
            titleContentColor = PassPlayColors.TextPrimary,
            textContentColor = PassPlayColors.TextMuted,
            title = { Text(stringResource(R.string.spicy_gate_title)) },
            text = { Text(stringResource(R.string.spicy_gate_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.markSpicyConfirmed()
                        viewModel.updateSessionConfig {
                            it.copy(
                                vibeLevel = VibeLevel.SPICY,
                                selectedPacks = it.selectedPacks + PackId.SPICY.id
                            )
                        }
                        showSpicyGate = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PassPlayColors.NeonPink)
                ) {
                    Text(stringResource(R.string.spicy_gate_confirm), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSpicyGate = false }) {
                    Text(stringResource(R.string.btn_cancel), color = PassPlayColors.TextMuted)
                }
            }
        )
    }
}

@Composable
private fun RulesIntroCard(
    gameType: GameType,
    challengeTarget: Int?,
    accentGradient: List<Color>,
    onBack: () -> Unit,
    onGotIt: () -> Unit
) {
    val rules = when (gameType) {
        GameType.GUESS_WORD -> listOf(
            "1. Hold the phone up toward your friends.",
            "2. Friends shout clues without saying the word.",
            "3. Tilt down (or tap Correct ✓) for +1 point. Tilt up (or tap Pass ↑) to skip!"
        )
        GameType.TRUTH_OR_DARE -> listOf(
            "1. Spin the wheel to pick the active player.",
            "2. Choose TRUTH, DARE, or Surprise Me.",
            "3. Complete for +2 points, skip for -1, or chicken out for 0."
        )
        GameType.WHO_KNOWS_BEST -> listOf(
            "1. One player is the Star and answers privately.",
            "2. Pass the phone so every friend guesses the Star's answer.",
            "3. Correct guessers earn +1 point—and the Star earns +1 per match!"
        )
        GameType.SECRET_IDENTITY -> listOf(
            "1. Each player holds to reveal their secret word—imposters get a decoy!",
            "2. Take turns saying one-word clues out loud, then debate.",
            "3. Vote privately! Catch the imposter (+2 crew) or fool everyone (+3 imposter)."
        )
        GameType.WOULD_YOU_RATHER -> listOf(
            "1. Read two impossible choices aloud.",
            "2. Vote privately as you pass the phone—or use quick show of hands.",
            "3. Bonus: Predict which option wins the majority for +1 point!"
        )
        GameType.CUSTOM_QUESTIONS -> listOf("Play with your custom created cards!")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PassPlayColors.TextPrimary)
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PipMascot(size = 124.dp, mood = PipMood.EXCITED)
            Spacer(Modifier.height(16.dp))
            Text(
                text = "How to Play",
                style = MaterialTheme.typography.labelLarge,
                color = accentGradient.first()
            )
            Text(
                text = gameTitleFor(gameType),
                style = MaterialTheme.typography.displayMedium,
                color = PassPlayColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            if (challengeTarget != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "🎯 Goal: Beat $challengeTarget points!",
                    style = MaterialTheme.typography.titleMedium,
                    color = PassPlayColors.NeonAmber
                )
            }
            Spacer(Modifier.height(20.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(PassPlayColors.SurfaceCard)
                    .border(1.5.dp, accentGradient.first().copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rules.forEach { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyLarge,
                        color = PassPlayColors.TextPrimary
                    )
                }
            }
        }

        NeonButton(
            text = stringResource(R.string.btn_got_it),
            onClick = onGotIt,
            gradient = accentGradient,
            icon = Icons.Rounded.PlayArrow,
            modifier = Modifier.fillMaxWidth(),
            testTag = "rules_got_it_button"
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(PassPlayColors.SurfaceCard)
            .border(1.dp, PassPlayColors.OutlineGlow, RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = PassPlayColors.TextPrimary
        )
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
fun gameTitleFor(gameType: GameType): String = when (gameType) {
    GameType.GUESS_WORD -> stringResource(R.string.game_guess_title)
    GameType.TRUTH_OR_DARE -> stringResource(R.string.game_tod_title)
    GameType.WHO_KNOWS_BEST -> stringResource(R.string.game_wkwb_title)
    GameType.SECRET_IDENTITY -> stringResource(R.string.game_secret_title)
    GameType.WOULD_YOU_RATHER -> stringResource(R.string.game_wyr_title)
    GameType.CUSTOM_QUESTIONS -> stringResource(R.string.game_custom_title)
}
