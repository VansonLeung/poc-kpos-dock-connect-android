package com.vp.pockposdockconnectapp.kpos.intent

import android.content.Context

/**
 * KPOS Intent Configuration
 * 
 * Configuration for Intent-based communication with KPOS app.
 */
data class KPosIntentConfig(
    val appId: String,
    val appSecret: String,
    val debugLogging: Boolean = false
) {
    companion object {
        // Default test configuration
        private var _default: KPosIntentConfig? = null
        
        var default: KPosIntentConfig
            get() = _default ?: KPosIntentConfig(
                appId = "202503101106003",
                appSecret = "dJEo!KNoieZwrHeqgUQfDheKhxhddyktSd@PCOpLhCACc@Olzv!ol!\$^!RwthXnl",
                debugLogging = true
            )
            set(value) {
                _default = value
            }
        
        /**
         * Create a KPosIntentService with default configuration
         */
        fun createService(context: Context): KPosIntentService {
            return KPosIntentService(context, default)
        }
    }
}

/**
 * Global storage for Intent API test configuration
 */
object KPosIntentTestConfig {
    
    // API Credentials
    var appId: String = "202503101106003"
    var appSecret: String = "dJEo!KNoieZwrHeqgUQfDheKhxhddyktSd@PCOpLhCACc@Olzv!ol!\$^!RwthXnl"
    
    // Debug settings
    var debugLogging: Boolean = true
    
    // Test defaults
    var defaultTestAmount: Long = 100  // 100 cents = $1.00 HKD
    var defaultTipAmount: Long = 0
    var testManagerPassword: String = "123456"
    
    /**
     * Create service with current configuration
     */
    fun createService(context: Context): KPosIntentService {
        val config = KPosIntentConfig(
            appId = appId,
            appSecret = appSecret,
            debugLogging = debugLogging
        )
        return KPosIntentService(context, config)
    }
    
    /**
     * Reset to default values
     */
    fun resetToDefaults() {
        appId = "202503101106003"
        appSecret = "dJEo!KNoieZwrHeqgUQfDheKhxhddyktSd@PCOpLhCACc@Olzv!ol!\$^!RwthXnl"
        debugLogging = true
        defaultTestAmount = 100
        defaultTipAmount = 0
        testManagerPassword = "123456"
    }
}
