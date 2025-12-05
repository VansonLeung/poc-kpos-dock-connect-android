package com.vp.pockposdockconnectapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.IBinder
import androidx.lifecycle.viewmodel.compose.viewModel
import com.newland.nsdk.dock.Dock
import com.newland.nsdk.dock.DockException
import com.newland.nsdk.dock.DockManager
import com.newland.nsdk.dock.DockUSB
import com.newland.nsdk.dock.ServiceCallback
import com.newland.nsdk.dock.model.USBInfo
import com.vp.pockposdockconnectapp.protocol.MeterProtocol
import com.vp.pockposdockconnectapp.ui.viewmodel.PaymentTerminalViewModel
import com.vp.pockposdockconnectapp.ui.viewmodel.PaymentTerminalViewModel.KPosState
import com.vp.pockposdockconnectapp.ui.viewmodel.PaymentTerminalViewModel.SaleStatus
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.*

data class TerminalLogEntry(
    val timestamp: Long,
    val message: String,
    val level: TerminalLogLevel
)

enum class TerminalLogLevel {
    INFO, SUCCESS, WARNING, ERROR
}

enum class TerminalState {
    DISCONNECTED,
    CONNECTED,
    WAITING_FOR_PAYMENT_REQUEST,
    PAYMENT_REQUESTED,
    PROCESSING_PAYMENT,
    PAYMENT_COMPLETE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentTerminalScreen(
    onBackPressed: () -> Unit,
    paymentViewModel: PaymentTerminalViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val kposState = paymentViewModel.kposState
    val saleStatus = paymentViewModel.saleStatus
    val defaultCallbackUrl = paymentViewModel.defaultCallbackUrl
    val kposError = paymentViewModel.lastError
    
    var terminalState by remember { mutableStateOf(TerminalState.DISCONNECTED) }
    var pendingAmount by remember { mutableStateOf(0) }
    var lastTransactionId by remember { mutableStateOf<String?>(null) }
    val logs = remember { mutableStateListOf<TerminalLogEntry>() }
    
    var dock by remember { mutableStateOf<Dock?>(null) }
    var usb by remember { mutableStateOf<DockUSB?>(null) }
    var isListening by remember { mutableStateOf(false) }
    var readJob by remember { mutableStateOf<Job?>(null) }
    var handledSaleOutcomeId by remember { mutableStateOf<String?>(null) }
    
    val addLog: (String, TerminalLogLevel) -> Unit = { message, level ->
        logs.add(0, TerminalLogEntry(System.currentTimeMillis(), message, level))
        if (logs.size > 100) logs.removeLast()
    }

    val notifyMeterPaymentSuccess: (String) -> Unit = { transactionId ->
        scope.launch(Dispatchers.IO) {
            try {
                val message = MeterProtocol.createPaymentSuccessMessage(transactionId)
                val msgBytes = message.toByteArray()
                val hexData = msgBytes.joinToString(" ") { String.format("%02X", it) }
                addLog("TX raw [${msgBytes.size} bytes]: $hexData", TerminalLogLevel.INFO)
                val usbPort = usb
                if (usbPort == null) {
                    addLog("USB not connected; unable to notify meter success", TerminalLogLevel.ERROR)
                    return@launch
                }
                usbPort.write(msgBytes)
                addLog("Sent PAYMENT_SUCCESS: $transactionId", TerminalLogLevel.SUCCESS)
            } catch (e: Exception) {
                addLog("Failed to notify meter success: ${e.message}", TerminalLogLevel.ERROR)
            }
        }
    }

    val notifyMeterPaymentFailure: (String) -> Unit = { reason ->
        scope.launch(Dispatchers.IO) {
            try {
                val message = MeterProtocol.createPaymentFailedMessage(reason)
                val msgBytes = message.toByteArray()
                val hexData = msgBytes.joinToString(" ") { String.format("%02X", it) }
                addLog("TX raw [${msgBytes.size} bytes]: $hexData", TerminalLogLevel.INFO)
                val usbPort = usb
                if (usbPort == null) {
                    addLog("USB not connected; unable to notify meter failure", TerminalLogLevel.ERROR)
                    return@launch
                }
                usbPort.write(msgBytes)
                addLog("Sent PAYMENT_FAILED: $reason", TerminalLogLevel.WARNING)
            } catch (e: Exception) {
                addLog("Failed to notify meter failure: ${e.message}", TerminalLogLevel.ERROR)
            }
        }
    }

    val lastCallbackEvent = paymentViewModel.lastCallbackEvent

    LaunchedEffect(saleStatus) {
        when (val status = saleStatus) {
            SaleStatus.Idle -> {
                handledSaleOutcomeId = null
            }
            is SaleStatus.Processing -> {
                terminalState = TerminalState.PROCESSING_PAYMENT
                val phase = if (status.waitingForCallback) " (waiting for callback)" else ""
                addLog("POS sale ${status.outTradeNo} in progress$phase", TerminalLogLevel.INFO)
            }
            is SaleStatus.Success -> {
                val outcomeId = status.transaction.outTradeNo
                if (handledSaleOutcomeId != outcomeId) {
                    handledSaleOutcomeId = outcomeId
                    val txnId = status.transaction.refNo
                        ?: status.transaction.transactionNo
                        ?: status.transaction.outTradeNo
                    val amountCents = status.transaction.payAmount.toLongOrNull()
                        ?.coerceAtMost(Int.MAX_VALUE.toLong())?.toInt() ?: pendingAmount
                    val formattedAmount = MeterProtocol.formatAmount(amountCents)
                    lastTransactionId = txnId
                    pendingAmount = 0
                    terminalState = TerminalState.PAYMENT_COMPLETE
                    addLog("POS sale success ($formattedAmount, txn=$txnId)", TerminalLogLevel.SUCCESS)
                    notifyMeterPaymentSuccess(txnId)
                }
            }
            is SaleStatus.Failure -> {
                val failureKey = status.outTradeNo
                    ?: status.transaction?.outTradeNo
                    ?: status.reason
                    ?: "pos-failure"
                if (handledSaleOutcomeId != failureKey) {
                    handledSaleOutcomeId = failureKey
                    val reason = status.reason ?: "Transaction failed"
                    addLog("POS sale failed: $reason", TerminalLogLevel.ERROR)
                    notifyMeterPaymentFailure(reason)
                    terminalState = TerminalState.PAYMENT_REQUESTED
                }
            }
        }
    }

    LaunchedEffect(lastCallbackEvent) {
        val callback = lastCallbackEvent ?: return@LaunchedEffect
        val result = callback.transaction?.payResultEnum?.name ?: "UNKNOWN"
        val outTradeNo = callback.transaction?.outTradeNo ?: "n/a"
        addLog("Callback received: $result for $outTradeNo", TerminalLogLevel.INFO)
    }

    val signInToKPos: () -> Unit = {
        addLog("Signing in to POS...", TerminalLogLevel.INFO)
        paymentViewModel.signIn()
    }

    val startPosSale: () -> Unit = startSale@{
        if (pendingAmount <= 0) {
            addLog("No pending meter amount to collect", TerminalLogLevel.WARNING)
            return@startSale
        }
        if (terminalState == TerminalState.DISCONNECTED) {
            addLog("Connect to the dock before starting a sale", TerminalLogLevel.WARNING)
            return@startSale
        }
        if (terminalState != TerminalState.PAYMENT_REQUESTED) {
            addLog("Meter is not waiting for a payment", TerminalLogLevel.WARNING)
            return@startSale
        }
        if (saleStatus is SaleStatus.Processing) {
            addLog("Sale already in progress", TerminalLogLevel.INFO)
            return@startSale
        }
        if (kposState != KPosState.READY) {
            addLog("Sign in to POS before starting a sale", TerminalLogLevel.WARNING)
            return@startSale
        }
        val usbPort = usb
        if (usbPort == null) {
            addLog("USB connection is not ready", TerminalLogLevel.ERROR)
            return@startSale
        }
        addLog("Starting POS sale for ${MeterProtocol.formatAmount(pendingAmount)}", TerminalLogLevel.INFO)
        paymentViewModel.startSale(pendingAmount)
        scope.launch(Dispatchers.IO) {
            try {
                val message = MeterProtocol.createPaymentInitMessage(pendingAmount)
                val msgBytes = message.toByteArray()
                val hexData = msgBytes.joinToString(" ") { String.format("%02X", it) }
                addLog("TX raw [${msgBytes.size} bytes]: $hexData", TerminalLogLevel.INFO)
                usbPort.write(msgBytes)
                addLog("Sent PAYMENT_INIT", TerminalLogLevel.SUCCESS)
            } catch (e: Exception) {
                addLog("Failed to init payment: ${e.message}", TerminalLogLevel.ERROR)
            }
        }
    }

    val retryPosSale: () -> Unit = retrySale@{
        if (saleStatus !is SaleStatus.Failure) {
            addLog("No failed sale to retry", TerminalLogLevel.INFO)
            return@retrySale
        }
        addLog("Retrying POS sale", TerminalLogLevel.INFO)
        paymentViewModel.retrySale()
    }

    val resetPosSaleState: () -> Unit = {
        paymentViewModel.resetSaleStatus()
        handledSaleOutcomeId = null
        addLog("POS sale state cleared", TerminalLogLevel.INFO)
    }
    
    // Cleanup on dispose
    DisposableEffect(Unit) {
        onDispose {
            readJob?.cancel()
            try {
                usb?.close()
            } catch (e: Exception) {
                // Ignore
            }
        }
    }
    
    // Message handler
    val handleMessage: (String) -> Unit = { rawMessage ->
        val parsed = MeterProtocol.parseMessage(rawMessage)
        if (parsed != null) {
            val (messageType, payload) = parsed
            val trimmedType = messageType.trim()
            
            when (trimmedType) {
                MeterProtocol.TRIP_END -> {
                    val amount = payload.toIntOrNull() ?: 0
                    pendingAmount = amount
                    terminalState = TerminalState.PAYMENT_REQUESTED
                    addLog("Payment request received: ${MeterProtocol.formatAmount(amount)}", TerminalLogLevel.SUCCESS)
                    
                    // Send ACK
                    scope.launch(Dispatchers.IO) {
                        try {
                            val ackMsg = MeterProtocol.createAckMessage(MeterProtocol.TRIP_END)
                            val ackBytes = ackMsg.toByteArray()
                            val hexData = ackBytes.joinToString(" ") { String.format("%02X", it) }
                            addLog("TX raw [${ackBytes.size} bytes]: $hexData", TerminalLogLevel.INFO)
                            usb?.write(ackBytes)
                        } catch (e: Exception) {
                            addLog("Failed to send ACK: ${e.message}", TerminalLogLevel.ERROR)
                        }
                    }
                }
                
                MeterProtocol.ACK -> {
                    addLog("ACK received for: $payload", TerminalLogLevel.INFO)
                }
                
                MeterProtocol.HEARTBEAT -> {
                    scope.launch(Dispatchers.IO) {
                        try {
                            usb?.write(MeterProtocol.createAckMessage(MeterProtocol.HEARTBEAT).toByteArray())
                        } catch (e: Exception) {
                            // Ignore heartbeat ACK failures
                        }
                    }
                }
                
                else -> {
                    addLog("Unknown message: '$trimmedType' (len=${trimmedType.length})", TerminalLogLevel.WARNING)
                }
            }
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CreditCard,
                            contentDescription = null,
                            tint = Color(0xFF4CAF50)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Payment Terminal")
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1B5E20)
                )
            )
        },
        containerColor = Color(0xFF2E7D32)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            // Status Card
            TerminalStatusCard(
                terminalState = terminalState,
                pendingAmount = pendingAmount,
                lastTransactionId = lastTransactionId,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Control Buttons
            TerminalControlButtons(
                terminalState = terminalState,
                onConnect = {
                    scope.launch(Dispatchers.IO) {
                        addLog("Initializing Dock SDK...", TerminalLogLevel.INFO)
                        try {
                            dock = DockManager.getDock(context)
                            if (dock?.isSupported == true) {
                                addLog("Dock supported, binding service...", TerminalLogLevel.INFO)
                                
                                // Initialize dock service with callback
                                dock?.init(object : ServiceCallback {
                                    override fun onStatusChanged(status: Int) {}
                                    override fun onConnectionChanged(isConnect: Boolean) {
                                        if (isConnect) {
                                            addLog("Dock connected", TerminalLogLevel.SUCCESS)
                                        }
                                    }
                                    override fun onUsbDeviceChanged(port: Int, usbInfo: USBInfo?, attached: Boolean) {}
                                    override fun asBinder(): IBinder? = null
                                })
                                
                                // Wait a moment for service to bind
                                delay(500)
                                
                                addLog("Opening USB2...", TerminalLogLevel.INFO)
                                val usbManager = dock?.usbManager
                                usb = usbManager?.getUSB(2) // USB2 for meter connection
                                usb?.open()
                                
                                withContext(Dispatchers.Main) {
                                    terminalState = TerminalState.CONNECTED
                                }
                                addLog("USB2 opened successfully", TerminalLogLevel.SUCCESS)
                                
                                // Start listening
                                isListening = true
                                withContext(Dispatchers.Main) {
                                    terminalState = TerminalState.WAITING_FOR_PAYMENT_REQUEST
                                }
                                addLog("Listening for payment requests...", TerminalLogLevel.INFO)
                                
                                // Read loop
                                readJob = scope.launch(Dispatchers.IO) {
                                    val buffer = StringBuilder()
                                    while (isActive && isListening) {
                                        try {
                                            val data = usb?.read(256, 500)
                                            if (data != null && data.isNotEmpty()) {
                                                val hexData = data.joinToString(" ") { String.format("%02X", it) }
                                                addLog("RX raw [${data.size} bytes]: $hexData", TerminalLogLevel.INFO)
                                                val received = String(data)
                                                buffer.append(received)
                                                addLog("RX $received", TerminalLogLevel.INFO)
                                                
                                                // Process complete messages
                                                val lines = buffer.toString().split("\n")
                                                for (i in 0 until lines.size - 1) {
                                                    val msg = lines[i].trim()
                                                    if (msg.isNotEmpty()) {
                                                        addLog("Received: $msg", TerminalLogLevel.INFO)
                                                        withContext(Dispatchers.Main) {
                                                            handleMessage(msg)
                                                        }
                                                    }
                                                }
                                                buffer.clear()
                                                buffer.append(lines.last())
                                            }
                                        } catch (e: DockException) {
                                            addLog("${e.message}", TerminalLogLevel.WARNING)
                                            // Timeout is normal, continue
                                            if (e.code != -1) {
                                                addLog("Read error: ${e.message}", TerminalLogLevel.WARNING)
                                            }
                                        } catch (e: Exception) {
                                            if (isActive) {
                                                addLog("Error: ${e.message}", TerminalLogLevel.ERROR)
                                            }
                                        }
                                        delay(100)
                                    }
                                }
                            } else {
                                addLog("Dock not supported on this device", TerminalLogLevel.ERROR)
                            }
                        } catch (e: Exception) {
                            addLog("Connection failed: ${e.message}", TerminalLogLevel.ERROR)
                            withContext(Dispatchers.Main) {
                                terminalState = TerminalState.DISCONNECTED
                            }
                        }
                    }
                },
                onDisconnect = {
                    scope.launch {
                        isListening = false
                        readJob?.cancel()
                        try {
                            usb?.close()
                        } catch (e: Exception) {
                            // Ignore
                        }
                        pendingAmount = 0
                        lastTransactionId = null
                        resetPosSaleState()
                        terminalState = TerminalState.DISCONNECTED
                        addLog("Disconnected", TerminalLogLevel.INFO)
                    }
                },
                onStartPayment = startPosSale,
                onDeclinePayment = {
                    if (pendingAmount <= 0) {
                        addLog("No pending payment to decline", TerminalLogLevel.INFO)
                    } else {
                        notifyMeterPaymentFailure("Declined by driver")
                        pendingAmount = 0
                        lastTransactionId = null
                        terminalState = TerminalState.WAITING_FOR_PAYMENT_REQUEST
                        resetPosSaleState()
                    }
                },
                onReset = {
                    terminalState = TerminalState.WAITING_FOR_PAYMENT_REQUEST
                    pendingAmount = 0
                    lastTransactionId = null
                    resetPosSaleState()
                    addLog("Terminal reset, waiting for new payment", TerminalLogLevel.INFO)
                }
            )
            
            Spacer(modifier = Modifier.height(16.dp))

            val canStartPosSale = pendingAmount > 0 &&
                terminalState == TerminalState.PAYMENT_REQUESTED &&
                kposState == KPosState.READY &&
                saleStatus !is SaleStatus.Processing
            val canRetryPosSale = saleStatus is SaleStatus.Failure

            KPosControlCard(
                kposState = kposState,
                saleStatus = saleStatus,
                defaultCallbackUrl = defaultCallbackUrl,
                pendingAmount = pendingAmount,
                canStartSale = canStartPosSale,
                canRetrySale = canRetryPosSale,
                lastError = kposError,
                onSignIn = signInToKPos,
                onStartSale = startPosSale,
                onRetrySale = retryPosSale,
                onResetSaleStatus = resetPosSaleState
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Log Section
            TerminalLogSection(
                logs = logs,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

@Composable
fun TerminalStatusCard(
    terminalState: TerminalState,
    pendingAmount: Int,
    lastTransactionId: String?,
    modifier: Modifier = Modifier
) {
    val (statusColor, statusText, statusIcon) = when (terminalState) {
        TerminalState.DISCONNECTED -> Triple(Color(0xFF9E9E9E), "Disconnected", Icons.Default.LinkOff)
        TerminalState.CONNECTED -> Triple(Color(0xFF2196F3), "Connected", Icons.Default.Link)
        TerminalState.WAITING_FOR_PAYMENT_REQUEST -> Triple(Color(0xFF4CAF50), "Waiting for Payment Request", Icons.Default.HourglassEmpty)
        TerminalState.PAYMENT_REQUESTED -> Triple(Color(0xFFFF9800), "Payment Requested", Icons.Default.AttachMoney)
        TerminalState.PROCESSING_PAYMENT -> Triple(Color(0xFF2196F3), "Processing Payment...", Icons.Default.Sync)
        TerminalState.PAYMENT_COMPLETE -> Triple(Color(0xFF4CAF50), "Payment Complete!", Icons.Default.CheckCircle)
    }
    
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B5E20)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Status
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = statusText,
                    color = statusColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Amount Display
            if (pendingAmount > 0) {
                Text(
                    text = "AMOUNT DUE",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
                Text(
                    text = MeterProtocol.formatAmount(pendingAmount),
                    color = Color(0xFFFFEB3B),
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            } else {
                Text(
                    text = "NO PENDING PAYMENT",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 16.sp
                )
            }
            
            // Transaction ID
            if (lastTransactionId != null && terminalState == TerminalState.PAYMENT_COMPLETE) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Transaction: $lastTransactionId",
                    color = Color(0xFF4CAF50),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
fun TerminalControlButtons(
    terminalState: TerminalState,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onStartPayment: () -> Unit,
    onDeclinePayment: () -> Unit,
    onReset: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (terminalState) {
            TerminalState.DISCONNECTED -> {
                Button(
                    onClick = onConnect,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                ) {
                    Icon(Icons.Default.Link, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Connect to Dock USB2")
                }
            }
            
            TerminalState.CONNECTED, TerminalState.WAITING_FOR_PAYMENT_REQUEST -> {
                Button(
                    onClick = onDisconnect,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF44336))
                ) {
                    Icon(Icons.Default.LinkOff, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Disconnect")
                }
            }
            
            TerminalState.PAYMENT_REQUESTED -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onStartPayment,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                    ) {
                        Icon(Icons.Default.CreditCard, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Start POS Sale")
                    }
                    
                    Button(
                        onClick = onDeclinePayment,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF44336))
                    ) {
                        Icon(Icons.Default.Cancel, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Decline")
                    }
                }
            }
            
            TerminalState.PROCESSING_PAYMENT -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFF4CAF50)
                    )
                    Text(
                        text = "Waiting for POS callback...",
                        color = Color.White,
                        fontSize = 14.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    Button(
                        onClick = onReset,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFC107))
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cancel / Reset")
                    }
                }
            }
            
            TerminalState.PAYMENT_COMPLETE -> {
                Button(
                    onClick = onReset,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9C27B0))
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ready for Next Payment")
                }
            }
        }
    }
}

