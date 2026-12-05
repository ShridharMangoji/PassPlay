package com.example.ads

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

/**
 * Adaptive anchored banner ad for Home, Custom Questions, and Premium Packs screens ONLY.
 * Attaches AdView to window immediately so Google Mobile Ads can complete loading reliably,
 * collapses to 0.dp while unloaded or offline, and hides completely if adsRemoved = true.
 */
@Composable
fun AdaptiveBannerAd(
    adsRemoved: Boolean,
    adsInitialized: Boolean,
    modifier: Modifier = Modifier
) {
    if (adsRemoved || !adsInitialized) return

    val context = LocalContext.current
    var adLoaded by remember { mutableStateOf(false) }

    val adView = remember(context) {
        try {
            val metrics = context.resources.displayMetrics
            val adWidthDp = (metrics.widthPixels / metrics.density).toInt().coerceAtLeast(320)
            AdView(context).apply {
                adUnitId = AdUnitIds.bannerId
                setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, adWidthDp))
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        adLoaded = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        adLoaded = false
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    LaunchedEffect(adView) {
        adView?.let {
            runCatching { it.loadAd(AdRequest.Builder().build()) }
        }
    }

    DisposableEffect(adView) {
        onDispose {
            runCatching { adView?.destroy() }
        }
    }

    if (adView != null) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .then(
                    if (adLoaded) {
                        Modifier
                            .wrapContentHeight()
                            .background(Color(0xFF14092C))
                            .padding(vertical = 4.dp)
                    } else {
                        Modifier.height(0.dp)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(factory = { adView })
        }
    }
}
