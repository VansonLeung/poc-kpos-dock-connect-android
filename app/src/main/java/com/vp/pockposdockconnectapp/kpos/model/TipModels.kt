package com.vp.pockposdockconnectapp.kpos.model

/**
 * KPOS Tip API Models - Tip adjustment operations
 */

// =============================================================================
// Tip Adjustment (小費調整) - POST /v2/pos/tip/adjustment
// =============================================================================

/**
 * Request for adjusting tips on an existing transaction
 */
data class TipAdjustmentRequest(
    val outTradeNo: String,                     // New unique order number for this adjustment
    val originOutTradeNo: String,               // Original transaction order number
    val tipsAmount: String,                     // Format: 000000000100 (in smallest currency unit)
    val callbackUrl: String? = null,
    val includeReceipt: Boolean? = null
) {
    companion object {
        /**
         * Create a tip adjustment request with amount in cents
         */
        fun create(
            outTradeNo: String,
            originOutTradeNo: String,
            tipAmountCents: Long,
            callbackUrl: String? = null
        ): TipAdjustmentRequest {
            return TipAdjustmentRequest(
                outTradeNo = outTradeNo,
                originOutTradeNo = originOutTradeNo,
                tipsAmount = tipAmountCents.toString().padStart(12, '0'),
                callbackUrl = callbackUrl
            )
        }
    }
}

// =============================================================================
// Tip Adjustment Cancel (小費調整撤銷) - POST /v2/pos/tip/adjustment/cancel
// =============================================================================

/**
 * Request for cancelling a tip adjustment
 */
data class TipAdjustmentCancelRequest(
    val outTradeNo: String,                     // New unique order number for this cancellation
    val originOutTradeNo: String,               // Original tip adjustment order number
    val callbackUrl: String? = null,
    val includeReceipt: Boolean? = null,
    val managerPassword: String? = null         // RSA encrypted manager password (optional)
)
