package com.vp.pockposdockconnectapp.kpos.callback

import android.util.Log
import com.vp.pockposdockconnectapp.kpos.util.KPosNetworkUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.IOException

/**
 * Manages the embedded callback server lifecycle and exposes recent events.
 */
object KPosCallbackMonitor {

    private const val TAG = "KPosCallbackMonitor"

    data class CallbackEndpoint(
        val url: String?,
        val ipAddress: String?,
        val port: Int,
        val path: String
    )

    private val _events = MutableStateFlow<List<KPosCallbackEvent>>(emptyList())
    val events: StateFlow<List<KPosCallbackEvent>> = _events.asStateFlow()

    private var server: KPosCallbackServer? = null
    private var endpoint: CallbackEndpoint? = null

    @Synchronized
    @Throws(IOException::class)
    fun start(
        port: Int = KPosCallbackServer.DEFAULT_PORT,
        path: String = KPosCallbackServer.DEFAULT_PATH
    ): CallbackEndpoint {
        server?.let { return endpoint ?: error("Callback server endpoint missing") }

        val callbackServer = KPosCallbackServer(port, path) { event ->
            _events.update { current ->
                (current + event).takeLast(MAX_EVENTS)
            }
            Log.d(TAG, "Stored callback outTradeNo=${event.transaction?.outTradeNo} code=${event.response?.code}")
        }
        callbackServer.startServer()

        val ip = KPosNetworkUtils.getLanIpAddress()
        val url = ip?.let { "http://$it:$port$path" }
        val info = CallbackEndpoint(url = url, ipAddress = ip, port = port, path = path)
        endpoint = info
        server = callbackServer
        Log.i(TAG, "Callback server running url=${info.url ?: "N/A"}")
        return info
    }

    @Synchronized
    fun stop() {
        server?.stopServer()
        server = null
        endpoint = null
        _events.value = emptyList()
        Log.i(TAG, "Callback server stopped")
    }

    fun isRunning(): Boolean = server != null

    fun currentEndpoint(): CallbackEndpoint? = endpoint
}

private const val MAX_EVENTS = 25
