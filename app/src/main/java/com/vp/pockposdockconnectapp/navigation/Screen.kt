package com.vp.pockposdockconnectapp.navigation

sealed class Screen(val route: String) {
    object DeviceSelection : Screen("device_selection")
    object PaymentTerminal : Screen("payment_terminal")
    object KPosApiTest : Screen("kpos_api_test")
    object KPosIntentTest : Screen("kpos_intent_test")
    object PortBridge : Screen("port_bridge/{deviceName}/{deviceType}") {
        fun createRoute(deviceName: String, deviceType: Int) = "port_bridge/$deviceName/$deviceType"
    }
    object Module : Screen("module/{title}/{moduleType}/{deviceName}/{deviceType}") {
        fun createRoute(title: String, moduleType: String, deviceName: String, deviceType: Int) = 
            "module/$title/$moduleType/$deviceName/$deviceType"
    }
}
