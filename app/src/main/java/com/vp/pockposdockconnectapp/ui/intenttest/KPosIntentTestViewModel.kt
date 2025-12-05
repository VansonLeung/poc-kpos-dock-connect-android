package com.vp.pockposdockconnectapp.ui.intenttest

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.google.gson.GsonBuilder
import com.vp.pockposdockconnectapp.kp.KPayCallbackHolder
import com.vp.pockposdockconnectapp.kpos.intent.KPosIntentConfig
import com.vp.pockposdockconnectapp.kpos.intent.KPosIntentService
import com.vp.pockposdockconnectapp.kpos.intent.KPosIntentTestConfig
import com.vp.pockposdockconnectapp.kpos.intent.model.*

/**
 * ViewModel for KPOS Intent API test screen
 */
class KPosIntentTestViewModel : ViewModel() {
    
    private var service: KPosIntentService? = null
    
    // Configuration state
    var appId by mutableStateOf(KPosIntentTestConfig.appId)
    var appSecret by mutableStateOf(KPosIntentTestConfig.appSecret)
    var debugLogging by mutableStateOf(KPosIntentTestConfig.debugLogging)
    
    // Sign-in state
    var isSignedIn by mutableStateOf(false)
    var signInData: IntentSignInData? by mutableStateOf(null)
    
    // Sale state
    var saleAmount by mutableStateOf("1.00")
    var saleOutTradeNo by mutableStateOf("")
    var saleDescription by mutableStateOf("Test Item")
    var saleTipAmount by mutableStateOf("")
    var salePaymentType by mutableStateOf("")
    var saleMemberCode by mutableStateOf("")
    var saleRemark by mutableStateOf("")
    
    // Query state
    var queryOutTradeNo by mutableStateOf("")
    var queryRemote by mutableStateOf(false)
    var queryIncludeReceipt by mutableStateOf(false)
    
    // Void state
    var voidOutTradeNo by mutableStateOf("")
    var voidOriginOutTradeNo by mutableStateOf("")
    var voidManagerPassword by mutableStateOf("")
    
    // Refund state
    var refundOutTradeNo by mutableStateOf("")
    var refundRefNo by mutableStateOf("")
    var refundTransactionNo by mutableStateOf("")
    var refundCommitTime by mutableStateOf("")
    var refundAmount by mutableStateOf("")
    var refundManagerPassword by mutableStateOf("")
    var refundIsQrCode by mutableStateOf(false)
    
    // Close state
    var closeOutTradeNo by mutableStateOf("")
    
    // Tip adjust state
    var tipOutTradeNo by mutableStateOf("")
    var tipOriginOutTradeNo by mutableStateOf("")
    var tipAmount by mutableStateOf("")
    
    // Tip cancel state
    var tipCancelOutTradeNo by mutableStateOf("")
    var tipCancelOriginOutTradeNo by mutableStateOf("")
    var tipCancelManagerPassword by mutableStateOf("")
    
    // Settlement state
    var settlementReceipt by mutableStateOf(true)
    var settlementDetails by mutableStateOf(true)
    var settlementAutoSignIn by mutableStateOf(false)
    
    // Print state
    var printJson by mutableStateOf("""[
  {"printType":"TEXT","textContent":"RECEIPT","textSize":"L","alignment":"CENTER"},
  {"printType":"FEED","feedLine":1},
  {"printType":"TEXT","textContent":"Item: Test Item","textSize":"M"},
  {"printType":"TEXT","textContent":"Amount: $1.00","textSize":"M"},
  {"printType":"FEED","feedLine":1},
  {"printType":"QR_CODE","qrcodeContent":"https://example.com","qrcodeSize":200,"alignment":"CENTER"},
  {"printType":"FEED","feedLine":3}
]""")
    
    // Response output
    var lastResponse by mutableStateOf("")
    var lastError by mutableStateOf<String?>(null)
    var isLoading by mutableStateOf(false)
    
    // Last transaction data for filling forms
    var lastTransactionData: IntentTransactionData? by mutableStateOf(null)
    
