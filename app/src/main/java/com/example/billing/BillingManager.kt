package com.example.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.data.model.PackId
import com.example.data.prefs.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BillingUiState(
    val billingAvailable: Boolean = false,
    val isLoading: Boolean = true,
    val formattedPrices: Map<String, String> = emptyMap(),
    val statusMessage: String? = null
)

class BillingManager(
    context: Context,
    private val prefs: PreferencesRepository
) : PurchasesUpdatedListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _uiState = MutableStateFlow(BillingUiState())
    val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

    private val productDetailsMap = mutableMapOf<String, ProductDetails>()

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            queryProducts()
            queryPurchases()
            return
        }
        _uiState.update { it.copy(isLoading = true) }
        try {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        _uiState.update { it.copy(billingAvailable = true, isLoading = false) }
                        queryProducts()
                        queryPurchases()
                    } else {
                        _uiState.update {
                            it.copy(
                                billingAvailable = false,
                                isLoading = false,
                                statusMessage = null
                            )
                        }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _uiState.update { it.copy(billingAvailable = false, isLoading = false) }
                }
            })
        } catch (_: Exception) {
            _uiState.update { it.copy(billingAvailable = false, isLoading = false) }
        }
    }

    fun queryProducts() {
        if (!billingClient.isReady) return
        val productList = PackId.ALL_SKUS.map { sku ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(sku)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { result, queryProductDetailsResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val priceMap = mutableMapOf<String, String>()
                queryProductDetailsResult.productDetailsList.forEach { details ->
                    productDetailsMap[details.productId] = details
                    val formattedPrice = details.oneTimePurchaseOfferDetails?.formattedPrice
                        ?: details.oneTimePurchaseOfferDetailsList?.firstOrNull()?.formattedPrice
                    formattedPrice?.let { price ->
                        priceMap[details.productId] = price
                    }
                }
                _uiState.update {
                    it.copy(
                        billingAvailable = priceMap.isNotEmpty(),
                        isLoading = false,
                        formattedPrices = priceMap
                    )
                }
            } else {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun queryPurchases(userInitiatedRestore: Boolean = false) {
        if (!billingClient.isReady) {
            if (userInitiatedRestore) {
                _uiState.update { it.copy(statusMessage = "Play Store billing is currently unavailable offline.") }
            }
            return
        }
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        billingClient.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val ownedSkus = mutableSetOf<String>()
                purchases.forEach { purchase ->
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                        ownedSkus.addAll(purchase.products)
                        acknowledgeIfNeeded(purchase)
                    }
                }
                scope.launch {
                    prefs.updateEntitlements(ownedSkus)
                }
                if (userInitiatedRestore) {
                    val msg = if (ownedSkus.isEmpty()) {
                        "No previous purchases found on this Google Play account."
                    } else {
                        "Restored ${ownedSkus.size} purchase(s)!"
                    }
                    _uiState.update { it.copy(statusMessage = msg) }
                }
            } else if (userInitiatedRestore) {
                _uiState.update { it.copy(statusMessage = "Could not restore purchases right now.") }
            }
        }
    }

    fun launchPurchase(activity: Activity, sku: String) {
        if (!billingClient.isReady) {
            _uiState.update { it.copy(statusMessage = "Google Play Billing is unavailable offline.") }
            return
        }
        val details = productDetailsMap[sku]
        if (details == null) {
            _uiState.update { it.copy(statusMessage = "This pack is currently unavailable.") }
            return
        }
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .build()
                )
            )
            .build()
        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            handleBillingError(result.responseCode)
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases.orEmpty().forEach { purchase ->
                    when (purchase.purchaseState) {
                        Purchase.PurchaseState.PURCHASED -> {
                            acknowledgeIfNeeded(purchase)
                            scope.launch {
                                purchase.products.forEach { prefs.addEntitlement(it) }
                            }
                            _uiState.update { it.copy(statusMessage = "Purchase complete! Pack unlocked.") }
                        }
                        Purchase.PurchaseState.PENDING -> {
                            _uiState.update {
                                it.copy(statusMessage = "Purchase is pending approval. It will unlock once confirmed.")
                            }
                        }
                        else -> Unit
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _uiState.update { it.copy(statusMessage = "Purchase cancelled.") }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryPurchases()
                _uiState.update { it.copy(statusMessage = "You already own this pack! Restoring access.") }
            }
            else -> handleBillingError(result.responseCode)
        }
    }

    private fun handleBillingError(code: Int) {
        val msg = when (code) {
            BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
            BillingClient.BillingResponseCode.NETWORK_ERROR -> "Network unavailable. Connect to the internet to complete purchase."
            else -> "Could not complete purchase right now. Please try again later."
        }
        _uiState.update { it.copy(statusMessage = msg) }
    }

    private fun acknowledgeIfNeeded(purchase: Purchase) {
        if (!purchase.isAcknowledged) {
            val params = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.acknowledgePurchase(params) { /* handled silently */ }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun release() {
        runCatching { billingClient.endConnection() }
    }
}
