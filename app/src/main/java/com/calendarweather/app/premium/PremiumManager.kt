package com.calendarweather.app.premium

import kotlinx.coroutines.flow.StateFlow

/**
 * Facade queried by screens and navigation to check verified entitlement access.
 * Core free features never consult this manager.
 */
class PremiumManager(
    val repository: PremiumAccessRepository = PremiumAccessRepository()
) {
    val state: StateFlow<PremiumEntitlementState> = repository.state

    fun isFeatureUnlocked(
        feature: PremiumFeature,
        snapshot: PremiumEntitlementState = state.value
    ): Boolean =
        snapshot.activeEntitlementIds.contains(PLAN_ALL_ACCESS) ||
            snapshot.activeEntitlementIds.contains(feature.id)

    val hasVerifiedSubscription: Boolean
        get() = state.value.hasVerifiedSubscription

    fun lockReasonFa(feature: PremiumFeature): String = when {
        feature.requiresExternalBackend ->
            "این بخش در نسخه ویژه قرار دارد و همگام‌سازی/هوش مصنوعی آن پس از اتصال سرویس پرداخت و سرور امن فعال می‌شود."
        else ->
            "این قابلیت بخشی از نسخه ویژه است. امکان خرید و فعال‌سازی از طریق کافه‌بازار یا مایکت در نسخه‌های آینده اضافه خواهد شد."
    }

    suspend fun refreshEntitlements() = repository.refreshEntitlements()

    suspend fun restorePurchases(): RestoreResult = repository.restorePurchases()

    suspend fun requestPurchase(planId: String = PLAN_ALL_ACCESS): PurchaseResult =
        repository.requestPurchase(planId)

    fun release() = repository.release()

    companion object {
        const val PLAN_ALL_ACCESS = "calendarweather_premium_all"
    }
}
