package com.vp.pockposdockconnectapp.ui.screens.modules

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.newland.nsdk.dock.Dock
import com.newland.nsdk.dock.DockUSB
import com.newland.nsdk.dock.DockException
import com.vp.pockposdockconnectapp.utils.DeviceConfig
import com.vp.pockposdockconnectapp.utils.ISOUtils
import com.vp.pockposdockconnectapp.utils.MessageType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets

@Composable
fun USBContent(
    context: Context,
    dock: Dock?,
    portType: Int,
    deviceType: Int,
    addLog: (MessageType, String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var isUsbOpen by remember { mutableStateOf(false) }
    var usb by remember { mutableStateOf<DockUSB?>(null) }
    var readJob by remember { mutableStateOf<Job?>(null) }
    var isAutoListening by remember { mutableStateOf(false) }
    
    var showDataOperations by remember { mutableStateOf(false) }
    var isReadMode by remember { mutableStateOf(true) }
    var timeout by remember { mutableStateOf("30") }
    var readLength by remember { mutableStateOf("100") }
    var writeData by remember { mutableStateOf("") }
    var isHex by remember { mutableStateOf(false) }
    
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

    LaunchedEffect(Unit) {
        addLog(MessageType.NORMAL, "USB module ready. Open USB to start auto-listening for incoming data.")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Open USB Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = false,
                        onCheckedChange = { 
                            if (!isUsbOpen) {
                                // Open USB
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        try {
                                            if (deviceType == DeviceConfig.DeviceType.WIRELESS_DH10 && dock != null) {
                                                val usbManager = dock.usbManager
                                                usb = usbManager.getUSB(portType + 1)
                                                usb?.open()
                                                isUsbOpen = true
                                                addLog(MessageType.NORMAL, "Open USB${portType + 1} success.")
                                                
                                                // Start auto-listening
                                                isAutoListening = true
                                                addLog(MessageType.NORMAL, "Auto-listening for incoming data...")
                                            }
                                        } catch (e: DockException) {
                                            addLog(MessageType.ERROR, "Failed to open USB${portType + 1}[${e.code}]:${e.message}")
                                        } catch (e: Exception) {
                                            addLog(MessageType.ERROR, "Failed to open USB: ${e.message}")
                                        }
                                    }
                                    
                                    // Start read loop after USB is opened
                                    if (isUsbOpen) {
                                        readJob = scope.launch(Dispatchers.IO) {
                                            while (isActive && isAutoListening) {
                                                try {
                                                    val data = usb?.read(256, 500)
                                                    if (data != null && data.isNotEmpty()) {
                                                        val hexStr = ISOUtils.byte2hex(data)
                                                        val asciiStr = String(data).replace("\n", "\\n").replace("\r", "\\r")
                                                        withContext(Dispatchers.Main) {
                                                            addLog(MessageType.NORMAL, "RX [${data.size} bytes]: $hexStr")
                                                            addLog(MessageType.NORMAL, "RX ASCII: $asciiStr")
                                                        }
                                                    }
                                                    // Don't log "no data received" - just silently continue
                                                } catch (e: DockException) {
                                                    // Timeout is normal, continue silently
                                                    if (e.code != -1) {
                                                        withContext(Dispatchers.Main) {
                                                            addLog(MessageType.ERROR, "Read error[${e.code}]: ${e.message}")
                                                        }
                                                    }
                                                } catch (e: Exception) {
                                                    if (isActive) {
                                                        withContext(Dispatchers.Main) {
                                                            addLog(MessageType.ERROR, "Error: ${e.message}")
                                                        }
                                                    }
                                                }
                                                delay(100)
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Close USB
                                scope.launch {
                                    isAutoListening = false
                                    readJob?.cancel()
                                    withContext(Dispatchers.IO) {
                                        try {
                                            usb?.close()
                                            isUsbOpen = false
                                            addLog(MessageType.NORMAL, "Close USB${portType + 1} success.")
                                        } catch (e: DockException) {
                                            addLog(MessageType.ERROR, "Failed to close USB${portType + 1}[${e.code}]:${e.message}")
                                        }
                                    }
                                }
                            }
                        }
                    )
                    Text(
                        text = if (isUsbOpen) "Close USB" else "Open USB",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                Icon(
                    painter = androidx.compose.ui.res.painterResource(
                        id = if (isUsbOpen) android.R.drawable.presence_online else android.R.drawable.presence_offline
                    ),
                    contentDescription = "USB State",
                    tint = if (isUsbOpen) Color.Green else Color.Red,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(8.dp))
        
        // Data Transmission Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = showDataOperations,
                            onCheckedChange = { showDataOperations = it }
                        )
                        Text(
                            text = "Data Transmission",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    Text(
                        text = if (showDataOperations) (if (isReadMode) "📥" else "📤") else "🚫",
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                
                if (showDataOperations) {
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Read/Write Radio Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = isReadMode,
                                onClick = { isReadMode = true }
                            )
                            Text("Read Data")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = !isReadMode,
                                onClick = { isReadMode = false }
                            )
                            Text("Write Data")
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Timeout
                    OutlinedTextField(
                        value = timeout,
                        onValueChange = { timeout = it },
                        label = { Text("Timeout (s)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    if (isReadMode) {
                        // Read Length
                        OutlinedTextField(
                            value = readLength,
                            onValueChange = { readLength = it },
                            label = { Text("Read Length") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        // Write Data
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = writeData,
                                onValueChange = { writeData = it },
                                label = { Text("Data") },
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = isHex,
                                    onCheckedChange = { isHex = it }
                                )
                                Text("HEX")
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Confirm Button
                    Button(
                        onClick = {
                            if (!isUsbOpen) {
                                addLog(MessageType.TIP, "Please open USB first")
                                return@Button
                            }
                            
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    try {
                                        val timeoutMs = timeout.toIntOrNull() ?: 30
                                        if (isReadMode) {
                                            val length = readLength.toIntOrNull() ?: 100
                                            val data = usb?.read(length, timeoutMs * 1000)
                                            if (data != null && data.isNotEmpty()) {
                                                addLog(MessageType.NORMAL, "Read data: ${ISOUtils.byte2hex(data)}")
                                            }
                                            // Don't show "no data received" - auto-listen handles it silently
                                        } else {
                                            val data = if (isHex) {
                                                ISOUtils.hex2byte(writeData)
                                            } else {
                                                writeData.toByteArray(StandardCharsets.US_ASCII)
                                            }
                                            usb?.write(data)
                                            addLog(MessageType.NORMAL, "Write data success.")
                                        }
                                    } catch (e: DockException) {
                                        addLog(MessageType.ERROR, "Failed to ${if (isReadMode) "read" else "write"} data[${e.code}]:${e.message}")
                                    } catch (e: Exception) {
                                        addLog(MessageType.ERROR, "Error: ${e.message}")
                                    }
                                }
                            }
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Confirm")
                    }
                }
            }
        }
    }
}
