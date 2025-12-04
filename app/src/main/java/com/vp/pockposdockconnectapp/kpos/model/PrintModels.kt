package com.vp.pockposdockconnectapp.kpos.model

import com.vp.pockposdockconnectapp.kpos.KPosEnums

/**
 * KPOS Print API Models - Custom printing operations
 * 
 * API Reference: POST /v2/pos/print
 * 
 * Print types (printType enum):
 * - TEXT: 文字
 * - LR_TEXT: 同行左右文字
 * - QR_CODE: 二維碼
 * - BAR_CODE: 條形碼
 * - IMAGE: 圖片
 * - FEED: 換行
 */

// =============================================================================
// Print Step - Matches exact API format
// =============================================================================

/**
 * A single print step in a print job
 * Each step produces a map matching the exact API field names
 */
sealed class PrintStep {
    abstract fun toMap(): Map<String, Any?>

    /**
     * Print text with formatting options
     * 
     * API fields:
     * - printType: "TEXT"
     * - textContent: String (required)
     * - textSize: "S" | "M" | "L" (default "M")
     * - alignment: "LEFT" | "CENTER" | "RIGHT" (default "LEFT")
     */
    data class Text(
        val textContent: String,
        val textSize: KPosEnums.TextSize = KPosEnums.TextSize.MEDIUM,
        val alignment: KPosEnums.TextAlignment = KPosEnums.TextAlignment.LEFT
    ) : PrintStep() {
        override fun toMap(): Map<String, Any?> = buildMap {
            put("printType", KPosEnums.PrintType.TEXT.value)
            put("textContent", textContent)
            put("textSize", textSize.value)
            put("alignment", alignment.value)
        }
    }

    /**
     * Print left-right aligned text on the same line
     * 
     * API fields:
     * - printType: "LR_TEXT"
     * - leftTextContent: String (required)
     * - rightTextContent: String (required)
     * - textSize: "S" | "M" | "L" (default "M")
     */
    data class LeftRightText(
        val leftTextContent: String,
        val rightTextContent: String,
        val textSize: KPosEnums.TextSize = KPosEnums.TextSize.MEDIUM
    ) : PrintStep() {
        override fun toMap(): Map<String, Any?> = buildMap {
            put("printType", KPosEnums.PrintType.LR_TEXT.value)
            put("leftTextContent", leftTextContent)
            put("rightTextContent", rightTextContent)
            put("textSize", textSize.value)
        }
    }

    /**
     * Print a Base64-encoded image
     * 
     * API fields:
     * - printType: "IMAGE"
     * - image: String (Base64 encoded, required)
     */
    data class Image(
        val image: String   // Base64 encoded image
    ) : PrintStep() {
        override fun toMap(): Map<String, Any?> = buildMap {
            put("printType", KPosEnums.PrintType.IMAGE.value)
            put("image", image)
        }
    }

    /**
     * Print a QR code
     * 
     * API fields:
     * - printType: "QR_CODE"
     * - qrcodeContent: String (required)
     * - qrcodeSize: Int (100~380, default 280)
     */
    data class QRCode(
        val qrcodeContent: String,
        val qrcodeSize: Int = 280               // Range: 100~380
    ) : PrintStep() {
        override fun toMap(): Map<String, Any?> = buildMap {
            put("printType", KPosEnums.PrintType.QRCODE.value)
            put("qrcodeContent", qrcodeContent)
            put("qrcodeSize", qrcodeSize.coerceIn(100, 380))
        }
    }

    /**
     * Print a barcode
     * 
     * API fields:
     * - printType: "BAR_CODE"
     * - barcodeContent: String (numbers only, required)
     * - barcodeHeight: Int (80~200, default 100)
     */
    data class Barcode(
        val barcodeContent: String,             // Numbers only
        val barcodeHeight: Int = 100            // Range: 80~200
    ) : PrintStep() {
        override fun toMap(): Map<String, Any?> = buildMap {
            put("printType", KPosEnums.PrintType.BARCODE.value)
            put("barcodeContent", barcodeContent)
            put("barcodeHeight", barcodeHeight.coerceIn(80, 200))
        }
    }

    /**
     * Feed paper (empty lines)
     * 
     * API fields:
     * - printType: "FEED"
     * - feedLine: Int (1~50)
     */
    data class Feed(
        val feedLine: Int = 1                   // Range: 1~50
    ) : PrintStep() {
        override fun toMap(): Map<String, Any?> = buildMap {
            put("printType", KPosEnums.PrintType.FEED.value)
            put("feedLine", feedLine.coerceIn(1, 50))
        }
    }
}

// =============================================================================
// Print Request
// =============================================================================

/**
 * Request for custom print job
 * POST /v2/pos/print
 * 
 * Request body format:
 * {
 *   "steps": [ { printType: "...", ... }, ... ]
 * }
 */
data class PrintRequest(
    val steps: List<PrintStep>
) {
    /**
     * Convert to API request body
     */
    fun toRequestBody(): Map<String, Any?> = mapOf(
        "steps" to steps.map { it.toMap() }
    )
}

// =============================================================================
// Print Request Builder - Fluent API
// =============================================================================

/**
 * Builder for creating print requests fluently
 */
class PrintRequestBuilder {
    private val steps = mutableListOf<PrintStep>()

    /**
     * Add text with formatting
     */
    fun text(
        content: String,
        size: KPosEnums.TextSize = KPosEnums.TextSize.MEDIUM,
        alignment: KPosEnums.TextAlignment = KPosEnums.TextAlignment.LEFT
    ): PrintRequestBuilder {
        steps.add(PrintStep.Text(content, size, alignment))
        return this
    }

    /**
     * Add centered title (large text)
     */
    fun title(text: String): PrintRequestBuilder {
        return text(text, size = KPosEnums.TextSize.LARGE, alignment = KPosEnums.TextAlignment.CENTER)
    }

    /**
     * Add centered subtitle (medium text)
     */
    fun subtitle(text: String): PrintRequestBuilder {
        return text(text, size = KPosEnums.TextSize.MEDIUM, alignment = KPosEnums.TextAlignment.CENTER)
    }

    /**
     * Add left-right aligned text on same line
     */
    fun leftRight(
        left: String,
        right: String,
        size: KPosEnums.TextSize = KPosEnums.TextSize.MEDIUM
    ): PrintRequestBuilder {
        steps.add(PrintStep.LeftRightText(left, right, size))
        return this
    }

    /**
     * Add a separator line using text
     */
    fun separator(char: Char = '-', length: Int = 32): PrintRequestBuilder {
        return text(char.toString().repeat(length), alignment = KPosEnums.TextAlignment.CENTER)
    }

    /**
     * Feed paper (add empty lines)
     */
    fun feed(lines: Int = 1): PrintRequestBuilder {
        steps.add(PrintStep.Feed(lines))
        return this
    }

    /**
     * Add base64 encoded image
     */
    fun image(base64Image: String): PrintRequestBuilder {
        steps.add(PrintStep.Image(base64Image))
        return this
    }

    /**
     * Add barcode (numbers only)
     */
    fun barcode(content: String, height: Int = 100): PrintRequestBuilder {
        steps.add(PrintStep.Barcode(content, height))
        return this
    }

    /**
     * Add QR code
     */
    fun qrCode(content: String, size: Int = 280): PrintRequestBuilder {
        steps.add(PrintStep.QRCode(content, size))
        return this
    }

    /**
     * Build the print request
     */
    fun build(): PrintRequest {
        return PrintRequest(steps.toList())
    }

    companion object {
        /**
         * Create a new builder
         */
        fun create(): PrintRequestBuilder = PrintRequestBuilder()
    }
}
