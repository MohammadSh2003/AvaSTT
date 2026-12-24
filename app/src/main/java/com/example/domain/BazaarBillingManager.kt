package com.example.domain

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.ActivityResultRegistry
import com.example.BuildConfig
import ir.cafebazaar.poolakey.Connection
import ir.cafebazaar.poolakey.ConnectionState
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.request.PurchaseRequest

sealed interface BazaarPurchaseResult {
    data class Launched(val message: String) : BazaarPurchaseResult
    data class Purchased(val message: String) : BazaarPurchaseResult
    data class BazaarNotInstalled(val message: String) : BazaarPurchaseResult
    data class Error(val message: String) : BazaarPurchaseResult
}

/**
 * Real Cafe Bazaar in-app billing integration powered by Poolakey 2.3.0.
 *
 * The RSA public key is injected at build time via BuildConfig.BAZAAR_RSA_PUBLIC_KEY
 * (configured via the BAZAAR_RSA_PUBLIC_KEY GitHub Secret / CI environment variable)
 * so no key material is committed to the public repository.
 */
class BazaarBillingManager(private val context: Context) {

    private var payment: Payment? = null
    private var connection: Connection? = null

    private fun getOrCreatePayment(): Payment? {
        val rsaKey = BuildConfig.BAZAAR_RSA_PUBLIC_KEY.trim()
        if (rsaKey.isEmpty()) return null
        return payment ?: Payment(
            context = context.applicationContext,
            config = PaymentConfiguration(
                localSecurityCheck = SecurityCheck.Enable(rsaPublicKey = rsaKey)
            )
        ).also { payment = it }
    }

    private fun isConnected(): Boolean = connection?.getState() == ConnectionState.Connected

    fun isConfigured(): Boolean = BuildConfig.BAZAAR_RSA_PUBLIC_KEY.isNotBlank()

    /**
     * Connects to Cafe Bazaar billing and checks whether the user already owns SKU_FULL_UNLOCK
     * (handles reinstalls and device changes automatically).
     */
    fun connectAndRestore(
        onAlreadyPurchased: () -> Unit,
        onError: ((String) -> Unit)? = null
    ) {
        if (!isCafeBazaarInstalled(context)) return
        val client = getOrCreatePayment() ?: return
        if (isConnected()) {
            queryOwnedProducts(client, onAlreadyPurchased, onError)
            return
        }
        connection = client.connect {
            connectionSucceed {
                queryOwnedProducts(client, onAlreadyPurchased, onError)
            }
            connectionFailed { throwable ->
                onError?.invoke(throwable.localizedMessage ?: "اتصال به کافه‌بازار برقرار نشد.")
            }
            disconnected {
                connection = null
            }
        }
    }

    private fun queryOwnedProducts(
        client: Payment,
        onAlreadyPurchased: () -> Unit,
        onError: ((String) -> Unit)?
    ) {
        client.getPurchasedProducts {
            querySucceed { purchasedList ->
                val ownsFullUnlock = purchasedList.any { it.productId == SKU_FULL_UNLOCK }
                if (ownsFullUnlock) {
                    onAlreadyPurchased()
                }
            }
            queryFailed { throwable ->
                onError?.invoke(throwable.localizedMessage ?: "بررسی خریدهای قبلی ناموفق بود.")
            }
        }
    }

    /**
     * Starts the Poolakey non-consumable purchase flow for SKU_FULL_UNLOCK (75,000 Toman).
     */
    fun purchaseFullUnlock(
        registry: ActivityResultRegistry,
        onResult: (BazaarPurchaseResult) -> Unit
    ) {
        if (!isCafeBazaarInstalled(context)) {
            onResult(
                BazaarPurchaseResult.BazaarNotInstalled(
                    "اپلیکیشن کافه‌بازار روی این دستگاه نصب نیست. برای خرید نسخه کامل (۷۵,۰۰۰ تومان)، ابتدا کافه‌بازار را نصب کنید."
                )
            )
            return
        }

        val client = getOrCreatePayment()
        if (client == null) {
            onResult(
                BazaarPurchaseResult.Error(
                    "کلید عمومی پرداخت کافه‌بازار در این بیلد تنظیم نشده است. لطفاً مقدار BAZAAR_RSA_PUBLIC_KEY را در GitHub Secrets ثبت کنید."
                )
            )
            return
        }

        if (isConnected()) {
            launchPoolakeyPurchase(client, registry, onResult)
        } else {
            connection = client.connect {
                connectionSucceed {
                    launchPoolakeyPurchase(client, registry, onResult)
                }
                connectionFailed { throwable ->
                    onResult(
                        BazaarPurchaseResult.Error(
                            "اتصال به سرویس پرداخت کافه‌بازار برقرار نشد: ${throwable.localizedMessage.orEmpty()}"
                        )
                    )
                }
                disconnected {
                    connection = null
                }
            }
        }
    }

    private fun launchPoolakeyPurchase(
        client: Payment,
        registry: ActivityResultRegistry,
        onResult: (BazaarPurchaseResult) -> Unit
    ) {
        val request = PurchaseRequest(
            productId = SKU_FULL_UNLOCK,
            payload = ""
        )
        client.purchaseProduct(
            registry = registry,
            request = request
        ) {
            purchaseFlowBegan {
                // UI handled by Cafe Bazaar billing sheet
            }
            failedToBeginFlow { throwable ->
                onResult(
                    BazaarPurchaseResult.Error(
                        "خطا در شروع خرید کافه‌بازار: ${throwable.localizedMessage.orEmpty()}"
                    )
                )
            }
            purchaseSucceed { purchaseInfo ->
                if (purchaseInfo.productId == SKU_FULL_UNLOCK) {
                    onResult(
                        BazaarPurchaseResult.Purchased(
                            "خرید با موفقیت انجام شد و نسخه کامل آوا به‌صورت دائمی فعال شد."
                        )
                    )
                } else {
                    onResult(
                        BazaarPurchaseResult.Error("محصول خریداری‌شده با شناسه نسخه کامل مطابقت ندارد.")
                    )
                }
            }
            purchaseCanceled {
                onResult(BazaarPurchaseResult.Error("خرید لغو شد."))
            }
            purchaseFailed { throwable ->
                onResult(
                    BazaarPurchaseResult.Error(
                        "پرداخت انجام نشد: ${throwable.localizedMessage.orEmpty()}"
                    )
                )
            }
        }
    }

    fun disconnect() {
        try {
            connection?.disconnect()
        } catch (_: Exception) {
        } finally {
            connection = null
        }
    }

    companion object {
        const val BAZAAR_PACKAGE = "com.farsitel.bazaar"
        const val SKU_FULL_UNLOCK = "ava_stt_full_unlock"
        const val PRICE_TOMAN = 75_000

        fun isCafeBazaarInstalled(context: Context): Boolean {
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(
                        BAZAAR_PACKAGE,
                        PackageManager.PackageInfoFlags.of(0)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(BAZAAR_PACKAGE, 0)
                }
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
        }
    }
}