    private val gson = GsonBuilder().setPrettyPrinting().create()
    
    fun initializeService(context: Context) {
        val config = KPosIntentConfig(
            appId = appId,
            appSecret = appSecret,
            debugLogging = debugLogging
        )
        service = KPosIntentService(context, config)
        
        // Restore sign-in keys if available
        signInData?.let { data ->
            service?.storeSignInKeys(data.platformPublicKey, data.appPrivateKey)
        }
    }
    
    private fun getService(context: Context): KPosIntentService {
        if (service == null) {
            initializeService(context)
        }
        return service!!
    }
    
    fun updateConfig() {
        service = null // Force reinitialize on next call
    }
    
    // ============================================================
    // SIGN-IN
    // ============================================================
    
    fun signIn(context: Context): Intent {
        lastError = null
        val intent = getService(context).signIn()
        appendResponse("Sign-In Intent Created")
        return intent
    }
    
    fun handleSignInResult() {
        KPayCallbackHolder.signInData?.let { data ->
            signInData = data
            isSignedIn = true
            service?.storeSignInKeys(data.platformPublicKey, data.appPrivateKey)
            appendResponse("Sign-In Successful:\n${gson.toJson(data)}")
        }
    }
    
    // ============================================================
    // SALE
    // ============================================================
    
    fun sale(context: Context): Intent? {
        lastError = null
        
        val amountCents = parseAmount(saleAmount)
        if (amountCents == null) {
            lastError = "Invalid amount format"
            return null
        }
        
        val outTradeNo = saleOutTradeNo.ifBlank { generateOutTradeNo() }
        saleOutTradeNo = outTradeNo
        
        val tipCents = if (saleTipAmount.isBlank()) 0L else parseAmount(saleTipAmount) ?: 0L
        val paymentType = salePaymentType.toLongOrNull()
        
        val intent = getService(context).sale(
            outTradeNo = outTradeNo,
            payAmountCents = amountCents,
            tipsAmountCents = tipCents,
            paymentType = paymentType,
            description = saleDescription.ifBlank { null },
            memberCode = saleMemberCode.ifBlank { null },
            remark = saleRemark.ifBlank { null }
        )
        
        appendResponse("Sale Intent Created:\noutTradeNo=$outTradeNo\namount=$amountCents cents")
        return intent
    }
    
    // ============================================================
    // QUERY
    // ============================================================
    
    fun query(context: Context): Intent? {
        lastError = null
        
        if (queryOutTradeNo.isBlank()) {
            lastError = "outTradeNo is required"
            return null
        }
        
        val intent = getService(context).query(
            outTradeNo = queryOutTradeNo,
            remote = if (queryRemote) true else null,
            includeReceipt = if (queryIncludeReceipt) true else null
        )
        
        appendResponse("Query Intent Created:\noutTradeNo=$queryOutTradeNo")
        return intent
    }
    
    // ============================================================
    // VOID
    // ============================================================
    
    fun voidTransaction(context: Context): Intent? {
        lastError = null
        
        if (voidOriginOutTradeNo.isBlank()) {
            lastError = "originOutTradeNo is required"
            return null
        }
        
        val outTradeNo = voidOutTradeNo.ifBlank { generateOutTradeNo() }
        voidOutTradeNo = outTradeNo
        
        val intent = getService(context).voidTransaction(
            outTradeNo = outTradeNo,
            originOutTradeNo = voidOriginOutTradeNo,
            managerPassword = voidManagerPassword.ifBlank { null }
        )
        
        appendResponse("Void Intent Created:\noutTradeNo=$outTradeNo\noriginOutTradeNo=$voidOriginOutTradeNo")
        return intent
    }
    
    // ============================================================
    // REFUND
    // ============================================================
    
