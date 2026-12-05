package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ChallengeCode
import com.example.data.model.GameType
import com.example.engine.ShareCardGenerator
import com.example.ui.PassPlayViewModel
import com.example.ui.components.NeonButton
import com.example.ui.components.PassPlayBackground
import com.example.ui.components.PipMascot
import com.example.ui.components.PipMood
import com.example.ui.theme.PassPlayColors
import kotlinx.coroutines.launch

@Composable
fun ShareScoreScreen(
    viewModel: PassPlayViewModel,
    onBack: () -> Unit
) {
    val latestSession by viewModel.latestSession.collectAsStateWithLifecycle()
    val latestEntries by viewModel.latestEntries.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val gameType = latestSession?.gameType?.let { GameType.fromId(it) } ?: GameType.GUESS_WORD
    val gameTitle = gameTitleFor(gameType)
    val winner = latestEntries.firstOrNull()
    val topScore = winner?.score ?: latestSession?.winnerScore ?: 12
    val winnerName = winner?.playerName ?: latestSession?.winnerName ?: "Party MVP"
    val challengeCode = remember(gameType, topScore) {
        ChallengeCode.generate(gameType, topScore.coerceAtLeast(1))
    }

    val cardBitmap = remember(latestSession?.id, latestEntries, gameTitle, challengeCode) {
        ShareCardGenerator.createScoreCardBitmap(
            gameTitle = gameTitle,
            mvpTitle = latestSession?.mvpTitle ?: "Master of Chaos",
            topEntries = latestEntries,
            challengeCode = challengeCode
        )
    }

    val legacyWritePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val saved = ShareCardGenerator.saveToGallery(context, cardBitmap)
            scope.launch {
                snackbarHostState.showSnackbar(if (saved) "Saved card to Gallery!" else "Could not save image.")
            }
        } else {
            scope.launch { snackbarHostState.showSnackbar("Storage permission is needed on Android 9 and below.") }
        }
    }

    PassPlayBackground(accentColors = listOf(PassPlayColors.NeonViolet, PassPlayColors.NeonAmber)) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PassPlayColors.TextPrimary)
                    }
                    Text(
                        text = stringResource(R.string.share_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = PassPlayColors.TextPrimary
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Rendered 1080x1350 score card preview
                    Image(
                        bitmap = cardBitmap.asImageBitmap(),
                        contentDescription = "Shareable PassPlay score card",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth(0.78f)
                            .aspectRatio(1080f / 1350f)
                            .clip(RoundedCornerShape(24.dp))
                            .border(2.dp, PassPlayColors.NeonAmber.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                    )

                    // Challenge Code Box + Pip pointing
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(PassPlayColors.SurfaceCard)
                            .border(1.5.dp, PassPlayColors.NeonAmber, RoundedCornerShape(20.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        PipMascot(size = 62.dp, mood = PipMood.POINTING)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.share_beat_score),
                                style = MaterialTheme.typography.labelLarge,
                                color = PassPlayColors.TextMuted
                            )
                            Text(
                                text = challengeCode,
                                style = MaterialTheme.typography.headlineMedium,
                                color = PassPlayColors.NeonAmber,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("PassPlay Challenge", challengeCode))
                                viewModel.feedbackSuccess()
                                scope.launch { snackbarHostState.showSnackbar("Copied $challengeCode!") }
                            },
                            modifier = Modifier.size(48.dp).testTag("share_copy_code_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy challenge code", tint = PassPlayColors.NeonCyan)
                        }
                    }

                    NeonButton(
                        text = stringResource(R.string.btn_share_score),
                        onClick = {
                            viewModel.feedbackTap()
                            val ok = ShareCardGenerator.shareScoreCard(
                                context = context,
                                bitmap = cardBitmap,
                                gameType = gameType,
                                topScore = topScore,
                                winnerName = winnerName
                            )
                            if (!ok) {
                                scope.launch { snackbarHostState.showSnackbar("Could not open share sheet.") }
                            }
                        },
                        gradient = listOf(PassPlayColors.NeonViolet, PassPlayColors.NeonPink),
                        icon = Icons.Rounded.Share,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "share_image_button"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeonButton(
                            text = stringResource(R.string.btn_save_gallery),
                            onClick = {
                                viewModel.feedbackTap()
                                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                                    legacyWritePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                                } else {
                                    val ok = ShareCardGenerator.saveToGallery(context, cardBitmap)
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (ok) "Saved to Pictures/PassPlay!" else "Could not save image."
                                        )
                                    }
                                }
                            },
                            gradient = listOf(PassPlayColors.SurfaceCardLight, PassPlayColors.SurfaceCard),
                            icon = Icons.Rounded.Download,
                            modifier = Modifier.weight(1f),
                            testTag = "share_save_gallery_button"
                        )
                        NeonButton(
                            text = "Challenge",
                            onClick = {
                                viewModel.feedbackTap()
                                val text = "🔥 Beat my PassPlay $gameTitle score of $topScore! Enter challenge code $challengeCode in PassPlay: ${ShareCardGenerator.PLAY_STORE_URL}"
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(intent, "Challenge Friends"))
                            },
                            gradient = listOf(PassPlayColors.NeonAmber, Color(0xFFF59E0B)),
                            textColor = PassPlayColors.BgDark,
                            icon = Icons.Rounded.EmojiEvents,
                            modifier = Modifier.weight(1f),
                            testTag = "share_challenge_text_button"
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}
