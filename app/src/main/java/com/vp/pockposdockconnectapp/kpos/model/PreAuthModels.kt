package com.vp.pockposdockconnectapp.kpos.model

/**
 * KPOS Pre-Authorization API Models - Pre-auth operations
 */

// =============================================================================
// Pre-Authorization (預授權) - POST /v2/pos/preauth
// =============================================================================

/**
 * Request for initiating a pre-authorization
 */
data class PreAuthRequest(
    val outTradeNo: String,                     // Unique merchant order number
    val payAmount: String,                      // Format: 000000000100 (in smallest currency unit)
    val payCurrency: String = "344",            // HKD only currently
    val description: String? = null,
    val callbackUrl: String? = null,
    val includeReceipt: Boolean? = null,
    val remark: String? = null
) {
    companion object {
        /**
         * Create a pre-auth request with amount in cents
         */
        fun create(
            outTradeNo: String,
            amountCents: Long,
            callbackUrl: String? = null
        ): PreAuthRequest {
            return PreAuthRequest(
                outTradeNo = outTradeNo,
                payAmount = amountCents.toString().padStart(12, '0'),
                callbackUrl = callbackUrl
            )
        }
    }
}

// =============================================================================
// Pre-Authorization Adjustment (預授權追加) - POST /v2/pos/preauth/adjustment
// =============================================================================

/**
 * Request for adjusting (increasing) a pre-authorization amount
 */
data class PreAuthAdjustmentRequest(
    val outTradeNo: String,                     // New unique order number
    val refNo: String,                          // Reference number from original pre-auth
    val commitTime: Long,                       // Original transaction commit time (UTC ms)
    val adjustAmount: String,                   // Amount to add (Format: 000000000100)
    val callbackUrl: String? = null,
    val includeReceipt: Boolean? = null
) {
    companion object {
        /**
         * Create a pre-auth adjustment request
         */
        fun create(
            outTradeNo: String,
            refNo: String,
            commitTime: Long,
            adjustAmountCents: Long,
            callbackUrl: String? = null
        ): PreAuthAdjustmentRequest {
            return PreAuthAdjustmentRequest(
                outTradeNo = outTradeNo,
                refNo = refNo,
                commitTime = commitTime,
                adjustAmount = adjustAmountCents.toString().padStart(12, '0'),
                callbackUrl = callbackUrl
            )
        }
    }
}

// =============================================================================
// Pre-Authorization Cancel (預授權撤銷) - POST /v2/pos/preauth/cancel
// =============================================================================

/**
 * Request for cancelling a pre-authorization (before completion)
 */
data class PreAuthCancelRequest(
    val outTradeNo: String,                     // New unique order number
    val refNo: String,                          // Reference number from original pre-auth
    val commitTime: Long,                       // Original transaction commit time (UTC ms)
    val managerPassword: String,                // RSA encrypted (required)
    val callbackUrl: String? = null,
    val includeReceipt: Boolean? = null
)

// =============================================================================
// Pre-Authorization Complete (預授權完成) - POST /v2/pos/preauth/complete
// =============================================================================

/**
 * Request for completing a pre-authorization (actual charge)
 */
data class PreAuthCompleteRequest(
    val outTradeNo: String,                     // New unique order number
    val refNo: String,                          // Reference number from original pre-auth
    val commitTime: Long,                       // Original transaction commit time (UTC ms)
    val completeAmount: String,                 // Final charge amount (Format: 000000000100)
    val managerPassword: String,                // RSA encrypted (required)
    val callbackUrl: String? = null,
    val includeReceipt: Boolean? = null
) {
    companion object {
        /**
         * Create a pre-auth complete request
         */
        fun create(
            outTradeNo: String,
            refNo: String,
            commitTime: Long,
            completeAmountCents: Long,
            managerPassword: String,
            callbackUrl: String? = null
        ): PreAuthCompleteRequest {
            return PreAuthCompleteRequest(
                outTradeNo = outTradeNo,
                refNo = refNo,
                commitTime = commitTime,
                completeAmount = completeAmountCents.toString().padStart(12, '0'),
                managerPassword = managerPassword,
                callbackUrl = callbackUrl
            )
        }
    }
}

// =============================================================================
// Pre-Authorization Complete Cancel (預授權完成撤銷) - POST /v2/pos/preauth/complete/cancel
// =============================================================================

/**
 * Request for cancelling a pre-authorization completion
 */
data class PreAuthCompleteCancelRequest(
    val outTradeNo: String,                     // New unique order number
    val refNo: String,                          // Reference number from original pre-auth complete
    val commitTime: Long,                       // Original transaction commit time (UTC ms)
    val managerPassword: String,                // RSA encrypted (required)
    val callbackUrl: String? = null,
    val includeReceipt: Boolean? = null
)
