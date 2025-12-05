package com.vp.pockposdockconnectapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vp.pockposdockconnectapp.kpos.callback.KPosCallbackEvent
import com.vp.pockposdockconnectapp.kpos.KPosTestConfig
import com.vp.pockposdockconnectapp.kpos.KPosTestViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * KPOS API Test Screen
 * 
 * Provides a comprehensive interface for testing all KPOS API endpoints
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KPosApiTestScreen(
    onBackPressed: () -> Unit,
    viewModel: KPosTestViewModel = viewModel()
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Config", "Sign In", "Sales", "Refund", "Tip", "PreAuth", "Settlement", "Print", "Status")
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("KPOS API Tester") },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Sign-in status indicator
                    Box(
                        modifier = Modifier
                            .padding(end = 16.dp)
                            .background(
                                if (viewModel.isSignedIn) Color(0xFF4CAF50) else Color(0xFFFF5722),
                                shape = MaterialTheme.shapes.small
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (viewModel.isSignedIn) "Signed In" else "Not Signed In",
                            color = Color.White,
                            fontSize = 12.sp
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Tab Row
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.fillMaxWidth()
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }
            
            // Loading indicator
            if (viewModel.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            
            // Content
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            ) {
                // Input Panel (Left)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(end = 8.dp)
                ) {
                    when (selectedTab) {
                        0 -> ConfigPanel(viewModel)
                        1 -> SignInPanel(viewModel)
                        2 -> SalesPanel(viewModel)
                        3 -> RefundPanel(viewModel)
                        4 -> TipPanel(viewModel)
                        5 -> PreAuthPanel(viewModel)
                        6 -> SettlementPanel(viewModel)
                        7 -> PrintPanel(viewModel)
                        8 -> StatusPanel(viewModel)
                    }
                }
                
                // Divider
                VerticalDivider(modifier = Modifier.fillMaxHeight())
                
                // Response Panel (Right)
                ResponsePanel(
                    viewModel = viewModel,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun ConfigPanel(viewModel: KPosTestViewModel) {
    SectionTitle("API Configuration")
    
    OutlinedTextField(
        value = viewModel.configBaseUrl,
        onValueChange = { viewModel.configBaseUrl = it },
        label = { Text("Base URL") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )
    
    Spacer(modifier = Modifier.height(8.dp))
    
    OutlinedTextField(
        value = viewModel.configAppId,
        onValueChange = { viewModel.configAppId = it },
        label = { Text("App ID") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )
    
    Spacer(modifier = Modifier.height(8.dp))
    
    var showSecret by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = viewModel.configAppSecret,
        onValueChange = { viewModel.configAppSecret = it },
        label = { Text("App Secret") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { showSecret = !showSecret }) {
                Icon(
                    if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (showSecret) "Hide" else "Show"
                )
            }
        }
    )
    
    Spacer(modifier = Modifier.height(8.dp))
    
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = viewModel.configDebugLogging,
            onCheckedChange = { viewModel.configDebugLogging = it }
        )
        Text("Enable Debug Logging")
    }
    
    Spacer(modifier = Modifier.height(16.dp))
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = { viewModel.applyConfig() },
            modifier = Modifier.weight(1f)
        ) {
            Text("Apply Config")
        }
        
        OutlinedButton(
            onClick = {
                KPosTestConfig.resetToDefaults()
                viewModel.configBaseUrl = KPosTestConfig.baseUrl
                viewModel.configAppId = KPosTestConfig.appId
                viewModel.configAppSecret = KPosTestConfig.appSecret
                viewModel.configDebugLogging = KPosTestConfig.debugLogging
            },
            modifier = Modifier.weight(1f)
        ) {
            Text("Reset")
        }
    }
    
    Spacer(modifier = Modifier.height(24.dp))
    CallbackMonitorPanel(viewModel)
    
    Spacer(modifier = Modifier.height(16.dp))
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Test Defaults", fontWeight = FontWeight.Bold)
            Text("Amount: ${KPosTestConfig.defaultTestAmount} cents", fontSize = 12.sp)
            Text("Currency: ${KPosTestConfig.defaultCurrency} (HKD)", fontSize = 12.sp)
            Text("Manager Password: ${KPosTestConfig.testManagerPassword}", fontSize = 12.sp)
        }
    }
}

