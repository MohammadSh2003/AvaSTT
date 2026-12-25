package com.example.domain

sealed interface StorePurchaseResult {
    data class Launched(val message: String) : StorePurchaseResult
    data class Purchased(val message: String) : StorePurchaseResult
    data class StoreNotInstalled(val message: String) : StorePurchaseResult
    data class Error(val message: String) : StorePurchaseResult
}

object StoreBillingConstants {
    const val SKU_FULL_UNLOCK = "ava_stt_full_unlock"
    const val PRICE_TOMAN = 75_000
}
