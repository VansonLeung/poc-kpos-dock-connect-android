package com.vp.pockposdockconnectapp.utils

object ISOUtils {
    private val hexChars = "0123456789ABCDEF".toCharArray()

    /**
     * Convert a byte array to a hex string in upper case.
     */
    fun byte2hex(data: ByteArray): String {
        val result = StringBuilder(data.size * 2)
        for (b in data) {
            result.append(hexChars[(b.toInt() shr 4) and 0x0F])
            result.append(hexChars[b.toInt() and 0x0F])
        }
        return result.toString()
    }

    /**
     * Convert a hex string to a byte array.
     */
    fun hex2byte(hex: String): ByteArray {
        val cleanHex = hex.replace(" ", "").uppercase()
        require(cleanHex.length % 2 == 0) { "Hex string must have even length" }
        
        return ByteArray(cleanHex.length / 2) { i ->
            val index = i * 2
            ((Character.digit(cleanHex[index], 16) shl 4) + 
             Character.digit(cleanHex[index + 1], 16)).toByte()
        }
    }
}
