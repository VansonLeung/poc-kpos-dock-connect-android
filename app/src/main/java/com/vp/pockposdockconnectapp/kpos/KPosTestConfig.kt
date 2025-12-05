package com.vp.pockposdockconnectapp.kpos

import com.vp.pockposdockconnectapp.kpos.api.KPosConfig

/**
 * KPOS Test Configuration
 * 
 * This file stores environment variables and configuration for testing the KPOS API.
 * Developers and testers should modify these values according to their test environment.
 */
object KPosTestConfig {
    
    // ==========================================================================
    // API Connection Settings
    // ==========================================================================
    
    /**
     * Base URL of the KPOS terminal
     * Default: http://10.0.0.114:18080
     * 
     * Change this to match your KPOS terminal's IP address and port
     */
    var baseUrl: String = "http://localhost:18080"
    
    /**
     * Application ID provided by KPay
     * This is required for API authentication
     */
    var appId: String = "202503101106003"
    
    /**
     * Application Secret provided by KPay
     * This is required for API authentication
     */
    var appSecret: String = "dJEo!KNoieZwrHeqgUQfDheKhxhddyktSd@PCOpLhCACc@Olzv!ol!$^!RwthXnl"
    
    // ==========================================================================
    // Kiosk Mode Settings (Optional)
    // ==========================================================================
    
    /**
     * Action callback URL for Kiosk mode
     * Required only if using Kiosk mode features
     */
    var actionCallbackUrl: String? = null
    
    /**
     * Default callback URL for transaction notifications
     * KPOS will call this URL when a transaction completes
     */
    var defaultCallbackUrl: String? = null

    /**
     * Automatically start the embedded callback server and use its URL
     */
    var enableLocalCallbackServer: Boolean = true

    /**
     * Local callback server port and path
     */
    var callbackServerPort: Int = KPosConfig.DEFAULT_LOCAL_CALLBACK_PORT
    var callbackServerPath: String = KPosConfig.DEFAULT_LOCAL_CALLBACK_PATH
    
    // ==========================================================================
    // Debug Settings
    // ==========================================================================
    
    /**
     * Enable debug logging for HTTP requests/responses
     */
    var debugLogging: Boolean = true
    
    /**
     * Request timeout in milliseconds
     */
    var timeoutMs: Long = 120_000L  // 2 minutes
    
    // ==========================================================================
    // Test Data Defaults
    // ==========================================================================
    
    /**
     * Default test amount in cents (HKD)
     * 100 = $1.00 HKD
     */
    var defaultTestAmount: Long = 100
    
    /**
     * Default tip amount in cents (HKD)
     */
    var defaultTipAmount: Long = 0
    
    /**
     * Default currency code
     * 344 = HKD (Hong Kong Dollar)
     */
    var defaultCurrency: String = "344"
    
    /**
     * Test manager password (for void/refund operations)
     * This should be the actual manager password configured on the KPOS terminal
     */
    var testManagerPassword: String = "123456"
    
    // ==========================================================================
    // Helper Methods
    // ==========================================================================
    
    /**
     * Create a KPosApiClient with current configuration
     */
    fun createClient(): KPosApiClient {
        return KPosApiClient.create(
            appId = appId,
            appSecret = appSecret,
            baseUrl = baseUrl,
            debugLogging = debugLogging,
            defaultCallbackUrl = defaultCallbackUrl?.takeIf { it.isNotBlank() },
            actionCallbackUrl = actionCallbackUrl?.takeIf { it.isNotBlank() },
            enableLocalCallbackServer = enableLocalCallbackServer,
            callbackServerPort = callbackServerPort,
            callbackServerPath = callbackServerPath
        )
    }
    
    /**
     * Reset to default values
     */
    fun resetToDefaults() {
        baseUrl = "http://10.0.0.114:18080"
        appId = "202xxxxxxxxxx"
        appSecret = "3nexzW7klObmTW5dl5Z8weuBxxxxxxxxxxxxxxxxxx"
        actionCallbackUrl = null
        defaultCallbackUrl = null
        enableLocalCallbackServer = true
        callbackServerPort = KPosConfig.DEFAULT_LOCAL_CALLBACK_PORT
        callbackServerPath = KPosConfig.DEFAULT_LOCAL_CALLBACK_PATH
        debugLogging = true
        timeoutMs = 120_000L
        defaultTestAmount = 100
        defaultTipAmount = 0
        defaultCurrency = "344"
        testManagerPassword = "123456"
    }
    
    /**
     * Validate configuration
     * @return List of validation errors, empty if valid
     */
    fun validate(): List<String> {
        val errors = mutableListOf<String>()
        
        if (baseUrl.isBlank()) {
            errors.add("Base URL is required")
        }
        if (appId.isBlank()) {
            errors.add("App ID is required")
        }
        if (appSecret.isBlank()) {
            errors.add("App Secret is required")
        }
        
        return errors
    }
}
