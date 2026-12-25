package com.example.domain

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.result.ActivityResultRegistry

/**
 * Open-source GitHub edition billing manager.
 * Contains zero third-party store SDKs, package queries, or payment intents.
 */
class StoreBillingManager(@Suppress("UNUSED_PARAMETER") context: Context) {

    fun isConfigured(): Boolean = false

    fun connectAndRestore(
        onAlreadyPurchased: () -> Unit,
        onError: ((String) -> Unit)? = null
    ) {
        // GitHub edition is completely free and unlocked; no market connection is performed.
    }

    fun purchaseFullUnlock(
        activity: Activity?,
        registry: ActivityResultRegistry?,
        onResult: (StorePurchaseResult) -> Unit
    ) {
        onResult(
            StorePurchaseResult.Purchased(
                "نسخه متن‌باز گیت‌هاب بدون نیاز به پرداخت و به‌صورت کامل فعال است."
            )
        )
    }

    fun handleActivityResult(requestCode: Int, resultCode: Int, data: Intent?): Boolean = false

    fun disconnect() {
        // No-op
    }
}
