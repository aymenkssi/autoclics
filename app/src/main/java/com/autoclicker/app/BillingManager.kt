package com.autoclicker.app

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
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

/**
 * Achat unique « Takbiss Pro » (version payante) via Google Play Billing.
 *  - au démarrage : récupère le prix et revérifie les achats (restauration automatique)
 *  - buy() : ouvre la fenêtre de paiement Google Play
 * Le résultat est enregistré dans Prefs.isPro et signalé par onChanged().
 */
class BillingManager(
    context: Context,
    private val prefs: Prefs,
    private val onChanged: () -> Unit,
) : PurchasesUpdatedListener {

    private val main = Handler(Looper.getMainLooper())
    private var product: ProductDetails? = null

    /** Prix affiché (ex. « 2,99 € »), null tant que Google Play ne l'a pas fourni. */
    var price: String? = null
        private set

    private val client = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    fun start() {
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode != BillingClient.BillingResponseCode.OK) return
                queryProduct()
                refreshPurchases()
            }
            override fun onBillingServiceDisconnected() {}
        })
    }

    fun end() = client.endConnection()

    val isReady: Boolean get() = product != null

    private fun queryProduct() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(BuildConfig.PRO_PRODUCT_ID)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            )).build()
        client.queryProductDetailsAsync(params) { result, details ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) return@queryProductDetailsAsync
            product = details.productDetailsList.firstOrNull()
            price = product?.oneTimePurchaseOfferDetails?.formattedPrice
            main.post(onChanged)
        }
    }

    /** Revérifie les achats auprès de Google Play (achat sur un autre appareil, remboursement…). */
    fun refreshPurchases() {
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        client.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) return@queryPurchasesAsync
            handle(purchases, fromQuery = true)
        }
    }

    fun buy(activity: Activity): Boolean {
        val p = product ?: return false
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(
                BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(p).build()
            )).build()
        return client.launchBillingFlow(activity, params).responseCode == BillingClient.BillingResponseCode.OK
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> handle(purchases.orEmpty(), fromQuery = false)
            // Déjà acheté (ex. réinstallation) : on revérifie pour réactiver Takbiss.
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> refreshPurchases()
            else -> Unit
        }
    }

    private fun handle(purchases: List<Purchase>, fromQuery: Boolean) {
        val proPurchase = purchases.firstOrNull {
            BuildConfig.PRO_PRODUCT_ID in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED
        }
        if (proPurchase != null) {
            prefs.isPro = true
            // Un achat non confirmé sous 3 jours est remboursé automatiquement par Google Play.
            if (!proPurchase.isAcknowledged) {
                client.acknowledgePurchase(
                    AcknowledgePurchaseParams.newBuilder().setPurchaseToken(proPurchase.purchaseToken).build()
                ) { }
            }
        } else if (fromQuery) {
            // La liste complète ne contient plus Takbiss : achat remboursé ou annulé.
            prefs.isPro = false
        }
        main.post(onChanged)
    }
}
