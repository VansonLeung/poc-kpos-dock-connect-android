package com.vp.pockposdockconnectapp.kpos.callback

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import com.vp.pockposdockconnectapp.kpos.model.KPosResponse
import com.vp.pockposdockconnectapp.kpos.model.TransactionData
import fi.iki.elonen.NanoHTTPD
import fi.iki.elonen.NanoHTTPD.Response
import java.io.IOException

/**
 * Lightweight HTTP server for receiving KPOS webhook callbacks inside the app.
 */
class KPosCallbackServer(
    private val serverPort: Int = DEFAULT_PORT,
    private val callbackPath: String = DEFAULT_PATH,
    private val onEvent: (KPosCallbackEvent) -> Unit
) : NanoHTTPD(serverPort) {

    private val gson = Gson()
    private val callbackType = object : TypeToken<KPosResponse<TransactionData>>() {}.type
    private val tag = "KPosCallbackServer"

    init {
        require(callbackPath.startsWith("/")) { "Callback path must start with '/'" }
    }

    @Throws(IOException::class)
    fun startServer() {
        Log.i(tag, "Starting callback server on port=$serverPort path=$callbackPath")
        start(SOCKET_READ_TIMEOUT, false)
    }

    fun stopServer() {
        Log.i(tag, "Stopping callback server")
        stop()
    }

    override fun serve(session: IHTTPSession): Response {
        Log.d(tag, "Incoming request uri=${session.uri} method=${session.method}")
        return try {
            when {
                session.uri != callbackPath -> notFound()
                session.method != Method.POST -> methodNotAllowed()
                else -> handleCallback(session)
            }
        } catch (e: Exception) {
            Log.e(tag, "Error handling callback: ${e.message}", e)
            newFixedLengthResponse(Response.Status.INTERNAL_ERROR, MIME_PLAINTEXT, "Error: ${e.message}")
        }
    }

    private fun handleCallback(session: IHTTPSession): Response {
        val body = extractBody(session)
        Log.i(tag, "Callback received len=${body.length} headers=${session.headers.size}")
        if (session.headers.isNotEmpty()) {
            Log.v(tag, "Headers=${session.headers}")
        }
        if (body.isNotBlank()) {
            val preview = if (body.length > 2000) body.take(2000) + "..." else body
            Log.v(tag, "Body=${preview}")
        } else {
            Log.w(tag, "Callback body is empty")
        }
        val event = KPosCallbackEvent(
            receivedAt = System.currentTimeMillis(),
            method = session.method.name,
            path = session.uri,
            headers = session.headers.mapValues { it.value ?: "" },
            queryParameters = session.parms.toMap(),
            rawBody = body,
            response = parsePayload(body)
        )
        event.response?.let {
            Log.d(tag, "Parsed callback response code=${it.code} data=${it.data?.outTradeNo}")
        } ?: Log.w(tag, "Callback body could not be parsed into KPosResponse")
        onEvent(event)
        val ack = """{"code":0,"message":"Callback received"}"""
        return newFixedLengthResponse(Response.Status.OK, "application/json", ack)
    }

    private fun parsePayload(body: String): KPosResponse<TransactionData>? {
        if (body.isBlank()) return null
        return runCatching {
            val element: JsonElement = JsonParser.parseString(body)
            if (element.isJsonObject && element.asJsonObject.has("code")) {
                @Suppress("UNCHECKED_CAST")
                gson.fromJson<KPosResponse<TransactionData>>(body, callbackType)
            } else {
                val transaction = gson.fromJson(body, TransactionData::class.java)
                KPosResponse(code = 0, message = "callback_body", data = transaction)
            }
        }.onFailure {
            Log.e(tag, "Failed to parse callback payload: ${it.message}", it)
        }.getOrNull()
    }

    private fun extractBody(session: IHTTPSession): String {
        val files = mutableMapOf<String, String>()
        return try {
            session.parseBody(files)
            files["postData"].orEmpty()
        } catch (e: Exception) {
            Log.e(tag, "Failed to parse callback body: ${e.message}", e)
            ""
        }
    }

    private fun notFound(): Response {
        return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Path not found")
    }

    private fun methodNotAllowed(): Response {
        return newFixedLengthResponse(Response.Status.METHOD_NOT_ALLOWED, MIME_PLAINTEXT, "Only POST is supported")
    }

    companion object {
        const val DEFAULT_PORT: Int = 27123
        const val DEFAULT_PATH: String = "/kpos/callback"
    }
}
