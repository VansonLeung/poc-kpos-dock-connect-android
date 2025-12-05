package com.vp.pockposdockconnectapp.kp

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.google.gson.Gson
import com.vp.pockposdockconnectapp.kpos.intent.KPosIntentActions
import com.vp.pockposdockconnectapp.kpos.intent.KPosIntentService
import com.vp.pockposdockconnectapp.kpos.intent.model.IntentCallbackRaw
import com.vp.pockposdockconnectapp.kpos.intent.model.IntentResponse
import com.vp.pockposdockconnectapp.kpos.intent.model.IntentSignInData
import com.vp.pockposdockconnectapp.kpos.intent.model.IntentTransactionData

/**
 * KPayEntryActivity
 * 
 * This activity receives callbacks from KPOS app.
 * Must be placed in {package_name}.kp folder as per KPOS documentation.
 * 
 * Response handling flow:
 * 1. KPOS completes action and launches this activity
 * 2. handleIntent() parses the response
 * 3. Response is stored/broadcast for the calling code
 * 4. Activity finishes immediately (no UI)
 */
class KPayEntryActivity : Activity() {
    
    private val gson = Gson()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
    }
    
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }
    
    private fun handleIntent(intent: Intent?) {
        val callback = KPosIntentService.parseCallback(intent)
        
        if (callback != null) {
            logCallback(callback)
            processCallback(callback)
        }
        
        finish()
    }
    
    private fun processCallback(callback: IntentCallbackRaw) {
        when (callback.action) {
            KPosIntentActions.ACTION_SIGN_IN -> handleSignIn(callback)
            KPosIntentActions.ACTION_SALE -> handleTransaction(callback)
            KPosIntentActions.ACTION_SALE_CHECK -> handleTransaction(callback)
            KPosIntentActions.ACTION_SALE_CANCEL -> handleTransaction(callback)
            KPosIntentActions.ACTION_SALE_REFUND -> handleTransaction(callback)
            KPosIntentActions.ACTION_SALE_CLOSE -> handleSimpleResponse(callback)
            KPosIntentActions.ACTION_TIP_ADJUST -> handleTransaction(callback)
            KPosIntentActions.ACTION_TIP_ADJUST_CANCEL -> handleTransaction(callback)
            KPosIntentActions.ACTION_SETTLEMENT -> handleSimpleResponse(callback)
            KPosIntentActions.ACTION_PRINT -> handleSimpleResponse(callback)
            else -> {
                android.util.Log.w(TAG, "Unknown action: ${callback.action}")
            }
        }
        
        // Broadcast the result for any listeners
        broadcastResult(callback)
    }
    
    private fun handleSignIn(callback: IntentCallbackRaw) {
        if (callback.code == KPosIntentActions.ResponseCodes.SUCCESS && callback.dataJson != null) {
            try {
                val response = gson.fromJson(
                    """{"code":${callback.code},"data":${callback.dataJson}}""",
                    object : com.google.gson.reflect.TypeToken<IntentResponse<IntentSignInData>>() {}.type
                ) as IntentResponse<IntentSignInData>
                
                response.data?.let { data ->
                    // Store the keys globally
                    KPayCallbackHolder.signInData = data
                    android.util.Log.i(TAG, "Sign-in successful, keys stored")
                }
            } catch (e: Exception) {
                android.util.Log.e(TAG, "Failed to parse sign-in response", e)
            }
        }
    }
    
    private fun handleTransaction(callback: IntentCallbackRaw) {
        if (callback.code == KPosIntentActions.ResponseCodes.SUCCESS && callback.dataJson != null) {
            try {
                val data = gson.fromJson(callback.dataJson, IntentTransactionData::class.java)
                KPayCallbackHolder.lastTransactionData = data
                android.util.Log.i(TAG, "Transaction data stored: ${data.outTradeNo}")
            } catch (e: Exception) {
                android.util.Log.e(TAG, "Failed to parse transaction response", e)
            }
        }
    }
    
    private fun handleSimpleResponse(callback: IntentCallbackRaw) {
        android.util.Log.i(TAG, "Simple response: code=${callback.code}, action=${callback.action}")
    }
    
    private fun broadcastResult(callback: IntentCallbackRaw) {
        // Store in holder for polling
        KPayCallbackHolder.lastCallback = callback
        
        // Broadcast for reactive listeners
        val broadcastIntent = Intent(ACTION_KPOS_CALLBACK).apply {
            setPackage(packageName)
            putExtra(EXTRA_CODE, callback.code)
            putExtra(EXTRA_ACTION, callback.action)
            putExtra(EXTRA_MESSAGE, callback.message)
            putExtra(EXTRA_DATA, callback.dataJson)
        }
        sendBroadcast(broadcastIntent)
    }
    
    private fun logCallback(callback: IntentCallbackRaw) {
        val log = buildString {
            appendLine("════════════════════════════════════════════════════════════")
            appendLine("📥 KPOS CALLBACK RECEIVED")
            appendLine("────────────────────────────────────────────────────────────")
            appendLine("Code: ${callback.code}")
            appendLine("Action: ${callback.action}")
            appendLine("Message: ${callback.message ?: "(none)"}")
            appendLine("────────────────────────────────────────────────────────────")
            if (callback.dataJson != null) {
                appendLine("Data: ${callback.dataJson}")
            } else {
                appendLine("Data: (none)")
            }
            appendLine("════════════════════════════════════════════════════════════")
        }
        android.util.Log.d(TAG, log)
    }
    
    override fun finish() {
        super.finish()
        // Remove transition animation
        overridePendingTransition(0, 0)
    }
    
    companion object {
        private const val TAG = "KPayEntry"
        
        const val ACTION_KPOS_CALLBACK = "com.vp.pockposdockconnectapp.KPOS_CALLBACK"
        const val EXTRA_CODE = "code"
        const val EXTRA_ACTION = "action"
        const val EXTRA_MESSAGE = "message"
        const val EXTRA_DATA = "data"
    }
}

/**
 * Global holder for KPOS callback data
 * Used for polling-based access to callback results
 */
object KPayCallbackHolder {
    var signInData: IntentSignInData? = null
    var lastTransactionData: IntentTransactionData? = null
    var lastCallback: IntentCallbackRaw? = null
    
    fun clear() {
        signInData = null
        lastTransactionData = null
        lastCallback = null
    }
    
    fun clearCallback() {
        lastCallback = null
    }
}
