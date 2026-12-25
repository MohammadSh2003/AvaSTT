package com.example.domain

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.ActivityResultRegistry
import com.example.BuildConfig
import ir.myket.billingclient.IabHelper

/**
 * Myket in-app billing implementation powered by myket-billing-client 1.19.
 * Included ONLY when building with -PtargetStore=myket.
 */
class StoreBillingManager(private val context: Context) {

    private var helper: IabHelper? = null
    private var isSetupDone = false
    private var isSettingUp = false

    private fun getOrCreateHelper(): IabHelper? {
        val rsaKey = BuildConfig.STORE_RSA_PUBLIC_KEY.trim()
        if (rsaKey.isEmpty()) return null
        return helper ?: IabHelper(context.applicationContext, rsaKey).also { helper = it }
    }

    fun isConfigured(): Boolean = BuildConfig.STORE_RSA_PUBLIC_KEY.isNotBlank()

    fun connectAndRestore(
        onAlreadyPurchased: () -> Unit,
        onError: ((String) -> Unit)? = null
    ) {
        if (!isMyketInstalled(context)) return
        val client = getOrCreateHelper() ?: return
        if (isSetupDone) {
            queryOwnedProducts(client, onAlreadyPurchased, onError)
            return
        }
        if (isSettingUp) return
        isSettingUp = true
        client.startSetup { result ->
            isSettingUp = false
            if (result.isSuccess) {
                isSetupDone = true
                queryOwnedProducts(client, onAlreadyPurchased, onError)
            } else {
                onError?.invoke(result.message ?: "اتصال به مایکت برقرار نشد.")
            }
        }
    }

    private fun queryOwnedProducts(
        client: IabHelper,
        onAlreadyPurchased: () -> Unit,
        onError: ((String) -> Unit)?
    ) {
        try {
            client.queryInventoryAsync(
                false,
                listOf(StoreBillingConstants.SKU_FULL_UNLOCK)
            ) { result, inventory ->
                if (result.isFailure || inventory == null) {
                    onError?.invoke(result.message ?: "بررسی خریدهای قبلی ناموفق بود.")
                    return@queryInventoryAsync
                }
                val purchase = inventory.getPurchase(StoreBillingConstants.SKU_FULL_UNLOCK)
                if (purchase != null) {
                    onAlreadyPurchased()
                }
            }
        } catch (e: Exception) {
            onError?.invoke(e.localizedMessage ?: "بررسی خریدهای قبلی ناموفق بود.")
        }
    }

    fun purchaseFullUnlock(
        activity: Activity?,
        registry: ActivityResultRegistry?,
        onResult: (StorePurchaseResult) -> Unit
    ) {
        if (activity == null) {
            onResult(StorePurchaseResult.Error("خطا در شروع پنجره پرداخت مایکت."))
            return
        }

        if (!isMyketInstalled(context)) {
            onResult(
                StorePurchaseResult.StoreNotInstalled(
                    "اپلیکیشن مایکت روی این دستگاه نصب نیست. برای خرید نسخه کامل (۷۵,۰۰۰ تومان)، ابتدا مایکت را نصب کنید."
                )
            )
            return
        }

        val client = getOrCreateHelper()
        if (client == null) {
            onResult(
                StorePurchaseResult.Error(
                    "کلید عمومی پرداخت مایکت در این بیلد تنظیم نشده است. لطفاً مقدار MYKET_RSA_PUBLIC_KEY را در GitHub Secrets ثبت کنید."
                )
            )
            return
        }

        if (isSetupDone) {
            launchMyketPurchase(client, activity, onResult)
        } else {
            if (isSettingUp) {
                onResult(StorePurchaseResult.Launched("در حال اتصال به مایکت، لطفاً لحظه‌ای صبر کنید..."))
                return
            }
            isSettingUp = true
            client.startSetup { result ->
                isSettingUp = false
                if (result.isSuccess) {
                    isSetupDone = true
                    launchMyketPurchase(client, activity, onResult)
                } else {
                    onResult(
                        StorePurchaseResult.Error(
                            "اتصال به سرویس پرداخت مایکت برقرار نشد: ${result.message.orEmpty()}"
                        )
                    )
                }
            }
        }
    }

    private fun launchMyketPurchase(
        client: IabHelper,
        activity: Activity,
        onResult: (StorePurchaseResult) -> Unit
    ) {
        try {
            client.launchPurchaseFlow(
                activity,
                StoreBillingConstants.SKU_FULL_UNLOCK,
                { result, purchase ->
                    if (result.isFailure || purchase == null) {
                        val msg = if (result.response == IabHelper.IABHELPER_USER_CANCELLED) {
                            "خرید لغو شد."
                        } else {
                            "پرداخت انجام نشد: ${result.message.orEmpty()}"
                        }
                        onResult(StorePurchaseResult.Error(msg))
                        return@launchPurchaseFlow
                    }
                    if (purchase.sku == StoreBillingConstants.SKU_FULL_UNLOCK) {
                        onResult(
                            StorePurchaseResult.Purchased(
                                "خرید با موفقیت انجام شد و نسخه کامل آوا به‌صورت دائمی فعال شد."
                            )
                        )
                    } else {
                        onResult(
                            StorePurchaseResult.Error("محصول خریداری‌شده با شناسه نسخه کامل مطابقت ندارد.")
                        )
                    }
                },
                ""
            )
        } catch (e: Exception) {
            onResult(
                StorePurchaseResult.Error(
                    "خطا در شروع خرید مایکت: ${e.localizedMessage.orEmpty()}"
                )
            )
        }
    }

    fun handleActivityResult(requestCode: Int, resultCode: Int, data: Intent?): Boolean = false

    fun disconnect() {
        try {
            helper?.dispose()
        } catch (_: Exception) {
        } finally {
            helper = null
            isSetupDone = false
            isSettingUp = false
        }
    }

    companion object {
        private const val MYKET_PACKAGE = "ir.mservices.market"

        fun isMyketInstalled(context: Context): Boolean {
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(
                        MYKET_PACKAGE,
                        PackageManager.PackageInfoFlags.of(0)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(MYKET_PACKAGE, 0)
                }
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
        }
    }
}
