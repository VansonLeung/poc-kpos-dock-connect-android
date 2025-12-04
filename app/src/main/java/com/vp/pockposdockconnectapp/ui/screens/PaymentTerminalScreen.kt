package com.vp.pockposdockconnectapp.ui.screens

import android.content.Context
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
import android.os.RemoteException
import com.newland.nsdk.dock.Dock
import com.newland.nsdk.dock.DockException
import com.newland.nsdk.dock.DockManager
import com.newland.nsdk.dock.DockUSB
import com.newland.nsdk.dock.ServiceCallback
import com.newland.nsdk.dock.model.USBInfo
import com.vp.pockposdockconnectapp.protocol.MeterProtocol
import com.vp.pockposdockconnectapp.utils.DeviceConfig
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
    onBackPressed: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    var terminalState by remember { mutableStateOf(TerminalState.DISCONNECTED) }
    var pendingAmount by remember { mutableStateOf(0) }
    var lastTransactionId by remember { mutableStateOf<String?>(null) }
    val logs = remember { mutableStateListOf<TerminalLogEntry>() }
    
    var dock by remember { mutableStateOf<Dock?>(null) }
    var usb by remember { mutableStateOf<DockUSB?>(null) }
    var isListening by remember { mutableStateOf(false) }
    var readJob by remember { mutableStateOf<Job?>(null) }
    
    val addLog: (String, TerminalLogLevel) -> Unit = { message, level ->
        logs.add(0, TerminalLogEntry(System.currentTimeMillis(), message, level))
        if (logs.size > 100) logs.removeLast()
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
                        terminalState = TerminalState.DISCONNECTED
                        addLog("Disconnected", TerminalLogLevel.INFO)
                    }
                },
                onInitPayment = {
                    scope.launch(Dispatchers.IO) {
                        try {
                            // Send PAYMENT_INIT
                            val message = MeterProtocol.createPaymentInitMessage(pendingAmount)
                            val msgBytes = message.toByteArray()
                            val hexData = msgBytes.joinToString(" ") { String.format("%02X", it) }
                            addLog("TX raw [${msgBytes.size} bytes]: $hexData", TerminalLogLevel.INFO)
                            usb?.write(msgBytes)
                            addLog("Sent PAYMENT_INIT", TerminalLogLevel.SUCCESS)
                            
                            withContext(Dispatchers.Main) {
                                terminalState = TerminalState.PROCESSING_PAYMENT
                            }
                        } catch (e: Exception) {
                            addLog("Failed to init payment: ${e.message}", TerminalLogLevel.ERROR)
                        }
                    }
                },
                onCompletePayment = {
                    scope.launch(Dispatchers.IO) {
                        try {
                            // Generate transaction ID
                            val txnId = "TXN${System.currentTimeMillis()}"
                            lastTransactionId = txnId
                            
                            // Send PAYMENT_SUCCESS
                            val message = MeterProtocol.createPaymentSuccessMessage(txnId)
                            val msgBytes = message.toByteArray()
                            val hexData = msgBytes.joinToString(" ") { String.format("%02X", it) }
                            addLog("TX raw [${msgBytes.size} bytes]: $hexData", TerminalLogLevel.INFO)
                            usb?.write(msgBytes)
                            addLog("Sent PAYMENT_SUCCESS: $txnId", TerminalLogLevel.SUCCESS)
                            
                            withContext(Dispatchers.Main) {
                                terminalState = TerminalState.PAYMENT_COMPLETE
                            }
                        } catch (e: Exception) {
                            addLog("Failed to complete payment: ${e.message}", TerminalLogLevel.ERROR)
                        }
                    }
                },
                onDeclinePayment = {
                    scope.launch(Dispatchers.IO) {
                        try {
                            val message = MeterProtocol.createPaymentFailedMessage("Declined by user")
                            val msgBytes = message.toByteArray()
                            val hexData = msgBytes.joinToString(" ") { String.format("%02X", it) }
                            addLog("TX raw [${msgBytes.size} bytes]: $hexData", TerminalLogLevel.INFO)
                            usb?.write(msgBytes)
                            addLog("Payment declined", TerminalLogLevel.WARNING)
                            
                            withContext(Dispatchers.Main) {
                                terminalState = TerminalState.WAITING_FOR_PAYMENT_REQUEST
                                pendingAmount = 0
                            }
                        } catch (e: Exception) {
                            addLog("Failed to send decline: ${e.message}", TerminalLogLevel.ERROR)
                        }
                    }
                },
                onReset = {
                    terminalState = TerminalState.WAITING_FOR_PAYMENT_REQUEST
                    pendingAmount = 0
                    lastTransactionId = null
                    addLog("Terminal reset, waiting for new payment", TerminalLogLevel.INFO)
                }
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
    onInitPayment: () -> Unit,
    onCompletePayment: () -> Unit,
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
                        onClick = onInitPayment,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                    ) {
                        Icon(Icons.Default.CreditCard, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Init Payment")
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onCompletePayment,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Complete Payment")
                    }
                    
                    Button(
                        onClick = onDeclinePayment,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF44336))
                    ) {
                        Icon(Icons.Default.Cancel, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Fail")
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
