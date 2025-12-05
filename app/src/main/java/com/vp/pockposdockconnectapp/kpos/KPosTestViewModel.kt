package com.vp.pockposdockconnectapp.kpos

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vp.pockposdockconnectapp.kpos.KPosEnums.PayResult
import com.vp.pockposdockconnectapp.kpos.callback.KPosCallbackEvent
import com.vp.pockposdockconnectapp.kpos.callback.KPosCallbackMonitor
import com.vp.pockposdockconnectapp.kpos.callback.KPosCallbackServer
import com.vp.pockposdockconnectapp.kpos.model.*
import com.vp.pockposdockconnectapp.kpos.util.KPosFormatUtils
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * ViewModel for KPOS API Testing
 * 
 * Manages state and API calls for the test interface
 */
class KPosTestViewModel : ViewModel() {
    
    // ==========================================================================
    // State
    // ==========================================================================
    
    var isLoading by mutableStateOf(false)
        private set
    
    var isSignedIn by mutableStateOf(false)
        private set
    
    var lastResponse by mutableStateOf("")
        private set
    
    var lastError by mutableStateOf<String?>(null)
        private set
    
    var statusMessage by mutableStateOf("Not signed in")
        private set
    
    // Stored keys from sign-in
    private var platformPublicKey: String? = null
    
    // API Client
    private var client: KPosApiClient? = null
    
    // Last transaction data for reference
    var lastTransactionData by mutableStateOf<TransactionData?>(null)
        private set

    // Callback server state
    var callbackServerRunning by mutableStateOf(KPosCallbackMonitor.isRunning())
        private set

    var callbackServerUrl by mutableStateOf(KPosCallbackMonitor.currentEndpoint()?.url)
        private set

    var callbackServerError by mutableStateOf<String?>(null)
        private set

    var callbackEvents by mutableStateOf<List<KPosCallbackEvent>>(KPosCallbackMonitor.events.value)
        private set

    init {
        viewModelScope.launch {
            KPosCallbackMonitor.events.collectLatest { events ->
                callbackEvents = events
                events.lastOrNull()?.let { event ->
                    event.transaction?.let { lastTransactionData = it }
                    recordCallbackEvent(event)
                }
            }
        }
    }
    
    // ==========================================================================
    // Configuration
    // ==========================================================================
    
    var configBaseUrl by mutableStateOf(KPosTestConfig.baseUrl)
    var configAppId by mutableStateOf(KPosTestConfig.appId)
    var configAppSecret by mutableStateOf(KPosTestConfig.appSecret)
    var configDebugLogging by mutableStateOf(KPosTestConfig.debugLogging)
    
    fun applyConfig() {
        KPosTestConfig.baseUrl = configBaseUrl
        KPosTestConfig.appId = configAppId
        KPosTestConfig.appSecret = configAppSecret
        KPosTestConfig.debugLogging = configDebugLogging
        KPosTestConfig.defaultCallbackUrl = callbackServerUrl
        
        // Recreate client with new config
        client = KPosTestConfig.createClient()
        isSignedIn = false
        statusMessage = "Configuration updated. Please sign in."
    }
    
    // ==========================================================================
    // Sign In
    // ==========================================================================
    
    fun signIn() {
        viewModelScope.launch {
            executeApi("Sign In") {
                client = KPosTestConfig.createClient()
                val result = client!!.signIn()
                result.fold(
                    onSuccess = { data ->
                        platformPublicKey = data.platformPublicKey
                        isSignedIn = true
                        statusMessage = "Signed in successfully"
                        formatResponse("Sign In Success", mapOf(
                            "platformPublicKey" to data.platformPublicKey.take(50) + "...",
                            "appPrivateKey" to data.appPrivateKey.take(50) + "..."
                        ))
                    },
                    onFailure = { error ->
                        throw error
                    }
                )
            }
        }
    }
    
    // ==========================================================================
    // Sales Operations
    // ==========================================================================
    
    fun sale(amountCents: Long, tipAmountCents: Long = 0, callbackUrl: String? = null) {
        viewModelScope.launch {
            executeApi("Sale") {
                requireSignedIn()
                val result = client!!.sale(
                    amountCents = amountCents,
                    tipAmountCents = if (tipAmountCents > 0) tipAmountCents else null,
                    callbackUrl = callbackUrl?.takeIf { it.isNotBlank() }
                )
                handleTransactionResult("Sale", result)
            }
        }
    }
    