@Composable
private fun CallbackMonitorPanel(viewModel: KPosTestViewModel) {
    SectionTitle("Callback Listener (Webhook)")
    Text(
        "Start a lightweight HTTP server on this device and forward the URL to KPOS as callbackUrl.",
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Spacer(modifier = Modifier.height(12.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = { viewModel.startCallbackListener() },
            enabled = !viewModel.callbackServerRunning
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Start Listener")
        }
        OutlinedButton(
            onClick = { viewModel.stopCallbackListener() },
            enabled = viewModel.callbackServerRunning
        ) {
            Icon(Icons.Default.Stop, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Stop")
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    val statusColor = if (viewModel.callbackServerRunning) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurfaceVariant
    Text(
        text = if (viewModel.callbackServerRunning) "Status: Listening" else "Status: Stopped",
        color = statusColor,
        fontWeight = FontWeight.SemiBold
    )

    val clipboard = LocalClipboardManager.current
    viewModel.callbackServerUrl?.let { url ->
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = url,
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { clipboard.setText(AnnotatedString(url)) }) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Copy URL")
            }
        }
    } ?: run {
        if (viewModel.callbackServerRunning) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Listener running. Unable to determine LAN IP, please set callback URL manually.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    viewModel.callbackServerError?.let { error ->
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = error,
            color = Color(0xFFFF5722),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }

    val recentEvents = viewModel.callbackEvents.asReversed().take(3)

    if (recentEvents.isNotEmpty()) {
        Spacer(modifier = Modifier.height(16.dp))
        Text("Recent Callbacks", fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            recentEvents.forEach { event ->
                CallbackEventCard(event)
            }
        }
    } else if (viewModel.callbackServerRunning) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Waiting for callback payloads...",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CallbackEventCard(event: KPosCallbackEvent) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Received ${formatCallbackTime(event.receivedAt)}",
                fontWeight = FontWeight.SemiBold
            )
            event.response?.let { response ->
                Spacer(modifier = Modifier.height(4.dp))
                Text("Code: ${response.code} ${response.message.orEmpty()}", fontSize = 12.sp)
            }
            event.transaction?.let { txn ->
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "Order: ${txn.outTradeNo} | Result: ${txn.payResult}",
                    fontSize = 12.sp
                )
                txn.transactionNo?.let {
                    Text("TxnNo: $it", fontSize = 12.sp)
                }
                txn.refNo?.let {
                    Text("RefNo: $it", fontSize = 12.sp)
                }
            }
            if (event.rawBody.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("Raw Payload", fontWeight = FontWeight.Medium, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(2.dp))
                val preview = if (event.rawBody.length > 600) {
                    event.rawBody.take(600) + "..."
                } else {
                    event.rawBody
                }
                Text(
                    text = preview,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp
                )
            }
        }
    }
}

private fun formatCallbackTime(timestamp: Long): String {
    val formatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())
    return formatter.format(Date(timestamp))
}

