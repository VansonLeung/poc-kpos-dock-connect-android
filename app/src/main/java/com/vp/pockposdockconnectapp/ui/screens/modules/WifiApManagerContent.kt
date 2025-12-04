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
import com.newland.nsdk.dock.DockWifiApManager
import com.newland.nsdk.dock.DockException
import com.vp.pockposdockconnectapp.utils.MessageType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WifiApManagerContent(
    context: Context,
    dock: Dock?,
    addLog: (MessageType, String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val wifiApManager = remember { dock?.wifiApManager }
    
    var showSetChannelDialog by remember { mutableStateOf(false) }
    var showSetFilterDialog by remember { mutableStateOf(false) }
    var showGetBlackWhiteListDialog by remember { mutableStateOf(false) }
    var showSetBlackWhiteListDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Get Device List
        WifiMenuItem(
            text = "Get Device List",
            onClick = {
                scope.launch {
                    withContext(Dispatchers.IO) {
                        try {
                            val list = wifiApManager?.deviceList
                            if (list != null && list.isNotEmpty()) {
                                list.forEach { device ->
                                    addLog(MessageType.NORMAL, device)
                                }
                            } else {
                                addLog(MessageType.TIP, "No available devices.")
                            }
                        } catch (e: DockException) {
                            addLog(MessageType.ERROR, e.message ?: "Unknown error")
                        }
                    }
                }
            }
        )
        
        HorizontalDivider()
        
        // Get Channel
        WifiMenuItem(
            text = "Get Channel",
            onClick = {
                scope.launch {
                    withContext(Dispatchers.IO) {
                        try {
                            val channel = wifiApManager?.channel
                            addLog(MessageType.NORMAL, "Current channel: $channel")
                        } catch (e: DockException) {
                            addLog(MessageType.ERROR, e.message ?: "Unknown error")
                        }
                    }
                }
            }
        )
        
        HorizontalDivider()
        
        // Set Channel
        WifiMenuItem(
            text = "Set Channel",
            onClick = { showSetChannelDialog = true }
        )
        
        HorizontalDivider()
        
        // Get Filter
        WifiMenuItem(
            text = "Get Filter",
            onClick = {
                scope.launch {
                    withContext(Dispatchers.IO) {
                        try {
                            val mode = wifiApManager?.filter
                            val filterName = when (mode) {
                                0 -> "Disable"
                                1 -> "Black List"
                                2 -> "White List"
                                else -> "Unknown"
                            }
                            addLog(MessageType.NORMAL, "Filter mode: $filterName")
                        } catch (e: DockException) {
                            addLog(MessageType.ERROR, e.message ?: "Unknown error")
                        }
                    }
                }
            }
        )
        
        HorizontalDivider()
        
        // Set Filter
        WifiMenuItem(
            text = "Set Filter",
            onClick = { showSetFilterDialog = true }
        )
        
        HorizontalDivider()
        
        // Get Black White List
        WifiMenuItem(
            text = "Get Black White List",
            onClick = { showGetBlackWhiteListDialog = true }
        )
        
        HorizontalDivider()
        
        // Set Black White List
        WifiMenuItem(
            text = "Set Black White List",
            onClick = { showSetBlackWhiteListDialog = true }
        )
        
        HorizontalDivider()
        
        // Get WiFi AP MAC
        WifiMenuItem(
            text = "Get WiFi AP MAC",
            onClick = {
                scope.launch {
                    withContext(Dispatchers.IO) {
                        try {
                            val mac = wifiApManager?.getWifiApMac()
                            addLog(MessageType.NORMAL, "WiFi AP MAC: $mac")
                        } catch (e: DockException) {
                            addLog(MessageType.ERROR, e.message ?: "Unknown error")
                        }
                    }
                }
            }
        )
        
        HorizontalDivider()
        
        // Open WiFi AP
        WifiMenuItem(
            text = "Open WiFi AP",
            onClick = {
                scope.launch {
                    withContext(Dispatchers.IO) {
                        try {
                            wifiApManager?.openWifiAp()
                            addLog(MessageType.NORMAL, "Open WiFi AP success.")
                        } catch (e: DockException) {
                            addLog(MessageType.ERROR, e.message ?: "Unknown error")
                        }
                    }
                }
            }
        )
        
        HorizontalDivider()
        
        // Close WiFi AP
        WifiMenuItem(
            text = "Close WiFi AP",
            onClick = {
                scope.launch {
                    withContext(Dispatchers.IO) {
                        try {
                            wifiApManager?.closeWifiAp()
                            addLog(MessageType.NORMAL, "Close WiFi AP success.")
                        } catch (e: DockException) {
                            addLog(MessageType.ERROR, e.message ?: "Unknown error")
                        }
                    }
                }
            }
        )
        
        HorizontalDivider()
    }
    
    // Set Channel Dialog
    if (showSetChannelDialog) {
        SetChannelDialog(
            onDismiss = { showSetChannelDialog = false },
            onConfirm = { channel ->
                showSetChannelDialog = false
                scope.launch {
                    withContext(Dispatchers.IO) {
                        try {
                            wifiApManager?.setChannel(channel)
                            addLog(MessageType.NORMAL, "Set Channel success.")
                        } catch (e: DockException) {
                            addLog(MessageType.ERROR, e.message ?: "Unknown error")
                        }
                    }
                }
            }
        )
    }
    
    // Set Filter Dialog
    if (showSetFilterDialog) {
        SetFilterDialog(
            onDismiss = { showSetFilterDialog = false },
            onConfirm = { filterMode ->
                showSetFilterDialog = false
                scope.launch {
                    withContext(Dispatchers.IO) {
                        try {
                            wifiApManager?.setFilter(filterMode)
                            addLog(MessageType.NORMAL, "Set Filter success.")
                        } catch (e: DockException) {
                            addLog(MessageType.ERROR, e.message ?: "Unknown error")
                        }
                    }
                }
            }
        )
    }
    
    // Get Black White List Dialog
    if (showGetBlackWhiteListDialog) {
        GetBlackWhiteListDialog(
            onDismiss = { showGetBlackWhiteListDialog = false },
            onConfirm = { listType ->
                showGetBlackWhiteListDialog = false
                scope.launch {
                    withContext(Dispatchers.IO) {
                        try {
                            val list = wifiApManager?.getBlackWhiteList(listType)
                            if (list != null && list.isNotEmpty()) {
                                list.forEach { item ->
                                    addLog(MessageType.NORMAL, item)
                                }
                            } else {
                                addLog(MessageType.TIP, "List is empty.")
                            }
                        } catch (e: DockException) {
                            addLog(MessageType.ERROR, e.message ?: "Unknown error")
                        }
                    }
                }
            }
        )
    }
    
    // Set Black White List Dialog
    if (showSetBlackWhiteListDialog) {
        SetBlackWhiteListDialog(
            onDismiss = { showSetBlackWhiteListDialog = false },
            onConfirm = { listType, operationType, macAddress ->
                showSetBlackWhiteListDialog = false
                scope.launch {
                    withContext(Dispatchers.IO) {
                        try {
                            wifiApManager?.setBlackWhiteList(listType, operationType, arrayOf(macAddress))
                            addLog(MessageType.NORMAL, "Set Black White List success.")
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
fun WifiMenuItem(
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
fun SetChannelDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var channel by remember { mutableStateOf("") }
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Set Channel",
                    style = MaterialTheme.typography.titleLarge
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = channel,
                    onValueChange = { channel = it },
                    label = { Text("Channel") },
                    modifier = Modifier.fillMaxWidth()
                )
                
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
                        val ch = channel.toIntOrNull() ?: 0
                        onConfirm(ch) 
                    }) {
                        Text("Confirm")
                    }
                }
            }
        }
    }
}

