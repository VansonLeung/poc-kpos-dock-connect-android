package com.vp.pockposdockconnectapp.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vp.pockposdockconnectapp.kpos.KPosApiClient
import com.vp.pockposdockconnectapp.kpos.KPosException
import com.vp.pockposdockconnectapp.kpos.KPosTestConfig
import com.vp.pockposdockconnectapp.kpos.KPosEnums.PayResult
import com.vp.pockposdockconnectapp.kpos.callback.KPosCallbackEvent
import com.vp.pockposdockconnectapp.kpos.callback.KPosCallbackMonitor
import com.vp.pockposdockconnectapp.kpos.model.TransactionData
import com.vp.pockposdockconnectapp.kpos.util.KPosFormatUtils
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.IOException

class PaymentTerminalViewModel : ViewModel() {

    enum class KPosState {
        NOT_READY,
        SIGNING_IN,
        READY,
        PROCESSING_SALE
    }

    sealed interface SaleStatus {
        object Idle : SaleStatus
        data class Processing(val outTradeNo: String, val waitingForCallback: Boolean) : SaleStatus
        data class Success(val transaction: TransactionData) : SaleStatus
        data class Failure(val outTradeNo: String?, val reason: String, val transaction: TransactionData?) : SaleStatus
    }

    var kposState by mutableStateOf(KPosState.NOT_READY)
        private set

    var saleStatus by mutableStateOf<SaleStatus>(SaleStatus.Idle)
        private set

    var lastCallbackEvent by mutableStateOf<KPosCallbackEvent?>(null)
        private set

    var lastError by mutableStateOf<String?>(null)
        private set

    var defaultCallbackUrl by mutableStateOf<String?>(null)
        private set

    var isCallbackServerRunning by mutableStateOf(false)
        private set

    var callbackServerError by mutableStateOf<String?>(null)
        private set

    private var client: KPosApiClient? = null
    private var currentOutTradeNo: String? = null
    private var lastAmountCents: Int = 0

    init {
        ensureCallbackServer()
        observeCallbacks()
    }

    private fun observeCallbacks() {
        viewModelScope.launch {
            KPosCallbackMonitor.events.collectLatest { events ->
                val event = events.lastOrNull() ?: return@collectLatest
                handleCallbackEvent(event)
            }
        }
    }

    private fun ensureCallbackServer() {
        if (isCallbackServerRunning) {
            defaultCallbackUrl = KPosCallbackMonitor.currentEndpoint()?.url ?: defaultCallbackUrl
            return
        }
        try {
            val endpoint = KPosCallbackMonitor.currentEndpoint() ?: KPosCallbackMonitor.start(
                port = KPosTestConfig.callbackServerPort,
                path = KPosTestConfig.callbackServerPath
            )
            isCallbackServerRunning = true
            defaultCallbackUrl = endpoint.url
            KPosTestConfig.defaultCallbackUrl = endpoint.url
            callbackServerError = null
        } catch (e: IOException) {
            callbackServerError = e.message
        }
    }

    fun signIn() {
        ensureCallbackServer()
        viewModelScope.launch {
            kposState = KPosState.SIGNING_IN
            lastError = null
            val apiClient = KPosTestConfig.createClient()
            val result = apiClient.signIn()
            result.fold(
                onSuccess = {
                    client = apiClient
                    kposState = KPosState.READY
                },
                onFailure = {
                    lastError = it.message
                    kposState = KPosState.NOT_READY
                }
            )
        }
    }

    fun startSale(amountCents: Int) {
        val apiClient = client ?: run {
            lastError = "Please sign in first"
            return
        }
        ensureCallbackServer()
        viewModelScope.launch {
            val outTradeNo = KPosFormatUtils.generateOrderNumber("TAXI")
            currentOutTradeNo = outTradeNo
            lastAmountCents = amountCents
            saleStatus = SaleStatus.Processing(outTradeNo, waitingForCallback = false)
            kposState = KPosState.PROCESSING_SALE
            val result = apiClient.sale(
                amountCents = amountCents.toLong(),
                outTradeNo = outTradeNo
            )
            result.fold(
                onSuccess = { finalizeSaleSuccess(it) },
                onFailure = { throwable ->
                    if (throwable is KPosException && throwable.code == KPosException.ASYNC_CALLBACK_PENDING) {
                        saleStatus = SaleStatus.Processing(outTradeNo, waitingForCallback = true)
                    } else {
                        saleStatus = SaleStatus.Failure(outTradeNo, throwable.message ?: "Sale failed", null)
                        kposState = KPosState.READY
                    }
                }
            )
        }
    }

    fun retrySale() {
        if (lastAmountCents > 0) {
            startSale(lastAmountCents)
        }
    }

    fun resetSaleStatus() {
        saleStatus = SaleStatus.Idle
        lastError = null
    }

    fun getLastAmountCents(): Int = lastAmountCents

    private fun finalizeSaleSuccess(transaction: TransactionData) {
        saleStatus = SaleStatus.Success(transaction)
        kposState = KPosState.READY
        currentOutTradeNo = null
        lastAmountCents = 0
    }

    private fun handleCallbackEvent(event: KPosCallbackEvent) {
        lastCallbackEvent = event
        val transaction = event.transaction ?: return
        val expectedOutTradeNo = currentOutTradeNo ?: transaction.outTradeNo
        if (transaction.outTradeNo != expectedOutTradeNo) return

        when (transaction.payResultEnum) {
            PayResult.SUCCESS -> finalizeSaleSuccess(transaction)
            PayResult.FAILED, PayResult.CANCELLED, PayResult.TIMEOUT -> {
                saleStatus = SaleStatus.Failure(
                    transaction.outTradeNo,
                    transaction.reason ?: "Transaction failed",
                    transaction
                )
                kposState = KPosState.READY
                currentOutTradeNo = null
                lastAmountCents = 0
            }
            else -> {
                // Ignore intermediate statuses
            }
        }
    }
}
