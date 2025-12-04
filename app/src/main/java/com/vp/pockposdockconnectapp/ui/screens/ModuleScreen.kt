package com.vp.pockposdockconnectapp.ui.screens

import android.content.Context
import android.os.IBinder
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.newland.nsdk.dock.Dock
import com.newland.nsdk.dock.DockManager
import com.newland.nsdk.dock.ServiceCallback
import com.newland.nsdk.dock.model.USBInfo
import com.vp.pockposdockconnectapp.ui.screens.modules.EthernetContent
import com.vp.pockposdockconnectapp.ui.screens.modules.USBContent
import com.vp.pockposdockconnectapp.ui.screens.modules.WifiApManagerContent
import com.vp.pockposdockconnectapp.utils.DeviceConfig
import com.vp.pockposdockconnectapp.utils.LogMessage
import com.vp.pockposdockconnectapp.utils.MessageType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModuleScreen(
    title: String,
    moduleType: String,
    deviceName: String,
    deviceType: Int,
    onBackPressed: () -> Unit,
    onModuleChanged: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showMenu by remember { mutableStateOf(false) }
    val logMessages = remember { mutableStateListOf<LogMessage>() }
    var isDockInitialized by remember { mutableStateOf(false) }
    
    // Initialize dock for Wireless DH10
    val dock = remember {
        if (deviceType == DeviceConfig.DeviceType.WIRELESS_DH10) {
            try {
                DockManager.getDock(context)
            } catch (e: Exception) {
                null
            }
        } else null
    }
    
    // Initialize dock service
    LaunchedEffect(dock) {
        if (dock != null && dock.isSupported && !isDockInitialized) {
            scope.launch(Dispatchers.IO) {
                try {
                    dock.init(object : ServiceCallback {
                        override fun onStatusChanged(status: Int) {}
                        override fun onConnectionChanged(isConnect: Boolean) {}
                        override fun onUsbDeviceChanged(port: Int, usbInfo: USBInfo?, attached: Boolean) {}
                        override fun asBinder(): IBinder? = null
                    })
                    isDockInitialized = true
                } catch (e: Exception) {
                    // Ignore init errors
                }
            }
        }
    }
    
    val addLog: (MessageType, String) -> Unit = { type, message ->
        logMessages.add(0, LogMessage(type, message))
    }
    
    val clearLogs: () -> Unit = {
        logMessages.clear()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (deviceType == DeviceConfig.DeviceType.WIRELESS_DH10) {
                        IconButton(onClick = { dock?.startSettings() }) {
                            Icon(Icons.Default.Settings, contentDescription = "Connect Device")
                        }
                    }
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Menu")
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("USB1") },
                            onClick = {
                                showMenu = false
                                onModuleChanged("USB1")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("USB2") },
                            onClick = {
                                showMenu = false
                                onModuleChanged("USB2")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Ethernet") },
                            onClick = {
                                showMenu = false
                                onModuleChanged("Ethernet")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("WifiApManager") },
                            onClick = {
                                showMenu = false
                                onModuleChanged("WifiApManager")
                            }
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
            // Log display area
            LogDisplayArea(
                logMessages = logMessages,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            )
            
            // Clear button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Button(onClick = clearLogs) {
                    Text("Clear Message")
                }
            }
            
            HorizontalDivider()
            
            // Module content area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (moduleType) {
                    "USB1" -> USBContent(
                        context = context,
                        dock = dock,
                        portType = DeviceConfig.PortTypes.USB1,
                        deviceType = deviceType,
                        addLog = addLog
                    )
                    "USB2" -> USBContent(
                        context = context,
                        dock = dock,
                        portType = DeviceConfig.PortTypes.USB2,
                        deviceType = deviceType,
                        addLog = addLog
                    )
                    "Ethernet" -> EthernetContent(
                        context = context,
                        dock = dock,
                        addLog = addLog
                    )
                    "WifiApManager" -> WifiApManagerContent(
                        context = context,
                        dock = dock,
                        addLog = addLog
                    )
                }
            }
        }
    }
}

@Composable
fun LogDisplayArea(
    logMessages: List<LogMessage>,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .verticalScroll(scrollState)
        ) {
            logMessages.forEach { log ->
                Text(
                    text = log.message,
                    color = when (log.type) {
                        MessageType.NORMAL -> Color.Black
                        MessageType.TIP -> Color.Blue
                        MessageType.ERROR -> Color.Red
                    },
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
    }
}
