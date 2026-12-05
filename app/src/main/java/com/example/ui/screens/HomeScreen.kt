package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Masks
import androidx.compose.material.icons.rounded.QrCode
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ads.AdaptiveBannerAd
import com.example.data.model.ChallengeCode
import com.example.data.model.GameType
import com.example.ui.PassPlayViewModel
import com.example.ui.components.GameCard
import com.example.ui.components.PassPlayBackground
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.PassPlayColors

@Composable
fun HomeScreen(
    viewModel: PassPlayViewModel,
    onSelectGame: (GameType) -> Unit,
    onOpenCustomQuestions: () -> Unit,
    onOpenScoreboard: () -> Unit,
    onOpenPremiumPacks: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val latestGroup by viewModel.latestGroup.collectAsStateWithLifecycle()
    val entitlements by viewModel.entitlements.collectAsStateWithLifecycle()
    val adsInitialized by viewModel.adsInitialized.collectAsStateWithLifecycle()
    val customItems by viewModel.customItems.collectAsStateWithLifecycle()

    var showChallengeDialog by remember { mutableStateOf(false) }
    var challengeInput by remember { mutableStateOf("") }
    var challengeError by remember { mutableStateOf<String?>(null) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val activity = context as? android.app.Activity

    LaunchedEffect(Unit) {
        viewModel.adsManager.isInGameplay = false
        viewModel.adsManager.isSplashOrOnboarding = false
        viewModel.adsManager.ensureInitialized(activity)
    }

    PassPlayBackground(showPartyCrowd = false) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = PassPlayColors.NeonAmber
                    )
                    Text(
                        text = stringResource(R.string.home_greeting),
                        style = MaterialTheme.typography.bodyMedium,
                        color = PassPlayColors.TextMuted
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomeActionIcon(
                        icon = Icons.Rounded.EmojiEvents,
                        tint = PassPlayColors.NeonCyan,
                        contentDescription = stringResource(R.string.cd_scoreboard),
                        testTag = "home_scoreboard_button",
                        onClick = {
                            viewModel.feedbackTap()
                            onOpenScoreboard()
                        }
                    )
                    HomeActionIcon(
                        icon = Icons.Rounded.WorkspacePremium,
                        tint = PassPlayColors.NeonAmber,
                        contentDescription = stringResource(R.string.cd_premium_packs),
                        testTag = "home_packs_button",
                        onClick = {
                            viewModel.feedbackTap()
                            onOpenPremiumPacks()
                        }
                    )
                    HomeActionIcon(
                        icon = Icons.Rounded.Settings,
                        tint = PassPlayColors.TextPrimary,
                        contentDescription = stringResource(R.string.cd_settings),
                        testTag = "home_settings_button",
                        onClick = {
                            viewModel.feedbackTap()
                            onOpenSettings()
                        }
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 158.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Quick-start chips row (Last group + Challenge Code)
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (latestGroup.size >= 2) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(PassPlayColors.SurfaceCardLight)
                                    .border(1.dp, PassPlayColors.NeonViolet.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                                    .clickable {
                                        viewModel.feedbackTap()
                                        viewModel.prepareGame(GameType.GUESS_WORD, useLastGroup = true)
                                        onSelectGame(GameType.GUESS_WORD)
                                    }
                                    .testTag("home_last_group_chip")
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = PassPlayColors.NeonLime,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.home_last_group, latestGroup.size),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PassPlayColors.TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(PassPlayColors.SurfaceCard)
                                .border(1.dp, PassPlayColors.NeonAmber.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                                .clickable {
                                    viewModel.feedbackTap()
                                    showChallengeDialog = true
                                }
                                .testTag("home_challenge_code_chip")
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode,
                                contentDescription = null,
                                tint = PassPlayColors.NeonAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Challenge Code",
                                style = MaterialTheme.typography.labelLarge,
                                color = PassPlayColors.NeonAmber,
                                maxLines = 1
                            )
                        }
                    }
                }

                // 6 Party Game Cards
                item {
                    GameCard(
                        title = stringResource(R.string.game_guess_title),
                        subtitle = stringResource(R.string.game_guess_sub),
                        icon = Icons.Rounded.RecordVoiceOver,
                        gradient = PassPlayColors.gameGradientColors(GameType.GUESS_WORD),
                        badgeText = "300+ words",
                        testTag = "game_card_guess",
                        onClick = {
                            viewModel.feedbackTap()
                            viewModel.prepareGame(GameType.GUESS_WORD)
                            onSelectGame(GameType.GUESS_WORD)
                        }
                    )
                }

                item {
                    GameCard(
                        title = stringResource(R.string.game_tod_title),
                        subtitle = stringResource(R.string.game_tod_sub),
                        icon = Icons.Rounded.LocalFireDepartment,
                        gradient = PassPlayColors.gameGradientColors(GameType.TRUTH_OR_DARE),
                        badgeText = "240+ cards",
                        testTag = "game_card_tod",
                        onClick = {
                            viewModel.feedbackTap()
                            viewModel.prepareGame(GameType.TRUTH_OR_DARE)
                            onSelectGame(GameType.TRUTH_OR_DARE)
                        }
                    )
                }

                item {
                    GameCard(
                        title = stringResource(R.string.game_wkwb_title),
                        subtitle = stringResource(R.string.game_wkwb_sub),
                        icon = Icons.Rounded.Favorite,
                        gradient = PassPlayColors.gameGradientColors(GameType.WHO_KNOWS_BEST),
                        badgeText = "80+ Qs",
                        testTag = "game_card_wkwb",
                        onClick = {
                            viewModel.feedbackTap()
                            viewModel.prepareGame(GameType.WHO_KNOWS_BEST)
                            onSelectGame(GameType.WHO_KNOWS_BEST)
                        }
                    )
                }

                item {
                    GameCard(
                        title = stringResource(R.string.game_secret_title),
                        subtitle = stringResource(R.string.game_secret_sub),
                        icon = Icons.Rounded.Masks,
                        gradient = PassPlayColors.gameGradientColors(GameType.SECRET_IDENTITY),
                        badgeText = "3–12 ply",
                        testTag = "game_card_secret",
                        onClick = {
                            viewModel.feedbackTap()
                            viewModel.prepareGame(GameType.SECRET_IDENTITY)
                            onSelectGame(GameType.SECRET_IDENTITY)
                        }
                    )
                }

                item {
                    GameCard(
                        title = stringResource(R.string.game_wyr_title),
                        subtitle = stringResource(R.string.game_wyr_sub),
                        icon = Icons.Rounded.Balance,
                        gradient = PassPlayColors.gameGradientColors(GameType.WOULD_YOU_RATHER),
                        badgeText = "150+ pairs",
                        testTag = "game_card_wyr",
                        onClick = {
                            viewModel.feedbackTap()
                            viewModel.prepareGame(GameType.WOULD_YOU_RATHER)
                            onSelectGame(GameType.WOULD_YOU_RATHER)
                        }
                    )
                }

                item {
                    GameCard(
                        title = stringResource(R.string.game_custom_title),
                        subtitle = stringResource(R.string.game_custom_sub),
                        icon = Icons.Rounded.Create,
                        gradient = PassPlayColors.gameGradientColors(GameType.CUSTOM_QUESTIONS),
                        badgeText = "${customItems.size} saved",
                        testTag = "game_card_custom",
                        onClick = {
                            viewModel.feedbackTap()
                            onOpenCustomQuestions()
                        }
                    )
                }

                // Local Scoreboard full-width bar card
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(PassPlayColors.SurfaceCardLight, PassPlayColors.SurfaceCard)
                                )
                            )
                            .border(1.dp, PassPlayColors.NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                            .clickable {
                                viewModel.feedbackTap()
                                onOpenScoreboard()
                            }
                            .testTag("home_scoreboard_banner")
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(PassPlayColors.NeonAmber.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = PassPlayColors.NeonAmber,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.score_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PassPlayColors.TextPrimary
                                )
                                Text(
                                    text = "Podiums, streaks & all-time MVPs",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PassPlayColors.TextMuted
                                )
                            }
                        }
                        Text(text = "🏆", fontSize = 26.sp)
                    }
                }
            }

            // Adaptive Banner Ad at the very bottom for free users only
            AdaptiveBannerAd(
                adsRemoved = entitlements.adsRemoved,
                adsInitialized = adsInitialized
            )
        }
    }

    if (showChallengeDialog) {
        AlertDialog(
            onDismissRequest = {
                showChallengeDialog = false
                challengeError = null
            },
            containerColor = PassPlayColors.SurfaceCard,
            titleContentColor = PassPlayColors.TextPrimary,
            title = { Text(stringResource(R.string.home_challenge_code), style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    Text(
                        text = "Enter a friend's challenge code to launch the exact same game and beat their score!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PassPlayColors.TextMuted
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = challengeInput,
                        onValueChange = {
                            challengeInput = it.uppercase()
                            challengeError = null
                        },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.home_enter_code)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PassPlayColors.NeonAmber,
                            unfocusedBorderColor = PassPlayColors.OutlineGlow,
                            focusedTextColor = PassPlayColors.TextPrimary,
                            unfocusedTextColor = PassPlayColors.TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("challenge_code_input")
                    )
                    if (challengeError != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = challengeError!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = PassPlayColors.Danger
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = ChallengeCode.parse(challengeInput)
                        if (parsed == null || parsed.gameType == GameType.CUSTOM_QUESTIONS) {
                            challengeError = "Try a format like PP-GUESS-12 or PP-TOD-10"
                        } else {
                            viewModel.feedbackSuccess()
                            viewModel.prepareGame(parsed.gameType, challenge = parsed)
                            showChallengeDialog = false
                            challengeInput = ""
                            onSelectGame(parsed.gameType)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PassPlayColors.NeonAmber),
                    modifier = Modifier.testTag("challenge_code_submit")
                ) {
                    Text(
                        text = stringResource(R.string.home_start_challenge),
                        color = PassPlayColors.BgDark,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showChallengeDialog = false }) {
                    Text(stringResource(R.string.btn_cancel), color = PassPlayColors.TextMuted)
                }
            }
        )
    }
}

@Composable
private fun HomeActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(PassPlayColors.SurfaceCard)
            .border(1.dp, PassPlayColors.OutlineGlow, CircleShape)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
    }
}