    fun voidTransaction(originOutTradeNo: String, managerPassword: String) {
        viewModelScope.launch {
            executeApi("Void Transaction") {
                requireSignedIn()
                val result = client!!.voidTransaction(
                    originOutTradeNo = originOutTradeNo,
                    managerPassword = managerPassword
                )
                handleTransactionResult("Void", result)
            }
        }
    }
    
    fun refundCard(
        refNo: String,
        commitTime: Long,
        managerPassword: String,
        refundAmountCents: Long? = null
    ) {
        viewModelScope.launch {
            executeApi("Card Refund") {
                requireSignedIn()
                val result = client!!.refundCard(
                    refNo = refNo,
                    commitTime = commitTime,
                    managerPassword = managerPassword,
                    refundAmountCents = refundAmountCents
                )
                handleTransactionResult("Card Refund", result)
            }
        }
    }
    
    fun refundQrCode(
        transactionNo: String,
        managerPassword: String,
        refundAmountCents: Long? = null
    ) {
        viewModelScope.launch {
            executeApi("QR Code Refund") {
                requireSignedIn()
                val result = client!!.refundQrCode(
                    transactionNo = transactionNo,
                    managerPassword = managerPassword,
                    refundAmountCents = refundAmountCents
                )
                handleTransactionResult("QR Code Refund", result)
            }
        }
    }
    
    fun queryTransaction(outTradeNo: String) {
        viewModelScope.launch {
            executeApi("Query Transaction") {
                requireSignedIn()
                val result = client!!.queryTransaction(outTradeNo)
                handleTransactionResult("Query", result)
            }
        }
    }
    
    // ==========================================================================
    // Tip Operations
    // ==========================================================================
    
    fun adjustTip(originOutTradeNo: String, tipAmountCents: Long) {
        viewModelScope.launch {
            executeApi("Tip Adjustment") {
                requireSignedIn()
                val result = client!!.adjustTip(
                    tipAmountCents = tipAmountCents,
                    originOutTradeNo = originOutTradeNo
                )
                handleTransactionResult("Tip Adjustment", result)
            }
        }
    }
    
    // ==========================================================================
    // Pre-Authorization Operations
    // ==========================================================================
    
    fun preAuthorize(amountCents: Long) {
        viewModelScope.launch {
            executeApi("Pre-Authorization") {
                requireSignedIn()
                val result = client!!.preAuthorize(amountCents = amountCents)
                handleTransactionResult("Pre-Authorization", result)
            }
        }
    }
    
    fun completePreAuth(
        refNo: String,
        commitTime: Long,
        completeAmountCents: Long,
        managerPassword: String
    ) {
        viewModelScope.launch {
            executeApi("Pre-Auth Complete") {
                requireSignedIn()
                val result = client!!.completePreAuth(
                    refNo = refNo,
                    commitTime = commitTime,
                    completeAmountCents = completeAmountCents,
                    managerPassword = managerPassword
                )
                handleTransactionResult("Pre-Auth Complete", result)
            }
        }
    }
    
    fun cancelPreAuth(
        refNo: String,
        commitTime: Long,
        managerPassword: String
    ) {
        viewModelScope.launch {
            executeApi("Pre-Auth Cancel") {
                requireSignedIn()
                val result = client!!.cancelPreAuth(
                    refNo = refNo,
                    commitTime = commitTime,
                    managerPassword = managerPassword
                )
                handleTransactionResult("Pre-Auth Cancel", result)
            }
        }
    }
    
    // ==========================================================================
    // Settlement Operations
    // ==========================================================================
    
    fun settle(printReceipt: Boolean = true, printDetails: Boolean = true, autoSignIn: Boolean = false) {
        viewModelScope.launch {
            executeApi("Settlement") {
                requireSignedIn()
                val result = client!!.settle(
                    settlementReceipt = printReceipt,
                    detailsReceipt = printDetails,
                    autoSignIn = autoSignIn
                )
                result.fold(
                    onSuccess = {
                        if (autoSignIn) {
                            statusMessage = "Settlement complete, auto signed in"
                        } else {
                            isSignedIn = false
                            statusMessage = "Settlement complete. Please sign in again."
                        }
                        formatResponse("Settlement Success", mapOf(
                            "printReceipt" to printReceipt,
                            "printDetails" to printDetails,
                            "autoSignIn" to autoSignIn
                        ))
                    },
                    onFailure = { throw it }
                )
            }
        }
    }
    
