package com.vp.pockposdockconnectapp.kpos.intent

/**
 * KPOS Intent Actions - All Intent action constants for KPOS communication
 * 
 * These actions are used to communicate with the KPOS app via Android Intents.
 */
object KPosIntentActions {
    
    // ==========================================================================
    // KPOS Package Info
    // ==========================================================================
    
    const val KPOS_PACKAGE = "com.kpos.app"
    const val KPOS_INTENT_ACTIVITY = "com.kpos.app.server.IntentApiActivity"
    const val KPOS_START_ACTIVITY = "com.kpos.app.view.login.StartActivity"
    
    // ==========================================================================
    // Intent Actions
    // ==========================================================================
    
    /** Application sign-in to get working keys */
    const val ACTION_SIGN_IN = "com.kpos.app.action.SIGN_IN"
    
    /** Query transaction status */
    const val ACTION_SALE_CHECK = "com.kpos.app.action.SALE_CHECK"
    
    /** Initiate a sale transaction */
    const val ACTION_SALE = "com.kpos.app.action.SALE"
    
    /** Cancel/void a transaction */
    const val ACTION_SALE_CANCEL = "com.kpos.app.action.SALE_CANCEL"
    
    /** Refund a transaction */
    const val ACTION_SALE_REFUND = "com.kpos.app.action.SALE_REFUND"
    
    /** Close a transaction (SaaS forwarded only) */
    const val ACTION_SALE_CLOSE = "com.kpos.app.action.SALE_CLOSE"
    
    /** Adjust tip on a transaction */
    const val ACTION_TIP_ADJUST = "com.kpos.app.action.TIP_ADJUST"
    
    /** Cancel tip adjustment */
    const val ACTION_TIP_ADJUST_CANCEL = "com.kpos.app.action.TIP_ADJUST_CANCEL"
    
    /** Settlement and sign-out */
    const val ACTION_SETTLEMENT = "com.kpos.app.action.SETTLEMENT"
    
    /** Print custom receipt */
    const val ACTION_PRINT = "com.kpos.app.action.PRINT"
    
    // ==========================================================================
    // Intent Extra Keys
    // ==========================================================================
    
    object Extras {
        const val APP_ID = "appId"
        const val SIGNATURE = "signature"
        const val TIMESTAMP = "timestamp"
        const val NONCE_STR = "nonceStr"
        const val CALL_PACKAGE = "callPackage"
        const val DATA = "data"
        const val PACKAGE_NAME = "packageName"
    }
    
    // ==========================================================================
    // Response Keys
    // ==========================================================================
    
    object Response {
        const val CODE = "code"
        const val ACTION = "actionCode"
        const val MESSAGE = "msg"
        const val DATA = "data"
    }
    
    // ==========================================================================
    // Response Codes
    // ==========================================================================
    
    object ResponseCodes {
        const val SUCCESS = 10000
        const val INVALID_PARAMETER = 10001
        const val REQUEST_TOO_FREQUENT = 50004
    }
}
