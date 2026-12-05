package com.example.ui.screens

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ads.AdaptiveBannerAd
import com.example.data.model.PackId
import com.example.ui.PassPlayViewModel
import com.example.ui.components.NeonButton
import com.example.ui.components.PassPlayBackground
import com.example.ui.theme.PassPlayColors

@Composable
fun PremiumPacksScreen(
    viewModel: PassPlayViewModel,
    onBack: () -> Unit
) {
    val billingState by viewModel.billingState.collectAsStateWithLifecycle()
    val entitlements by viewModel.entitlements.collectAsStateWithLifecycle()
    val packPreviews by viewModel.packPreviews.collectAsStateWithLifecycle()
    val adsInitialized by viewModel.adsInitialized.collectAsStateWithLifecycle()

    val activity = LocalContext.current as? Activity
    val snackbarHostState = remember { SnackbarHostState() }
    var previewingPack by remember { mutableStateOf<PackId?>(null) }

    LaunchedEffect(billingState.statusMessage) {
        val msg = billingState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.billingManager.clearStatusMessage()
        }
    }

    PassPlayBackground(accentColors = listOf(PassPlayColors.NeonAmber, PassPlayColors.NeonPink)) {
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
                        text = stringResource(R.string.packs_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = PassPlayColors.TextPrimary
                    )
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 158.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // All-Access Bundle Hero Banner
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        val owned = entitlements.isAllAccess
                        val price = billingState.formattedPrices[PackId.SKU_ALL_ACCESS]
                            ?: stringResource(R.string.packs_unavailable)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(PassPlayColors.NeonViolet, PassPlayColors.NeonPink, PassPlayColors.NeonAmber)
                                    )
                                )
                                .border(2.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                                .padding(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.packs_all_access),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.Black.copy(alpha = 0.3f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (owned) stringResource(R.string.packs_owned) else "SAVE 40%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PassPlayColors.NeonAmber,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.packs_all_access_sub),
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                            Spacer(Modifier.height(14.dp))
                            NeonButton(
                                text = if (owned) "Unlocked ✓" else "Unlock Everything · $price",
                                onClick = {
                                    if (activity != null && !owned) {
                                        viewModel.billingManager.launchPurchase(activity, PackId.SKU_ALL_ACCESS)
                                    }
                                },
                                enabled = !owned && billingState.billingAvailable && billingState.formattedPrices.containsKey(PackId.SKU_ALL_ACCESS),
                                gradient = listOf(PassPlayColors.BgDark, PassPlayColors.BgMid),
                                textColor = PassPlayColors.NeonAmber,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "buy_all_access_button"
                            )
                        }
                    }

                    // Remove Ads Standalone Tile
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        val owned = entitlements.adsRemoved
                        val price = billingState.formattedPrices[PackId.SKU_REMOVE_ADS]
                            ?: stringResource(R.string.packs_unavailable)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(PassPlayColors.SurfaceCard)
                                .border(1.dp, PassPlayColors.NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Block, contentDescription = null, tint = PassPlayColors.NeonCyan, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Remove Ads", style = MaterialTheme.typography.titleMedium, color = PassPlayColors.TextPrimary)
                                    Text("Zero banners or app-open ads", style = MaterialTheme.typography.bodyMedium, color = PassPlayColors.TextMuted)
                                }
                            }
                            Button(
                                onClick = {
                                    if (activity != null && !owned) {
                                        viewModel.billingManager.launchPurchase(activity, PackId.SKU_REMOVE_ADS)
                                    }
                                },
                                enabled = !owned && billingState.billingAvailable && billingState.formattedPrices.containsKey(PackId.SKU_REMOVE_ADS),
                                colors = ButtonDefaults.buttonColors(containerColor = PassPlayColors.NeonCyan),
                                modifier = Modifier.testTag("buy_remove_ads_button")
                            ) {
                                Text(
                                    text = if (owned) stringResource(R.string.packs_owned) else price,
                                    color = PassPlayColors.BgDark,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    // 4 Themed Packs Grid
                    items(PackId.PREMIUM_PACKS) { pack ->
                        val owned = entitlements.hasPack(pack)
                        val summary = packPreviews[pack]
                        val price = billingState.formattedPrices[pack.sku]
                            ?: stringResource(R.string.packs_unavailable)
                        val icon = when (pack) {
                            PackId.COLLEGE -> Icons.Rounded.School
                            PackId.COUPLES -> Icons.Rounded.Favorite
                            PackId.FAMILY -> Icons.Rounded.Home
                            PackId.SPICY -> Icons.Rounded.LocalFireDepartment
                            else -> Icons.Rounded.WorkspacePremium
                        }
                        val colors = PassPlayColors.packGradientColors(pack)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(PassPlayColors.SurfaceCard)
                                .border(1.5.dp, colors.first().copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Brush.linearGradient(colors)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = Color.White)
                                }
                                Icon(
                                    imageVector = if (owned) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                                    contentDescription = if (owned) "Owned" else "Locked",
                                    tint = if (owned) PassPlayColors.NeonLime else PassPlayColors.TextMuted
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = pack.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = PassPlayColors.TextPrimary
                            )
                            Text(
                                text = "${summary?.totalItemCount ?: 45}+ themed cards",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.first()
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = pack.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PassPlayColors.TextMuted,
                                maxLines = 2
                            )
                            Spacer(Modifier.height(10.dp))
                            TextButton(
                                onClick = { previewingPack = pack },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.packs_preview), color = PassPlayColors.NeonCyan)
                            }
                            Button(
                                onClick = {
                                    if (activity != null && !owned) {
                                        viewModel.billingManager.launchPurchase(activity, pack.sku)
                                    }
                                },
                                enabled = !owned && billingState.billingAvailable && billingState.formattedPrices.containsKey(pack.sku),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.first()),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("buy_pack_${pack.id}")
                            ) {
                                Text(
                                    text = if (owned) stringResource(R.string.packs_owned) else price,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Restore Purchases
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        TextButton(
                            onClick = { viewModel.billingManager.queryPurchases(userInitiatedRestore = true) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .testTag("packs_restore_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = PassPlayColors.TextMuted)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.packs_restore), color = PassPlayColors.TextPrimary)
                        }
                    }
                }

                AdaptiveBannerAd(
                    adsRemoved = entitlements.adsRemoved,
                    adsInitialized = adsInitialized
                )
            }
        }
    }

    previewingPack?.let { pack ->
        val summary = packPreviews[pack]
        AlertDialog(
            onDismissRequest = { previewingPack = null },
            containerColor = PassPlayColors.SurfaceCard,
            titleContentColor = PassPlayColors.TextPrimary,
            title = { Text("${pack.displayName} Preview") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    (summary?.sampleCards.orEmpty()).forEach { sample ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(PassPlayColors.BgMid)
                                .padding(12.dp)
                        ) {
                            Text(sample, style = MaterialTheme.typography.bodyMedium, color = PassPlayColors.TextPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { previewingPack = null }) {
                    Text(stringResource(R.string.btn_got_it), color = PassPlayColors.NeonAmber)
                }
            }
        )
    }
}
