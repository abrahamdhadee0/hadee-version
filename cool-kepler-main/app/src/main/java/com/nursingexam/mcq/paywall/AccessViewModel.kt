package com.nursingexam.mcq.paywall

import android.app.Activity
import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.google.android.gms.tasks.Task
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.MessageDigest
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class AccessUiState(
    /** Product ids of the packs this account owns. */
    val owned: Set<String> = emptySet(),
    /** Price text from Google Play, per product id. */
    val prices: Map<String, String> = emptyMap(),
    val busy: Boolean = false,
    val message: String? = null,
    val messageIsError: Boolean = false
)

/**
 * Which packs the signed-in account owns, and the "one account, one active phone" rule.
 *
 * - Purchases are made with Google Play Billing and then checked by our server with Google.
 *   The app never decides on its own that something was paid for.
 * - Every sign-in claims this phone as the active one. Any other phone is told it is no longer
 *   active the next time it checks (on opening the app and every minute while it is open) and signs out.
 * - The list of owned packs is cached for [OFFLINE_GRACE_MS] so unlocked tests still work offline.
 */
class AccessViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("access_prefs", Context.MODE_PRIVATE)
    private val functions = FirebaseFunctions.getInstance(REGION)

    private val _state = MutableStateFlow(AccessUiState())
    val state: StateFlow<AccessUiState> = _state.asStateFlow()

    private var uid: String? = null
    private var pendingClaim = false
    private var onReplaced: (() -> Unit)? = null
    private val syncLock = Mutex()
    private val productDetails = HashMap<String, ProductDetails>()

    /** A random id for this install. Not the Android ID, not tied to the person. */
    private val deviceId: String by lazy {
        prefs.getString(KEY_DEVICE, null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString(KEY_DEVICE, it).apply()
        }
    }

    private val billing: BillingClient = BillingClient.newBuilder(app)
        .setListener { result, purchases -> onPurchasesUpdated(result, purchases) }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    override fun onCleared() {
        if (billing.isReady) billing.endConnection()
        super.onCleared()
    }

    // ---- who is signed in -----------------------------------------------------------------

    /**
     * Called whenever the signed-in account changes. [fresh] means the person just signed in on this
     * phone, which makes this phone the active one.
     */
    fun bind(newUid: String?, fresh: Boolean, onReplaced: () -> Unit, onClaimed: () -> Unit) {
        this.onReplaced = onReplaced
        if (newUid == null) {
            uid = null
            pendingClaim = false
            _state.update { AccessUiState(prices = it.prices) }
            return
        }
        if (uid != newUid) {
            uid = newUid
            _state.update { it.copy(owned = loadCache(newUid), message = null) }
        }
        if (fresh) {
            pendingClaim = true // set before anything else can sync, so a check can't sign us out first
            viewModelScope.launch {
                runSync()
                if (!pendingClaim) onClaimed()
            }
        }
    }

    /** Check with the server now (opening the app, coming back to it, once a minute). */
    fun refresh() {
        if (uid == null) return
        viewModelScope.launch { runSync() }
    }

    private suspend fun runSync() = syncLock.withLock {
        val u = uid ?: return@withLock
        val claim = pendingClaim
        try {
            val res = call("sync", mapOf("deviceId" to deviceId, "claim" to claim))
            if (claim) pendingClaim = false
            if (res["active"] == false) {
                onReplaced?.invoke() // another phone signed in: this one signs out
                return@withLock
            }
            val packs = ownedFrom(res)
            saveCache(u, packs)
            _state.update { it.copy(owned = packs) }
            recoverUnacknowledged()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Offline or server trouble: keep what we have; we try again at the next check.
        }
    }

    // ---- buying ---------------------------------------------------------------------------

    fun loadPrices() {
        viewModelScope.launch {
            try {
                if (ensureConnected()) queryProducts()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    fun buy(activity: Activity, productId: String) {
        val u = uid ?: return say("Sign in to buy a pack.", error = true)
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null) }
            try {
                if (!ensureConnected()) return@launch say("Google Play isn't available right now. Try again later.", error = true)
                if (productDetails[productId] == null) queryProducts()
                val details = productDetails[productId]
                    ?: return@launch say("This pack isn't available to buy right now.", error = true)
                val params = BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(
                        listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details).build())
                    )
                    .setObfuscatedAccountId(obfuscatedAccountId(u))
                    .build()
                val result = billing.launchBillingFlow(activity, params)
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    say("Couldn't open the payment screen. Try again.", error = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                say("Something went wrong. Please try again.", error = true)
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /** Re-check Google Play for packs bought with this Google account and link them to this sign-in. */
    fun restore() {
        if (uid == null) return say("Sign in to restore purchases.", error = true)
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null) }
            try {
                runSync()
                if (!ensureConnected()) return@launch say("Google Play isn't available right now. Try again later.", error = true)
                val purchases = queryOwnedPurchases()
                val before = _state.value.owned
                var problem: String? = null
                for (p in purchases) for (productId in p.products) {
                    if (!PackCatalog.isProductId(productId) || productId in _state.value.owned) continue
                    problem = verify(productId, p.purchaseToken) ?: problem
                }
                val gained = _state.value.owned - before
                when {
                    gained.isNotEmpty() -> say("Restored ${gained.size} pack${if (gained.size == 1) "" else "s"}.")
                    problem != null -> say(problem, error = true)
                    _state.value.owned.isNotEmpty() -> say("Your packs are up to date.")
                    else -> say("Nothing to restore for this Google account.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                say("Couldn't restore right now. Check your connection and try again.", error = true)
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    // ---- billing internals ----------------------------------------------------------------

    private fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> viewModelScope.launch {
                _state.update { it.copy(busy = true) }
                var problem: String? = null
                var pending = false
                for (p in purchases.orEmpty()) {
                    if (p.purchaseState == Purchase.PurchaseState.PENDING) { pending = true; continue }
                    if (p.purchaseState != Purchase.PurchaseState.PURCHASED) continue
                    for (productId in p.products) {
                        if (PackCatalog.isProductId(productId)) problem = verify(productId, p.purchaseToken) ?: problem
                    }
                }
                _state.update { it.copy(busy = false) }
                when {
                    problem != null -> say(problem, error = true)
                    pending -> say("Your payment is pending. The pack unlocks as soon as it completes.")
                    else -> say("Unlocked. Thank you!")
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> restore()
            else -> say("The payment didn't go through. You haven't been charged.", error = true)
        }
    }

    /** Asks the server to check this purchase with Google. Returns an error message, or null on success. */
    private suspend fun verify(productId: String, token: String): String? = try {
        val res = call("verifyPurchase", mapOf("deviceId" to deviceId, "productId" to productId, "purchaseToken" to token))
        val packs = ownedFrom(res)
        uid?.let { saveCache(it, packs) }
        _state.update { it.copy(owned = packs) }
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseFunctionsException) {
        when {
            e.code == FirebaseFunctionsException.Code.FAILED_PRECONDITION -> {
                onReplaced?.invoke()
                "This account is active on another phone."
            }
            e.code == FirebaseFunctionsException.Code.ALREADY_EXISTS ||
                e.code == FirebaseFunctionsException.Code.PERMISSION_DENIED ->
                "That purchase belongs to a different account, so it can't be used here."
            e.code == FirebaseFunctionsException.Code.UNAVAILABLE -> "Couldn't reach the server. Check your connection and try Restore purchase."
            else -> "We couldn't confirm the purchase yet. If you were charged, tap Restore purchase."
        }
    } catch (_: Exception) {
        "We couldn't confirm the purchase yet. If you were charged, tap Restore purchase."
    }

    /** Purchases made but never confirmed with the server (for example the app was closed): finish them quietly. */
    private suspend fun recoverUnacknowledged() {
        try {
            if (!ensureConnected()) return
            for (p in queryOwnedPurchases()) {
                if (p.isAcknowledged || p.purchaseState != Purchase.PurchaseState.PURCHASED) continue
                for (productId in p.products) {
                    if (PackCatalog.isProductId(productId) && productId !in _state.value.owned) verify(productId, p.purchaseToken)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    private suspend fun queryOwnedPurchases(): List<Purchase> {
        val result = billing.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        )
        return result.purchasesList
    }

    private suspend fun queryProducts() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                PackCatalog.packs.map {
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(it.productId)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                }
            )
            .build()
        val result = billing.queryProductDetails(params)
        val list = result.productDetailsList.orEmpty()
        list.forEach { productDetails[it.productId] = it }
        _state.update { s ->
            s.copy(prices = s.prices + list.mapNotNull { d ->
                d.oneTimePurchaseOfferDetails?.formattedPrice?.let { d.productId to it }
            })
        }
    }

    private suspend fun ensureConnected(): Boolean {
        if (billing.isReady) return true
        return suspendCancellableCoroutine { cont ->
            billing.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (cont.isActive) cont.resume(result.responseCode == BillingClient.BillingResponseCode.OK)
                }

                override fun onBillingServiceDisconnected() {
                    if (cont.isActive) cont.resume(false)
                }
            })
        }
    }

    // ---- server + cache -------------------------------------------------------------------

    private suspend fun call(name: String, data: Map<String, Any>): Map<*, *> {
        val result = functions.getHttpsCallable(name).call(data).awaitTask()
        return result.data as? Map<*, *> ?: emptyMap<Any, Any>()
    }

    private fun ownedFrom(res: Map<*, *>): Set<String> =
        (res["packs"] as? List<*>).orEmpty().filterIsInstance<String>().filter { PackCatalog.isProductId(it) }.toSet()

    private fun loadCache(u: String): Set<String> {
        val last = prefs.getLong("sync_$u", 0L)
        if (System.currentTimeMillis() - last > OFFLINE_GRACE_MS) return emptySet()
        return prefs.getStringSet("owned_$u", emptySet()).orEmpty().filter { PackCatalog.isProductId(it) }.toSet()
    }

    private fun saveCache(u: String, packs: Set<String>) {
        prefs.edit().putStringSet("owned_$u", packs).putLong("sync_$u", System.currentTimeMillis()).apply()
    }

    private fun say(text: String, error: Boolean = false) {
        _state.update { it.copy(message = text, messageIsError = error) }
    }

    companion object {
        /** Must match REGION in functions/index.js. */
        const val REGION = "asia-south1"
        /** Unlocked packs keep working offline for this long after the last successful check. */
        const val OFFLINE_GRACE_MS = 7L * 24 * 60 * 60 * 1000
        private const val KEY_DEVICE = "device_id"

        /** Must match obfuscatedAccountId() in functions/logic.js. */
        fun obfuscatedAccountId(uid: String): String =
            MessageDigest.getInstance("SHA-256").digest("nursingmcq:$uid".toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
    }
}

private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { task ->
        if (task.isSuccessful) cont.resume(task.result)
        else cont.resumeWithException(task.exception ?: IllegalStateException("Task failed"))
    }
}
