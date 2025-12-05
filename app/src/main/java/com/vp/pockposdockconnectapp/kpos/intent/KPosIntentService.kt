package com.vp.pockposdockconnectapp.kpos.intent

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.vp.pockposdockconnectapp.kpos.intent.model.*
import com.vp.pockposdockconnectapp.kpos.util.KPosCrypto
import java.util.UUID

/**
 * KPOS Intent Service
 * 
 * Handles all Intent-based communication with the KPOS app.
 * 
 * Key differences from HTTP API:
 * - Uses Android Intents instead of HTTP requests
 * - Signature format: {ACTION}\n{TIMESTAMP}\n{NONCE}\n{DATA}\n
 * - Sign-in does NOT require signature (only timestamp and callPackage)
 * - Other APIs require appId, signature, timestamp, nonceStr, callPackage
 * - Responses are received via KPayEntryActivity callback
 */
class KPosIntentService(
    private val context: Context,
    private val config: KPosIntentConfig
) {
    private val gson: Gson = GsonBuilder().create()
    
    // Working keys from sign-in
    private var platformPublicKey: String? = null
    private var appPrivateKey: String? = null
    
    val isSignedIn: Boolean get() = appPrivateKey != null
    
    // ==========================================================================
    // Key Management
    // ==========================================================================
    
    /**
     * Store working keys received from sign-in callback
     */
    fun storeSignInKeys(platformPublicKey: String, appPrivateKey: String) {
        this.platformPublicKey = platformPublicKey
        this.appPrivateKey = appPrivateKey
    }
    
    /**
     * Clear working keys (after settlement/sign-out)
     */
    fun clearKeys() {
        platformPublicKey = null
        appPrivateKey = null
    }
    
    /**
     * Encrypt manager password using platform public key
     */
    fun encryptPassword(password: String): String? {
        val publicKey = platformPublicKey ?: return null
        return try {
            KPosCrypto.encrypt(password, publicKey)
        } catch (e: Exception) {
            null
        }
    }
    
    // ==========================================================================
    // Launch KPOS App
    // ==========================================================================
    
    /**
     * Launch KPOS app (when not running or in background)
     */
    fun launchKPos(): Intent {
        return Intent().apply {
            component = ComponentName(
                KPosIntentActions.KPOS_PACKAGE,
                KPosIntentActions.KPOS_START_ACTIVITY
            )
            putExtra("appId", config.appId)
            putExtra("packageName", context.packageName)
        }
    }
    
    // ==========================================================================
    // Sign In (No signature required)
    // ==========================================================================
    
    /**
     * Create sign-in intent
     * Note: Sign-in does NOT require signature, only timestamp and callPackage
     */
    fun signIn(): Intent {
        val timestamp = System.currentTimeMillis()
        val request = IntentSignInRequest(
            appId = config.appId,
            appSecret = config.appSecret
        )
        val jsonData = gson.toJson(request)
        
        return createBaseIntent(KPosIntentActions.ACTION_SIGN_IN).apply {
            putExtra(KPosIntentActions.Extras.TIMESTAMP, timestamp)
            putExtra(KPosIntentActions.Extras.CALL_PACKAGE, context.packageName)
            putExtra(KPosIntentActions.Extras.DATA, jsonData)
        }
    }
    
    // ==========================================================================
    // Sale Transaction
    // ==========================================================================
    
    /**
     * Create sale intent
     */
    fun sale(
        outTradeNo: String,
        payAmountCents: Long,
        tipsAmountCents: Long = 0,
        paymentType: Long? = null,
        description: String? = null,
        memberCode: String? = null,
        callbackUrl: String? = null,
        includeReceipt: Boolean? = null,
        remark: String? = null
    ): Intent {
        val request = IntentSaleRequest(
            outTradeNo = outTradeNo,
            payAmount = formatAmount(payAmountCents),
            tipsAmount = formatAmount(tipsAmountCents),
            payCurrency = "344",
            paymentType = paymentType,
            description = description,
            memberCode = memberCode,
            callbackUrl = callbackUrl,
            includeReceipt = includeReceipt,
            remark = remark
        )
        return createSignedIntent(KPosIntentActions.ACTION_SALE, request)
    }
    
    // ==========================================================================
    // Query Transaction
    // ==========================================================================
    
    /**
     * Create query intent
     */
    fun query(
        outTradeNo: String,
        remote: Boolean? = null,
        includeReceipt: Boolean? = null
    ): Intent {
        val request = IntentQueryRequest(
            outTradeNo = outTradeNo,
            remote = remote,
            includeReceipt = includeReceipt
        )
        return createSignedIntent(KPosIntentActions.ACTION_SALE_CHECK, request)
    }
    
    // ==========================================================================
    // Void Transaction
    // ==========================================================================
    
    /**
     * Create void intent
     */
    fun voidTransaction(
        outTradeNo: String,
        originOutTradeNo: String,
        managerPassword: String? = null,
        callbackUrl: String? = null,
        includeReceipt: Boolean? = null
    ): Intent {
        val encryptedPassword = managerPassword?.let { encryptPassword(it) }
        val request = IntentVoidRequest(
            outTradeNo = outTradeNo,
            originOutTradeNo = originOutTradeNo,
            managerPassword = encryptedPassword,
            callbackUrl = callbackUrl,
            includeReceipt = includeReceipt
        )
        return createSignedIntent(KPosIntentActions.ACTION_SALE_CANCEL, request)
    }
    
    // ==========================================================================
    // Refund Transaction
    // ==========================================================================
    
    /**
     * Create card refund intent
     */
    fun refundCard(
        outTradeNo: String,
        refNo: String,
        commitTime: Long,
        managerPassword: String,
        refundAmountCents: Long? = null,
        callbackUrl: String? = null,
        includeReceipt: Boolean? = null
    ): Intent {
        val encryptedPassword = encryptPassword(managerPassword)
            ?: throw IllegalStateException("Not signed in - cannot encrypt password")
        
        val request = IntentRefundRequest(
            outTradeNo = outTradeNo,
            refundType = 1, // Card
            refNo = refNo,
            commitTime = commitTime,
            managerPassword = encryptedPassword,
            refundAmount = refundAmountCents?.let { formatAmount(it) },
            callbackUrl = callbackUrl,
            includeReceipt = includeReceipt
        )
        return createSignedIntent(KPosIntentActions.ACTION_SALE_REFUND, request)
    }
    
    /**
     * Create QR code refund intent
     */
    fun refundQrCode(
        outTradeNo: String,
        transactionNo: String,
        managerPassword: String,
        refundAmountCents: Long? = null,
        callbackUrl: String? = null,
        includeReceipt: Boolean? = null
    ): Intent {
        val encryptedPassword = encryptPassword(managerPassword)
            ?: throw IllegalStateException("Not signed in - cannot encrypt password")
        
        val request = IntentRefundRequest(
            outTradeNo = outTradeNo,
            refundType = 2, // QR Code
            transactionNo = transactionNo,
            managerPassword = encryptedPassword,
            refundAmount = refundAmountCents?.let { formatAmount(it) },
            callbackUrl = callbackUrl,
            includeReceipt = includeReceipt
        )
        return createSignedIntent(KPosIntentActions.ACTION_SALE_REFUND, request)
    }
    
    // ==========================================================================
    // Close Transaction
    // ==========================================================================
    
    /**
     * Create close intent (for SaaS forwarded transactions only)
     */
    fun closeTransaction(outTradeNo: String): Intent {
        val request = IntentCloseRequest(outTradeNo = outTradeNo)
        return createSignedIntent(KPosIntentActions.ACTION_SALE_CLOSE, request)
    }
    
    // ==========================================================================
    // Tip Adjustment
    // ==========================================================================
    
    /**
     * Create tip adjustment intent
     */
    fun adjustTip(
        outTradeNo: String,
        originOutTradeNo: String,
        tipsAmountCents: Long,
        callbackUrl: String? = null,
        includeReceipt: Boolean? = null
    ): Intent {
        val request = IntentTipAdjustRequest(
            outTradeNo = outTradeNo,
            originOutTradeNo = originOutTradeNo,
            tipsAmount = formatAmount(tipsAmountCents),
            callbackUrl = callbackUrl,
            includeReceipt = includeReceipt
        )
        return createSignedIntent(KPosIntentActions.ACTION_TIP_ADJUST, request)
    }
    
    /**
     * Create tip cancel intent
     */
    fun cancelTip(
        outTradeNo: String,
        originOutTradeNo: String,
        managerPassword: String? = null,
        callbackUrl: String? = null,
        includeReceipt: Boolean? = null
    ): Intent {
        val encryptedPassword = managerPassword?.let { encryptPassword(it) }
        val request = IntentTipCancelRequest(
            outTradeNo = outTradeNo,
            originOutTradeNo = originOutTradeNo,
            managerPassword = encryptedPassword,
            callbackUrl = callbackUrl,
            includeReceipt = includeReceipt
        )
        return createSignedIntent(KPosIntentActions.ACTION_TIP_ADJUST_CANCEL, request)
    }
    
    // ==========================================================================
    // Settlement
    // ==========================================================================
    
    /**
     * Create settlement intent
     */
    fun settlement(
        settlementReceipt: Boolean = true,
        detailsReceipt: Boolean = true,
        autoSignIn: Boolean = false
    ): Intent {
        val request = IntentSettlementRequest(
            settlementReceipt = settlementReceipt,
            detailsReceipt = detailsReceipt,
            autoSignIn = autoSignIn
        )
        return createSignedIntent(KPosIntentActions.ACTION_SETTLEMENT, request)
    }
    
    // ==========================================================================
    // Print
    // ==========================================================================
    
    /**
     * Create print intent
     */
    fun print(
        steps: List<PrintStep>,
        showDialog: Boolean? = null
    ): Intent {
        val request = IntentPrintRequest(
            showDialog = showDialog,
            steps = steps
        )
        return createSignedIntent(KPosIntentActions.ACTION_PRINT, request)
    }
    
    /**
     * Create print intent using builder
     */
    fun print(showDialog: Boolean? = null, builder: PrintBuilder.() -> Unit): Intent {
        val printBuilder = PrintBuilder()
        printBuilder.builder()
        return print(printBuilder.build(), showDialog)
    }
    
    // ==========================================================================
    // Helper Methods
    // ==========================================================================
    
    private fun createBaseIntent(action: String): Intent {
        return Intent().apply {
            component = ComponentName(
                KPosIntentActions.KPOS_PACKAGE,
                KPosIntentActions.KPOS_INTENT_ACTIVITY
            )
            this.action = action
        }
    }
    
    private fun <T> createSignedIntent(action: String, request: T): Intent {
        val privateKey = appPrivateKey
            ?: throw IllegalStateException("Not signed in - please call signIn() first")
        
        val timestamp = System.currentTimeMillis()
        val nonceStr = generateNonce()
        val jsonData = gson.toJson(request)
        
        // Create signature
        val signature = createSignature(action, timestamp, nonceStr, jsonData, privateKey)
        
        if (config.debugLogging) {
            logIntentRequest(action, timestamp, nonceStr, jsonData, signature)
        }
        
        return createBaseIntent(action).apply {
            putExtra(KPosIntentActions.Extras.APP_ID, config.appId)
            putExtra(KPosIntentActions.Extras.SIGNATURE, signature)
            putExtra(KPosIntentActions.Extras.TIMESTAMP, timestamp)
            putExtra(KPosIntentActions.Extras.NONCE_STR, nonceStr)
            putExtra(KPosIntentActions.Extras.CALL_PACKAGE, context.packageName)
            putExtra(KPosIntentActions.Extras.DATA, jsonData)
        }
    }
    
    /**
     * Create signature for Intent API
     * 
     * Format (each line ends with \n including the last):
     * {ACTION}\n
     * {TIMESTAMP}\n
     * {NONCE_STR}\n
     * {JSON_DATA}\n
     */
    private fun createSignature(
        action: String,
        timestamp: Long,
        nonceStr: String,
        jsonData: String,
        privateKey: String
    ): String {
        val signatureString = buildString {
            append(action)
            append("\n")
            append(timestamp)
            append("\n")
            append(nonceStr)
            append("\n")
            append(jsonData)
            append("\n")
        }
        
        if (config.debugLogging) {
            android.util.Log.d("KPosIntent", "Signature String:\n$signatureString")
        }
        
        return KPosCrypto.sign(signatureString, privateKey)
    }
    
    private fun generateNonce(): String {
        return UUID.randomUUID().toString().replace("-", "")
    }
    
    /**
     * Format amount to 12-digit string (e.g., 100 cents -> "000000000100")
     */
    private fun formatAmount(cents: Long): String {
        return cents.toString().padStart(12, '0')
    }
    
    private fun logIntentRequest(
        action: String,
        timestamp: Long,
        nonceStr: String,
        jsonData: String,
        signature: String
    ) {
        val log = buildString {
            appendLine("════════════════════════════════════════════════════════════")
            appendLine("📤 INTENT REQUEST")
            appendLine("────────────────────────────────────────────────────────────")
            appendLine("Action: $action")
            appendLine("Timestamp: $timestamp")
            appendLine("NonceStr: $nonceStr")
            appendLine("CallPackage: ${context.packageName}")
            appendLine("AppId: ${config.appId}")
            appendLine("────────────────────────────────────────────────────────────")
            appendLine("Data: $jsonData")
            appendLine("────────────────────────────────────────────────────────────")
            appendLine("Signature: ${signature.take(50)}...")
            appendLine("════════════════════════════════════════════════════════════")
        }
        android.util.Log.d("KPosIntent", log)
    }
    
    companion object {
        /**
         * Parse callback intent from KPOS
         */
        fun parseCallback(intent: Intent?): IntentCallbackRaw? {
            intent ?: return null
            return IntentCallbackRaw(
                code = intent.getIntExtra("code", 0),
                action = intent.getStringExtra("actionCode"),
                message = intent.getStringExtra("msg"),
                dataJson = intent.getStringExtra("data")
            )
        }
    }
}

