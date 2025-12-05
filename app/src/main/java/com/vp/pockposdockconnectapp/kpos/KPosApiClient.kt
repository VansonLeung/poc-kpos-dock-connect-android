package com.vp.pockposdockconnectapp.kpos

import android.util.Log
import com.vp.pockposdockconnectapp.kpos.api.KPosApiService
import com.vp.pockposdockconnectapp.kpos.api.KPosConfig
import com.vp.pockposdockconnectapp.kpos.api.KPosHttpClient
import com.vp.pockposdockconnectapp.kpos.callback.KPosCallbackMonitor
import com.vp.pockposdockconnectapp.kpos.model.*
import com.vp.pockposdockconnectapp.kpos.util.KPosCrypto
import com.vp.pockposdockconnectapp.kpos.util.KPosFormatUtils
import java.io.IOException

/**
 * KPOS API Client - Main Entry Point
 * 
 * This is the primary facade for interacting with the KPOS payment terminal API.
 * It provides a clean, easy-to-use interface for all payment operations.
 * 
 * Usage:
 * ```kotlin
 * val client = KPosApiClient.create(
 *     appId = "your-app-id",
 *     appSecret = "your-app-secret"
 * )
 * 
 * // Sign in first
 * val signInResult = client.signIn()
 * 
 * // Perform a sale
 * val saleResult = client.sale(amountCents = 1000) // $10.00
 * ```
 */
