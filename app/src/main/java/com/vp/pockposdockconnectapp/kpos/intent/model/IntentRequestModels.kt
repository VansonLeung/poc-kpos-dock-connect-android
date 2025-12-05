package com.vp.pockposdockconnectapp.kpos.intent.model

import com.google.gson.annotations.SerializedName

/**
 * Intent API Request Models
 * 
 * Data classes for all Intent API request bodies
 */

// ==========================================================================
// Sign In
// ==========================================================================

data class IntentSignInRequest(
    @SerializedName("appId")
    val appId: String,
    @SerializedName("appSecret")
    val appSecret: String
)

// ==========================================================================
// Sale Transaction
// ==========================================================================

data class IntentSaleRequest(
    @SerializedName("outTradeNo")
    val outTradeNo: String,
    @SerializedName("payAmount")
    val payAmount: String,  // Format: "000000000100" (12 digits, smallest currency unit)
    @SerializedName("tipsAmount")
    val tipsAmount: String, // Format: "000000000000"
    @SerializedName("payCurrency")
    val payCurrency: String = "344", // HKD
    @SerializedName("memberCode")
    val memberCode: String? = null,
    @SerializedName("description")
    val description: String? = null,
    @SerializedName("paymentType")
    val paymentType: Long? = null, // 1:Card, 2:QR Forward, 3:QR Reverse, 4:Octopus, etc.
    @SerializedName("callbackUrl")
    val callbackUrl: String? = null,
    @SerializedName("qrCodeContent")
    val qrCodeContent: String? = null,
    @SerializedName("includeReceipt")
    val includeReceipt: Boolean? = null,
    @SerializedName("remark")
    val remark: String? = null,
    @SerializedName("discountAmount")
    val discountAmount: String? = null,
    @SerializedName("discountDescription")
    val discountDescription: String? = null,
    @SerializedName("frontCamera")
    val frontCamera: Boolean? = null
)

// ==========================================================================
// Query Transaction
// ==========================================================================

data class IntentQueryRequest(
    @SerializedName("outTradeNo")
    val outTradeNo: String,
    @SerializedName("remote")
    val remote: Boolean? = null,
    @SerializedName("includeReceipt")
    val includeReceipt: Boolean? = null
)

// ==========================================================================
// Void Transaction
// ==========================================================================

data class IntentVoidRequest(
    @SerializedName("outTradeNo")
    val outTradeNo: String,
    @SerializedName("originOutTradeNo")
    val originOutTradeNo: String,
    @SerializedName("callbackUrl")
    val callbackUrl: String? = null,
    @SerializedName("includeReceipt")
    val includeReceipt: Boolean? = null,
    @SerializedName("managerPassword")
    val managerPassword: String? = null  // RSA encrypted with platformPublicKey
)

// ==========================================================================
// Refund Transaction
// ==========================================================================

data class IntentRefundRequest(
    @SerializedName("outTradeNo")
    val outTradeNo: String,
    @SerializedName("refundType")
    val refundType: Long,  // 1: Card, 2: QR Code
    @SerializedName("transactionNo")
    val transactionNo: String? = null,  // Required for QR refund
    @SerializedName("refNo")
    val refNo: String? = null,  // Required for Card refund
    @SerializedName("commitTime")
    val commitTime: Long? = null,  // Required for Card refund
    @SerializedName("callbackUrl")
    val callbackUrl: String? = null,
    @SerializedName("includeReceipt")
    val includeReceipt: Boolean? = null,
    @SerializedName("managerPassword")
    val managerPassword: String,  // RSA encrypted with platformPublicKey
    @SerializedName("refundAmount")
    val refundAmount: String? = null  // Format: "000000000100"
)

// ==========================================================================
// Close Transaction
// ==========================================================================

data class IntentCloseRequest(
    @SerializedName("outTradeNo")
    val outTradeNo: String
)

// ==========================================================================
// Tip Adjustment
// ==========================================================================

data class IntentTipAdjustRequest(
    @SerializedName("outTradeNo")
    val outTradeNo: String,
    @SerializedName("originOutTradeNo")
    val originOutTradeNo: String,
    @SerializedName("tipsAmount")
    val tipsAmount: String,  // Format: "000000000100"
    @SerializedName("callbackUrl")
    val callbackUrl: String? = null,
    @SerializedName("includeReceipt")
    val includeReceipt: Boolean? = null
)

// ==========================================================================
// Tip Adjustment Cancel
// ==========================================================================

data class IntentTipCancelRequest(
    @SerializedName("outTradeNo")
    val outTradeNo: String,
    @SerializedName("originOutTradeNo")
    val originOutTradeNo: String,
    @SerializedName("callbackUrl")
    val callbackUrl: String? = null,
    @SerializedName("includeReceipt")
    val includeReceipt: Boolean? = null,
    @SerializedName("managerPassword")
    val managerPassword: String? = null  // RSA encrypted with platformPublicKey
)

// ==========================================================================
// Settlement
// ==========================================================================

data class IntentSettlementRequest(
    @SerializedName("settlementReceipt")
    val settlementReceipt: Boolean = true,
    @SerializedName("detailsReceipt")
    val detailsReceipt: Boolean = true,
    @SerializedName("autoSignIn")
    val autoSignIn: Boolean = false
)

// ==========================================================================
// Print
// ==========================================================================

data class IntentPrintRequest(
    @SerializedName("showDialog")
    val showDialog: Boolean? = null,
    @SerializedName("steps")
    val steps: List<PrintStep>
)

data class PrintStep(
    @SerializedName("printType")
    val printType: String,  // TEXT, LR_TEXT, QR_CODE, BAR_CODE, IMAGE, FEED
    @SerializedName("textContent")
    val textContent: String? = null,
    @SerializedName("leftTextContent")
    val leftTextContent: String? = null,
    @SerializedName("rightTextContent")
    val rightTextContent: String? = null,
    @SerializedName("textSize")
    val textSize: String? = null,  // S, M, L
    @SerializedName("qrcodeContent")
    val qrcodeContent: String? = null,
    @SerializedName("qrcodeSize")
    val qrcodeSize: Int? = null,  // 100-380, default 280
    @SerializedName("barcodeContent")
    val barcodeContent: String? = null,
    @SerializedName("barcodeHeight")
    val barcodeHeight: Int? = null,  // 80-200, default 100
    @SerializedName("image")
    val image: String? = null,  // Base64
    @SerializedName("alignment")
    val alignment: String? = null,  // LEFT, RIGHT, CENTER
    @SerializedName("feedLine")
    val feedLine: Int? = null  // 1-50
)

/**
 * Print step types
 */
object PrintType {
    const val TEXT = "TEXT"
    const val LR_TEXT = "LR_TEXT"
    const val QR_CODE = "QR_CODE"
    const val BAR_CODE = "BAR_CODE"
    const val IMAGE = "IMAGE"
    const val FEED = "FEED"
}

/**
 * Text sizes for printing
 */
object TextSize {
    const val SMALL = "S"
    const val MEDIUM = "M"
    const val LARGE = "L"
}

/**
 * Text alignment for printing
 */
object TextAlignment {
    const val LEFT = "LEFT"
    const val CENTER = "CENTER"
    const val RIGHT = "RIGHT"
}
