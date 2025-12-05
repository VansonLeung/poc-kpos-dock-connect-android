package com.vp.pockposdockconnectapp.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.vp.pockposdockconnectapp.ui.intenttest.KPosIntentTestScreen
import com.vp.pockposdockconnectapp.ui.screens.DeviceSelectionScreen
import com.vp.pockposdockconnectapp.ui.screens.KPosApiTestScreen
import com.vp.pockposdockconnectapp.ui.screens.ModuleScreen
import com.vp.pockposdockconnectapp.ui.screens.PaymentTerminalScreen
import com.vp.pockposdockconnectapp.ui.screens.PortBridgeScreen

@Composable
fun DockNavGraph(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = Screen.DeviceSelection.route
    ) {
        composable(Screen.DeviceSelection.route) {
            DeviceSelectionScreen(
                onDeviceSelected = { deviceName, deviceType ->
                    navController.navigate(Screen.PortBridge.createRoute(deviceName, deviceType))
                },
                onPaymentTerminalSelected = {
                    navController.navigate(Screen.PaymentTerminal.route)
                },
                onApiTestSelected = {
                    navController.navigate(Screen.KPosApiTest.route)
                },
                onIntentTestSelected = {
                    navController.navigate(Screen.KPosIntentTest.route)
                }
            )
        }
        
        composable(Screen.PaymentTerminal.route) {
            PaymentTerminalScreen(
                onBackPressed = {
                    navController.popBackStack()
                }
            )
        }
        
        composable(Screen.KPosApiTest.route) {
            KPosApiTestScreen(
                onBackPressed = {
                    navController.popBackStack()
                }
            )
        }
        
        composable(Screen.KPosIntentTest.route) {
            KPosIntentTestScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        
        composable(
            route = Screen.PortBridge.route,
            arguments = listOf(
                navArgument("deviceName") { type = NavType.StringType },
                navArgument("deviceType") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val deviceName = backStackEntry.arguments?.getString("deviceName") ?: ""
            val deviceType = backStackEntry.arguments?.getInt("deviceType") ?: 0
            
            PortBridgeScreen(
                deviceName = deviceName,
                deviceType = deviceType,
                onModuleSelected = { moduleType ->
                    val title = "${deviceName}_$moduleType"
                    navController.navigate(Screen.Module.createRoute(title, moduleType, deviceName, deviceType))
                },
                onBackPressed = {
                    navController.popBackStack()
                }
            )
        }
        
        composable(
            route = Screen.Module.route,
            arguments = listOf(
                navArgument("title") { type = NavType.StringType },
                navArgument("moduleType") { type = NavType.StringType },
                navArgument("deviceName") { type = NavType.StringType },
                navArgument("deviceType") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val title = backStackEntry.arguments?.getString("title") ?: ""
            val moduleType = backStackEntry.arguments?.getString("moduleType") ?: ""
            val deviceName = backStackEntry.arguments?.getString("deviceName") ?: ""
            val deviceType = backStackEntry.arguments?.getInt("deviceType") ?: 0
            
            ModuleScreen(
                title = title,
                moduleType = moduleType,
                deviceName = deviceName,
                deviceType = deviceType,
                onBackPressed = {
                    navController.popBackStack()
                },
                onModuleChanged = { newModuleType ->
                    val newTitle = "${deviceName}_$newModuleType"
                    navController.navigate(Screen.Module.createRoute(newTitle, newModuleType, deviceName, deviceType)) {
                        popUpTo(Screen.PortBridge.createRoute(deviceName, deviceType))
                    }
                }
            )
        }
    }
}
