package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.model.VibeLevel
import com.example.engine.ShareCardGenerator
import com.example.ui.PassPlayViewModel
import com.example.ui.components.PassPlayBackground
import com.example.ui.theme.PassPlayColors
import com.google.android.play.core.review.ReviewManagerFactory
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    viewModel: PassPlayViewModel,
    onLanguageChanged: (String) -> Unit,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val privacyRequired by viewModel.isPrivacyOptionsRequired.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var infoDialogTitle by remember { mutableStateOf<String?>(null) }
    var infoDialogBody by remember { mutableStateOf("") }
    var showResetDialog by remember { mutableStateOf(false) }

    PassPlayBackground {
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
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = PassPlayColors.TextPrimary
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Gameplay & Audio
                    SettingsGroupCard(title = "Gameplay & Feel") {
                        SettingToggleRow(
                            label = stringResource(R.string.settings_sound),
                            checked = settings.soundEnabled,
                            onCheckedChange = { viewModel.setSound(it) }
                        )
                        SettingToggleRow(
                            label = stringResource(R.string.settings_vibration),
                            checked = settings.vibrationEnabled,
                            onCheckedChange = { viewModel.setVibration(it) }
                        )
                        SettingToggleRow(
                            label = stringResource(R.string.settings_tilt),
                            checked = settings.tiltControlsEnabled,
                            onCheckedChange = { viewModel.setTilt(it) }
                        )
                        SettingToggleRow(
                            label = stringResource(R.string.settings_animations),
                            checked = settings.animationsEnabled,
                            onCheckedChange = { viewModel.setAnimations(it) }
                        )
                        SettingToggleRow(
                            label = stringResource(R.string.settings_keep_awake),
                            checked = settings.keepScreenAwake,
                            onCheckedChange = { viewModel.setKeepAwake(it) }
                        )
                        SettingToggleRow(
                            label = stringResource(R.string.settings_profanity),
                            checked = settings.profanityFilterEnabled,
                            onCheckedChange = { viewModel.setProfanityFilter(it) }
                        )
                    }

                    // Language & Content Level
                    SettingsGroupCard(title = stringResource(R.string.settings_language)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("en" to "English", "kn" to "ಕನ್ನಡ", "hi" to "हिन्दी").forEach { (code, label) ->
                                FilterChip(
                                    selected = settings.languageCode == code,
                                    onClick = {
                                        viewModel.setLanguage(code)
                                        onLanguageChanged(code)
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("settings_lang_$code")
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        SettingToggleRow(
                            label = "Include localized Kannada/Hindi word cards",
                            checked = settings.localizedContentEnabled,
                            onCheckedChange = { viewModel.setLocalizedContent(it) }
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Default Content Vibe", style = MaterialTheme.typography.labelLarge, color = PassPlayColors.TextMuted)
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(VibeLevel.CHILL, VibeLevel.FUN).forEach { lvl ->
                                FilterChip(
                                    selected = settings.defaultVibeLevel == lvl,
                                    onClick = { viewModel.setDefaultVibe(lvl) },
                                    label = { Text(lvl.label) }
                                )
                            }
                        }
                    }

                    // Privacy, Purchases & Community
                    SettingsGroupCard(title = "Privacy & App") {
                        if (privacyRequired) {
                            SettingNavRow(
                                label = stringResource(R.string.settings_privacy_choices),
                                onClick = {
                                    if (activity != null) {
                                        viewModel.adsManager.showPrivacyOptionsForm(activity) {
                                            scope.launch { snackbarHostState.showSnackbar("Privacy preferences updated.") }
                                        }
                                    }
                                }
                            )
                        }
                        SettingNavRow(
                            label = stringResource(R.string.packs_restore),
                            onClick = {
                                viewModel.billingManager.queryPurchases(userInitiatedRestore = true)
                                scope.launch { snackbarHostState.showSnackbar("Checking Google Play purchases…") }
                            }
                        )
                        SettingNavRow(
                            label = stringResource(R.string.settings_rate),
                            onClick = {
                                if (activity != null) {
                                    runCatching {
                                        val mgr = ReviewManagerFactory.create(activity)
                                        mgr.requestReviewFlow().addOnCompleteListener { t ->
                                            if (t.isSuccessful) mgr.launchReviewFlow(activity, t.result)
                                        }
                                    }
                                    scope.launch { snackbarHostState.showSnackbar("Thanks for supporting PassPlay!") }
                                }
                            }
                        )
                        SettingNavRow(
                            label = stringResource(R.string.settings_share_app),
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "🎉 One phone. Pass it around. Everyone plays! Download PassPlay: ${ShareCardGenerator.PLAY_STORE_URL}"
                                    )
                                }
                                context.startActivity(Intent.createChooser(intent, "Share PassPlay"))
                            }
                        )
                        SettingNavRow(
                            label = stringResource(R.string.settings_privacy_policy),
                            onClick = {
                                infoDialogTitle = "Privacy Policy"
                                infoDialogBody = "PassPlay is 100% offline-first. Your player names, custom questions, local scores, and preferences stay exclusively on your device and are never uploaded to our servers.\n\nOptional ads (Google AdMob) and purchases (Google Play Billing) operate under Google's privacy policies and UMP consent controls. PassPlay is designed for players aged 13+."
                            }
                        )
                        SettingNavRow(
                            label = stringResource(R.string.settings_terms),
                            onClick = {
                                infoDialogTitle = "Terms of Use"
                                infoDialogBody = "PassPlay is provided for fun, safe, in-person social entertainment. Play responsibly and keep all custom prompts respectful. All non-consumable packs are managed securely via Google Play Billing."
                            }
                        )
                        SettingNavRow(
                            label = stringResource(R.string.settings_about),
                            onClick = {
                                infoDialogTitle = "About PassPlay"
                                infoDialogBody = "PassPlay v${BuildConfig.VERSION_NAME}\nBuilt by Shri Tech Kit\nPackage: come.shritechkit.passplay\n\nOne phone. Pass it around. Everyone plays."
                            }
                        )
                        SettingNavRow(
                            label = stringResource(R.string.settings_reset_all),
                            labelColor = PassPlayColors.Danger,
                            onClick = { showResetDialog = true }
                        )
                    }

                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }

    if (infoDialogTitle != null) {
        AlertDialog(
            onDismissRequest = { infoDialogTitle = null },
            containerColor = PassPlayColors.SurfaceCard,
            titleContentColor = PassPlayColors.TextPrimary,
            textContentColor = PassPlayColors.TextMuted,
            title = { Text(infoDialogTitle!!) },
            text = { Text(infoDialogBody) },
            confirmButton = {
                TextButton(onClick = { infoDialogTitle = null }) {
                    Text(stringResource(R.string.btn_got_it), color = PassPlayColors.NeonAmber)
                }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = PassPlayColors.SurfaceCard,
            titleContentColor = PassPlayColors.TextPrimary,
            textContentColor = PassPlayColors.TextMuted,
            title = { Text(stringResource(R.string.settings_reset_all)) },
            text = { Text("Delete all saved players, custom questions, and local scoreboards? Purchased packs remain safely tied to your Google Play account.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetAllData()
                        showResetDialog = false
                        scope.launch { snackbarHostState.showSnackbar("All local data cleared.") }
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

@Composable
private fun SettingsGroupCard(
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
            color = PassPlayColors.NeonAmber
        )
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = PassPlayColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingNavRow(
    label: String,
    labelColor: Color = PassPlayColors.TextPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = labelColor)
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = PassPlayColors.TextMuted)
    }
}
