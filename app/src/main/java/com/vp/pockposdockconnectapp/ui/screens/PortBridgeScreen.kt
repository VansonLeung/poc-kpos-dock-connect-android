package com.vp.pockposdockconnectapp.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vp.pockposdockconnectapp.utils.DeviceConfig

data class BridgeItem(
    val name: String,
    val iconName: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortBridgeScreen(
    deviceName: String,
    deviceType: Int,
    onModuleSelected: (String) -> Unit,
    onBackPressed: () -> Unit
) {
    val portItems = DeviceConfig.getPortTypes(deviceType).map { portName ->
        BridgeItem(name = portName, iconName = getIconForItem(portName))
    }
    
    val functionItems = if (deviceType == DeviceConfig.DeviceType.WIRELESS_DH10) {
        DeviceConfig.getFunctions().map { funcName ->
            BridgeItem(name = funcName, iconName = getIconForItem(funcName))
        }
    } else {
        emptyList()
    }
    
    val terminalItems = DeviceConfig.getSupportedSlaveDevices(deviceType).map { termName ->
        BridgeItem(name = termName, iconName = getIconForItem(termName))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(deviceName) },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            // Ports Section
            Text(
                text = "Ports:",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(portItems) { item ->
                        BridgeItemCard(
                            item = item,
                            onClick = { onModuleSelected(item.name) }
                        )
                    }
                }
            }
            
            // Functions Section (only for Wireless DH10)
            if (functionItems.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Functions:",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(functionItems) { item ->
                            BridgeItemCard(
                                item = item,
                                onClick = { onModuleSelected(item.name) }
                            )
                        }
                    }
                }
            }
            
            // Terminals Section
            if (terminalItems.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Terminals:",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(terminalItems) { item ->
                            BridgeItemCard(
                                item = item,
                                onClick = { onModuleSelected(item.name) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BridgeItemCard(
    item: BridgeItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = getEmojiForItem(item.name),
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun getIconForItem(itemName: String): String {
    return when (itemName) {
        "USB1", "USB2" -> "usb"
        "RS232" -> "rs232"
        "Ethernet" -> "ethernet"
        "WifiApManager" -> "wifi_ap"
        "LogManager" -> "logcat"
        else -> "default"
    }
}

private fun getEmojiForItem(itemName: String): String {
    return when (itemName) {
        "USB1", "USB2" -> "🔌"
        "RS232" -> "📟"
        "Ethernet" -> "🌐"
        "WifiApManager" -> "📶"
        "LogManager" -> "📋"
        else -> "📦"
    }
}
