package com.calendarweather.app.premium

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single source of truth for verified premium entitlements.
 *
 * Security rule: no SharedPreferences boolean or user-editable flag can bypass
 * billing verification. Only entitlements verified by [BillingProvider] unlock features.
 */
class PremiumAccessRepository(
    private val billingProvider: BillingProvider = UnconfiguredBillingProvider()
) {
    private val _state = MutableStateFlow(
        PremiumEntitlementState(
            providerNameFa = billingProvider.providerNameFa,
            activeEntitlementIds = emptySet()
        )
    )
    val state: StateFlow<PremiumEntitlementState> = _state.asStateFlow()

    suspend fun refreshEntitlements() {
        _state.value = _state.value.copy(
            billingState = BillingConnectionState.Connecting,
            statusMessageFa = "در حال بررسی وضعیت سرویس پرداخت..."
        )
        val connection = billingProvider.connect()
        val entitlements = if (connection is BillingConnectionState.Connected) {
            billingProvider.queryActiveEntitlements()
        } else {
            emptySet()
        }
        val statusMsg = when (connection) {
            is BillingConnectionState.Connected -> if (entitlements.isNotEmpty()) {
                "اشتراک معتبر تأیید شد."
            } else {
                "اشتراک فعالی برای این حساب پیدا نشد."
            }
            is BillingConnectionState.Unavailable -> connection.reasonFa
            is BillingConnectionState.Disconnected -> "اتصال به سرویس پرداخت برقرار نیست."
            is BillingConnectionState.Connecting -> "در حال بررسی..."
        }
        _state.value = PremiumEntitlementState(
            billingState = connection,
            providerNameFa = billingProvider.providerNameFa,
            activeEntitlementIds = entitlements,
            lastCheckedAtMillis = System.currentTimeMillis(),
            statusMessageFa = statusMsg
        )
    }

    suspend fun requestPurchase(planId: String): PurchaseResult {
        val result = billingProvider.launchPurchase(planId)
        when (result) {
            is PurchaseResult.Success -> {
                _state.value = _state.value.copy(
                    activeEntitlementIds = result.verifiedEntitlementIds,
                    lastCheckedAtMillis = System.currentTimeMillis(),
                    statusMessageFa = "خرید از طریق سرویس پرداخت تأیید شد."
                )
            }
            is PurchaseResult.Unavailable -> {
                _state.value = _state.value.copy(
                    billingState = BillingConnectionState.Unavailable(result.reasonFa),
                    lastCheckedAtMillis = System.currentTimeMillis(),
                    statusMessageFa = result.reasonFa
                )
            }
            is PurchaseResult.Cancelled -> {
                _state.value = _state.value.copy(
                    statusMessageFa = "فرآیند خرید لغو شد."
                )
            }
            is PurchaseResult.Failed -> {
                _state.value = _state.value.copy(
                    statusMessageFa = result.reasonFa
                )
            }
        }
        return result
    }

    suspend fun restorePurchases(): RestoreResult {
        val result = billingProvider.restorePurchases()
        when (result) {
            is RestoreResult.Restored -> {
                _state.value = _state.value.copy(
                    activeEntitlementIds = result.activeEntitlementIds,
                    lastCheckedAtMillis = System.currentTimeMillis(),
                    statusMessageFa = if (result.activeEntitlementIds.isNotEmpty()) {
                        "خریدهای قبلی بازیابی و تأیید شدند."
                    } else {
                        "خرید فعالی برای بازیابی یافت نشد."
                    }
                )
            }
            is RestoreResult.Unavailable -> {
                _state.value = _state.value.copy(
                    billingState = BillingConnectionState.Unavailable(result.reasonFa),
                    lastCheckedAtMillis = System.currentTimeMillis(),
                    statusMessageFa = result.reasonFa
                )
            }
            is RestoreResult.Failed -> {
                _state.value = _state.value.copy(
                    lastCheckedAtMillis = System.currentTimeMillis(),
                    statusMessageFa = result.reasonFa
                )
            }
        }
        return result
    }

    fun release() {
        billingProvider.disconnect()
    }
}
