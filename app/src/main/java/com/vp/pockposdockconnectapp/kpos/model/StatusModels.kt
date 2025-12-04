package com.vp.pockposdockconnectapp.kpos.model

import com.vp.pockposdockconnectapp.kpos.KPosEnums

/**
 * KPOS Status & Action API Models
 * 
 * API Reference: 
 * - GET /v2/pos/status/query
 * - POST /v2/pos/action
 */

// =============================================================================
// Status Query (狀態查詢) - GET /v2/pos/status/query
// =============================================================================

/**
 * Status query response
 * 
 * API returns:
 * {
 *   "code": 91000,
 *   "message": "Normal"
 * }
 * 
 * Status codes:
 * - 91000: Terminal is in normal/idle state
 * - 50002: Terminal is busy
 * - Others: Various terminal states
 */
data class StatusQueryResponse(
    val code: Int,
    val message: String? = null
) {
    /**
     * Check if terminal is in normal/idle state
     */
    val isNormal: Boolean get() = code == KPosEnums.ResponseCode.TERMINAL_STATUS_NORMAL

    /**
     * Check if terminal is busy
     */
    val isBusy: Boolean get() = code == KPosEnums.ResponseCode.TERMINAL_BUSY

    /**
     * Check if terminal is ready for new transactions
     */
    val isReadyForTransaction: Boolean get() = isNormal
}

// =============================================================================
// Action (動作) - POST /v2/pos/action (Kiosk模式)
// =============================================================================

/**
 * Request for triggering device actions (Kiosk mode only)
 * 
 * API fields:
 * - action: enum REQUIRED - 操作指令
 * 
 * Available actions:
 * - POS_SIGNIN: POS簽到
 * - QUERY_RETRY: 二維碼查詢頁面 - 重試查詢
 * - QUERY_IGNORE: 二維碼查詢頁面 - 忽略是次交易
 * - READ_CARD: 卡識別頁面 - 重試讀卡
 * - SALE_REVERSAL: 首面 - 重試沖正
 * - POS_GET_QR_CODE: 正掃 - 獲取收款二維碼數據
 * - POS_QR_QUERY: 正掃 - 查詢交易結果
 */
data class ActionRequest(
    val action: String
) {
    /**
     * Convert to API request body
     */
    fun toRequestBody(): Map<String, Any?> = mapOf("action" to action)

    companion object {
        /**
         * POS Sign-in action
         */
        fun posSignIn(): ActionRequest {
            return ActionRequest(KPosEnums.ActionType.POS_SIGNIN.value)
        }

        /**
         * Retry QR code query
         */
        fun queryRetry(): ActionRequest {
            return ActionRequest(KPosEnums.ActionType.QUERY_RETRY.value)
        }

        /**
         * Ignore current QR transaction
         */
        fun queryIgnore(): ActionRequest {
            return ActionRequest(KPosEnums.ActionType.QUERY_IGNORE.value)
        }

        /**
         * Retry card reading
         */
        fun readCard(): ActionRequest {
            return ActionRequest(KPosEnums.ActionType.READ_CARD.value)
        }

        /**
         * Retry sale reversal
         */
        fun saleReversal(): ActionRequest {
            return ActionRequest(KPosEnums.ActionType.SALE_REVERSAL.value)
        }

        /**
         * Get QR code data for forward scan payment
         */
        fun getQrCode(): ActionRequest {
            return ActionRequest(KPosEnums.ActionType.POS_GET_QR_CODE.value)
        }

        /**
         * Query QR transaction result
         */
        fun qrQuery(): ActionRequest {
            return ActionRequest(KPosEnums.ActionType.POS_QR_QUERY.value)
        }

        /**
         * Create action with specific type
         */
        fun of(actionType: KPosEnums.ActionType): ActionRequest {
            return ActionRequest(actionType.value)
        }
    }
}

/**
 * Action response
 * 
 * API returns:
 * {
 *   "code": 10000,
 *   "message": "Success",
 *   "data": {}
 * }
 */
data class ActionResponse(
    val code: Int,
    val message: String? = null,
    val data: Map<String, Any?>? = null
) {
    val isSuccess: Boolean get() = code == KPosEnums.ResponseCode.SUCCESS
}
