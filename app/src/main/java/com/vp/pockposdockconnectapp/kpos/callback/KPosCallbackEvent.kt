package com.vp.pockposdockconnectapp.kpos.callback

import com.vp.pockposdockconnectapp.kpos.model.KPosResponse
import com.vp.pockposdockconnectapp.kpos.model.TransactionData

/**
 * Captures the data received from a KPOS callback POST.
 */
data class KPosCallbackEvent(
    val receivedAt: Long,
    val method: String,
    val path: String,
    val headers: Map<String, String>,
    val queryParameters: Map<String, String>,
    val rawBody: String,
    val response: KPosResponse<TransactionData>?
) {
    val transaction: TransactionData? get() = response?.data
}