class KPosApiClient private constructor(
    private val config: KPosConfig,
    private val apiService: KPosApiService
) {
    /**
     * Platform RSA public key received from sign-in (for encrypting sensitive data like manager password)
     */
    private var platformPublicKey: String? = null

    /**
     * Application private key received from sign-in (for signing requests)
     */
    private var appPrivateKey: String? = null

    /**
     * Whether the client is currently signed in
     */
    val isSignedIn: Boolean
        get() = platformPublicKey != null && appPrivateKey != null

    private val configCallbackUrl: String? = config.defaultCallbackUrl?.takeIf { it.isNotBlank() }
    private val localCallbackUrl: String? = initializeLocalCallbackUrl()?.takeIf { it.isNotBlank() }

    // ==========================================================================
    // Authentication
    // ==========================================================================

    /**
     * Sign in to the KPOS terminal
     * 
     * This must be called before any other operations.
     * The response contains:
     * - platformPublicKey: Used for encrypting sensitive data (manager password)
     * - appPrivateKey: Used for signing API requests
     */
    suspend fun signIn(): Result<SignInData> {
        val request = SignInRequest(
            appId = config.appId,
            appSecret = config.appSecret
        )
        val response = apiService.signIn(request)
        
        return if (response.isSuccess && response.data != null) {
            platformPublicKey = response.data.platformPublicKey
            appPrivateKey = response.data.appPrivateKey
            Result.success(response.data)
        } else {
            Result.failure(KPosException(response.code, response.message))
        }
    }

    // ==========================================================================
    // Sales Operations
    // ==========================================================================

    /**
     * Initiate a sales transaction
     * 
     * @param amountCents Amount in cents (smallest currency unit)
     * @param outTradeNo Unique order number (auto-generated if not provided)
     * @param tipAmountCents Optional tip amount in cents
     * @param callbackUrl Optional callback URL for async notification
     */
    suspend fun sale(
        amountCents: Long,
        outTradeNo: String = KPosFormatUtils.generateOrderNumber(),
        tipAmountCents: Long? = null,
        callbackUrl: String? = null
    ): Result<TransactionData> {
        val request = SalesRequest.simple(
            outTradeNo = outTradeNo,
            amountCents = amountCents,
            tipAmountCents = tipAmountCents,
            callbackUrl = resolveCallbackUrl(callbackUrl).also {
                if (config.debugLogging) {
                    Log.d(TAG, "Sale request outTradeNo=$outTradeNo callbackUrl=${it ?: "<none>"}")
                }
            }
        )
        return executeTransaction { apiService.sales(request) }
    }

    /**
     * Cancel (void) a transaction
     * 
     * @param outTradeNo New unique order number for this cancellation
     * @param originOutTradeNo Original transaction order number to void
     * @param managerPassword Manager password (will be encrypted)
     */
    suspend fun voidTransaction(
        outTradeNo: String = KPosFormatUtils.generateOrderNumber("VOID"),
        originOutTradeNo: String,
        managerPassword: String
    ): Result<TransactionData> {
        val encryptedPassword = encryptPassword(managerPassword)
            ?: return Result.failure(KPosException(KPosException.NOT_SIGNED_IN, "Must sign in first to encrypt password"))

        val request = SalesCancelRequest(
            outTradeNo = outTradeNo,
            originOutTradeNo = originOutTradeNo,
            managerPassword = encryptedPassword
        )
        return executeTransaction { apiService.salesCancel(request) }
    }

    /**
     * Refund a card transaction
     * 
     * @param refundAmountCents Refund amount in cents (optional for full refund)
     * @param outTradeNo New unique order number for this refund
     * @param refNo Reference number of the original transaction
     * @param commitTime Commit time of the original transaction
     * @param managerPassword Manager password (will be encrypted)
     */
    suspend fun refundCard(
        refNo: String,
        commitTime: Long,
        managerPassword: String,
        refundAmountCents: Long? = null,
        outTradeNo: String = KPosFormatUtils.generateOrderNumber("REF")
    ): Result<TransactionData> {
        val encryptedPassword = encryptPassword(managerPassword)
            ?: return Result.failure(KPosException(KPosException.NOT_SIGNED_IN, "Must sign in first to encrypt password"))

        val request = SalesRefundRequest.forCard(
            outTradeNo = outTradeNo,
            refNo = refNo,
            commitTime = commitTime,
            managerPassword = encryptedPassword,
            refundAmountCents = refundAmountCents
        )
        return executeTransaction { apiService.salesRefund(request) }
    }

    /**
     * Refund a QR code transaction
     * 
     * @param transactionNo Transaction number of the original transaction
     * @param managerPassword Manager password (will be encrypted)
     * @param refundAmountCents Refund amount in cents (optional for full refund)
     * @param outTradeNo New unique order number for this refund
     */
    suspend fun refundQrCode(
        transactionNo: String,
        managerPassword: String,
        refundAmountCents: Long? = null,
        outTradeNo: String = KPosFormatUtils.generateOrderNumber("REF")
    ): Result<TransactionData> {
        val encryptedPassword = encryptPassword(managerPassword)
            ?: return Result.failure(KPosException(KPosException.NOT_SIGNED_IN, "Must sign in first to encrypt password"))

        val request = SalesRefundRequest.forQrCode(
            outTradeNo = outTradeNo,
            transactionNo = transactionNo,
            managerPassword = encryptedPassword,
            refundAmountCents = refundAmountCents
        )
        return executeTransaction { apiService.salesRefund(request) }
    }

    /**
     * Query transaction status
     * 
     * @param outTradeNo Order number to query
     */
    suspend fun queryTransaction(outTradeNo: String): Result<TransactionData> {
        val request = QueryRequest(outTradeNo = outTradeNo)
        return executeTransaction { apiService.query(request) }
    }

    /**
     * Query transaction by reference number
     */
    suspend fun queryByRefNo(refNo: String): Result<TransactionData> {
        val request = QueryRequest(refNo = refNo)
        return executeTransaction { apiService.query(request) }
    }

    // ==========================================================================
    // Tip Operations
    // ==========================================================================

    /**
     * Adjust tip for a transaction
     * 
     * @param tipAmountCents New tip amount in cents
     * @param originOutTradeNo Original transaction order number
     * @param outTradeNo New unique order number
     */
    suspend fun adjustTip(
        tipAmountCents: Long,
        originOutTradeNo: String,
        outTradeNo: String = KPosFormatUtils.generateOrderNumber("TIP")
    ): Result<TransactionData> {
        val request = TipAdjustmentRequest.create(
            outTradeNo = outTradeNo,
            originOutTradeNo = originOutTradeNo,
            tipAmountCents = tipAmountCents
        )
        return executeTransaction { apiService.tipAdjustment(request) }
    }

    // ==========================================================================
    // Pre-Authorization Operations
    // ==========================================================================

    /**
     * Create a pre-authorization
     * 
     * @param amountCents Pre-auth amount in cents
     * @param outTradeNo Unique order number
     */
    suspend fun preAuthorize(
        amountCents: Long,
        outTradeNo: String = KPosFormatUtils.generateOrderNumber("PRE")
    ): Result<TransactionData> {
        val request = PreAuthRequest.create(
            outTradeNo = outTradeNo,
            amountCents = amountCents
        )
        return executeTransaction { apiService.preAuth(request) }
    }

    /**
     * Complete (capture) a pre-authorization
     * 
     * @param completeAmountCents Final amount to charge
     * @param outTradeNo New unique order number
     * @param refNo Reference number of the pre-auth
     * @param commitTime Commit time of the pre-auth
     * @param managerPassword Manager password
     */
    suspend fun completePreAuth(
        completeAmountCents: Long,
        outTradeNo: String = KPosFormatUtils.generateOrderNumber("COMP"),
        refNo: String,
        commitTime: Long,
        managerPassword: String
    ): Result<TransactionData> {
        val encryptedPassword = encryptPassword(managerPassword)
            ?: return Result.failure(KPosException(KPosException.NOT_SIGNED_IN, "Must sign in first to encrypt password"))

        val request = PreAuthCompleteRequest.create(
            outTradeNo = outTradeNo,
            refNo = refNo,
            commitTime = commitTime,
            completeAmountCents = completeAmountCents,
            managerPassword = encryptedPassword
        )
        return executeTransaction { apiService.preAuthComplete(request) }
    }

    /**
     * Cancel a pre-authorization
     * 
     * @param outTradeNo New unique order number
     * @param refNo Reference number of the pre-auth
     * @param commitTime Commit time of the pre-auth
     * @param managerPassword Manager password
     */
    suspend fun cancelPreAuth(
        outTradeNo: String = KPosFormatUtils.generateOrderNumber("PCAN"),
        refNo: String,
        commitTime: Long,
        managerPassword: String
    ): Result<TransactionData> {
        val encryptedPassword = encryptPassword(managerPassword)
            ?: return Result.failure(KPosException(KPosException.NOT_SIGNED_IN, "Must sign in first to encrypt password"))

        val request = PreAuthCancelRequest(
            outTradeNo = outTradeNo,
            refNo = refNo,
            commitTime = commitTime,
            managerPassword = encryptedPassword
        )
        return executeTransaction { apiService.preAuthCancel(request) }
    }

    // ==========================================================================
    // Settlement Operations
    // ==========================================================================

    /**
     * Initiate settlement (batch close)
     * 
     * @param settlementReceipt Whether to print settlement summary receipt
     * @param detailsReceipt Whether to print transaction details receipt
     * @param autoSignIn Whether to auto sign-in after settlement
     */
    suspend fun settle(
        settlementReceipt: Boolean = true,
        detailsReceipt: Boolean = true,
        autoSignIn: Boolean = false
    ): Result<Unit> {
        val request = SettlementRequest(
            settlementReceipt = settlementReceipt,
            detailsReceipt = detailsReceipt,
            autoSignIn = autoSignIn
        )
        val response = apiService.settlement(request)
        return if (response.isSuccess) {
            Result.success(Unit)
        } else {
            Result.failure(KPosException(response.code, response.message))
        }
    }

    /**
     * Query current batch settlement data
     */
    suspend fun queryCurrentSettlement(): Result<SettlementQueryResponse> {
        val request = QuerySettlementRequest.currentBatch()
        return apiService.querySettlement(request).let { response ->
            if (response.isSuccess) {
                Result.success(response)
            } else {
                Result.failure(KPosException(response.code, response.message))
            }
        }
    }

    /**
     * Query previous batch settlement data
     */
    suspend fun queryPreviousSettlement(): Result<SettlementQueryResponse> {
        val request = QuerySettlementRequest.previousBatch()
        return apiService.querySettlement(request).let { response ->
            if (response.isSuccess) {
                Result.success(response)
            } else {
                Result.failure(KPosException(response.code, response.message))
            }
        }
    }

    // ==========================================================================
    // Print Operations
    // ==========================================================================

    /**
     * Print custom content using builder pattern
     * 
     * Usage:
     * ```kotlin
     * client.print {
     *     title("Receipt")
     *     separator()
     *     leftRight("Item 1", "$10.00")
     *     leftRight("Item 2", "$5.00")
     *     separator()
     *     leftRight("Total", "$15.00")
     *     qrCode("https://example.com")
     *     feed(5)
     * }
     * ```
     */
    suspend fun print(
        builder: PrintRequestBuilder.() -> Unit
    ): Result<Unit> {
        val printBuilder = PrintRequestBuilder.create()
        builder(printBuilder)
        val request = printBuilder.build()
        
        val response = apiService.print(request)
        return if (response.isSuccess) {
            Result.success(Unit)
        } else {
            Result.failure(KPosException(response.code, response.message))
        }
    }

    // ==========================================================================
    // Status & Action Operations (Kiosk Mode)
    // ==========================================================================

    /**
     * Query terminal status
     * 
     * Returns status code and message indicating terminal state:
     * - 91000: Terminal is in normal/idle state, ready for transactions
     * - 50002: Terminal is busy
     */
    suspend fun queryStatus(): Result<StatusQueryResponse> {
        return apiService.queryStatus().let { response ->
            Result.success(response)
        }
    }

    /**
     * Check if terminal is ready for new transactions
     */
    suspend fun isTerminalReady(): Boolean {
        return try {
            queryStatus().getOrNull()?.isReadyForTransaction == true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Trigger POS sign-in action (Kiosk mode)
     */
    suspend fun actionPosSignIn(): Result<ActionResponse> {
        val response = apiService.action(ActionRequest.posSignIn())
        return if (response.isSuccess) {
            Result.success(response)
        } else {
            Result.failure(KPosException(response.code, response.message))
        }
    }

    /**
     * Retry QR code query (Kiosk mode)
     */
    suspend fun actionQueryRetry(): Result<ActionResponse> {
        val response = apiService.action(ActionRequest.queryRetry())
        return if (response.isSuccess) {
            Result.success(response)
        } else {
            Result.failure(KPosException(response.code, response.message))
        }
    }

    /**
     * Ignore current QR transaction (Kiosk mode)
     */
    suspend fun actionQueryIgnore(): Result<ActionResponse> {
        val response = apiService.action(ActionRequest.queryIgnore())
        return if (response.isSuccess) {
            Result.success(response)
        } else {
            Result.failure(KPosException(response.code, response.message))
        }
    }

    /**
     * Retry card reading (Kiosk mode)
     */
    suspend fun actionReadCard(): Result<ActionResponse> {
        val response = apiService.action(ActionRequest.readCard())
        return if (response.isSuccess) {
            Result.success(response)
        } else {
            Result.failure(KPosException(response.code, response.message))
        }
    }

    /**
     * Retry sale reversal (Kiosk mode)
     */
    suspend fun actionSaleReversal(): Result<ActionResponse> {
        val response = apiService.action(ActionRequest.saleReversal())
        return if (response.isSuccess) {
            Result.success(response)
        } else {
            Result.failure(KPosException(response.code, response.message))
        }
    }

    /**
     * Get QR code data for forward scan payment (Kiosk mode)
     */
    suspend fun actionGetQrCode(): Result<ActionResponse> {
        val response = apiService.action(ActionRequest.getQrCode())
        return if (response.isSuccess) {
            Result.success(response)
        } else {
            Result.failure(KPosException(response.code, response.message))
        }
    }

    /**
     * Query QR transaction result (Kiosk mode)
     */
    suspend fun actionQrQuery(): Result<ActionResponse> {
        val response = apiService.action(ActionRequest.qrQuery())
        return if (response.isSuccess) {
            Result.success(response)
        } else {
            Result.failure(KPosException(response.code, response.message))
        }
    }

    // ==========================================================================
    // Helper Methods
    // ==========================================================================

    private fun encryptPassword(password: String): String? {
        return platformPublicKey?.let { KPosCrypto.encrypt(password, it) }
    }

    private fun initializeLocalCallbackUrl(): String? {
        if (!config.enableLocalCallbackServer) return null
        return try {
            val endpoint = KPosCallbackMonitor.start(
                port = config.callbackServerPort,
                path = config.callbackServerPath
            )
            if (config.debugLogging) {
                Log.i(TAG, "Local callback server ready url=${endpoint.url ?: "N/A"}")
            }
            endpoint.url
        } catch (e: IOException) {
            if (config.debugLogging) {
                Log.w(TAG, "Unable to start local callback server: ${e.message}", e)
            }
            null
        } catch (e: Exception) {
            if (config.debugLogging) {
                Log.w(TAG, "Callback server error: ${e.message}", e)
            }
            null
        }
    }

    private fun resolveCallbackUrl(overrideUrl: String?): String? {
        val resolved = overrideUrl?.takeIf { it.isNotBlank() }
            ?: configCallbackUrl
            ?: localCallbackUrl
        if (config.debugLogging) {
            val source = when {
                overrideUrl?.isNotBlank() == true -> "override"
                configCallbackUrl != null -> "config"
                localCallbackUrl != null -> "local"
                else -> "none"
            }
            Log.d(TAG, "Resolved callbackUrl source=$source value=${resolved ?: "<none>"}")
        }
        return resolved
    }

    private suspend fun executeTransaction(
        apiCall: suspend () -> KPosResponse<TransactionData>
    ): Result<TransactionData> {
        val response = apiCall()
        return if (response.isSuccess) {
            response.data?.let { Result.success(it) }
                ?: Result.failure(
                    KPosException(
                        KPosException.ASYNC_CALLBACK_PENDING,
                        "Awaiting callback result from terminal"
                    )
                )
        } else {
            Result.failure(KPosException(response.code, response.message))
        }
    }

    // ==========================================================================
    // Factory Methods
    // ==========================================================================

    companion object {
        private const val TAG = "KPosApiClient"
        /**
         * Create a new KPosApiClient with the given credentials
         * 
         * @param appId Application ID (開發者應用ID)
         * @param appSecret Application secret (開發者應用密鑰)
         * @param baseUrl KPOS API base URL
         * @param debugLogging Enable debug logging for requests/responses
         */
        fun create(
            appId: String,
            appSecret: String,
            baseUrl: String = KPosConfig.DEFAULT_BASE_URL,
            debugLogging: Boolean = false,
            defaultCallbackUrl: String? = null,
            actionCallbackUrl: String? = null,
            enableLocalCallbackServer: Boolean = true,
            callbackServerPort: Int = KPosConfig.DEFAULT_LOCAL_CALLBACK_PORT,
            callbackServerPath: String = KPosConfig.DEFAULT_LOCAL_CALLBACK_PATH
        ): KPosApiClient {
            val config = KPosConfig.builder(appId, appSecret)
                .baseUrl(baseUrl)
                .debugLogging(debugLogging)
                .defaultCallbackUrl(defaultCallbackUrl)
                .actionCallbackUrl(actionCallbackUrl)
                .enableLocalCallbackServer(enableLocalCallbackServer)
                .callbackServerPort(callbackServerPort)
                .callbackServerPath(callbackServerPath)
                .build()

            val apiService = KPosHttpClient(config)
            return KPosApiClient(config, apiService)
        }

        /**
         * Create a new KPosApiClient with a custom config
         */
        fun create(config: KPosConfig): KPosApiClient {
            val apiService = KPosHttpClient(config)
            return KPosApiClient(config, apiService)
        }

        /**
         * Create a new KPosApiClient with a custom API service (for testing)
         */
        fun create(config: KPosConfig, apiService: KPosApiService): KPosApiClient {
            return KPosApiClient(config, apiService)
        }
    }
}

/**
 * KPOS Exception
 */
class KPosException(
    val code: Int,
    override val message: String?
) : Exception(message) {
    override fun toString(): String = "KPosException(code=$code, message=$message)"

    companion object {
        // Client-side error codes
        const val NOT_SIGNED_IN = -2001
        const val ASYNC_CALLBACK_PENDING = -2002
    }
}