    fun refundCard(context: Context): Intent? {
        lastError = null
        
        if (refundRefNo.isBlank()) {
            lastError = "refNo is required for card refund"
            return null
        }
        
        if (refundCommitTime.isBlank()) {
            lastError = "commitTime is required for card refund"
            return null
        }
        
        if (refundManagerPassword.isBlank()) {
            lastError = "Manager password is required"
            return null
        }
        
        val outTradeNo = refundOutTradeNo.ifBlank { generateOutTradeNo() }
        refundOutTradeNo = outTradeNo
        
        val commitTime = refundCommitTime.toLongOrNull()
        if (commitTime == null) {
            lastError = "Invalid commitTime format"
            return null
        }
        
        val refundCents = if (refundAmount.isBlank()) null else parseAmount(refundAmount)
        
        try {
            val intent = getService(context).refundCard(
                outTradeNo = outTradeNo,
                refNo = refundRefNo,
                commitTime = commitTime,
                managerPassword = refundManagerPassword,
                refundAmountCents = refundCents
            )
            
            appendResponse("Refund (Card) Intent Created:\noutTradeNo=$outTradeNo\nrefNo=$refundRefNo")
            return intent
        } catch (e: Exception) {
            lastError = e.message
            return null
        }
    }
    
    fun refundQrCode(context: Context): Intent? {
        lastError = null
        
        if (refundTransactionNo.isBlank()) {
            lastError = "transactionNo is required for QR refund"
            return null
        }
        
        if (refundManagerPassword.isBlank()) {
            lastError = "Manager password is required"
            return null
        }
        
        val outTradeNo = refundOutTradeNo.ifBlank { generateOutTradeNo() }
        refundOutTradeNo = outTradeNo
        
        val refundCents = if (refundAmount.isBlank()) null else parseAmount(refundAmount)
        
        try {
            val intent = getService(context).refundQrCode(
                outTradeNo = outTradeNo,
                transactionNo = refundTransactionNo,
                managerPassword = refundManagerPassword,
                refundAmountCents = refundCents
            )
            
            appendResponse("Refund (QR) Intent Created:\noutTradeNo=$outTradeNo\ntransactionNo=$refundTransactionNo")
            return intent
        } catch (e: Exception) {
            lastError = e.message
            return null
        }
    }
    
    // ============================================================
    // CLOSE
    // ============================================================
    
    fun closeTransaction(context: Context): Intent? {
        lastError = null
        
        if (closeOutTradeNo.isBlank()) {
            lastError = "outTradeNo is required"
            return null
        }
        
        val intent = getService(context).closeTransaction(closeOutTradeNo)
        appendResponse("Close Intent Created:\noutTradeNo=$closeOutTradeNo")
        return intent
    }
    
    // ============================================================
    // TIP ADJUST
    // ============================================================
    
    fun adjustTip(context: Context): Intent? {
        lastError = null
        
        if (tipOriginOutTradeNo.isBlank()) {
            lastError = "originOutTradeNo is required"
            return null
        }
        
        if (tipAmount.isBlank()) {
            lastError = "Tip amount is required"
            return null
        }
        
        val amountCents = parseAmount(tipAmount)
        if (amountCents == null) {
            lastError = "Invalid tip amount"
            return null
        }
        
        val outTradeNo = tipOutTradeNo.ifBlank { generateOutTradeNo() }
        tipOutTradeNo = outTradeNo
        
        val intent = getService(context).adjustTip(
            outTradeNo = outTradeNo,
            originOutTradeNo = tipOriginOutTradeNo,
            tipsAmountCents = amountCents
        )
        
        appendResponse("Tip Adjust Intent Created:\noutTradeNo=$outTradeNo\ntipAmount=$amountCents cents")
        return intent
    }
    
    // ============================================================
    // TIP CANCEL
    // ============================================================
    
    fun cancelTip(context: Context): Intent? {
        lastError = null
        
        if (tipCancelOriginOutTradeNo.isBlank()) {
            lastError = "originOutTradeNo is required"
            return null
        }
        
        val outTradeNo = tipCancelOutTradeNo.ifBlank { generateOutTradeNo() }
        tipCancelOutTradeNo = outTradeNo
        
        val intent = getService(context).cancelTip(
            outTradeNo = outTradeNo,
            originOutTradeNo = tipCancelOriginOutTradeNo,
            managerPassword = tipCancelManagerPassword.ifBlank { null }
        )
        
        appendResponse("Tip Cancel Intent Created:\noutTradeNo=$outTradeNo")
        return intent
    }
    