/**
 * Builder for creating print steps
 */
class PrintBuilder {
    private val steps = mutableListOf<PrintStep>()
    
    fun text(
        content: String,
        size: String = TextSize.MEDIUM,
        alignment: String = TextAlignment.LEFT
    ) {
        steps.add(PrintStep(
            printType = PrintType.TEXT,
            textContent = content,
            textSize = size,
            alignment = alignment
        ))
    }
    
    fun title(content: String) {
        text(content, TextSize.LARGE, TextAlignment.CENTER)
    }
    
    fun leftRight(left: String, right: String) {
        steps.add(PrintStep(
            printType = PrintType.LR_TEXT,
            leftTextContent = left,
            rightTextContent = right
        ))
    }
    
    fun qrCode(content: String, size: Int = 280) {
        steps.add(PrintStep(
            printType = PrintType.QR_CODE,
            qrcodeContent = content,
            qrcodeSize = size
        ))
    }
    
    fun barcode(content: String, height: Int = 100) {
        steps.add(PrintStep(
            printType = PrintType.BAR_CODE,
            barcodeContent = content,
            barcodeHeight = height
        ))
    }
    
    fun image(base64: String) {
        steps.add(PrintStep(
            printType = PrintType.IMAGE,
            image = base64
        ))
    }
    
    fun feed(lines: Int = 1) {
        steps.add(PrintStep(
            printType = PrintType.FEED,
            feedLine = lines
        ))
    }
    
    fun separator(char: String = "=") {
        text(char.repeat(29), TextSize.MEDIUM, TextAlignment.CENTER)
    }
    
    fun build(): List<PrintStep> = steps.toList()
}