    fun querySettlement(previousBatch: Boolean = false) {
        viewModelScope.launch {
            executeApi("Query Settlement") {
                requireSignedIn()
                val result = if (previousBatch) {
                    client!!.queryPreviousSettlement()
                } else {
                    client!!.queryCurrentSettlement()
                }
                result.fold(
                    onSuccess = { response ->
                        val data = buildMap {
                            put("code", response.code)
                            put("message", response.message ?: "")
                            response.extra?.let { extra ->
                                put("merchantNo", extra.kpayMerchantNo)
                                put("terminalNo", extra.kpayTerminalNo)
                                put("batchNo", extra.batchNo)
                                put("settlementTime", extra.settlementTime)
                            }
                            response.data?.let { methods ->
                                put("paymentMethods", methods.size)
                                methods.forEachIndexed { index, method ->
                                    put("method_${index}_payMethod", method.payMethod)
                                    put("method_${index}_salesCount", method.salesCount)
                                    put("method_${index}_salesAmount", method.salesAmount)
                                }
                            }
                        }
                        formatResponse("Settlement Query", data)
                    },
                    onFailure = { throw it }
                )
            }
        }
    }
    
    // ==========================================================================
    // Print Operations
    // ==========================================================================
    
    fun printTest() {
        viewModelScope.launch {
            executeApi("Print Test") {
                requireSignedIn()
                val result = client!!.print {
                    title("KPOS API Test")
                    separator()
                    leftRight("Date", java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(java.util.Date()))
                    leftRight("Test", "Print API")
                    separator()
                    text("This is a test print from the KPOS API client library.")
                    feed(2)
                    qrCode("https://kpay.com")
                    feed(5)
                }
                result.fold(
                    onSuccess = {
                        formatResponse("Print Success", mapOf("status" to "Print job sent successfully"))
                    },
                    onFailure = { throw it }
                )
            }
        }
    }
    
    // ==========================================================================
    // Status & Action Operations
    // ==========================================================================
    
    fun queryStatus() {
        viewModelScope.launch {
            executeApi("Query Status") {
                requireSignedIn()
                val result = client!!.queryStatus()
                result.fold(
                    onSuccess = { response ->
                        formatResponse("Status Query", mapOf(
                            "code" to response.code,
                            "message" to (response.message ?: ""),
                            "isNormal" to response.isNormal,
                            "isBusy" to response.isBusy,
                            "isReady" to response.isReadyForTransaction
                        ))
                    },
                    onFailure = { throw it }
                )
            }
        }
    }
    
    fun sendAction(actionType: String) {
        viewModelScope.launch {
            executeApi("Send Action: $actionType") {
                requireSignedIn()
                val result = when (actionType) {
                    "POS_SIGNIN" -> client!!.actionPosSignIn()
                    "QUERY_RETRY" -> client!!.actionQueryRetry()
                    "QUERY_IGNORE" -> client!!.actionQueryIgnore()
                    "READ_CARD" -> client!!.actionReadCard()
                    "SALE_REVERSAL" -> client!!.actionSaleReversal()
                    "POS_GET_QR_CODE" -> client!!.actionGetQrCode()
                    "POS_QR_QUERY" -> client!!.actionQrQuery()
                    else -> throw IllegalArgumentException("Unknown action: $actionType")
                }
                result.fold(
                    onSuccess = { response ->
                        formatResponse("Action: $actionType", mapOf(
                            "code" to response.code,
                            "message" to (response.message ?: ""),
                            "success" to response.isSuccess
                        ))
                    },
                    onFailure = { throw it }
                )
            }
        }
    }
    
    // ==========================================================================
    // Helper Methods
    // ==========================================================================
    
    private fun requireSignedIn() {
        if (!isSignedIn || client == null) {
            throw IllegalStateException("Please sign in first")
        }
    }
    
    private suspend fun executeApi(operation: String, block: suspend () -> Unit) {
        isLoading = true
        lastError = null
        try {
            block()
        } catch (e: Exception) {
            lastError = e.message ?: "Unknown error"
            lastResponse = buildString {
                appendLine("=== $operation FAILED ===")
                appendLine("Error: ${e.message}")
                appendLine("Type: ${e::class.simpleName}")
            }
        } finally {
            isLoading = false
        }
    }
    
    private fun handleTransactionResult(operation: String, result: Result<TransactionData>) {
        result.fold(
            onSuccess = { data ->
                lastTransactionData = data
                formatResponse("$operation Success", mapOf(
                    "outTradeNo" to data.outTradeNo,
                    "transactionNo" to (data.transactionNo ?: "N/A"),
                    "refNo" to (data.refNo ?: "N/A"),
                    "payAmount" to data.payAmount,
                    "tipsAmount" to (data.tipsAmount ?: "0"),
                    "payCurrency" to data.payCurrency,
                    "payMethod" to data.payMethod,
                    "transactionType" to data.transactionType,
                    "payResult" to data.payResult,
                    "commitTime" to (data.commitTime?.toString() ?: "N/A"),
                    "reason" to (data.reason ?: "")
                ))
            },
            onFailure = { error ->
                if (error is KPosException && error.code == KPosException.ASYNC_CALLBACK_PENDING) {
                    formatResponse("$operation Pending", mapOf(
                        "status" to "Awaiting callback result",
                        "message" to (error.message ?: ""),
                        "hint" to "Monitor Callback panel for updates"
                    ))
                } else {
                    throw error
                }
            }
        )
    }
    
