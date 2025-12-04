package com.vp.pockposdockconnectapp.kpos.api

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import com.vp.pockposdockconnectapp.kpos.model.*
import com.vp.pockposdockconnectapp.kpos.util.KPosCrypto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * KPOS HTTP Client Implementation
 * 
 * Implements KPosApiService using OkHttp for HTTP communication.
 * Handles request signing, authentication headers, and response parsing.
 * 
 * Authentication notes:
 * - Sign-in (POST /v2/pos/sign): Only requires timestamp and nonceStr headers
 * - All other APIs: Require appId, signature, timestamp, nonceStr headers
 * - The signature is created using the appPrivateKey received from sign-in
 */
class KPosHttpClient(
    private val config: KPosConfig
) : KPosApiService {

    private val gson: Gson = GsonBuilder()
        .setDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
        .create()

    /**
     * The application private key received from sign-in, used for signing requests
     */
    private var appPrivateKey: String? = null

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(config.connectTimeoutMs, TimeUnit.MILLISECONDS)
        .readTimeout(config.readTimeoutMs, TimeUnit.MILLISECONDS)
        .writeTimeout(config.timeoutMs, TimeUnit.MILLISECONDS)
        .apply {
            if (config.debugLogging) {
                addInterceptor(LoggingInterceptor())
            }
        }
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    // ==========================================================================
    // Authentication
    // ==========================================================================

    override suspend fun signIn(request: SignInRequest): KPosResponse<SignInData> {
        // Sign-in uses special headers (no appId or signature)
        val result = postSignIn(KPosConfig.Companion.Endpoints.SIGN_IN, request)
        
        // Store the private key for future request signing
        if (result.isSuccess && result.data != null) {
            appPrivateKey = result.data.appPrivateKey
        }
        
        return result
    }

    // ==========================================================================
    // Sales Operations
    // ==========================================================================

    override suspend fun sales(request: SalesRequest): KPosResponse<TransactionData> {
        return post(KPosConfig.Companion.Endpoints.SALES, request)
    }

    override suspend fun salesCancel(request: SalesCancelRequest): KPosResponse<TransactionData> {
        return post(KPosConfig.Companion.Endpoints.SALES_CANCEL, request)
    }

    override suspend fun salesRefund(request: SalesRefundRequest): KPosResponse<TransactionData> {
        return post(KPosConfig.Companion.Endpoints.SALES_REFUND, request)
    }

    override suspend fun salesClose(request: SalesCloseRequest): KPosResponse<TransactionData> {
        return post(KPosConfig.Companion.Endpoints.SALES_CLOSE, request)
    }

    override suspend fun query(request: QueryRequest): KPosResponse<TransactionData> {
        val queryParams = request.toQueryParams()
        return get(KPosConfig.Companion.Endpoints.QUERY, queryParams)
    }

    // ==========================================================================
    // Tip Operations
    // ==========================================================================

    override suspend fun tipAdjustment(request: TipAdjustmentRequest): KPosResponse<TransactionData> {
        return post(KPosConfig.Companion.Endpoints.TIP_ADJUSTMENT, request)
    }

    override suspend fun tipAdjustmentCancel(request: TipAdjustmentCancelRequest): KPosResponse<TransactionData> {
        return post(KPosConfig.Companion.Endpoints.TIP_ADJUSTMENT_CANCEL, request)
    }

    // ==========================================================================
    // Pre-Authorization Operations
    // ==========================================================================

    override suspend fun preAuth(request: PreAuthRequest): KPosResponse<TransactionData> {
        return post(KPosConfig.Companion.Endpoints.PREAUTH, request)
    }

    override suspend fun preAuthAdjustment(request: PreAuthAdjustmentRequest): KPosResponse<TransactionData> {
        return post(KPosConfig.Companion.Endpoints.PREAUTH_ADJUSTMENT, request)
    }

    override suspend fun preAuthCancel(request: PreAuthCancelRequest): KPosResponse<TransactionData> {
        return post(KPosConfig.Companion.Endpoints.PREAUTH_CANCEL, request)
    }

    override suspend fun preAuthComplete(request: PreAuthCompleteRequest): KPosResponse<TransactionData> {
        return post(KPosConfig.Companion.Endpoints.PREAUTH_COMPLETE, request)
    }

    override suspend fun preAuthCompleteCancel(request: PreAuthCompleteCancelRequest): KPosResponse<TransactionData> {
        return post(KPosConfig.Companion.Endpoints.PREAUTH_COMPLETE_CANCEL, request)
    }

    // ==========================================================================
    // Settlement Operations
    // ==========================================================================

    override suspend fun settlement(request: SettlementRequest): KPosResponse<Unit> {
        return post(KPosConfig.Companion.Endpoints.SETTLEMENT, request)
    }

    override suspend fun querySettlement(request: QuerySettlementRequest): SettlementQueryResponse {
        val queryParams = request.toQueryParams()
        return getSettlement(KPosConfig.Companion.Endpoints.QUERY_SETTLEMENT, queryParams)
    }

    // ==========================================================================
    // Print Operations
    // ==========================================================================

    override suspend fun print(request: PrintRequest): KPosResponse<Unit> {
        return post(KPosConfig.Companion.Endpoints.PRINT, request.toRequestBody())
    }

    // ==========================================================================
    // Status & Action Operations
    // ==========================================================================

    override suspend fun queryStatus(): StatusQueryResponse {
        return getStatus(KPosConfig.Companion.Endpoints.STATUS_QUERY)
    }

    override suspend fun action(request: ActionRequest): ActionResponse {
        return postAction(KPosConfig.Companion.Endpoints.ACTION, request.toRequestBody())
    }

    // ==========================================================================
    // HTTP Request Methods
    // ==========================================================================

    /**
     * POST request for sign-in (special headers without appId or signature)
     */
    private suspend fun postSignIn(endpoint: String, body: Any): KPosResponse<SignInData> = 
        withContext(Dispatchers.IO) {
            val url = "${config.baseUrl}$endpoint"
            val jsonBody = gson.toJson(body)
            val timestamp = System.currentTimeMillis().toString()
            val nonce = generateNonce()

            val request = Request.Builder()
                .url(url)
                .post(jsonBody.toRequestBody(jsonMediaType))
                .header(KPosConfig.Companion.Headers.CONTENT_TYPE, KPosConfig.Companion.Headers.CONTENT_TYPE_JSON)
                .header(KPosConfig.Companion.Headers.TIMESTAMP, timestamp)
                .header(KPosConfig.Companion.Headers.NONCE, nonce)
                .build()

            executeRequest(request)
        }

    /**
     * POST request with authentication headers
     */
    private suspend inline fun <reified T> post(endpoint: String, body: Any): KPosResponse<T> = 
        withContext(Dispatchers.IO) {
            val url = "${config.baseUrl}$endpoint"
            val jsonBody = gson.toJson(body)
            val request = buildAuthenticatedRequest(url, jsonBody, "POST")
            executeRequest(request)
        }

    /**
     * GET request with authentication headers
     */
    private suspend inline fun <reified T> get(endpoint: String, queryParams: Map<String, String>): KPosResponse<T> = 
        withContext(Dispatchers.IO) {
            val baseUrl = "${config.baseUrl}$endpoint".toHttpUrlOrNull()
                ?: throw IllegalArgumentException("Invalid URL: ${config.baseUrl}$endpoint")
            
            val urlBuilder = baseUrl.newBuilder()
            queryParams.forEach { (key, value) ->
                urlBuilder.addQueryParameter(key, value)
            }

            val request = buildAuthenticatedRequest(urlBuilder.build().toString(), null, "GET")
            executeRequest(request)
        }

    /**
     * GET request for settlement query (returns SettlementQueryResponse)
     */
    private suspend fun getSettlement(endpoint: String, queryParams: Map<String, String>): SettlementQueryResponse = 
        withContext(Dispatchers.IO) {
            val baseUrl = "${config.baseUrl}$endpoint".toHttpUrlOrNull()
                ?: throw IllegalArgumentException("Invalid URL: ${config.baseUrl}$endpoint")
            
            val urlBuilder = baseUrl.newBuilder()
            queryParams.forEach { (key, value) ->
                urlBuilder.addQueryParameter(key, value)
            }

            val request = buildAuthenticatedRequest(urlBuilder.build().toString(), null, "GET")
            executeSettlementRequest(request)
        }

    /**
     * GET request for status query (returns StatusQueryResponse)
     */
    private suspend fun getStatus(endpoint: String): StatusQueryResponse = 
        withContext(Dispatchers.IO) {
            val url = "${config.baseUrl}$endpoint"
            val request = buildAuthenticatedRequest(url, null, "GET")
            executeStatusRequest(request)
        }

    /**
     * POST request for action (returns ActionResponse)
     */
    private suspend fun postAction(endpoint: String, body: Map<String, Any?>): ActionResponse = 
        withContext(Dispatchers.IO) {
            val url = "${config.baseUrl}$endpoint"
            val jsonBody = gson.toJson(body)
            val request = buildAuthenticatedRequest(url, jsonBody, "POST")
            executeActionRequest(request)
        }

    /**
     * Build an authenticated request with proper headers and signature
     * 
     * Signature format (each line ends with \n including the last line):
     * For POST/PUT:
     *   {METHOD}\n
     *   {PATH_WITH_QUERY}\n
     *   {TIMESTAMP}\n
     *   {NONCE_STR}\n
     *   {BODY}\n
     * 
     * For GET:
     *   {METHOD}\n
     *   {PATH_WITH_QUERY}\n
     *   {TIMESTAMP}\n
     *   {NONCE_STR}\n
     */
    private fun buildAuthenticatedRequest(url: String, body: String?, method: String): Request {
        val timestamp = System.currentTimeMillis().toString()
        val nonce = generateNonce()
        
        // Parse URL to get path with query string
        val parsedUrl = url.toHttpUrlOrNull() 
            ?: throw IllegalArgumentException("Invalid URL: $url")
        
        // Get path with query string (e.g., /v2/pos/query?outTradeNo=xxx)
        val pathWithQuery = buildString {
            append(parsedUrl.encodedPath)
            if (parsedUrl.querySize > 0) {
                append("?")
                append(parsedUrl.encodedQuery)
            }
        }

        // Build signature string according to KPOS documentation
        // Each line ends with \n (ASCII 0x0A), including the last line
        val signatureString = buildString {
            append(method)
            append("\n")
            append(pathWithQuery)
            append("\n")
            append(timestamp)
            append("\n")
            append(nonce)
            append("\n")
            if (body != null && (method == "POST" || method == "PUT")) {
                append(body)
                append("\n")
            }
        }

        // Create signature using appPrivateKey from sign-in
        val signature = appPrivateKey?.let { privateKey ->
            if (config.debugLogging) {
                android.util.Log.d("KPosHttp", "Signature String (raw):\n$signatureString")
                android.util.Log.d("KPosHttp", "Signature String (escaped): ${signatureString.replace("\n", "\\n")}")
            }
            KPosCrypto.sign(signatureString, privateKey)
        } ?: ""

        return Request.Builder()
            .url(url)
            .apply {
                when (method) {
                    "POST" -> post((body ?: "").toRequestBody(jsonMediaType))
                    "PUT" -> put((body ?: "").toRequestBody(jsonMediaType))
                    else -> get()
                }
            }
            .header(KPosConfig.Companion.Headers.CONTENT_TYPE, KPosConfig.Companion.Headers.CONTENT_TYPE_JSON)
            .header(KPosConfig.Companion.Headers.APP_ID, config.appId)
            .header(KPosConfig.Companion.Headers.TIMESTAMP, timestamp)
            .header(KPosConfig.Companion.Headers.NONCE, nonce)
            .header(KPosConfig.Companion.Headers.SIGNATURE, signature)
            .build()
    }

    private fun generateNonce(): String = UUID.randomUUID().toString().replace("-", "")

    private inline fun <reified T> executeRequest(request: Request): KPosResponse<T> {
        return try {
            val response = client.newCall(request).execute()
            parseResponse(response)
        } catch (e: IOException) {
            KPosResponse(
                code = ErrorCodes.NETWORK_ERROR,
                message = "Network error: ${e.message}",
                data = null
            )
        } catch (e: Exception) {
            KPosResponse(
                code = ErrorCodes.UNKNOWN_ERROR,
                message = "Error: ${e.message}",
                data = null
            )
        }
    }

    private fun executeSettlementRequest(request: Request): SettlementQueryResponse {
        return try {
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: return SettlementQueryResponse(
                code = ErrorCodes.EMPTY_RESPONSE,
                message = "Empty response body"
            )
            gson.fromJson(responseBody, SettlementQueryResponse::class.java)
        } catch (e: Exception) {
            SettlementQueryResponse(
                code = ErrorCodes.PARSE_ERROR,
                message = "Error: ${e.message}"
            )
        }
    }

    private fun executeStatusRequest(request: Request): StatusQueryResponse {
        return try {
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: return StatusQueryResponse(
                code = ErrorCodes.EMPTY_RESPONSE,
                message = "Empty response body"
            )
            gson.fromJson(responseBody, StatusQueryResponse::class.java)
        } catch (e: Exception) {
            StatusQueryResponse(
                code = ErrorCodes.PARSE_ERROR,
                message = "Error: ${e.message}"
            )
        }
    }

    private fun executeActionRequest(request: Request): ActionResponse {
        return try {
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: return ActionResponse(
                code = ErrorCodes.EMPTY_RESPONSE,
                message = "Empty response body"
            )
            gson.fromJson(responseBody, ActionResponse::class.java)
        } catch (e: Exception) {
            ActionResponse(
                code = ErrorCodes.PARSE_ERROR,
                message = "Error: ${e.message}"
            )
        }
    }

    private inline fun <reified T> parseResponse(response: Response): KPosResponse<T> {
        val responseBody = response.body?.string()
            ?: return KPosResponse(
                code = ErrorCodes.EMPTY_RESPONSE,
                message = "Empty response body",
                data = null
            )

        return try {
            val type = object : TypeToken<KPosResponse<T>>() {}.type
            gson.fromJson(responseBody, type)
        } catch (e: Exception) {
            KPosResponse(
                code = ErrorCodes.PARSE_ERROR,
                message = "Failed to parse response: ${e.message}",
                data = null
            )
        }
    }

    /**
     * Client-side error codes
     */
    private object ErrorCodes {
        const val NETWORK_ERROR = -1001
        const val UNKNOWN_ERROR = -1002
        const val EMPTY_RESPONSE = -1003
        const val PARSE_ERROR = -1004
    }

    /**
     * Interceptor for detailed debug logging with curl command generation
     */
    private class LoggingInterceptor : Interceptor {
        companion object {
            private const val TAG = "KPosHttp"
            private const val DIVIDER = "════════════════════════════════════════════════════════════"
            private const val SUB_DIVIDER = "────────────────────────────────────────────────────────────"
        }

        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            val startTime = System.nanoTime()

            // Log Request
            logRequest(request)

            // Execute request
            val response: Response
            try {
                response = chain.proceed(request)
            } catch (e: Exception) {
                log("$TAG ❌ REQUEST FAILED: ${e.message}")
                throw e
            }

            val elapsedMs = (System.nanoTime() - startTime) / 1_000_000

            // Log Response
            logResponse(response, elapsedMs)

            return response
        }

        private fun logRequest(request: Request) {
            val sb = StringBuilder()
            sb.appendLine()
            sb.appendLine("$TAG $DIVIDER")
            sb.appendLine("$TAG 📤 REQUEST")
            sb.appendLine("$TAG $SUB_DIVIDER")
            sb.appendLine("$TAG Method: ${request.method}")
            sb.appendLine("$TAG URL: ${request.url}")
            
            // Query Parameters
            val url = request.url
            if (url.querySize > 0) {
                sb.appendLine("$TAG $SUB_DIVIDER")
                sb.appendLine("$TAG Query Parameters:")
                for (i in 0 until url.querySize) {
                    sb.appendLine("$TAG   ${url.queryParameterName(i)}: ${url.queryParameterValue(i)}")
                }
            }

            // Headers
            sb.appendLine("$TAG $SUB_DIVIDER")
            sb.appendLine("$TAG Headers:")
            request.headers.forEach { (name, value) ->
                // Mask sensitive headers
                val displayValue = when (name.lowercase()) {
                    "x-kpay-signature", "authorization" -> "${value.take(20)}...[MASKED]"
                    else -> value
                }
                sb.appendLine("$TAG   $name: $displayValue")
            }

            // Body
            request.body?.let { body ->
                sb.appendLine("$TAG $SUB_DIVIDER")
                sb.appendLine("$TAG Body:")
                val buffer = okio.Buffer()
                body.writeTo(buffer)
                val bodyString = buffer.readUtf8()
                // Pretty print JSON if possible
                try {
                    val prettyJson = prettyPrintJson(bodyString)
                    prettyJson.lines().forEach { line ->
                        sb.appendLine("$TAG   $line")
                    }
                } catch (e: Exception) {
                    sb.appendLine("$TAG   $bodyString")
                }
            }

            // Generate cURL command
            sb.appendLine("$TAG $SUB_DIVIDER")
            sb.appendLine("$TAG 🔧 cURL Command:")
            sb.appendLine("$TAG ${generateCurlCommand(request)}")
            sb.appendLine("$TAG $DIVIDER")

            log(sb.toString())
        }

        private fun logResponse(response: Response, elapsedMs: Long) {
            val sb = StringBuilder()
            
            // Read response body (need to buffer it since it can only be read once)
            val responseBody = response.body
            val source = responseBody?.source()
            source?.request(Long.MAX_VALUE)
            val buffer = source?.buffer?.clone()
            val bodyString = buffer?.readUtf8() ?: ""

            sb.appendLine()
            sb.appendLine("$TAG $DIVIDER")
            val statusEmoji = if (response.isSuccessful) "✅" else "❌"
            sb.appendLine("$TAG 📥 RESPONSE $statusEmoji")
            sb.appendLine("$TAG $SUB_DIVIDER")
            sb.appendLine("$TAG Status: ${response.code} ${response.message}")
            sb.appendLine("$TAG Time: ${elapsedMs}ms")
            sb.appendLine("$TAG URL: ${response.request.url}")

            // Response Headers
            sb.appendLine("$TAG $SUB_DIVIDER")
            sb.appendLine("$TAG Response Headers:")
            response.headers.forEach { (name, value) ->
                sb.appendLine("$TAG   $name: $value")
            }

            // Response Body
            sb.appendLine("$TAG $SUB_DIVIDER")
            sb.appendLine("$TAG Response Body:")
            if (bodyString.isNotEmpty()) {
                try {
                    val prettyJson = prettyPrintJson(bodyString)
                    prettyJson.lines().forEach { line ->
                        sb.appendLine("$TAG   $line")
                    }
                } catch (e: Exception) {
                    sb.appendLine("$TAG   $bodyString")
                }
            } else {
                sb.appendLine("$TAG   (empty)")
            }
            sb.appendLine("$TAG $DIVIDER")

            log(sb.toString())
        }

        private fun generateCurlCommand(request: Request): String {
            val sb = StringBuilder()
            sb.append("curl -X ${request.method}")
            
            // Add headers
            request.headers.forEach { (name, value) ->
                // Escape single quotes in header values
                val escapedValue = value.replace("'", "'\\''")
                sb.append(" \\\n  -H '$name: $escapedValue'")
            }

            // Add body
            request.body?.let { body ->
                val buffer = okio.Buffer()
                body.writeTo(buffer)
                val bodyString = buffer.readUtf8()
                // Escape single quotes in body
                val escapedBody = bodyString.replace("'", "'\\''")
                sb.append(" \\\n  -d '$escapedBody'")
            }

            // Add URL (should be last)
            sb.append(" \\\n  '${request.url}'")

            return sb.toString()
        }

        private fun prettyPrintJson(json: String): String {
            return try {
                val gson = com.google.gson.GsonBuilder().setPrettyPrinting().create()
                val element = com.google.gson.JsonParser.parseString(json)
                gson.toJson(element)
            } catch (e: Exception) {
                json
            }
        }

        private fun log(message: String) {
            // Use Android Log if available, otherwise println
            try {
                message.lines().forEach { line ->
                    if (line.isNotBlank()) {
                        android.util.Log.d("KPosHttp", line.removePrefix("$TAG "))
                    }
                }
            } catch (e: Exception) {
                println(message)
            }
        }
    }
}
