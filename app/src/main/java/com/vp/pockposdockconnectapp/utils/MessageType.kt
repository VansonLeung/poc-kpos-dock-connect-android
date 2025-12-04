package com.vp.pockposdockconnectapp.utils

enum class MessageType {
    NORMAL,
    TIP,
    ERROR
}

data class LogMessage(
    val type: MessageType,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)
