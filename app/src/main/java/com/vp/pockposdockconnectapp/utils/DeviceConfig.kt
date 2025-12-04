package com.vp.pockposdockconnectapp.utils

object DeviceConfig {
    const val PORTS = 1
    const val TERMINALS = 2

    object DeviceType {
        const val WIRELESS_DH10 = 0
    }

    object PortTypes {
        const val USB1 = 0
        const val USB2 = 1
        const val RS232 = 2
        const val ETHERNET = 3
    }

    fun getSupportedSlaveDevices(deviceType: Int): List<String> {
        return when (deviceType) {
            DeviceType.WIRELESS_DH10 -> emptyList()
            else -> emptyList()
        }
    }

    fun getFunctions(): List<String> {
        return listOf("WifiApManager")
    }

    fun getPortTypes(deviceType: Int): List<String> {
        return when (deviceType) {
            DeviceType.WIRELESS_DH10 -> listOf("USB1", "USB2", "Ethernet")
            else -> emptyList()
        }
    }
}
