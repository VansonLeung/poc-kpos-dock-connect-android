package com.vp.pockposdockconnectapp.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vp.pockposdockconnectapp.utils.DeviceConfig

sealed class MainMenuItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val gradientColors: List<Color>
) {
    object PaymentTerminal : MainMenuItem(
        title = "Payment Terminal",
        subtitle = "Receive payments from Taxi Meter",
        icon = Icons.Default.CreditCard,
        gradientColors = listOf(Color(0xFF4CAF50), Color(0xFF2E7D32))
    )
    
    object DockExplorer : MainMenuItem(
        title = "Dock Explorer",
        subtitle = "Test Dock SDK modules",
        icon = Icons.Default.Router,
        gradientColors = listOf(Color(0xFF2196F3), Color(0xFF1565C0))
    )
    
    object ApiTester : MainMenuItem(
        title = "KPOS API Tester",
        subtitle = "Test KPOS HTTP APIs",
        icon = Icons.Default.Api,
        gradientColors = listOf(Color(0xFFFF9800), Color(0xFFE65100))
    )
    
    object IntentTester : MainMenuItem(
        title = "KPOS Intent Tester",
        subtitle = "Test KPOS Intent APIs",
        icon = Icons.Default.Send,
        gradientColors = listOf(Color(0xFF9C27B0), Color(0xFF6A1B9A))
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceSelectionScreen(
    onDeviceSelected: (String, Int) -> Unit,
    onPaymentTerminalSelected: () -> Unit,
    onApiTestSelected: () -> Unit = {},
    onIntentTestSelected: () -> Unit = {}
) {
    val context = LocalContext.current
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("KPOS Dock Connect") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1A1A2E)
                ),
                actions = {
                    IconButton(
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Developer Settings",
                            tint = Color.White
                        )
                    }
                }
            )
        },
        containerColor = Color(0xFF16213E)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Select Mode",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            
            // Payment Terminal Card (Primary)
            MainMenuCard(
                item = MainMenuItem.PaymentTerminal,
                onClick = onPaymentTerminalSelected,
                modifier = Modifier.fillMaxWidth()
            )
            
            // Dock Explorer Card
            MainMenuCard(
                item = MainMenuItem.DockExplorer,
                onClick = { onDeviceSelected("Wireless DH10", DeviceConfig.DeviceType.WIRELESS_DH10) },
                modifier = Modifier.fillMaxWidth()
            )
            
            // KPOS API Tester Card
            MainMenuCard(
                item = MainMenuItem.ApiTester,
                onClick = onApiTestSelected,
                modifier = Modifier.fillMaxWidth()
            )
            
            // KPOS Intent Tester Card
            MainMenuCard(
                item = MainMenuItem.IntentTester,
                onClick = onIntentTestSelected,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Info text
            Text(
                text = "Payment Terminal mode connects to the Taxi Meter via USB2 port.\n" +
                       "Dock Explorer allows testing individual Dock SDK modules.\n" +
                       "API Tester provides a UI for testing KPOS HTTP APIs.\n" +
                       "Intent Tester provides a UI for testing KPOS Intent APIs.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.5f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun MainMenuCard(
    item: MainMenuItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(140.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.horizontalGradient(item.gradientColors)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    tint = Color.White,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.width(24.dp))
                Column {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}