    // ============================================================
    // SETTLEMENT
    // ============================================================
    
    fun settlement(context: Context): Intent {
        lastError = null
        
        val intent = getService(context).settlement(
            settlementReceipt = settlementReceipt,
            detailsReceipt = settlementDetails,
            autoSignIn = settlementAutoSignIn
        )
        
        appendResponse("Settlement Intent Created")
        return intent
    }
    
    // ============================================================
    // PRINT
    // ============================================================
    
    fun print(context: Context): Intent? {
        lastError = null
        
        try {
            val steps = gson.fromJson(printJson, Array<PrintStep>::class.java)
            val intent = getService(context).print(steps.toList())
            appendResponse("Print Intent Created:\n${steps.size} steps")
            return intent
        } catch (e: Exception) {
            lastError = "Invalid print JSON: ${e.message}"
            return null
        }
    }
    
    // ============================================================
    // CALLBACK HANDLING
    // ============================================================
    
    fun checkAndHandleCallback() {
        KPayCallbackHolder.lastCallback?.let { callback ->
            val response = buildString {
                appendLine("────────────────────────────────────")
                appendLine("📥 Callback Received")
                appendLine("────────────────────────────────────")
                appendLine("Code: ${callback.code}")
                appendLine("Action: ${callback.action}")
                callback.message?.let { appendLine("Message: $it") }
                appendLine("Success: ${callback.code == 10000}")
                callback.dataJson?.let { 
                    appendLine("────────────────────────────────────")
                    appendLine("Data:")
                    try {
                        val parsed = gson.fromJson(it, Any::class.java)
                        appendLine(gson.toJson(parsed))
                    } catch (e: Exception) {
                        appendLine(it)
                    }
                }
            }
            appendResponse(response)
            
            // Handle sign-in specifically
            handleSignInResult()
            
            // Store transaction data
            KPayCallbackHolder.lastTransactionData?.let {
                lastTransactionData = it
            }
            
            KPayCallbackHolder.clearCallback()
        }
    }
    
    fun fillFromLastTransaction() {
        lastTransactionData?.let { tx ->
            queryOutTradeNo = tx.outTradeNo
            voidOriginOutTradeNo = tx.outTradeNo
            refundRefNo = tx.refNo ?: ""
            refundTransactionNo = tx.transactionNo ?: ""
            refundCommitTime = tx.commitTime?.toString() ?: ""
            closeOutTradeNo = tx.outTradeNo
            tipOriginOutTradeNo = tx.outTradeNo
            tipCancelOriginOutTradeNo = tx.outTradeNo
        }
    }
    
    // ============================================================
    // HELPERS
    // ============================================================
    
    private fun appendResponse(text: String) {
        val timestamp = java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.US)
            .format(java.util.Date())
        lastResponse = "[$timestamp]\n$text\n\n$lastResponse"
    }
    
    fun clearResponse() {
        lastResponse = ""
        lastError = null
    }
    
    fun setError(error: String) {
        lastError = error
        appendResponse("❌ Error: $error")
    }
    
    /**
     * Parse amount from decimal string (e.g., "1.00") to cents (100)
     */
    private fun parseAmount(amountStr: String): Long? {
        return try {
            val cleaned = amountStr.replace(",", "")
            val amount = cleaned.toDouble()
            (amount * 100).toLong()
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Generate unique out_trade_no
     */
    private fun generateOutTradeNo(): String {
        val timestamp = System.currentTimeMillis()
        val random = (1000..9999).random()
        return "POC${timestamp}${random}"
    }
    
    fun generateNewOutTradeNo() {
        saleOutTradeNo = generateOutTradeNo()
    }
}
