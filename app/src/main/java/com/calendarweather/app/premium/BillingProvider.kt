package com.calendarweather.app.premium

/**
 * Abstraction layer for future in-app billing stores (Cafe Bazaar, Myket, etc.).
 * Implementations must verify entitlements from the store backend before unlocking features.
 */
interface BillingProvider {
    val providerNameFa: String
    suspend fun connect(): BillingConnectionState
    suspend fun queryActiveEntitlements(): Set<String>
    suspend fun launchPurchase(featureOrPlanId: String): PurchaseResult
    suspend fun restorePurchases(): RestoreResult
    fun disconnect()
}

/**
 * Honest default implementation used when no billing SDK or store backend is configured.
 * Never simulates purchases, unlocks features, or reports fake success.
 */
class UnconfiguredBillingProvider : BillingProvider {

    override val providerNameFa: String = "در انتظار اتصال کافه‌بازار / مایکت"

    private val unavailableReason =
        "سرویس پرداخت درون‌برنامه‌ای (کافه‌بازار یا مایکت) هنوز متصل نشده است. فعال‌سازی اشتراک در نسخه‌های آینده ارائه می‌شود."

    override suspend fun connect(): BillingConnectionState =
        BillingConnectionState.Unavailable(unavailableReason)

    override suspend fun queryActiveEntitlements(): Set<String> = emptySet()

    override suspend fun launchPurchase(featureOrPlanId: String): PurchaseResult =
        PurchaseResult.Unavailable(unavailableReason)

    override suspend fun restorePurchases(): RestoreResult =
        RestoreResult.Unavailable(unavailableReason)

    override fun disconnect() = Unit
}
