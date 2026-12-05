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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.PassPlayViewModel
import com.example.ui.components.NeonButton
import com.example.ui.components.PassPlayBackground
import com.example.ui.components.PipMascot
import com.example.ui.components.PipMood
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.PassPlayColors
import kotlinx.coroutines.launch

private enum class EntryStage { SPLASH, ONBOARDING }

private data class OnboardSlide(
    val titleRes: Int,
    val bodyRes: Int,
    val icon: ImageVector,
    val gradient: List<Color>,
    val mood: PipMood
)

@Composable
fun SplashAndOnboardingScreen(
    viewModel: PassPlayViewModel,
    onEnterHome: () -> Unit
) {
    val flags by viewModel.flags.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity
    var stage by remember { mutableStateOf(EntryStage.SPLASH) }
    var showAgeGate by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.adsManager.isSplashOrOnboarding = true
    }

    fun finishIntoHome() {
        viewModel.markOnboardingDone()
        viewModel.adsManager.isSplashOrOnboarding = false
        if (activity != null) {
            viewModel.adsManager.requestConsentAndInit(activity)
        }
        onEnterHome()
    }

    PassPlayBackground(
        showPartyCrowd = true,
        accentColors = listOf(PassPlayColors.NeonViolet, PassPlayColors.NeonPink)
    ) {
        if (stage == EntryStage.SPLASH) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(Modifier.height(16.dp))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PipMascot(size = 152.dp, mood = PipMood.WAVING)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 52.sp,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = PassPlayColors.NeonAmber
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 21.sp),
                        color = PassPlayColors.TextPrimary,
                        textAlign = TextAlign.Center
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    NeonButton(
                        text = stringResource(R.string.btn_tap_to_start),
                        onClick = {
                            viewModel.feedbackTap()
                            if (!flags.onboardingDone) {
                                stage = EntryStage.ONBOARDING
                            } else if (!flags.ageConfirmed) {
                                showAgeGate = true
                            } else {
                                finishIntoHome()
                            }
                        },
                        gradient = listOf(PassPlayColors.NeonAmber, Color(0xFFF59E0B)),
                        textColor = PassPlayColors.BgDark,
                        icon = Icons.Rounded.PlayArrow,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "splash_start_button"
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.splash_sub),
                        style = MaterialTheme.typography.labelMedium,
                        color = PassPlayColors.TextMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }
        } else {
            val slides = remember {
                listOf(
                    OnboardSlide(
                        R.string.onboard_1_title,
                        R.string.onboard_1_body,
                        Icons.Rounded.PhoneAndroid,
                        listOf(PassPlayColors.NeonViolet, PassPlayColors.NeonPink),
                        PipMood.WAVING
                    ),
                    OnboardSlide(
                        R.string.onboard_2_title,
                        R.string.onboard_2_body,
                        Icons.Rounded.TouchApp,
                        listOf(PassPlayColors.NeonCyan, PassPlayColors.NeonViolet),
                        PipMood.MYSTERIOUS
                    ),
                    OnboardSlide(
                        R.string.onboard_3_title,
                        R.string.onboard_3_body,
                        Icons.Rounded.Groups,
                        listOf(PassPlayColors.NeonAmber, PassPlayColors.NeonPink),
                        PipMood.EXCITED
                    )
                )
            }
            val pagerState = rememberPagerState(pageCount = { slides.size })
            val scope = rememberCoroutineScope()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            viewModel.feedbackTap()
                            if (!flags.ageConfirmed) showAgeGate = true else finishIntoHome()
                        },
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text(
                            text = stringResource(R.string.btn_skip),
                            color = PassPlayColors.TextMuted,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f)
                ) { page ->
                    val slide = slides[page]
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        PipMascot(size = 132.dp, mood = slide.mood)
                        Spacer(Modifier.height(24.dp))
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Brush.linearGradient(slide.gradient))
                                .border(1.5.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = slide.icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = stringResource(slide.titleRes),
                            style = MaterialTheme.typography.displayMedium,
                            color = PassPlayColors.TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(slide.bodyRes),
                            style = MaterialTheme.typography.bodyLarge,
                            color = PassPlayColors.TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(slides.size) { i ->
                        val active = pagerState.currentPage == i
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(if (active) 28.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) PassPlayColors.NeonPink
                                    else PassPlayColors.TextMuted.copy(alpha = 0.35f)
                                )
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                val isLast = pagerState.currentPage == slides.lastIndex
                NeonButton(
                    text = if (isLast) stringResource(R.string.btn_got_it) else stringResource(R.string.btn_next),
                    onClick = {
                        viewModel.feedbackTap()
                        if (isLast) {
                            if (!flags.ageConfirmed) showAgeGate = true else finishIntoHome()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    gradient = slides[pagerState.currentPage].gradient,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "onboarding_next_button"
                )
            }
        }
    }

    if (showAgeGate) {
        AlertDialog(
            onDismissRequest = { showAgeGate = false },
            containerColor = PassPlayColors.SurfaceCard,
            titleContentColor = PassPlayColors.TextPrimary,
            textContentColor = PassPlayColors.TextMuted,
            title = { Text(stringResource(R.string.age_gate_title), style = MaterialTheme.typography.titleLarge) },
            text = { Text(stringResource(R.string.age_gate_body), style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.feedbackSuccess()
                        viewModel.markAgeConfirmed()
                        showAgeGate = false
                        finishIntoHome()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PassPlayColors.NeonLime),
                    modifier = Modifier.testTag("age_gate_confirm_button")
                ) {
                    Text(
                        text = stringResource(R.string.age_gate_confirm),
                        color = PassPlayColors.BgDark,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAgeGate = false }) {
                    Text(stringResource(R.string.btn_cancel), color = PassPlayColors.TextMuted)
                }
            }
        )
    }
}
