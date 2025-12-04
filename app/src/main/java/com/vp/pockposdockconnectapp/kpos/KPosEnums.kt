package com.vp.pockposdockconnectapp.kpos

/**
 * KPOS API Enums - Centralized enum definitions for type safety
 */
object KPosEnums {

    /**
     * Payment types supported by KPOS
     */
    enum class PaymentType(val value: Long) {
        CARD(1),                    // 卡類
        QR_CODE_FORWARD(2),         // 二維碼正掃
        QR_CODE_REVERSE(3),         // 二維碼反掃
        OCTOPUS(4),                 // 八達通
        OCTOPUS_QR_FORWARD(5),      // 八達通二維碼正掃
        PAYME_FORWARD(6),           // Payme正掃
        PAYME_REVERSE(7),           // Payme反掃
        FPS_FORWARD(8);             // FPS 正掃

        companion object {
            fun fromValue(value: Long): PaymentType? = entries.find { it.value == value }
        }
    }

    /**
     * Payment methods (card brands and payment providers)
     */
    enum class PayMethod(val value: Long) {
        VISA(1),
        MASTERCARD(2),
        UNIONPAY(3),                // 中國銀聯
        WECHAT(4),                  // 微信
        ALIPAY(5),                  // 支付寶
        AMEX(6),                    // American Express
        DINERS_CLUB(7),
        JCB(8),
        UNIONPAY_QUICKPASS(9),      // 銀聯雲閃付
        OCTOPUS(11),                // 八達通
        PAYME(12),
        FPS(14);

        companion object {
            fun fromValue(value: Long): PayMethod? = entries.find { it.value == value }
        }
    }

    /**
     * Transaction types
     */
    enum class TransactionType(val value: Long) {
        SALE(1),                    // 消費
        REFUND(2),                  // 退貨
        REVERSAL(3),                // 冲正
        PREAUTH(4),                 // 預授權
        PREAUTH_COMPLETE(5),        // 預授權完成
        SALE_VOID(6),               // 消費撤銷
        TIP_ADJUSTMENT(7),          // 小費調整
        TIP_VOID(8),                // 小費撤銷
        PREAUTH_VOID(9),            // 預授權撤銷
        PREAUTH_COMPLETE_VOID(10),  // 預授權完成撤銷
        PREAUTH_ADJUSTMENT(11);     // 預授權调整

        companion object {
            fun fromValue(value: Long): TransactionType? = entries.find { it.value == value }
        }
    }

    /**
     * Payment result status
     */
    enum class PayResult(val value: Int) {
        TIMEOUT(-1),                // 超时
        PENDING(1),                 // 待處理
        SUCCESS(2),                 // 處理成功
        FAILED(3),                  // 處理失敗
        REFUNDED(4),                // 已退貨
        VOIDED(5),                  // 已撤銷
        CANCELLED(6);               // 交易取消

        companion object {
            fun fromValue(value: Int): PayResult? = entries.find { it.value == value }
        }
    }

    /**
     * Refund types
     */
    enum class RefundType(val value: Long) {
        CARD(1),                    // 卡類
        QR_CODE(2);                 // 二維碼

        companion object {
            fun fromValue(value: Long): RefundType? = entries.find { it.value == value }
        }
    }

    /**
     * Print types for custom receipt printing
     */
    enum class PrintType(val value: String) {
        TEXT("TEXT"),               // 文字
        LR_TEXT("LR_TEXT"),         // 同行左右文字
        QRCODE("QR_CODE"),          // 二維碼
        BARCODE("BAR_CODE"),        // 條形碼
        IMAGE("IMAGE"),             // 圖片
        FEED("FEED"),               // 換行
        LINE("LINE"),               // 分隔線
        CUT("CUT");                 // 切紙

        companion object {
            fun fromValue(value: String): PrintType? = entries.find { it.value == value }
        }
    }

    /**
     * Text size for printing
     */
    enum class TextSize(val value: String) {
        SMALL("S"),
        MEDIUM("M"),
        LARGE("L");

        companion object {
            fun fromValue(value: String): TextSize? = entries.find { it.value == value }
        }
    }

    /**
     * Text alignment for printing
     */
    enum class TextAlignment(val value: String) {
        LEFT("LEFT"),
        CENTER("CENTER"),
        RIGHT("RIGHT");

        companion object {
            fun fromValue(value: String): TextAlignment? = entries.find { it.value == value }
        }
    }

    /**
     * Card input methods
     */
    enum class CardInputCode(val value: String) {
        SWIPE("S"),                 // 刷卡
        INSERT("I"),                // 插卡
        TAP("C"),                   // 拍卡
        FALLBACK("F"),              // 芯片降級交易
        MANUAL("M");                // 手動輸入

        companion object {
            fun fromValue(value: String): CardInputCode? = entries.find { it.value == value }
        }
    }

    /**
     * Kiosk mode action commands
     * 
     * API-documented actions for POST /v2/pos/action
     */
    enum class ActionType(val value: String) {
        POS_SIGNIN("POS_SIGNIN"),               // POS簽到
        QUERY_RETRY("QUERY_RETRY"),             // 二維碼查詢頁面 - 重試查詢
        QUERY_IGNORE("QUERY_IGNORE"),           // 二維碼查詢頁面 - 忽略是次交易
        READ_CARD("READ_CARD"),                 // 卡識別頁面 - 重試讀卡
        SALE_REVERSAL("SALE_REVERSAL"),         // 首面 - 重試沖正
        POS_GET_QR_CODE("POS_GET_QR_CODE"),     // 正掃 - 獲取收款二維碼數據
        POS_QR_QUERY("POS_QR_QUERY");           // 正掃 - 查詢交易結果

        companion object {
            fun fromValue(value: String): ActionType? = entries.find { it.value == value }
        }
    }

    /**
     * API Response codes
     */
    object ResponseCode {
        const val SUCCESS = 10000
        const val TERMINAL_BUSY = 50002
        const val TERMINAL_STATUS_NORMAL = 91000
    }
}