@Composable
fun SetFilterDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var selectedFilter by remember { mutableStateOf(0) }
    val filterOptions = listOf("Disable", "Black List", "White List")
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Set Filter",
                    style = MaterialTheme.typography.titleLarge
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                filterOptions.forEachIndexed { index, option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedFilter = index }
                    ) {
                        RadioButton(
                            selected = selectedFilter == index,
                            onClick = { selectedFilter = index }
                        )
                        Text(option)
                    }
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
                    Button(onClick = { onConfirm(selectedFilter) }) {
                        Text("Confirm")
                    }
                }
            }
        }
    }
}

@Composable
fun GetBlackWhiteListDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var selectedType by remember { mutableStateOf(0) }
    val typeOptions = listOf("Black List", "White List")
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Get Black White List",
                    style = MaterialTheme.typography.titleLarge
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                typeOptions.forEachIndexed { index, option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedType = index }
                    ) {
                        RadioButton(
                            selected = selectedType == index,
                            onClick = { selectedType = index }
                        )
                        Text(option)
                    }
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
                    Button(onClick = { onConfirm(selectedType) }) {
                        Text("Confirm")
                    }
                }
            }
        }
    }
}

@Composable
fun SetBlackWhiteListDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int, Int, String) -> Unit
) {
    var selectedListType by remember { mutableStateOf(0) }
    var selectedOperationType by remember { mutableStateOf(0) }
    var macAddress by remember { mutableStateOf("") }
    
    val listTypeOptions = listOf("Black List", "White List")
    val operationTypeOptions = listOf("Add", "Remove")
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Set Black White List",
                    style = MaterialTheme.typography.titleLarge
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text("List Type:", style = MaterialTheme.typography.bodyMedium)
                listTypeOptions.forEachIndexed { index, option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedListType = index }
                    ) {
                        RadioButton(
                            selected = selectedListType == index,
                            onClick = { selectedListType = index }
                        )
                        Text(option)
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text("Operation:", style = MaterialTheme.typography.bodyMedium)
                operationTypeOptions.forEachIndexed { index, option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedOperationType = index }
                    ) {
                        RadioButton(
                            selected = selectedOperationType == index,
                            onClick = { selectedOperationType = index }
                        )
                        Text(option)
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = macAddress,
                    onValueChange = { macAddress = it },
                    label = { Text("MAC Address") },
                    modifier = Modifier.fillMaxWidth()
                )
                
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
                        onConfirm(selectedListType, selectedOperationType, macAddress) 
                    }) {
                        Text("Confirm")
                    }
                }
            }
        }
    }
}
