package com.vp.pockposdockconnectapp.kpos.model

import com.google.gson.annotations.SerializedName
import com.vp.pockposdockconnectapp.kpos.KPosEnums
import com.vp.pockposdockconnectapp.kpos.KPosEnums.PayResult
import com.vp.pockposdockconnectapp.kpos.KPosEnums.PayMethod
import com.vp.pockposdockconnectapp.kpos.KPosEnums.PaymentType
import com.vp.pockposdockconnectapp.kpos.KPosEnums.TransactionType
import com.vp.pockposdockconnectapp.kpos.KPosEnums.CardInputCode

/**
 * KPOS API Models - Base classes and common models
 */

// =============================================================================
// Base Response
// =============================================================================

/**
 * Base API response structure
 */
data class KPosResponse<T>(
    val code: Int,
    val message: String? = null,
    val data: T? = null
) {
    val isSuccess: Boolean get() = code == KPosEnums.ResponseCode.SUCCESS
}

// =============================================================================
// Sign In (應用簽到)
// =============================================================================

/**
 * Request for application sign-in
 * POST /v2/pos/sign
 * 
 * Note: Sign-in request does NOT require appId header or signature.
 * Only timestamp and nonceStr headers are needed.
 */
data class SignInRequest(
    val appId: String,                       // 開發者應用ID
    val appSecret: String,                   // 開發者應用密鑰
    val actionCallbackUrl: String? = null    // Kiosk模式下終端操作回調地址（Kiosk模式下必填）
)

/**
 * Response data for sign-in
 */
data class SignInData(
    val platformPublicKey: String,           // 平台工作公鑰 - used for RSA encryption (e.g., manager password)
    val appPrivateKey: String                // 應用工作私鑰 - used for signing requests
)

// =============================================================================
// Transaction Data (交易數據)
// =============================================================================

/**
 * Common transaction result data from query/callback
 */
data class TransactionData(
    @SerializedName(value = "outTradeNo", alternate = ["outTradeNO"])
    val outTradeNo: String,
    val transactionNo: String? = null,      // For QR code & Octopus transactions
    val refNo: String? = null,              // For card transactions
    val description: String? = null,
    val payAmount: String,
    val tipsAmount: String? = null,
    val payCurrency: String,
    val memberCode: String? = null,
    val reason: String? = null,             // Failure reason
    val payMethod: Long,
    val transactionType: Long,
    val payResult: Int,
    val needSignature: Boolean? = null,
    val remark: String? = null,
    val discountAmount: String? = null,
    val discountDescription: String? = null,
    val orderAmount: String? = null,
    val kpayOutTradeNo: String? = null,
    val commitTime: Long? = null,
    
    // Receipt data (when includeReceipt = true)
    val receiptData: ReceiptData? = null
) {
    val payMethodEnum: PayMethod? get() = PayMethod.fromValue(payMethod)
    val transactionTypeEnum: TransactionType? get() = TransactionType.fromValue(transactionType)
    val payResultEnum: PayResult? get() = PayResult.fromValue(payResult)
}

/**
 * Receipt data returned when includeReceipt is true
 */
data class ReceiptData(
    val kpayMerchantNo: String,
    val kpayMerchantNameZH: String,
    val kpayMerchantNameEN: String,
    val kpayMerchantAddress: String,
    val cardNo: String? = null,
    val cardInputCode: String? = null,
    val batchNo: String? = null,
    val traceNo: String? = null,
    val orgTraceNo: String? = null,
    val orgTransactionNo: String? = null,
    val kpayMemberNo: String? = null,
    val authCode: String? = null,
    val paymentId: String? = null,
    val aid: String? = null,
    val aidLabel: String? = null,
    val pinVerified: String? = null,
    val oemRefNo: String? = null,           // Octopus reference
    val balance: String? = null,            // Octopus balance
    val tc: String? = null,                 // EMV transaction certificate
    val appVersion: String? = null,
    val terminalType: String? = null,
    val deviceID: String? = null,
    val receiptNoSignatureZH: String? = null,
    val receiptNoSignatureEN: String? = null,
    val receiptSignatureZH: String? = null,
    val receiptSignatureEN: String? = null,
    val receiptSignatureConfirmZH: String? = null,
    val receiptSignatureConfirmEN: String? = null,
    val receiptDisclaimersZH: String? = null,
    val receiptDisclaimersEN: String? = null
) {
    val cardInputCodeEnum: CardInputCode? get() = cardInputCode?.let { CardInputCode.fromValue(it) }
}