@Composable
private fun SignInPanel(viewModel: KPosTestViewModel) {
    SectionTitle("Application Sign In")
    
    Text(
        "Sign in to the KPOS terminal to get working keys for API authentication.",
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    
    Spacer(modifier = Modifier.height(16.dp))
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Current Config:", fontWeight = FontWeight.Bold)
            Text("URL: ${viewModel.configBaseUrl}", fontSize = 12.sp)
            Text("App ID: ${viewModel.configAppId}", fontSize = 12.sp)
        }
    }
    
    Spacer(modifier = Modifier.height(16.dp))
    
    Button(
        onClick = { viewModel.signIn() },
        modifier = Modifier.fillMaxWidth(),
        enabled = !viewModel.isLoading
    ) {
        Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Sign In")
    }
    
    Spacer(modifier = Modifier.height(8.dp))
    
    Text(
        "Status: ${viewModel.statusMessage}",
        fontSize = 14.sp,
        color = if (viewModel.isSignedIn) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SalesPanel(viewModel: KPosTestViewModel) {
    var amount by remember { mutableStateOf("100") }
    var tipAmount by remember { mutableStateOf("0") }
    var callbackUrl by remember { mutableStateOf("") }
    var queryOutTradeNo by remember { mutableStateOf("") }
    
    SectionTitle("Sales Transaction")
    
    OutlinedTextField(
        value = amount,
        onValueChange = { amount = it.filter { c -> c.isDigit() } },
        label = { Text("Amount (cents)") },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true
    )
    
    Spacer(modifier = Modifier.height(8.dp))
    
    OutlinedTextField(
        value = tipAmount,
        onValueChange = { tipAmount = it.filter { c -> c.isDigit() } },
        label = { Text("Tip Amount (cents)") },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true
    )
    
    Spacer(modifier = Modifier.height(8.dp))
    
    OutlinedTextField(
        value = callbackUrl,
        onValueChange = { callbackUrl = it },
        label = { Text("Callback URL (optional)") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )
    
    Spacer(modifier = Modifier.height(16.dp))
    
    Button(
        onClick = {
            viewModel.sale(
                amountCents = amount.toLongOrNull() ?: 100,
                tipAmountCents = tipAmount.toLongOrNull() ?: 0,
                callbackUrl = callbackUrl.takeIf { it.isNotBlank() }
            )
        },
        modifier = Modifier.fillMaxWidth(),
        enabled = !viewModel.isLoading && viewModel.isSignedIn
    ) {
        Icon(Icons.Default.Payment, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Start Sale")
    }
    
    Spacer(modifier = Modifier.height(24.dp))
    
    SectionTitle("Query Transaction")
    
    OutlinedTextField(
        value = queryOutTradeNo,
        onValueChange = { queryOutTradeNo = it },
        label = { Text("Order Number (outTradeNo)") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        trailingIcon = {
            viewModel.lastTransactionData?.outTradeNo?.let { lastOrder ->
                IconButton(onClick = { queryOutTradeNo = lastOrder }) {
                    Icon(Icons.Default.ContentCopy, "Use last")
                }
            }
        }
    )
    
    Spacer(modifier = Modifier.height(8.dp))
    
    Button(
        onClick = { viewModel.queryTransaction(queryOutTradeNo) },
        modifier = Modifier.fillMaxWidth(),
        enabled = !viewModel.isLoading && viewModel.isSignedIn && queryOutTradeNo.isNotBlank()
    ) {
        Icon(Icons.Default.Search, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Query Transaction")
    }
}

@Composable
private fun RefundPanel(viewModel: KPosTestViewModel) {
    var voidOriginOutTradeNo by remember { mutableStateOf("") }
    var voidPassword by remember { mutableStateOf(KPosTestConfig.testManagerPassword) }
    
    var refundType by remember { mutableIntStateOf(0) } // 0 = Card, 1 = QR
    var cardRefNo by remember { mutableStateOf("") }
    var cardCommitTime by remember { mutableStateOf("") }
    var qrTransactionNo by remember { mutableStateOf("") }
    var refundAmount by remember { mutableStateOf("") }
    var refundPassword by remember { mutableStateOf(KPosTestConfig.testManagerPassword) }
    
    SectionTitle("Void Transaction (Same Day)")
    
    OutlinedTextField(
        value = voidOriginOutTradeNo,
        onValueChange = { voidOriginOutTradeNo = it },
        label = { Text("Original Order Number") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        trailingIcon = {
            viewModel.lastTransactionData?.outTradeNo?.let { lastOrder ->
                IconButton(onClick = { voidOriginOutTradeNo = lastOrder }) {
                    Icon(Icons.Default.ContentCopy, "Use last")
                }
            }
        }
    )
    
    Spacer(modifier = Modifier.height(8.dp))
    
    OutlinedTextField(
        value = voidPassword,
        onValueChange = { voidPassword = it },
        label = { Text("Manager Password") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        visualTransformation = PasswordVisualTransformation()
    )
    
    Spacer(modifier = Modifier.height(8.dp))
    
    Button(
        onClick = {
            viewModel.voidTransaction(
                originOutTradeNo = voidOriginOutTradeNo,
                managerPassword = voidPassword
            )
        },
        modifier = Modifier.fillMaxWidth(),
        enabled = !viewModel.isLoading && viewModel.isSignedIn && voidOriginOutTradeNo.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5722))
    ) {
        Icon(Icons.Default.Cancel, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Void Transaction")
    }
    
    Spacer(modifier = Modifier.height(24.dp))
    
    SectionTitle("Refund Transaction (After Settlement)")
    
    Row {
        FilterChip(
            selected = refundType == 0,
            onClick = { refundType = 0 },
            label = { Text("Card Refund") }
        )
        Spacer(modifier = Modifier.width(8.dp))
        FilterChip(
            selected = refundType == 1,
            onClick = { refundType = 1 },
            label = { Text("QR Code Refund") }
        )
    }
    
    Spacer(modifier = Modifier.height(8.dp))
    
    if (refundType == 0) {
        OutlinedTextField(
            value = cardRefNo,
            onValueChange = { cardRefNo = it },
            label = { Text("Reference Number (refNo)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            trailingIcon = {
                viewModel.lastTransactionData?.refNo?.let { lastRef ->
                    IconButton(onClick = { cardRefNo = lastRef }) {
                        Icon(Icons.Default.ContentCopy, "Use last")
                    }
                }
            }
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        OutlinedTextField(
            value = cardCommitTime,
            onValueChange = { cardCommitTime = it.filter { c -> c.isDigit() } },
            label = { Text("Commit Time (timestamp ms)") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            trailingIcon = {
                viewModel.lastTransactionData?.commitTime?.let { lastTime ->
                    IconButton(onClick = { cardCommitTime = lastTime.toString() }) {
                        Icon(Icons.Default.ContentCopy, "Use last")
                    }
                }
            }
        )
    } else {
        OutlinedTextField(
            value = qrTransactionNo,
            onValueChange = { qrTransactionNo = it },
            label = { Text("Transaction Number") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            trailingIcon = {
                viewModel.lastTransactionData?.transactionNo?.let { lastTxn ->
                    IconButton(onClick = { qrTransactionNo = lastTxn }) {
                        Icon(Icons.Default.ContentCopy, "Use last")
                    }
                }
            }
        )
    }
    
    Spacer(modifier = Modifier.height(8.dp))
    
    OutlinedTextField(
        value = refundAmount,
        onValueChange = { refundAmount = it.filter { c -> c.isDigit() } },
        label = { Text("Refund Amount (cents, optional for full)") },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true
    )
    
    Spacer(modifier = Modifier.height(8.dp))
    
    OutlinedTextField(
        value = refundPassword,
        onValueChange = { refundPassword = it },
        label = { Text("Manager Password") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        visualTransformation = PasswordVisualTransformation()
    )
    
    Spacer(modifier = Modifier.height(8.dp))
    
    Button(
        onClick = {
            if (refundType == 0) {
                viewModel.refundCard(
                    refNo = cardRefNo,
                    commitTime = cardCommitTime.toLongOrNull() ?: 0,
                    managerPassword = refundPassword,
                    refundAmountCents = refundAmount.toLongOrNull()
                )
            } else {
                viewModel.refundQrCode(
                    transactionNo = qrTransactionNo,
                    managerPassword = refundPassword,
                    refundAmountCents = refundAmount.toLongOrNull()
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
        enabled = !viewModel.isLoading && viewModel.isSignedIn,
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800))
    ) {
        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Process Refund")
    }
}

@Composable
private fun TipPanel(viewModel: KPosTestViewModel) {
    var originOutTradeNo by remember { mutableStateOf("") }
    var tipAmount by remember { mutableStateOf("100") }
    
    SectionTitle("Tip Adjustment")
    
    Text(
        "Add a tip to an existing transaction. Note: Tip amount typically cannot exceed 20% of original amount.",
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    
    Spacer(modifier = Modifier.height(16.dp))
    
    OutlinedTextField(
        value = originOutTradeNo,
        onValueChange = { originOutTradeNo = it },
        label = { Text("Original Order Number") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        trailingIcon = {
            viewModel.lastTransactionData?.outTradeNo?.let { lastOrder ->
                IconButton(onClick = { originOutTradeNo = lastOrder }) {
                    Icon(Icons.Default.ContentCopy, "Use last")
                }
            }
        }
    )
    
    Spacer(modifier = Modifier.height(8.dp))
    
    OutlinedTextField(
        value = tipAmount,
        onValueChange = { tipAmount = it.filter { c -> c.isDigit() } },
        label = { Text("Tip Amount (cents)") },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true
    )
    
    Spacer(modifier = Modifier.height(16.dp))
    
    Button(
        onClick = {
            viewModel.adjustTip(
                originOutTradeNo = originOutTradeNo,
                tipAmountCents = tipAmount.toLongOrNull() ?: 0
            )
        },
        modifier = Modifier.fillMaxWidth(),
        enabled = !viewModel.isLoading && viewModel.isSignedIn && originOutTradeNo.isNotBlank()
    ) {
        Icon(Icons.Default.Paid, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Adjust Tip")
    }
}

@Composable
private fun PreAuthPanel(viewModel: KPosTestViewModel) {
    var preAuthAmount by remember { mutableStateOf("1000") }
    var refNo by remember { mutableStateOf("") }
    var commitTime by remember { mutableStateOf("") }
    var completeAmount by remember { mutableStateOf("") }
    var managerPassword by remember { mutableStateOf(KPosTestConfig.testManagerPassword) }
    
    SectionTitle("Create Pre-Authorization")
    
    OutlinedTextField(
        value = preAuthAmount,
        onValueChange = { preAuthAmount = it.filter { c -> c.isDigit() } },
        label = { Text("Pre-Auth Amount (cents)") },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true
    )
    
    Spacer(modifier = Modifier.height(8.dp))
    
    Button(
        onClick = { viewModel.preAuthorize(preAuthAmount.toLongOrNull() ?: 1000) },
        modifier = Modifier.fillMaxWidth(),
        enabled = !viewModel.isLoading && viewModel.isSignedIn
    ) {
        Icon(Icons.Default.Lock, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Create Pre-Authorization")
    }
    
    Spacer(modifier = Modifier.height(24.dp))
    
    SectionTitle("Complete/Cancel Pre-Authorization")
    
    OutlinedTextField(
        value = refNo,
        onValueChange = { refNo = it },
        label = { Text("Reference Number (refNo)") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        trailingIcon = {
            viewModel.lastTransactionData?.refNo?.let { lastRef ->
                IconButton(onClick = { refNo = lastRef }) {
                    Icon(Icons.Default.ContentCopy, "Use last")
                }
            }
        }
    )
    
    Spacer(modifier = Modifier.height(8.dp))
    
    OutlinedTextField(
        value = commitTime,
        onValueChange = { commitTime = it.filter { c -> c.isDigit() } },
        label = { Text("Commit Time (timestamp ms)") },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        trailingIcon = {
            viewModel.lastTransactionData?.commitTime?.let { lastTime ->
                IconButton(onClick = { commitTime = lastTime.toString() }) {
                    Icon(Icons.Default.ContentCopy, "Use last")
                }
            }
        }
    )
    
    Spacer(modifier = Modifier.height(8.dp))
    
    OutlinedTextField(
        value = completeAmount,
        onValueChange = { completeAmount = it.filter { c -> c.isDigit() } },
        label = { Text("Complete Amount (cents, for capture)") },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true
    )
    
    Spacer(modifier = Modifier.height(8.dp))
    
    OutlinedTextField(
        value = managerPassword,
        onValueChange = { managerPassword = it },
        label = { Text("Manager Password") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        visualTransformation = PasswordVisualTransformation()
    )
    
    Spacer(modifier = Modifier.height(8.dp))
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = {
                viewModel.completePreAuth(
                    refNo = refNo,
                    commitTime = commitTime.toLongOrNull() ?: 0,
                    completeAmountCents = completeAmount.toLongOrNull() ?: 0,
                    managerPassword = managerPassword
                )
            },
            modifier = Modifier.weight(1f),
            enabled = !viewModel.isLoading && viewModel.isSignedIn && refNo.isNotBlank()
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text("Complete")
        }
        
        OutlinedButton(
            onClick = {
                viewModel.cancelPreAuth(
                    refNo = refNo,
                    commitTime = commitTime.toLongOrNull() ?: 0,
                    managerPassword = managerPassword
                )
            },
            modifier = Modifier.weight(1f),
            enabled = !viewModel.isLoading && viewModel.isSignedIn && refNo.isNotBlank()
        ) {
            Icon(Icons.Default.Cancel, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text("Cancel")
        }
    }
}

@Composable
private fun SettlementPanel(viewModel: KPosTestViewModel) {
    var printReceipt by remember { mutableStateOf(true) }
    var printDetails by remember { mutableStateOf(true) }
    var autoSignIn by remember { mutableStateOf(false) }
    var queryPreviousBatch by remember { mutableStateOf(false) }
    
    SectionTitle("Settlement (Batch Close)")
    
    Text(
        "Close the current batch and settle all transactions. After settlement, void operations are no longer available.",
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    
    Spacer(modifier = Modifier.height(16.dp))
    
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = printReceipt, onCheckedChange = { printReceipt = it })
        Text("Print Settlement Receipt")
    }
    
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = printDetails, onCheckedChange = { printDetails = it })
        Text("Print Transaction Details")
    }
    
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = autoSignIn, onCheckedChange = { autoSignIn = it })
        Text("Auto Sign-In After Settlement")
    }
    
    Spacer(modifier = Modifier.height(16.dp))
    
    Button(
        onClick = {
            viewModel.settle(
                printReceipt = printReceipt,
                printDetails = printDetails,
                autoSignIn = autoSignIn
            )
        },
        modifier = Modifier.fillMaxWidth(),
        enabled = !viewModel.isLoading && viewModel.isSignedIn,
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9C27B0))
    ) {
        Icon(Icons.Default.AccountBalance, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Settle Batch")
    }
    
    Spacer(modifier = Modifier.height(24.dp))
    
    SectionTitle("Query Settlement Data")
    
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = queryPreviousBatch, onCheckedChange = { queryPreviousBatch = it })
        Text("Query Previous Batch (instead of current)")
    }
    
    Spacer(modifier = Modifier.height(8.dp))
    
    Button(
        onClick = { viewModel.querySettlement(queryPreviousBatch) },
        modifier = Modifier.fillMaxWidth(),
        enabled = !viewModel.isLoading && viewModel.isSignedIn
    ) {
        Icon(Icons.Default.Search, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Query Settlement")
    }
}

@Composable
private fun PrintPanel(viewModel: KPosTestViewModel) {
    SectionTitle("Custom Print Test")
    
    Text(
        "Send a test print job to the KPOS terminal printer.",
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    
    Spacer(modifier = Modifier.height(16.dp))
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Test Print Contents:", fontWeight = FontWeight.Bold)
            Text("• Title: KPOS API Test", fontSize = 12.sp)
            Text("• Current date/time", fontSize = 12.sp)
            Text("• Sample text", fontSize = 12.sp)
            Text("• QR Code (kpay.com)", fontSize = 12.sp)
        }
    }
    
    Spacer(modifier = Modifier.height(16.dp))
    
    Button(
        onClick = { viewModel.printTest() },
        modifier = Modifier.fillMaxWidth(),
        enabled = !viewModel.isLoading && viewModel.isSignedIn
    ) {
        Icon(Icons.Default.Print, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Print Test Page")
    }
}

@Composable
private fun StatusPanel(viewModel: KPosTestViewModel) {
    SectionTitle("Terminal Status")
    
    Button(
        onClick = { viewModel.queryStatus() },
        modifier = Modifier.fillMaxWidth(),
        enabled = !viewModel.isLoading && viewModel.isSignedIn
    ) {
        Icon(Icons.Default.Info, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Query Status")
    }
    
    Spacer(modifier = Modifier.height(24.dp))
    
    SectionTitle("Kiosk Mode Actions")
    
    Text(
        "These actions are only available in Kiosk mode.",
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    
    Spacer(modifier = Modifier.height(16.dp))
    
    val actions = listOf(
        "POS_SIGNIN" to "POS Sign In",
        "QUERY_RETRY" to "Retry QR Query",
        "QUERY_IGNORE" to "Ignore QR Transaction",
        "READ_CARD" to "Retry Card Read",
        "SALE_REVERSAL" to "Retry Reversal",
        "POS_GET_QR_CODE" to "Get QR Code",
        "POS_QR_QUERY" to "Query QR Result"
    )
    
    actions.forEach { (action, label) ->
        OutlinedButton(
            onClick = { viewModel.sendAction(action) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            enabled = !viewModel.isLoading && viewModel.isSignedIn
        ) {
            Text(label)
        }
    }
}

@Composable
private fun ResponsePanel(
    viewModel: KPosTestViewModel,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Response Output",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            
            IconButton(onClick = { viewModel.clearResponse() }) {
                Icon(Icons.Default.Clear, "Clear")
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        // Error display
        viewModel.lastError?.let { error ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Error,
                        contentDescription = null,
                        tint = Color(0xFFD32F2F)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(error, color = Color(0xFFD32F2F))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
        
        // Response display
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF263238))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(rememberScrollState())
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                Text(
                    text = viewModel.lastResponse.ifBlank { "// Response will appear here..." },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    color = Color(0xFF4CAF50),
                    lineHeight = 20.sp
                )
            }
        }
        
        // Last transaction info
        viewModel.lastTransactionData?.let { data ->
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Last Transaction:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Order: ${data.outTradeNo}", fontSize = 12.sp)
                    data.refNo?.let { Text("RefNo: $it", fontSize = 12.sp) }
                    data.transactionNo?.let { Text("TxnNo: $it", fontSize = 12.sp) }
                    data.commitTime?.let { Text("CommitTime: $it", fontSize = 12.sp) }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        title,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}
