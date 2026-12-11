package com.example.data.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.model.BluetoothDeviceInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStream
import java.util.UUID

sealed class BluetoothConnectionEvent {
    data class Connected(val device: BluetoothDeviceInfo) : BluetoothConnectionEvent()
    data class Disconnected(val reason: String, val isUnexpected: Boolean) : BluetoothConnectionEvent()
    data class Error(val message: String) : BluetoothConnectionEvent()
}

class BluetoothSppClient(private val context: Context) {

    private val sppUuid: UUID = UUID.fromString(BluetoothProtocol.SPP_UUID_STRING)
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()

    private var socket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null
    private var readerJob: Job? = null
    private var discoveryRegistered = false

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _incomingResponses = MutableSharedFlow<ArduinoResponse>(extraBufferCapacity = 32)
    val incomingResponses: SharedFlow<ArduinoResponse> = _incomingResponses.asSharedFlow()

    private val _connectionEvents = MutableSharedFlow<BluetoothConnectionEvent>(extraBufferCapacity = 16)
    val connectionEvents: SharedFlow<BluetoothConnectionEvent> = _connectionEvents.asSharedFlow()

    private val _discoveredDevices = MutableStateFlow<List<BluetoothDeviceInfo>>(emptyList())
    val discoveredDevices: StateFlow<List<BluetoothDeviceInfo>> = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val discoveryReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    if (device != null && hasConnectPermission()) {
                        val name = device.name ?: "جهاز بلوتوث غير مسمى"
                        val addr = device.address ?: return
                        val info = BluetoothDeviceInfo(
                            name = name,
                            address = addr,
                            isPaired = device.bondState == BluetoothDevice.BOND_BONDED
                        )
                        val current = _discoveredDevices.value.toMutableList()
                        if (current.none { it.address == addr }) {
                            current.add(info)
                            _discoveredDevices.value = current.sortedByDescending { it.isLikelyHc05 }
                        }
                    }
                }

                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    _isScanning.value = false
                    unregisterDiscoveryReceiver()
                }
            }
        }
    }

    fun isBluetoothAvailable(): Boolean = adapter != null

    fun isBluetoothEnabled(): Boolean = adapter?.isEnabled == true

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADMIN) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<BluetoothDeviceInfo> {
        if (adapter == null || !hasConnectPermission()) return emptyList()
        return try {
            adapter.bondedDevices.orEmpty()
                .map { device ->
                    BluetoothDeviceInfo(
                        name = device.name ?: "جهاز غير معروف",
                        address = device.address,
                        isPaired = true
                    )
                }
                .sortedByDescending { it.isLikelyHc05 }
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery(): Boolean {
        if (adapter == null || !adapter.isEnabled || !hasScanPermission()) return false
        return try {
            if (adapter.isDiscovering) {
                adapter.cancelDiscovery()
            }
            _discoveredDevices.value = emptyList()
            if (!discoveryRegistered) {
                val filter = IntentFilter().apply {
                    addAction(BluetoothDevice.ACTION_FOUND)
                    addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.registerReceiver(discoveryReceiver, filter, Context.RECEIVER_EXPORTED)
                } else {
                    context.registerReceiver(discoveryReceiver, filter)
                }
                discoveryRegistered = true
            }
            val started = adapter.startDiscovery()
            _isScanning.value = started
            started
        } catch (_: Exception) {
            _isScanning.value = false
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        try {
            if (hasScanPermission() && adapter?.isDiscovering == true) {
                adapter.cancelDiscovery()
            }
        } catch (_: Exception) {
        }
        _isScanning.value = false
        unregisterDiscoveryReceiver()
    }

    private fun unregisterDiscoveryReceiver() {
        if (discoveryRegistered) {
            try {
                context.unregisterReceiver(discoveryReceiver)
            } catch (_: Exception) {
            }
            discoveryRegistered = false
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun connect(address: String): Result<BluetoothDeviceInfo> = withContext(Dispatchers.IO) {
        if (adapter == null) {
            return@withContext Result.failure(IllegalStateException("هذا الجهاز لا يدعم البلوتوث"))
        }
        if (!adapter.isEnabled) {
            return@withContext Result.failure(IllegalStateException("يرجى تفعيل البلوتوث على الهاتف أولاً"))
        }
        if (!hasConnectPermission()) {
            return@withContext Result.failure(SecurityException("صلاحية الاتصال بالبلوتوث غير ممنوحة"))
        }
        if (address.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("يرجى اختيار وحدة HC-05 أولاً"))
        }

        // Ensure clean state before connecting
        disconnectInternal(notify = false)
        stopDiscovery()

        return@withContext try {
            val device = adapter.getRemoteDevice(address)
            val btSocket = createSocket(device)
            btSocket.connect()

            socket = btSocket
            outputStream = btSocket.outputStream
            _isConnected.value = true

            val info = BluetoothDeviceInfo(
                name = device.name ?: "HC-05",
                address = device.address,
                isPaired = device.bondState == BluetoothDevice.BOND_BONDED
            )

            startReaderLoop(btSocket)
            _connectionEvents.tryEmit(BluetoothConnectionEvent.Connected(info))
            Result.success(info)
        } catch (e: Exception) {
            disconnectInternal(notify = false)
            val msg = "تعذر الاتصال بـ HC-05 (${e.localizedMessage ?: "تأكد من تشغيل الوحدة وإقرانها"})"
            _connectionEvents.tryEmit(BluetoothConnectionEvent.Error(msg))
            Result.failure(IOException(msg, e))
        }
    }

    @SuppressLint("MissingPermission")
    private fun createSocket(device: BluetoothDevice): BluetoothSocket {
        return try {
            device.createRfcommSocketToServiceRecord(sppUuid)
        } catch (_: Exception) {
            // Fallback for certain HC-05 clones on older Android stacks
            val m = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
            m.invoke(device, 1) as BluetoothSocket
        }
    }

    private fun startReaderLoop(activeSocket: BluetoothSocket) {
        readerJob?.cancel()
        readerJob = ioScope.launch {
            try {
                val reader = BufferedReader(InputStreamReader(activeSocket.inputStream, Charsets.UTF_8))
                while (isActive && _isConnected.value) {
                    val line = reader.readLine() ?: break
                    val parsed = BluetoothProtocol.parseResponse(line)
                    _incomingResponses.emit(parsed)
                }
                if (_isConnected.value) {
                    // Stream ended unexpectedly
                    disconnectInternal(
                        notify = true,
                        reason = "انقطع الاتصال بوحدة HC-05 بشكل مفاجئ",
                        isUnexpected = true
                    )
                }
            } catch (e: Exception) {
                if (_isConnected.value) {
                    disconnectInternal(
                        notify = true,
                        reason = "انقطع اتصال البلوتوث: ${e.localizedMessage ?: "فقدان الإشارة"}",
                        isUnexpected = true
                    )
                }
            }
        }
    }

    suspend fun sendRawCommand(command: String): Boolean = withContext(Dispatchers.IO) {
        val stream = outputStream
        if (!_isConnected.value || stream == null) return@withContext false

        writeMutex.withLock {
            try {
                stream.write(command.toByteArray(Charsets.UTF_8))
                stream.flush()
                true
            } catch (e: Exception) {
                disconnectInternal(
                    notify = true,
                    reason = "فشل إرسال الأمر عبر البلوتوث",
                    isUnexpected = true
                )
                false
            }
        }
    }

    suspend fun sendAndWaitAck(
        command: String,
        expectedSeqId: Int? = null,
        timeoutMs: Long = 2200L
    ): Result<Pair<ArduinoResponse, Long>> = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        if (!_isConnected.value) {
            return@withContext Result.failure(IllegalStateException("غير متصل بوحدة HC-05"))
        }

        val deferred = kotlinx.coroutines.CompletableDeferred<ArduinoResponse>()
        val waitJob = ioScope.launch {
            incomingResponses.collect { resp ->
                val isMatch = when (resp) {
                    is ArduinoResponse.Ack -> expectedSeqId == null || resp.sequenceId == expectedSeqId
                    is ArduinoResponse.Error -> expectedSeqId == null || resp.sequenceId == expectedSeqId || resp.sequenceId == 0
                    is ArduinoResponse.Status -> expectedSeqId == null
                    is ArduinoResponse.Unknown -> false
                }
                if (isMatch && !deferred.isCompleted) {
                    deferred.complete(resp)
                }
            }
        }

        val sent = sendRawCommand(command)
        if (!sent) {
            waitJob.cancel()
            return@withContext Result.failure(IOException("تعذر إرسال البيانات إلى HC-05"))
        }

        val response = withTimeoutOrNull(timeoutMs) {
            deferred.await()
        }
        waitJob.cancel()

        val latency = System.currentTimeMillis() - start
        return@withContext if (response != null) {
            Result.success(response to latency)
        } else {
            Result.failure(IOException("انتهت مهلة انتظار تأكيد الأردوينو (${timeoutMs}ms)"))
        }
    }

    fun disconnect() {
        disconnectInternal(
            notify = true,
            reason = "تم قطع اتصال البلوتوث يدوياً",
            isUnexpected = false
        )
    }

    private fun disconnectInternal(
        notify: Boolean,
        reason: String = "",
        isUnexpected: Boolean = false
    ) {
        val wasConnected = _isConnected.value
        _isConnected.value = false
        readerJob?.cancel()
        readerJob = null
        try {
            outputStream?.close()
        } catch (_: Exception) {
        }
        outputStream = null
        try {
            socket?.close()
        } catch (_: Exception) {
        }
        socket = null

        if (notify && wasConnected) {
            _connectionEvents.tryEmit(BluetoothConnectionEvent.Disconnected(reason, isUnexpected))
        }
    }

    fun release() {
        stopDiscovery()
        disconnectInternal(notify = false)
    }
}
