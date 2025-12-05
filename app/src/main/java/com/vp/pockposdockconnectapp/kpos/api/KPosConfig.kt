package com.vp.pockposdockconnectapp.kpos.api

/**
 * KPOS API Configuration
 * 
 * Configuration class for KPOS API client settings
 */
data class KPosConfig(
    /**
     * Base URL for the KPOS API
     * Default: http://10.0.0.114:18080
     */
    val baseUrl: String = DEFAULT_BASE_URL,

    /**
     * App ID for authentication (開發者應用ID)
     */
    val appId: String,

    /**
     * App Secret for authentication (開發者應用密鑰)
     */
    val appSecret: String,

    /**
     * Request timeout in milliseconds
     */
    val timeoutMs: Long = DEFAULT_TIMEOUT_MS,

    /**
     * Connection timeout in milliseconds
     */
    val connectTimeoutMs: Long = DEFAULT_CONNECT_TIMEOUT_MS,

    /**
     * Read timeout in milliseconds
     */
    val readTimeoutMs: Long = DEFAULT_READ_TIMEOUT_MS,

    /**
     * Enable debug logging
     */
    val debugLogging: Boolean = true,

    /**
     * Retry count for failed requests
     */
    val retryCount: Int = DEFAULT_RETRY_COUNT,

    /**
     * Default callback URL for async operations
     */
    val defaultCallbackUrl: String? = null,

    /**
     * Kiosk mode action callback URL (required for Kiosk mode)
     */
    val actionCallbackUrl: String? = null,

    /**
     * Automatically start and bind to the embedded callback server
     */
    val enableLocalCallbackServer: Boolean = false,

    /**
     * Local callback server port
     */
    val callbackServerPort: Int = DEFAULT_LOCAL_CALLBACK_PORT,

    /**
     * Local callback server path
     */
    val callbackServerPath: String = DEFAULT_LOCAL_CALLBACK_PATH
) {
    companion object {
        const val DEFAULT_BASE_URL = "http://10.0.0.114:18080"
        const val DEFAULT_TIMEOUT_MS = 120_000L    // 2 minutes (transactions can take time)
        const val DEFAULT_CONNECT_TIMEOUT_MS = 30_000L
        const val DEFAULT_READ_TIMEOUT_MS = 120_000L
        const val DEFAULT_RETRY_COUNT = 3
        const val DEFAULT_LOCAL_CALLBACK_PORT = 27123
        const val DEFAULT_LOCAL_CALLBACK_PATH = "/kpos/callback"

        /**
         * API endpoint paths
         */
        object Endpoints {
            const val SIGN_IN = "/v2/pos/sign"
            const val SALES = "/v2/pos/sales"
            const val SALES_CANCEL = "/v2/pos/sales/cancel"
            const val SALES_REFUND = "/v2/pos/sales/refund"
            const val SALES_CLOSE = "/v2/pos/sales/close"
            const val QUERY = "/v2/pos/query"
            const val TIP_ADJUSTMENT = "/v2/pos/tip/adjustment"
            const val TIP_ADJUSTMENT_CANCEL = "/v2/pos/tip/adjustment/cancel"
            const val PREAUTH = "/v2/pos/preauth"
            const val PREAUTH_ADJUSTMENT = "/v2/pos/preauth/adjustment"
            const val PREAUTH_CANCEL = "/v2/pos/preauth/cancel"
            const val PREAUTH_COMPLETE = "/v2/pos/preauth/complete"
            const val PREAUTH_COMPLETE_CANCEL = "/v2/pos/preauth/complete/cancel"
            const val SETTLEMENT = "/v2/pos/settlement"
            const val QUERY_SETTLEMENT = "/v2/pos/query/settlement"
            const val PRINT = "/v2/pos/print"
            const val STATUS_QUERY = "/v2/pos/status/query"
            const val ACTION = "/v2/pos/action"
        }

        /**
         * HTTP Headers
         * 
         * Note: Sign-in only requires timestamp and nonceStr headers
         * Other APIs require appId, signature, timestamp, nonceStr headers
         */
        object Headers {
            const val CONTENT_TYPE = "Content-Type"
            const val CONTENT_TYPE_JSON = "application/json"
            const val APP_ID = "appId"
            const val SIGNATURE = "signature"
            const val TIMESTAMP = "timestamp"
            const val NONCE = "nonceStr"
        }

        /**
         * Create a builder for KPosConfig
         */
        fun builder(appId: String, appSecret: String): Builder {
            return Builder(appId, appSecret)
        }
    }

    /**
     * Builder class for creating KPosConfig
     */
    class Builder(
        private val appId: String,
        private val appSecret: String
    ) {
        private var baseUrl: String = DEFAULT_BASE_URL
        private var timeoutMs: Long = DEFAULT_TIMEOUT_MS
        private var connectTimeoutMs: Long = DEFAULT_CONNECT_TIMEOUT_MS
        private var readTimeoutMs: Long = DEFAULT_READ_TIMEOUT_MS
        private var debugLogging: Boolean = false
        private var retryCount: Int = DEFAULT_RETRY_COUNT
        private var defaultCallbackUrl: String? = null
        private var actionCallbackUrl: String? = null
        private var enableLocalCallbackServer: Boolean = false
        private var callbackServerPort: Int = DEFAULT_LOCAL_CALLBACK_PORT
        private var callbackServerPath: String = DEFAULT_LOCAL_CALLBACK_PATH

        fun baseUrl(url: String) = apply { this.baseUrl = url }
        fun timeoutMs(timeout: Long) = apply { this.timeoutMs = timeout }
        fun connectTimeoutMs(timeout: Long) = apply { this.connectTimeoutMs = timeout }
        fun readTimeoutMs(timeout: Long) = apply { this.readTimeoutMs = timeout }
        fun debugLogging(enabled: Boolean) = apply { this.debugLogging = enabled }
        fun retryCount(count: Int) = apply { this.retryCount = count }
        fun defaultCallbackUrl(url: String?) = apply { this.defaultCallbackUrl = url }
        fun actionCallbackUrl(url: String?) = apply { this.actionCallbackUrl = url }
        fun enableLocalCallbackServer(enabled: Boolean) = apply { this.enableLocalCallbackServer = enabled }
        fun callbackServerPort(port: Int) = apply { this.callbackServerPort = port }
        fun callbackServerPath(path: String) = apply {
            require(path.startsWith("/")) { "Callback path must start with '/'" }
            this.callbackServerPath = path
        }

        fun build(): KPosConfig {
            return KPosConfig(
                baseUrl = baseUrl,
                appId = appId,
                appSecret = appSecret,
                timeoutMs = timeoutMs,
                connectTimeoutMs = connectTimeoutMs,
                readTimeoutMs = readTimeoutMs,
                debugLogging = debugLogging,
                retryCount = retryCount,
                defaultCallbackUrl = defaultCallbackUrl,
                actionCallbackUrl = actionCallbackUrl,
                enableLocalCallbackServer = enableLocalCallbackServer,
                callbackServerPort = callbackServerPort,
                callbackServerPath = callbackServerPath
            )
        }
    }
}
