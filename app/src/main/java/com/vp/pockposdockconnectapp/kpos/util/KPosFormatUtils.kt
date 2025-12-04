package com.vp.pockposdockconnectapp.kpos.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/**
 * KPOS Amount and Format Utilities
 * 
 * Provides helper functions for formatting amounts, generating order numbers,
 * and other common operations required by the KPOS API.
 */
object KPosFormatUtils {

    // ==========================================================================
    // Amount Formatting
    // ==========================================================================

    /**
     * Format amount in cents to KPOS 12-digit format
     * 
     * KPOS expects amounts in the format: 000000000100 (which represents $1.00)
     * The amount is in the smallest currency unit (cents for HKD)
     * 
     * @param cents Amount in cents/smallest currency unit
     * @return 12-character padded string
     */
    fun formatAmount(cents: Long): String {
        require(cents >= 0) { "Amount cannot be negative" }
        require(cents <= 999999999999L) { "Amount exceeds maximum value" }
        return cents.toString().padStart(12, '0')
    }

    /**
     * Format amount from dollars to KPOS 12-digit format
     * 
     * @param dollars Amount in dollars (e.g., 1.50)
     * @return 12-character padded string
     */
    fun formatAmountFromDollars(dollars: Double): String {
        require(dollars >= 0) { "Amount cannot be negative" }
        val cents = (dollars * 100).toLong()
        return formatAmount(cents)
    }

    /**
     * Parse KPOS 12-digit amount format to cents
     * 
     * @param kposAmount The 12-digit KPOS amount string
     * @return Amount in cents
     */
    fun parseAmount(kposAmount: String): Long {
        return kposAmount.trimStart('0').ifEmpty { "0" }.toLong()
    }

    /**
     * Parse KPOS 12-digit amount format to dollars
     * 
     * @param kposAmount The 12-digit KPOS amount string
     * @return Amount in dollars
     */
    fun parseAmountToDollars(kposAmount: String): Double {
        return parseAmount(kposAmount) / 100.0
    }

    /**
     * Format cents to display string (e.g., "HKD 1.50")
     * 
     * @param cents Amount in cents
     * @param currencyCode Currency code (default HKD)
     * @return Formatted display string
     */
    fun formatForDisplay(cents: Long, currencyCode: String = "HKD"): String {
        val dollars = cents / 100.0
        return "$currencyCode ${String.format(Locale.US, "%.2f", dollars)}"
    }

    // ==========================================================================
    // Order Number Generation
    // ==========================================================================

    /**
     * Generate a unique order number
     * 
     * Format: PREFIX_YYYYMMDD_HHMMSS_RANDOM
     * 
     * @param prefix Optional prefix for the order number
     * @return Unique order number
     */
    fun generateOrderNumber(prefix: String = "ORD"): String {
        val dateFormat = SimpleDateFormat("yyyyMMddHHmmss", Locale.US)
        dateFormat.timeZone = TimeZone.getTimeZone("UTC")
        val timestamp = dateFormat.format(Date())
        val random = (1000..9999).random()
        return "${prefix}_${timestamp}_$random"
    }

    /**
     * Generate a UUID-based order number
     * 
     * @return UUID string without dashes
     */
    fun generateUuidOrderNumber(): String {
        return UUID.randomUUID().toString().replace("-", "")
    }

    /**
     * Generate a short order number (timestamp + random)
     * 
     * @return 18-character order number
     */
    fun generateShortOrderNumber(): String {
        val timestamp = System.currentTimeMillis()
        val random = (1000..9999).random()
        return "$timestamp$random"
    }

    // ==========================================================================
    // Date/Time Utilities
    // ==========================================================================

    /**
     * Get current UTC timestamp in milliseconds
     */
    fun currentUtcMillis(): Long = System.currentTimeMillis()

    /**
     * Format timestamp to ISO 8601 string
     * 
     * @param timestamp Timestamp in milliseconds
     * @return ISO 8601 formatted string
     */
    fun formatTimestamp(timestamp: Long): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        dateFormat.timeZone = TimeZone.getTimeZone("UTC")
        return dateFormat.format(Date(timestamp))
    }

    /**
     * Format timestamp to readable date string
     * 
     * @param timestamp Timestamp in milliseconds
     * @param pattern Date format pattern
     * @return Formatted date string
     */
    fun formatDate(timestamp: Long, pattern: String = "yyyy-MM-dd HH:mm:ss"): String {
        val dateFormat = SimpleDateFormat(pattern, Locale.US)
        return dateFormat.format(Date(timestamp))
    }

    /**
     * Parse ISO 8601 string to timestamp
     * 
     * @param isoString ISO 8601 formatted string
     * @return Timestamp in milliseconds
     */
    fun parseIsoTimestamp(isoString: String): Long {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        dateFormat.timeZone = TimeZone.getTimeZone("UTC")
        return dateFormat.parse(isoString)?.time ?: 0L
    }

    // ==========================================================================
    // Card Number Masking
    // ==========================================================================

    /**
     * Mask card number for display (show first 4 and last 4 digits)
     * 
     * @param cardNumber Full card number
     * @return Masked card number (e.g., "4111****1234")
     */
    fun maskCardNumber(cardNumber: String): String {
        val cleaned = cardNumber.replace(" ", "").replace("-", "")
        if (cleaned.length < 8) return cleaned
        
        val firstFour = cleaned.take(4)
        val lastFour = cleaned.takeLast(4)
        val masked = "*".repeat(cleaned.length - 8)
        return "$firstFour$masked$lastFour"
    }

    /**
     * Format card number with spaces for display
     * 
     * @param cardNumber Card number (may be masked)
     * @return Formatted card number with spaces every 4 digits
     */
    fun formatCardNumber(cardNumber: String): String {
        val cleaned = cardNumber.replace(" ", "").replace("-", "")
        return cleaned.chunked(4).joinToString(" ")
    }

    // ==========================================================================
    // Currency Utilities
    // ==========================================================================

    /**
     * Currency code to numeric code mapping
     */
    private val currencyCodeMap = mapOf(
        "HKD" to "344",
        "USD" to "840",
        "EUR" to "978",
        "GBP" to "826",
        "JPY" to "392",
        "CNY" to "156",
        "TWD" to "901"
    )

    /**
     * Get numeric currency code from ISO 4217 alpha code
     * 
     * @param alphaCode ISO 4217 alpha code (e.g., "HKD")
     * @return ISO 4217 numeric code (e.g., "344")
     */
    fun getCurrencyNumericCode(alphaCode: String): String {
        return currencyCodeMap[alphaCode.uppercase()] ?: "344" // Default to HKD
    }

    /**
     * Get alpha currency code from ISO 4217 numeric code
     * 
     * @param numericCode ISO 4217 numeric code (e.g., "344")
     * @return ISO 4217 alpha code (e.g., "HKD")
     */
    fun getCurrencyAlphaCode(numericCode: String): String {
        return currencyCodeMap.entries.find { it.value == numericCode }?.key ?: "HKD"
    }
}

/**
 * Extension function to format Long cents to KPOS amount
 */
fun Long.toKPosAmount(): String = KPosFormatUtils.formatAmount(this)

/**
 * Extension function to format Double dollars to KPOS amount
 */
fun Double.toKPosAmount(): String = KPosFormatUtils.formatAmountFromDollars(this)

/**
 * Extension function to parse KPOS amount to cents
 */
fun String.fromKPosAmount(): Long = KPosFormatUtils.parseAmount(this)

/**
 * Extension function to parse KPOS amount to dollars
 */
fun String.fromKPosAmountToDollars(): Double = KPosFormatUtils.parseAmountToDollars(this)