    private fun formatResponse(title: String, data: Map<String, Any?>) {
        lastResponse = buildString {
            appendLine("=== $title ===")
            appendLine("Time: ${java.text.SimpleDateFormat("HH:mm:ss.SSS").format(java.util.Date())}")
            appendLine()
            data.forEach { (key, value) ->
                appendLine("$key: $value")
            }
        }
    }
    
    fun clearResponse() {
        lastResponse = ""
        lastError = null
    }
    
    fun generateOrderNumber(prefix: String = ""): String {
        return KPosFormatUtils.generateOrderNumber(prefix)
    }

    private fun recordCallbackEvent(event: KPosCallbackEvent) {
        val transaction = event.transaction
        val formatter = java.text.SimpleDateFormat("HH:mm:ss.SSS")
        val payResult = transaction?.payResultEnum
        val (title, status, errorMessage) = when (payResult) {
            PayResult.SUCCESS -> Triple("Callback Success", "Sale completed", null)
            PayResult.FAILED -> Triple("Callback Failed", "Sale failed", transaction?.reason)
            PayResult.CANCELLED -> Triple("Callback Cancelled", "User cancelled transaction", transaction?.reason)
            PayResult.TIMEOUT -> Triple("Callback Timeout", "Transaction timed out", transaction?.reason)
            PayResult.REFUNDED -> Triple("Callback Refunded", "Transaction refunded", transaction?.reason)
            PayResult.VOIDED -> Triple("Callback Voided", "Transaction voided", transaction?.reason)
            PayResult.PENDING -> Triple("Callback Pending", "Transaction still processing", transaction?.reason)
            else -> Triple("Callback Update", "Status updated", transaction?.reason)
        }

        statusMessage = status
        lastError = errorMessage?.takeIf { it.isNotBlank() }

        val detailBuilder = buildString {
            appendLine("=== $title ===")
            appendLine("Time: ${formatter.format(java.util.Date(event.receivedAt))}")
            transaction?.let {
                appendLine("outTradeNo: ${it.outTradeNo}")
                appendLine("payResult: ${it.payResult} (${payResult?.name ?: "UNKNOWN"})")
                appendLine("payAmount: ${it.payAmount}")
                appendLine("payMethod: ${it.payMethod}")
                appendLine("transactionType: ${it.transactionType}")
                it.reason?.takeIf { reason -> reason.isNotBlank() }?.let { reason ->
                    appendLine("reason: $reason")
                }
                it.refNo?.takeIf { ref -> ref.isNotBlank() }?.let { ref ->
                    appendLine("refNo: $ref")
                }
            }
            appendLine()
            appendLine("Raw Body:")
            appendLine(event.rawBody)
        }

        lastResponse = detailBuilder
    }

    fun startCallbackListener(
        port: Int = KPosCallbackServer.DEFAULT_PORT,
        path: String = KPosCallbackServer.DEFAULT_PATH
    ) {
        if (callbackServerRunning) {
            callbackServerUrl = KPosCallbackMonitor.currentEndpoint()?.url
            callbackServerError = null
            return
        }
        try {
            val endpoint = KPosCallbackMonitor.start(port, path)
            callbackServerRunning = true
            callbackServerUrl = endpoint.url
            callbackServerError = null
            KPosTestConfig.defaultCallbackUrl = endpoint.url
            client = null
            isSignedIn = false
            statusMessage = "Callback listener running. Please sign in again."
        } catch (e: IOException) {
            callbackServerRunning = false
            callbackServerError = e.message ?: "Unable to start callback listener"
        } catch (e: Exception) {
            callbackServerRunning = false
            callbackServerError = e.message ?: "Unable to start callback listener"
        }
    }

    fun stopCallbackListener() {
        if (!callbackServerRunning) return
        KPosCallbackMonitor.stop()
        callbackServerRunning = false
        callbackServerUrl = null
        callbackServerError = null
        callbackEvents = emptyList()
        if (KPosTestConfig.defaultCallbackUrl != null) {
            KPosTestConfig.defaultCallbackUrl = null
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopCallbackListener()
    }
}