@Composable
fun KPosControlCard(
    kposState: KPosState,
    saleStatus: SaleStatus,
    defaultCallbackUrl: String?,
    pendingAmount: Int,
    canStartSale: Boolean,
    canRetrySale: Boolean,
    lastError: String?,
    onSignIn: () -> Unit,
    onStartSale: () -> Unit,
    onRetrySale: () -> Unit,
    onResetSaleStatus: () -> Unit
) {
    val kposStateText = when (kposState) {
        KPosState.NOT_READY -> "Not signed in"
        KPosState.SIGNING_IN -> "Signing in..."
        KPosState.READY -> "Ready"
        KPosState.PROCESSING_SALE -> "Processing sale"
    }

    val saleStatusText = when (saleStatus) {
        SaleStatus.Idle -> "Idle"
        is SaleStatus.Processing -> buildString {
            append("Processing #${saleStatus.outTradeNo}")
            if (saleStatus.waitingForCallback) append(" (waiting for callback)")
        }
        is SaleStatus.Success -> "Success #${saleStatus.transaction.outTradeNo}"
        is SaleStatus.Failure -> "Failure: ${saleStatus.reason ?: "Unknown"}"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B5E20)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "POS Session",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "POS State: $kposStateText",
                color = Color.White,
                fontSize = 14.sp
            )
            Text(
                text = "Sale Status: $saleStatusText",
                color = Color.White,
                fontSize = 14.sp
            )
            defaultCallbackUrl?.let {
                Text(
                    text = "Callback: $it",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            } ?: Text(
                text = "Callback server starting...",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp
            )
            if (pendingAmount > 0) {
                Text(
                    text = "Meter Amount: ${MeterProtocol.formatAmount(pendingAmount)}",
                    color = Color(0xFFFFEB3B),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (lastError != null) {
                Text(
                    text = "Error: $lastError",
                    color = Color(0xFFFF7043),
                    fontSize = 12.sp
                )
            }
            Button(
                onClick = onSignIn,
                modifier = Modifier.fillMaxWidth(),
                enabled = kposState != KPosState.SIGNING_IN,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00796B))
            ) {
                Icon(Icons.Default.Login, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign In to POS")
            }
            Button(
                onClick = onStartSale,
                modifier = Modifier.fillMaxWidth(),
                enabled = canStartSale,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
            ) {
                Icon(Icons.Default.CreditCard, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                val amountLabel = if (pendingAmount > 0) {
                    " ${MeterProtocol.formatAmount(pendingAmount)}"
                } else {
                    ""
                }
                Text("Start POS Sale$amountLabel")
            }
            if (canRetrySale) {
                Button(
                    onClick = onRetrySale,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800))
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Retry Last Sale")
                }
            }
            if (saleStatus !is SaleStatus.Idle) {
                TextButton(
                    onClick = onResetSaleStatus,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Reset POS State", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun TerminalLogSection(
    logs: List<TerminalLogEntry>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0A0A0A)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "Communication Log",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
                modifier = Modifier.padding(8.dp)
            )
            
            val listState = rememberLazyListState()
            
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp)
            ) {
                items(logs) { entry ->
                    TerminalLogEntryRow(entry)
                }
            }
        }
    }
}

@Composable
fun TerminalLogEntryRow(entry: TerminalLogEntry) {
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val color = when (entry.level) {
        TerminalLogLevel.INFO -> Color(0xFF9E9E9E)
        TerminalLogLevel.SUCCESS -> Color(0xFF4CAF50)
        TerminalLogLevel.WARNING -> Color(0xFFFFC107)
        TerminalLogLevel.ERROR -> Color(0xFFF44336)
    }
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = timeFormat.format(Date(entry.timestamp)),
            color = Color.White.copy(alpha = 0.4f),
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = entry.message,
            color = color,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}
