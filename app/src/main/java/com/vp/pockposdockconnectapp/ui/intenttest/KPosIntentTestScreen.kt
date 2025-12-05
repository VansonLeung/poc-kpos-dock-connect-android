package com.vp.pockposdockconnectapp.ui.intenttest

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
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
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * Test screen for KPOS Intent API
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KPosIntentTestScreen(
    viewModel: KPosIntentTestViewModel = viewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    
    // Safe intent launcher that handles missing KPOS app
    val safeLaunchIntent: (Intent) -> Unit = { intent ->
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(
                context,
                "KPOS app not installed. Please install com.kpos.app to use Intent API.",
                Toast.LENGTH_LONG
            ).show()
            viewModel.setError("KPOS app not found. Install com.kpos.app first.")
        }
    }
    
    // Check for callbacks periodically
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(500)
            viewModel.checkAndHandleCallback()
        }
    }
    
    val tabs = listOf(
        "Config", "Sign In", "Sale", "Query", 
        "Void", "Refund", "Close", "Tip", "Settlement", "Print"
    )
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("KPOS Intent API Test") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Text("←", fontSize = 24.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Tab row
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.fillMaxWidth(),
                edgePadding = 8.dp
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, fontSize = 12.sp) }
                    )
                }
            }
            
            // Error display
            viewModel.lastError?.let { error ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = "⚠️ $error",
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            
            // Sign-in status
            if (viewModel.isSignedIn) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF4CAF50).copy(alpha = 0.1f)
                    )
                ) {
                    Text(
                        text = "✅ Signed In",
                        modifier = Modifier.padding(8.dp),
                        color = Color(0xFF2E7D32),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            
            // Content area
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            ) {
                // Form area
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.5f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        when (selectedTab) {
                            0 -> ConfigTab(viewModel)
                            1 -> SignInTab(viewModel) { safeLaunchIntent(it) }
                            2 -> SaleTab(viewModel) { safeLaunchIntent(it) }
                            3 -> QueryTab(viewModel) { safeLaunchIntent(it) }
                            4 -> VoidTab(viewModel) { safeLaunchIntent(it) }
                            5 -> RefundTab(viewModel) { safeLaunchIntent(it) }
                            6 -> CloseTab(viewModel) { safeLaunchIntent(it) }
                            7 -> TipTab(viewModel) { safeLaunchIntent(it) }
                            8 -> SettlementTab(viewModel) { safeLaunchIntent(it) }
                            9 -> PrintTab(viewModel) { safeLaunchIntent(it) }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Output area
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.5f)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Response Log", fontWeight = FontWeight.Bold)
                            Row {
                                TextButton(onClick = { viewModel.fillFromLastTransaction() }) {
                                    Text("Fill Last TX", fontSize = 12.sp)
                                }
                                TextButton(onClick = { viewModel.clearResponse() }) {
                                    Text("Clear", fontSize = 12.sp)
                                }
                            }
                        }
                        
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF1E1E1E))
                                .padding(8.dp)
                        ) {
                            SelectionContainer {
                                Text(
                                    text = viewModel.lastResponse.ifEmpty { "No response yet..." },
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = Color(0xFF00FF00),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .horizontalScroll(rememberScrollState())
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
// TAB COMPONENTS
// ============================================================

@Composable
private fun ConfigTab(viewModel: KPosIntentTestViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Configuration", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        
        OutlinedTextField(
            value = viewModel.appId,
            onValueChange = { viewModel.appId = it },
            label = { Text("App ID") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        
        OutlinedTextField(
            value = viewModel.appSecret,
            onValueChange = { viewModel.appSecret = it },
            label = { Text("App Secret") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = viewModel.debugLogging,
                onCheckedChange = { viewModel.debugLogging = it }
            )
            Text("Debug Logging")
        }
        
        Button(
            onClick = { viewModel.updateConfig() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Apply Configuration")
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text("Note:", fontWeight = FontWeight.Medium)
        Text(
            text = "• Intent API uses Android Intents\n" +
                   "• Sign-in required before other operations\n" +
                   "• Request interval must be >800ms",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SignInTab(
    viewModel: KPosIntentTestViewModel,
    onLaunchIntent: (Intent) -> Unit
) {
    val context = LocalContext.current
    
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Sign In", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        
        Text(
            text = "Sign-in returns platformPublicKey and appPrivateKey for signing subsequent requests.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        if (viewModel.isSignedIn) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF4CAF50).copy(alpha = 0.1f)
                )
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("✅ Already signed in", fontWeight = FontWeight.Medium)
                    viewModel.signInData?.let { data ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Platform Public Key: ${data.platformPublicKey.take(30)}...", fontSize = 11.sp)
                        Text("App Private Key: ${data.appPrivateKey.take(30)}...", fontSize = 11.sp)
                    }
                }
            }
        }
        
        Button(
            onClick = {
                val intent = viewModel.signIn(context)
                onLaunchIntent(intent)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (viewModel.isSignedIn) "Re-Sign In" else "Sign In")
        }
    }
}

@Composable
private fun SaleTab(
    viewModel: KPosIntentTestViewModel,
    onLaunchIntent: (Intent) -> Unit
) {
    val context = LocalContext.current
    
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Sale", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = viewModel.saleAmount,
                onValueChange = { viewModel.saleAmount = it },
                label = { Text("Amount") },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text("1.00") }
            )
            
            OutlinedTextField(
                value = viewModel.saleTipAmount,
                onValueChange = { viewModel.saleTipAmount = it },
                label = { Text("Tip") },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text("0.00") }
            )
        }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = viewModel.saleOutTradeNo,
                onValueChange = { viewModel.saleOutTradeNo = it },
                label = { Text("Out Trade No") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            TextButton(onClick = { viewModel.generateNewOutTradeNo() }) {
                Text("Gen")
            }
        }
        
        OutlinedTextField(
            value = viewModel.saleDescription,
            onValueChange = { viewModel.saleDescription = it },
            label = { Text("Description") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        
        OutlinedTextField(
            value = viewModel.salePaymentType,
            onValueChange = { viewModel.salePaymentType = it },
            label = { Text("Payment Type (1=Card, 2=QR Fwd, 3=QR Rev, 4=Octopus)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Leave empty for all") }
        )
        
        Button(
            onClick = { viewModel.sale(context)?.let { onLaunchIntent(it) } },
            modifier = Modifier.fillMaxWidth(),
            enabled = viewModel.isSignedIn
        ) {
            Text("Start Sale")
        }
        
        if (!viewModel.isSignedIn) {
            Text("⚠️ Sign in required", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }
    }
}

@Composable
private fun QueryTab(
    viewModel: KPosIntentTestViewModel,
    onLaunchIntent: (Intent) -> Unit
) {
    val context = LocalContext.current
    
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Query Transaction", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        
        OutlinedTextField(
            value = viewModel.queryOutTradeNo,
            onValueChange = { viewModel.queryOutTradeNo = it },
            label = { Text("Out Trade No") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = viewModel.queryRemote,
                onCheckedChange = { viewModel.queryRemote = it }
            )
            Text("Remote Query")
            Spacer(modifier = Modifier.width(16.dp))
            Checkbox(
                checked = viewModel.queryIncludeReceipt,
                onCheckedChange = { viewModel.queryIncludeReceipt = it }
            )
            Text("Include Receipt")
        }
        
        Button(
            onClick = { viewModel.query(context)?.let { onLaunchIntent(it) } },
            modifier = Modifier.fillMaxWidth(),
            enabled = viewModel.isSignedIn
        ) {
            Text("Query")
        }
    }
}

@Composable
private fun VoidTab(
    viewModel: KPosIntentTestViewModel,
    onLaunchIntent: (Intent) -> Unit
) {
    val context = LocalContext.current
    
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Void Transaction", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        
        OutlinedTextField(
            value = viewModel.voidOriginOutTradeNo,
            onValueChange = { viewModel.voidOriginOutTradeNo = it },
            label = { Text("Origin Out Trade No (to void)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        
        OutlinedTextField(
            value = viewModel.voidOutTradeNo,
            onValueChange = { viewModel.voidOutTradeNo = it },
            label = { Text("New Out Trade No (auto-generated if empty)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        
        OutlinedTextField(
            value = viewModel.voidManagerPassword,
            onValueChange = { viewModel.voidManagerPassword = it },
            label = { Text("Manager Password (optional)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        
        Button(
            onClick = { viewModel.voidTransaction(context)?.let { onLaunchIntent(it) } },
            modifier = Modifier.fillMaxWidth(),
            enabled = viewModel.isSignedIn
        ) {
            Text("Void")
        }
    }
}

@Composable
private fun RefundTab(
    viewModel: KPosIntentTestViewModel,
    onLaunchIntent: (Intent) -> Unit
) {
    val context = LocalContext.current
    
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Refund", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                selected = !viewModel.refundIsQrCode,
                onClick = { viewModel.refundIsQrCode = false }
            )
            Text("Card Refund")
            Spacer(modifier = Modifier.width(16.dp))
            RadioButton(
                selected = viewModel.refundIsQrCode,
                onClick = { viewModel.refundIsQrCode = true }
            )
            Text("QR Refund")
        }
        
        OutlinedTextField(
            value = viewModel.refundOutTradeNo,
            onValueChange = { viewModel.refundOutTradeNo = it },
            label = { Text("Out Trade No (new, auto-generated if empty)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        
        if (!viewModel.refundIsQrCode) {
            OutlinedTextField(
                value = viewModel.refundRefNo,
                onValueChange = { viewModel.refundRefNo = it },
                label = { Text("Ref No (from original transaction)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            
            OutlinedTextField(
                value = viewModel.refundCommitTime,
                onValueChange = { viewModel.refundCommitTime = it },
                label = { Text("Commit Time (from original transaction)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        } else {
            OutlinedTextField(
                value = viewModel.refundTransactionNo,
                onValueChange = { viewModel.refundTransactionNo = it },
                label = { Text("Transaction No (from original transaction)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
        
        OutlinedTextField(
            value = viewModel.refundAmount,
            onValueChange = { viewModel.refundAmount = it },
            label = { Text("Refund Amount (optional, full if empty)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("1.00") }
        )
        
        OutlinedTextField(
            value = viewModel.refundManagerPassword,
            onValueChange = { viewModel.refundManagerPassword = it },
            label = { Text("Manager Password (required)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        
        Button(
            onClick = {
                if (viewModel.refundIsQrCode) {
                    viewModel.refundQrCode(context)?.let { onLaunchIntent(it) }
                } else {
                    viewModel.refundCard(context)?.let { onLaunchIntent(it) }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = viewModel.isSignedIn
        ) {
            Text(if (viewModel.refundIsQrCode) "Refund (QR)" else "Refund (Card)")
        }
    }
}

@Composable
private fun CloseTab(
    viewModel: KPosIntentTestViewModel,
    onLaunchIntent: (Intent) -> Unit
) {
    val context = LocalContext.current
    
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Close Transaction", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        
        Text(
            text = "Close an incomplete (SaaS forwarded) transaction",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        OutlinedTextField(
            value = viewModel.closeOutTradeNo,
            onValueChange = { viewModel.closeOutTradeNo = it },
            label = { Text("Out Trade No") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        
        Button(
            onClick = { viewModel.closeTransaction(context)?.let { onLaunchIntent(it) } },
            modifier = Modifier.fillMaxWidth(),
            enabled = viewModel.isSignedIn
        ) {
            Text("Close")
        }
    }
}

@Composable
private fun TipTab(
    viewModel: KPosIntentTestViewModel,
    onLaunchIntent: (Intent) -> Unit
) {
    val context = LocalContext.current
    var showCancel by remember { mutableStateOf(false) }
    
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Tip Operations", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = !showCancel, onClick = { showCancel = false })
            Text("Adjust Tip")
            Spacer(modifier = Modifier.width(16.dp))
            RadioButton(selected = showCancel, onClick = { showCancel = true })
            Text("Cancel Tip")
        }
        
        if (!showCancel) {
            OutlinedTextField(
                value = viewModel.tipOriginOutTradeNo,
                onValueChange = { viewModel.tipOriginOutTradeNo = it },
                label = { Text("Origin Out Trade No") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            
            OutlinedTextField(
                value = viewModel.tipOutTradeNo,
                onValueChange = { viewModel.tipOutTradeNo = it },
                label = { Text("New Out Trade No (auto-generated if empty)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            
            OutlinedTextField(
                value = viewModel.tipAmount,
                onValueChange = { viewModel.tipAmount = it },
                label = { Text("Tip Amount") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("1.00") }
            )
            
            Button(
                onClick = { viewModel.adjustTip(context)?.let { onLaunchIntent(it) } },
                modifier = Modifier.fillMaxWidth(),
                enabled = viewModel.isSignedIn
            ) {
                Text("Adjust Tip")
            }
        } else {
            OutlinedTextField(
                value = viewModel.tipCancelOriginOutTradeNo,
                onValueChange = { viewModel.tipCancelOriginOutTradeNo = it },
                label = { Text("Origin Out Trade No") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            
            OutlinedTextField(
                value = viewModel.tipCancelOutTradeNo,
                onValueChange = { viewModel.tipCancelOutTradeNo = it },
                label = { Text("New Out Trade No (auto-generated if empty)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            
            OutlinedTextField(
                value = viewModel.tipCancelManagerPassword,
                onValueChange = { viewModel.tipCancelManagerPassword = it },
                label = { Text("Manager Password (optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            
            Button(
                onClick = { viewModel.cancelTip(context)?.let { onLaunchIntent(it) } },
                modifier = Modifier.fillMaxWidth(),
                enabled = viewModel.isSignedIn
            ) {
                Text("Cancel Tip")
            }
        }
    }
}

@Composable
private fun SettlementTab(
    viewModel: KPosIntentTestViewModel,
    onLaunchIntent: (Intent) -> Unit
) {
    val context = LocalContext.current
    
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Settlement", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        
        Text(
            text = "Perform end-of-day settlement",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = viewModel.settlementReceipt,
                onCheckedChange = { viewModel.settlementReceipt = it }
            )
            Text("Print Settlement Receipt")
        }
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = viewModel.settlementDetails,
                onCheckedChange = { viewModel.settlementDetails = it }
            )
            Text("Print Details Receipt")
        }
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = viewModel.settlementAutoSignIn,
                onCheckedChange = { viewModel.settlementAutoSignIn = it }
            )
            Text("Auto Sign-In After")
        }
        
        Button(
            onClick = { onLaunchIntent(viewModel.settlement(context)) },
            modifier = Modifier.fillMaxWidth(),
            enabled = viewModel.isSignedIn
        ) {
            Text("Start Settlement")
        }
    }
}

@Composable
private fun PrintTab(
    viewModel: KPosIntentTestViewModel,
    onLaunchIntent: (Intent) -> Unit
) {
    val context = LocalContext.current
    
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Print", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        
        Text(
            text = "Print types: TEXT, LR_TEXT, QR_CODE, BAR_CODE, IMAGE, FEED",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        OutlinedTextField(
            value = viewModel.printJson,
            onValueChange = { viewModel.printJson = it },
            label = { Text("Print Steps (JSON Array)") },
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            maxLines = 15
        )
        
        Button(
            onClick = { viewModel.print(context)?.let { onLaunchIntent(it) } },
            modifier = Modifier.fillMaxWidth(),
            enabled = viewModel.isSignedIn
        ) {
            Text("Print")
        }
    }
}
