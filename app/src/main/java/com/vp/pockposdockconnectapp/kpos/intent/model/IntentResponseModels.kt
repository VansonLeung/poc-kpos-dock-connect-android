package com.vp.pockposdockconnectapp.kpos.intent.model

import com.google.gson.annotations.SerializedName

/**
 * Intent API Response Models
 * 
 * Data classes for all Intent API responses
 */

// ==========================================================================
// Base Response
// ==========================================================================

data class IntentResponse<T>(
    @SerializedName("code")
    val code: Int,
    @SerializedName("action")
    val action: String? = null,
    @SerializedName("data")
    val data: T? = null,
    @SerializedName("message", alternate = ["msg"])
    val message: String? = null
) {
    val isSuccess: Boolean get() = code == 10000
}

// ==========================================================================
// Sign In Response Data
// ==========================================================================

data class IntentSignInData(
    @SerializedName("platformPublicKey")
    val platformPublicKey: String,
    @SerializedName("appPrivateKey")
    val appPrivateKey: String
)

// ==========================================================================
// Transaction Response Data
// ==========================================================================

data class IntentTransactionData(
    // Basic transaction info
    @SerializedName("outTradeNO", alternate = ["outTradeNo"])
    val outTradeNo: String,
    @SerializedName("transactionNo")
    val transactionNo: String? = null,
    @SerializedName("refNo")
    val refNo: String? = null,
    @SerializedName("description")
    val description: String? = null,
    
    // Amount info
    @SerializedName("payAmount")
    val payAmount: String,
    @SerializedName("tipsAmount")
    val tipsAmount: String? = null,
    @SerializedName("payCurrency")
    val payCurrency: String,
    @SerializedName("discountAmount")
    val discountAmount: String? = null,
    @SerializedName("discountDescription")
    val discountDescription: String? = null,
    @SerializedName("orderAmount")
    val orderAmount: String? = null,
    
    // Transaction details
    @SerializedName("memberCode")
    val memberCode: String? = null,
    @SerializedName("reason")
    val reason: String? = null,
    @SerializedName("payMethod")
    val payMethod: Long,
    @SerializedName("transactionType")
    val transactionType: Long,
    @SerializedName("payResult")
    val payResult: Int,
    @SerializedName("needSignature")
    val needSignature: Boolean? = null,
    @SerializedName("remark")
    val remark: String? = null,
    @SerializedName("kpayOutTradeNo")
    val kpayOutTradeNo: String? = null,
    
    // Receipt data (only when includeReceipt = true)
    @SerializedName("kpayMerchantNo")
    val kpayMerchantNo: String? = null,
    @SerializedName("kpayMerchantNameZH")
    val kpayMerchantNameZH: String? = null,
    @SerializedName("kpayMerchantNameEN")
    val kpayMerchantNameEN: String? = null,
    @SerializedName("kpayMerchantAddress")
    val kpayMerchantAddress: String? = null,
    @SerializedName("cardNo")
    val cardNo: String? = null,
    @SerializedName("cardInputCode")
    val cardInputCode: String? = null,
    @SerializedName("batchNo")
    val batchNo: String? = null,
    @SerializedName("traceNo")
    val traceNo: String? = null,
    @SerializedName("orgTraceNo")
    val orgTraceNo: String? = null,
    @SerializedName("orgTransactionNo")
    val orgTransactionNo: String? = null,
    @SerializedName("kpayMemberNo")
    val kpayMemberNo: String? = null,
    @SerializedName("authCode")
    val authCode: String? = null,
    @SerializedName("paymentId")
    val paymentId: String? = null,
    @SerializedName("commitTime")
    val commitTime: Long? = null,
    @SerializedName("aid")
    val aid: String? = null,
    @SerializedName("aidLabel")
    val aidLabel: String? = null,
    @SerializedName("pinVerified")
    val pinVerified: String? = null,
    @SerializedName("oemRefNo")
    val oemRefNo: String? = null,
    @SerializedName("balance")
    val balance: String? = null,
    @SerializedName("tc")
    val tc: String? = null,
    @SerializedName("appVersion")
    val appVersion: String? = null,
    @SerializedName("terminalType")
    val terminalType: String? = null,
    @SerializedName("deviceID")
    val deviceID: String? = null,
    
    // Receipt text
    @SerializedName("receiptNoSignatureZH")
    val receiptNoSignatureZH: String? = null,
    @SerializedName("receiptNoSignatureEN")
    val receiptNoSignatureEN: String? = null,
    @SerializedName("receiptSignatureZH")
    val receiptSignatureZH: String? = null,
    @SerializedName("receiptSignatureEN")
    val receiptSignatureEN: String? = null,
    @SerializedName("receiptSignatureConfirmZH")
    val receiptSignatureConfirmZH: String? = null,
    @SerializedName("receiptSignatureConfirmEN")
    val receiptSignatureConfirmEN: String? = null,
    @SerializedName("receiptDisclaimersZH")
    val receiptDisclaimersZH: String? = null,
    @SerializedName("receiptDisclaimersEN")
    val receiptDisclaimersEN: String? = null
)

/**
 * Raw intent callback data before parsing
 */
data class IntentCallbackRaw(
    val code: Int,
    val action: String?,
    val message: String?,
    val dataJson: String?
)
