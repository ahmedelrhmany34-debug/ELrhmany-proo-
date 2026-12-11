package com.example.data.model

enum class OperatingMode(val labelAr: String, val labelEn: String) {
    SIMULATION("وضع المحاكاة", "Simulation Mode"),
    HARDWARE("وضع العتاد (بلوتوث)", "Hardware Mode (Bluetooth)")
}

enum class ConnectionStatus(val labelAr: String, val labelEn: String) {
    DISCONNECTED("غير متصل", "Disconnected"),
    CONNECTING("جارِ الاتصال بـ HC-05...", "Connecting to HC-05..."),
    CONNECTED("متصل بـ HC-05", "Connected to HC-05"),
    ERROR("خطأ في البلوتوث", "Bluetooth Error")
}

data class BluetoothDeviceInfo(
    val name: String,
    val address: String,
    val isPaired: Boolean = true
) {
    val isLikelyHc05: Boolean
        get() = name.contains("HC-05", ignoreCase = true) ||
            name.contains("HC-06", ignoreCase = true) ||
            name.contains("ARM", ignoreCase = true)
}

data class RobotState(
    val operatingMode: OperatingMode = OperatingMode.SIMULATION,
    val connectionStatus: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val selectedDeviceName: String = "HC-05",
    val selectedDeviceAddress: String = "",
    val pairedDevices: List<BluetoothDeviceInfo> = emptyList(),
    val discoveredDevices: List<BluetoothDeviceInfo> = emptyList(),
    val isScanning: Boolean = false,
    val bluetoothAvailable: Boolean = true,
    val bluetoothEnabled: Boolean = true,
    val hasBluetoothPermission: Boolean = false,
    val isEmergencyStopped: Boolean = false,
    val isCommandPending: Boolean = false,
    val lastAckSequenceId: Int? = null,
    val lastCommandResult: String = "النظام جاهز في وضع المحاكاة",
    val lastCommandSuccess: Boolean = true,
    val lastCommandTimestamp: Long = System.currentTimeMillis(),
    val isExecutingSequence: Boolean = false,
    val currentStepIndex: Int = 0,
    val totalSteps: Int = 0,
    val playbackProgress: Float = 0f,
    val speedPercentage: Int = 60,
    val commandThrottleMs: Long = 100L,
    val latencyMs: Long? = null
)
