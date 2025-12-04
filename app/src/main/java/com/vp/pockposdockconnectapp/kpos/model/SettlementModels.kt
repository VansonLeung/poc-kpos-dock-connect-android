package com.vp.pockposdockconnectapp.kpos.model

/**
 * KPOS Settlement API Models - Settlement and batch operations
 * 
 * API Reference: POST /v2/pos/settlement and GET /v2/pos/query/settlement
 */

// =============================================================================
// Settlement Request (結算) - POST /v2/pos/settlement
// =============================================================================

/**
 * Request for initiating a settlement (batch close)
 * 
 * API Fields:
 * - settlementReceipt: Boolean REQUIRED - 是否需要打印結算統計單
 * - detailsReceipt: Boolean REQUIRED - 是否需要打印交易明細
 * - autoSignIn: Boolean REQUIRED - 是否結算成功後自動簽到
 */
data class SettlementRequest(
    val settlementReceipt: Boolean = true,      // 是否需要打印結算統計單（默認：true）
    val detailsReceipt: Boolean = true,         // 是否需要打印交易明細（默認：true）
    val autoSignIn: Boolean = false             // 是否結算成功後自動簽到（默認：false）
) {
    companion object {
        /**
         * Create a settlement request with all receipts printed
         */
        fun withReceipts(autoSignIn: Boolean = false): SettlementRequest {
            return SettlementRequest(
                settlementReceipt = true,
                detailsReceipt = true,
                autoSignIn = autoSignIn
            )
        }

        /**
         * Create a settlement request without printing
         */
        fun silent(autoSignIn: Boolean = false): SettlementRequest {
            return SettlementRequest(
                settlementReceipt = false,
                detailsReceipt = false,
                autoSignIn = autoSignIn
            )
        }
    }
}

// =============================================================================
// Query Settlement (查詢結算) - GET /v2/pos/query/settlement
// =============================================================================

/**
 * Request for querying settlement data
 * GET /v2/pos/query/settlement
 * 
 * API Fields:
 * - previousBatch: Boolean - 是否查詢上一個批次結算數據，默認查詢當前批次數據
 */
data class QuerySettlementRequest(
    val previousBatch: Boolean = false          // 是否查詢上一個批次結算數據
) {
    /**
     * Convert to query parameters map
     */
    fun toQueryParams(): Map<String, String> {
        return if (previousBatch) {
            mapOf("previousBatch" to "true")
        } else {
            emptyMap()  // Default is current batch
        }
    }

    companion object {
        /**
         * Query current batch settlement data
         */
        fun currentBatch(): QuerySettlementRequest {
            return QuerySettlementRequest(previousBatch = false)
        }

        /**
         * Query previous batch settlement data
         */
        fun previousBatch(): QuerySettlementRequest {
            return QuerySettlementRequest(previousBatch = true)
        }
    }
}

// =============================================================================
// Settlement Response Data
// =============================================================================

/**
 * Extra information in settlement query response
 */
data class SettlementExtra(
    val kpayMerchantNo: String,                 // KPay商戶號（15位）
    val kpayTerminalNo: String,                 // KPay終端號（8位）
    val batchNo: String,                        // 批次號（6位）
    val kpayMerchantNameZH: String,             // KPay商戶門店中文名
    val kpayMerchantNameEN: String,             // KPay商戶門店英文名
    val settlementTime: Long                    // 結算時間戳（UTC毫秒），0表示尚未結算
)

/**
 * Settlement data per payment method
 */
data class SettlementMethodData(
    val payMethod: Long,                        // 支付方式
    val salesAmount: String,                    // 收款金額
    val salesCount: Int,                        // 收款次數
    val voidAmount: String,                     // 交易撤銷金額
    val voidCount: Int,                         // 交易撤銷筆數
    val refundAmount: String,                   // 交易退款金額
    val refundCount: Int,                       // 交易退款筆數
    // Pre-auth fields (only for card transactions with pre-auth enabled)
    val authCompleteAmount: String? = null,     // 預授權完成金額
    val authCompleteCount: Int? = null,         // 預授權完成筆數
    val authCompleteVoidAmount: String? = null, // 預授權完成撤銷金額
    val authCompleteVoidCount: Int? = null      // 預授權完成撤銷筆數
) {
    /**
     * Get the payment method as enum
     */
    val payMethodEnum: com.vp.pockposdockconnectapp.kpos.KPosEnums.PayMethod?
        get() = com.vp.pockposdockconnectapp.kpos.KPosEnums.PayMethod.fromValue(payMethod)
}

/**
 * Complete settlement query response data
 * 
 * Response structure:
 * {
 *   "code": 10000,
 *   "extra": { ... },
 *   "data": [ ... ]
 * }
 */
data class SettlementQueryResponse(
    val code: Int,
    val message: String? = null,
    val extra: SettlementExtra? = null,
    val data: List<SettlementMethodData>? = null
) {
    val isSuccess: Boolean get() = code == com.vp.pockposdockconnectapp.kpos.KPosEnums.ResponseCode.SUCCESS

    /**
     * Calculate total sales across all payment methods
     */
    fun getTotalSales(): Pair<Int, Double> {
        val count = data?.sumOf { it.salesCount } ?: 0
        val amount = data?.sumOf { it.salesAmount.toDoubleOrNull() ?: 0.0 } ?: 0.0
        return Pair(count, amount)
    }

    /**
     * Calculate total refunds across all payment methods
     */
    fun getTotalRefunds(): Pair<Int, Double> {
        val count = data?.sumOf { it.refundCount } ?: 0
        val amount = data?.sumOf { it.refundAmount.toDoubleOrNull() ?: 0.0 } ?: 0.0
        return Pair(count, amount)
    }

    /**
     * Calculate total voids across all payment methods
     */
    fun getTotalVoids(): Pair<Int, Double> {
        val count = data?.sumOf { it.voidCount } ?: 0
        val amount = data?.sumOf { it.voidAmount.toDoubleOrNull() ?: 0.0 } ?: 0.0
        return Pair(count, amount)
    }
}
