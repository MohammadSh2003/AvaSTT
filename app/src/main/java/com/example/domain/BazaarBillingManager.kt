package com.example.domain

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

sealed interface BazaarPurchaseResult {
    data class Launched(val message: String) : BazaarPurchaseResult
    data class BazaarNotInstalled(val message: String) : BazaarPurchaseResult
    data class Error(val message: String) : BazaarPurchaseResult
}

/**
 * Cafe Bazaar in-app purchase integration helper.
 *
 * Open-source builds compile cleanly without proprietary Bazaar credentials.
 * For production releases published on Cafe Bazaar, wire Poolakey (ir.cafebazaar.poolakey)
 * inside this class using your developer RSA public key from the Bazaar console
 * and product SKU `SKU_FULL_UNLOCK`.
 */
object BazaarBillingManager {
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

    fun launchPurchaseFlow(context: Context): BazaarPurchaseResult {
        if (!isCafeBazaarInstalled(context)) {
            return BazaarPurchaseResult.BazaarNotInstalled(
                "اپلیکیشن کافه‌بازار روی این دستگاه نصب نیست. برای خرید نسخه کامل (۷۵,۰۰۰ تومان)، ابتدا کافه‌بازار را نصب کنید."
            )
        }
        return try {
            // Opens app details/billing route inside Cafe Bazaar using the package ID
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("bazaar://details?id=${context.packageName}")
                setPackage(BAZAAR_PACKAGE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            BazaarPurchaseResult.Launched(
                "کافه‌بازار باز شد. پس از اتصال کلید RSA در بیلد نهایی (Poolakey)، خرید درون‌برنامه‌ای ۷۵,۰۰۰ تومانی به‌صورت خودکار تایید می‌شود."
            )
        } catch (e: Exception) {
            BazaarPurchaseResult.Error("خطا در باز کردن کافه‌بازار: ${e.localizedMessage.orEmpty()}")
        }
    }
}
