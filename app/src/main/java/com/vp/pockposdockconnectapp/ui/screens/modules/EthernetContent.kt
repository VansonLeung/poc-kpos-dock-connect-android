package com.vp.pockposdockconnectapp.ui.screens.modules

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.newland.nsdk.dock.Dock
import com.newland.nsdk.dock.DockEthernet
import com.newland.nsdk.dock.DockException
import com.newland.nsdk.dock.model.EthernetConfig
import com.vp.pockposdockconnectapp.utils.MessageType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun EthernetContent(
    context: Context,
    dock: Dock?,
    addLog: (MessageType, String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val dockEthernet = remember { dock?.ethernet }
    
    var showSetConfigDialog by remember { mutableStateOf(false) }
    var showTcpForwardDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Get Ethernet Configuration
        EthernetMenuItem(
            text = "Get Ethernet Configuration",
            onClick = {
                scope.launch {
                    withContext(Dispatchers.IO) {
                        try {
                            val config = dockEthernet?.config
                            if (config != null) {
                                addLog(MessageType.NORMAL, "IP Address: ${config.ipAddress}")
                                addLog(MessageType.NORMAL, "Gateway: ${config.gateway}")
                                addLog(MessageType.NORMAL, "Subnet Mask: ${config.subnetMask}")
                                addLog(MessageType.NORMAL, "DNS: ${config.dns}")
                                addLog(MessageType.NORMAL, "MAC Address: ${dockEthernet.macAddress}")
                                addLog(MessageType.NORMAL, "DHCP enabled: ${dockEthernet.isDhcpEnabled}")
                            }
                        } catch (e: DockException) {
                            addLog(MessageType.ERROR, e.message ?: "Unknown error")
                        } catch (e: Exception) {
                            addLog(MessageType.ERROR, e.message ?: "Unknown error")
                        }
                    }
                }
            }
        )
        
        HorizontalDivider()
        
        // Set Ethernet Configuration
        EthernetMenuItem(
            text = "Set Ethernet Configuration",
            onClick = { showSetConfigDialog = true }
        )
        
        HorizontalDivider()
        
        // TCP Port Forward
        EthernetMenuItem(
            text = "TCP Port Forward",
            onClick = { showTcpForwardDialog = true }
        )
        
        HorizontalDivider()
    }
    
    // Set Config Dialog
    if (showSetConfigDialog) {
        SetEthernetConfigDialog(
            onDismiss = { showSetConfigDialog = false },
            onConfirm = { ipAddress, gateway, subnetMask, dns, dhcpEnabled ->
                showSetConfigDialog = false
                scope.launch {
                    withContext(Dispatchers.IO) {
                        try {
                            val config = EthernetConfig()
                            config.ipAddress = ipAddress
                            config.gateway = gateway
                            config.subnetMask = subnetMask
                            config.dns = dns
                            dockEthernet?.setConfig(config)
                            if (dhcpEnabled) {
                                dockEthernet?.enableDhcp()
                            }
                            addLog(MessageType.NORMAL, "Set Ethernet configuration success.")
                        } catch (e: DockException) {
                            addLog(MessageType.ERROR, e.message ?: "Unknown error")
                        }
                    }
                }
            }
        )
    }
    
    // TCP Forward Dialog
    if (showTcpForwardDialog) {
        TcpForwardDialog(
            onDismiss = { showTcpForwardDialog = false },
            onConfirm = { port, enabled ->
                showTcpForwardDialog = false
                scope.launch {
                    withContext(Dispatchers.IO) {
                        try {
                            dockEthernet?.tcpPortForward(port, enabled)
                            addLog(MessageType.NORMAL, "TCP port forward success.")
                        } catch (e: DockException) {
                            addLog(MessageType.ERROR, e.message ?: "Unknown error")
                        }
                    }
                }
            }
        )
    }
}

@Composable
fun EthernetMenuItem(
    text: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
fun SetEthernetConfigDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, Boolean) -> Unit
) {
    var ipAddress by remember { mutableStateOf("") }
    var gateway by remember { mutableStateOf("") }
    var subnetMask by remember { mutableStateOf("") }
    var dns by remember { mutableStateOf("") }
    var dhcpEnabled by remember { mutableStateOf(false) }
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Set Ethernet Configuration",
                    style = MaterialTheme.typography.titleLarge
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = ipAddress,
                    onValueChange = { ipAddress = it },
                    label = { Text("IP Address") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = gateway,
                    onValueChange = { gateway = it },
                    label = { Text("Gateway") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = subnetMask,
                    onValueChange = { subnetMask = it },
                    label = { Text("Subnet Mask") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = dns,
                    onValueChange = { dns = it },
                    label = { Text("DNS") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Switch(
                        checked = dhcpEnabled,
                        onCheckedChange = { dhcpEnabled = it }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Enable DHCP")
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { onConfirm(ipAddress, gateway, subnetMask, dns, dhcpEnabled) }) {
                        Text("Confirm")
                    }
                }
            }
        }
    }
}

@Composable
fun TcpForwardDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int, Boolean) -> Unit
) {
    var tcpPort by remember { mutableStateOf("") }
    var enabled by remember { mutableStateOf(true) }
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "TCP Port Forward",
                    style = MaterialTheme.typography.titleLarge
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = tcpPort,
                    onValueChange = { tcpPort = it },
                    label = { Text("TCP Port") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Enable")
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { 
                        val port = tcpPort.toIntOrNull() ?: 0
                        onConfirm(port, enabled) 
                    }) {
                        Text("Confirm")
                    }
                }
            }
        }
    }
}
