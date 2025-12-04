package com.vp.pockposdockconnectapp.kpos.model

import com.vp.pockposdockconnectapp.kpos.KPosEnums.PaymentType

/**
 * KPOS Sales API Models - Standard transaction operations
 */

// =============================================================================
// Sales (消費交易) - POST /v2/pos/sales
// =============================================================================

/**
 * Request for initiating a sale transaction
 */
data class SalesRequest(
    val outTradeNo: String,                     // Unique merchant order number
    val payAmount: String,                      // Format: 000000000100 (in smallest currency unit)
    val payCurrency: String = "344",            // HKD only currently
    val tipsAmount: String = "000000000000",    // Tips amount
    val memberCode: String? = null,
    val description: String? = null,
    val paymentType: Long? = null,              // 1: Card, 2: QR Forward, etc.
    val callbackUrl: String? = null,
    val qrCodeContent: String? = null,          // Required for reverse scan in Kiosk mode
    val includeReceipt: Boolean? = null,
    val hideRetryButton: Boolean? = null,
    val remark: String? = null,
    val discountAmount: String? = null,
    val discountDescription: String? = null,
    val frontCamera: Boolean? = null            // Use front camera for QR reverse scan
) {
    companion object {
        /**
         * Create a simple sales request with amount in cents
         */
        fun simple(
            outTradeNo: String,
            amountCents: Long,
            tipAmountCents: Long? = null,
            callbackUrl: String? = null
        ): SalesRequest {
            return SalesRequest(
                outTradeNo = outTradeNo,
                payAmount = amountCents.toString().padStart(12, '0'),
                tipsAmount = tipAmountCents?.toString()?.padStart(12, '0') ?: "000000000000",
                callbackUrl = callbackUrl
            )
        }

        /**
         * Create a sales request with specific payment type
         */
        fun withPaymentType(
            outTradeNo: String,
            amountCents: Long,
            paymentType: PaymentType,
            callbackUrl: String? = null
        ): SalesRequest {
            return SalesRequest(
                outTradeNo = outTradeNo,
                payAmount = amountCents.toString().padStart(12, '0'),
                paymentType = paymentType.value,
                callbackUrl = callbackUrl
            )
        }
    }
}

// =============================================================================
// Sales Cancel/Void (撤銷交易) - POST /v2/pos/sales/cancel
// =============================================================================

/**
 * Request for voiding a transaction (same-day, before settlement)
 */
data class SalesCancelRequest(
    val outTradeNo: String,                     // New unique order number for this void
    val originOutTradeNo: String,               // Original transaction order number
    val callbackUrl: String? = null,
    val includeReceipt: Boolean? = null,
    val managerPassword: String? = null         // RSA encrypted manager password
)

// =============================================================================
// Sales Refund (退款交易) - POST /v2/pos/sales/refund
// =============================================================================

/**
 * Request for refunding a transaction (after settlement)
 */
data class SalesRefundRequest(
    val outTradeNo: String,                     // New unique order number for this refund
    val refundType: Long,                       // 1: Card, 2: QR Code
    val managerPassword: String,                // RSA encrypted (required)
    val transactionNo: String? = null,          // Required for QR code refunds
    val refNo: String? = null,                  // Required for card refunds
    val commitTime: Long? = null,               // Required for card refunds (UTC ms)
    val refundAmount: String? = null,           // Partial refund amount
    val callbackUrl: String? = null,
    val includeReceipt: Boolean? = null
) {
    companion object {
        /**
         * Create a card refund request
         */
        fun forCard(
            outTradeNo: String,
            refNo: String,
            commitTime: Long,
            managerPassword: String,
            refundAmountCents: Long? = null,
            callbackUrl: String? = null
        ): SalesRefundRequest {
            return SalesRefundRequest(
                outTradeNo = outTradeNo,
                refundType = 1,
                refNo = refNo,
                commitTime = commitTime,
                managerPassword = managerPassword,
                refundAmount = refundAmountCents?.toString()?.padStart(12, '0'),
                callbackUrl = callbackUrl
            )
        }

        /**
         * Create a QR code refund request
         */
        fun forQrCode(
            outTradeNo: String,
            transactionNo: String,
            managerPassword: String,
            refundAmountCents: Long? = null,
            callbackUrl: String? = null
        ): SalesRefundRequest {
            return SalesRefundRequest(
                outTradeNo = outTradeNo,
                refundType = 2,
                transactionNo = transactionNo,
                managerPassword = managerPassword,
                refundAmount = refundAmountCents?.toString()?.padStart(12, '0'),
                callbackUrl = callbackUrl
            )
        }
    }
}

// =============================================================================
// Sales Close (關閉交易) - POST /v2/pos/sales/close
// =============================================================================

/**
 * Request for closing/cancelling an in-progress transaction
 */
data class SalesCloseRequest(
    val outTradeNo: String
)

// =============================================================================
// Query Transaction (查詢交易) - GET /v2/pos/query
// =============================================================================

/**
 * Request for querying transaction status
 */
data class QueryRequest(
    val outTradeNo: String? = null,
    val refNo: String? = null,
    val remote: Boolean? = null,                // Query cloud data for QR transactions
    val includeReceipt: Boolean? = null
) {
    /**
     * Convert to query parameters map
     */
    fun toQueryParams(): Map<String, String> {
        return buildMap {
            outTradeNo?.let { put("outTradeNo", it) }
            refNo?.let { put("refNo", it) }
            remote?.let { put("remote", it.toString()) }
            includeReceipt?.let { put("includeReceipt", it.toString()) }
        }
    }
}
