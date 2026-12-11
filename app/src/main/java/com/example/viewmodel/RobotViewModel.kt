package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.bluetooth.ArduinoResponse
import com.example.data.bluetooth.BluetoothConnectionEvent
import com.example.data.bluetooth.BluetoothProtocol
import com.example.data.bluetooth.BluetoothSppClient
import com.example.data.firmware.ArduinoUnoFirmwareTemplate
import com.example.data.local.SequenceRepository
import com.example.data.model.BluetoothDeviceInfo
import com.example.data.model.ConnectionStatus
import com.example.data.model.JointConfig
import com.example.data.model.MovementSequence
import com.example.data.model.MovementStep
import com.example.data.model.OperatingMode
import com.example.data.model.RobotCalibration
import com.example.data.model.RobotState
import com.example.data.model.ServoType
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RobotViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SequenceRepository(application)
    private val bluetoothClient = BluetoothSppClient(application)

    // 6 Robotic Joints state (3x MG996R + 3x SG90)
    private val _joints = MutableStateFlow(createDefaultJoints())
    val joints: StateFlow<List<JointConfig>> = _joints.asStateFlow()

    // General Robot & System State
    private val _robotState = MutableStateFlow(
        RobotState(
            selectedDeviceAddress = repository.getLastBluetoothAddress()
        )
    )
    val robotState: StateFlow<RobotState> = _robotState.asStateFlow()

    // Persistent Sequences from Repository
    val savedSequences: StateFlow<List<MovementSequence>> = repository.sequences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Physical Calibration (6 link lengths, etc.)
    val calibration: StateFlow<RobotCalibration> = repository.calibration
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RobotCalibration())

    // Currently Active Editing Sequence (Recording Studio)
    private val _currentRecordingSequence = MutableStateFlow(
        MovementSequence(name = "تسلسل جديد 1", steps = emptyList())
    )
    val currentRecordingSequence: StateFlow<MovementSequence> = _currentRecordingSequence.asStateFlow()

    // Sequence Playback Engine
    private var playbackJob: Job? = null
    private val _isPlaybackPaused = MutableStateFlow(false)
    val isPlaybackPaused: StateFlow<Boolean> = _isPlaybackPaused.asStateFlow()
    private val _playbackSpeedMultiplier = MutableStateFlow(1.0f)
    val playbackSpeedMultiplier: StateFlow<Float> = _playbackSpeedMultiplier.asStateFlow()

    // Throttled command channel to avoid flooding HC-05 9600bps serial when sliders move fast
    private val commandChannel = MutableSharedFlow<List<Int>>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    private var commandSequenceCounter = 1

    init {
        refreshBluetoothState()

        // Observe Bluetooth scanning results
        viewModelScope.launch {
            bluetoothClient.discoveredDevices.collect { devices ->
                _robotState.value = _robotState.value.copy(discoveredDevices = devices)
            }
        }
        viewModelScope.launch {
            bluetoothClient.isScanning.collect { scanning ->
                _robotState.value = _robotState.value.copy(isScanning = scanning)
            }
        }

        // Observe incoming Arduino Bluetooth responses continuously
        viewModelScope.launch {
            bluetoothClient.incomingResponses.collect { response ->
                handleIncomingResponse(response)
            }
        }

        // Observe Bluetooth connection / unexpected drop events
        viewModelScope.launch {
            bluetoothClient.connectionEvents.collect { event ->
                when (event) {
                    is BluetoothConnectionEvent.Connected -> {
                        _robotState.value = _robotState.value.copy(
                            connectionStatus = ConnectionStatus.CONNECTED,
                            selectedDeviceName = event.device.name,
                            selectedDeviceAddress = event.device.address,
                            lastCommandResult = "تم الاتصال عبر البلوتوث بـ ${event.device.name}",
                            lastCommandSuccess = true
                        )
                    }

                    is BluetoothConnectionEvent.Disconnected -> {
                        if (event.isUnexpected) {
                            stopPlayback()
                        }
                        _robotState.value = _robotState.value.copy(
                            connectionStatus = if (event.isUnexpected) ConnectionStatus.ERROR else ConnectionStatus.DISCONNECTED,
                            operatingMode = OperatingMode.SIMULATION,
                            isCommandPending = false,
                            latencyMs = null,
                            lastCommandResult = event.reason,
                            lastCommandSuccess = !event.isUnexpected
                        )
                    }

                    is BluetoothConnectionEvent.Error -> {
                        _robotState.value = _robotState.value.copy(
                            connectionStatus = ConnectionStatus.ERROR,
                            operatingMode = OperatingMode.SIMULATION,
                            isCommandPending = false,
                            lastCommandResult = event.message,
                            lastCommandSuccess = false
                        )
                    }
                }
            }
        }

        // Collect throttled slider commands
        viewModelScope.launch {
            commandChannel.collect { angles ->
                delay(_robotState.value.commandThrottleMs)
                if (_robotState.value.operatingMode == OperatingMode.HARDWARE &&
                    _robotState.value.connectionStatus == ConnectionStatus.CONNECTED &&
                    !_robotState.value.isEmergencyStopped
                ) {
                    dispatchPositionsToHardware(angles)
                }
            }
        }
    }

    private fun createDefaultJoints(): List<JointConfig> {
        return listOf(
            JointConfig(
                jointId = 1,
                nameAr = "قاعدة الدوران",
                nameEn = "Base Rotation (J1)",
                servoType = ServoType.MG996R,
                minAngle = 0,
                maxAngle = 180,
                homeAngle = 90,
                currentAngle = 90,
                arduinoPin = 3
            ),
            JointConfig(
                jointId = 2,
                nameAr = "مفصل الكتف",
                nameEn = "Shoulder (J2)",
                servoType = ServoType.MG996R,
                minAngle = 15,
                maxAngle = 165,
                homeAngle = 90,
                currentAngle = 90,
                arduinoPin = 5
            ),
            JointConfig(
                jointId = 3,
                nameAr = "مفصل الكوع",
                nameEn = "Elbow (J3)",
                servoType = ServoType.MG996R,
                minAngle = 10,
                maxAngle = 170,
                homeAngle = 90,
                currentAngle = 90,
                arduinoPin = 6
            ),
            JointConfig(
                jointId = 4,
                nameAr = "مفصل المعصم",
                nameEn = "Wrist Pitch (J4)",
                servoType = ServoType.SG90,
                minAngle = 0,
                maxAngle = 180,
                homeAngle = 90,
                currentAngle = 90,
                arduinoPin = 9
            ),
            JointConfig(
                jointId = 5,
                nameAr = "تدوير المعصم",
                nameEn = "Wrist Rotation (J5)",
                servoType = ServoType.SG90,
                minAngle = 0,
                maxAngle = 180,
                homeAngle = 90,
                currentAngle = 90,
                arduinoPin = 10
            ),
            JointConfig(
                jointId = 6,
                nameAr = "القابض / الملقط",
                nameEn = "Gripper Clamp (J6)",
                servoType = ServoType.SG90,
                minAngle = 10,
                maxAngle = 90,
                homeAngle = 30,
                currentAngle = 30,
                arduinoPin = 11
            )
        )
    }

    // ----------------------------------------------------
    // Joint Controls (6-DOF)
    // ----------------------------------------------------
    fun updateJointAngle(jointId: Int, newAngle: Int) {
        if (_robotState.value.isEmergencyStopped) return

        val currentList = _joints.value.toMutableList()
        val index = currentList.indexOfFirst { it.jointId == jointId }
        if (index != -1) {
            val joint = currentList[index]
            val clamped = joint.clamp(newAngle)
            currentList[index] = joint.copy(currentAngle = clamped)
            _joints.value = currentList

            val allAngles = currentList.map { it.effectiveAngle }
            commandChannel.tryEmit(allAngles)
        }
    }

    fun stepJointAngle(jointId: Int, delta: Int) {
        val joint = _joints.value.find { it.jointId == jointId } ?: return
        updateJointAngle(jointId, joint.currentAngle + delta)
    }

    fun resetJointToHome(jointId: Int) {
        val joint = _joints.value.find { it.jointId == jointId } ?: return
        updateJointAngle(jointId, joint.homeAngle)
    }

    fun homeAllJoints() {
        if (_robotState.value.isEmergencyStopped) return
        val homed = _joints.value.map { it.copy(currentAngle = it.homeAngle) }
        _joints.value = homed
        val allAngles = homed.map { it.effectiveAngle }

        if (_robotState.value.operatingMode == OperatingMode.HARDWARE &&
            _robotState.value.connectionStatus == ConnectionStatus.CONNECTED
        ) {
            viewModelScope.launch {
                val cmd = BluetoothProtocol.buildHomeCommand(_robotState.value.speedPercentage, allAngles)
                _robotState.value = _robotState.value.copy(isCommandPending = true)
                val result = bluetoothClient.sendAndWaitAck(cmd, expectedSeqId = 0)
                result.onSuccess { (resp, latency) ->
                    handleAckOrErrorResponse(resp, latency, "تم إرسال أمر وضع الصفر (Home) وتأكيده من الأردوينو")
                }.onFailure { err ->
                    _robotState.value = _robotState.value.copy(isCommandPending = false)
                    updateCommandResult("فشل أمر وضع الصفر: ${err.localizedMessage}", false)
                }
            }
        } else {
            updateCommandResult("تم توجيه المفاصل الستة للوضع القياسي (Home)", true)
        }
    }

    fun applyAllPositions() {
        if (_robotState.value.isEmergencyStopped) return
        val allAngles = _joints.value.map { it.effectiveAngle }
        if (_robotState.value.operatingMode == OperatingMode.HARDWARE) {
            viewModelScope.launch {
                dispatchPositionsToHardware(allAngles)
            }
        } else {
            updateCommandResult("تم تطبيق الزوايا الست في وضع المحاكاة", true)
        }
    }

    private suspend fun dispatchPositionsToHardware(angles: List<Int>): Boolean {
        if (_robotState.value.connectionStatus != ConnectionStatus.CONNECTED) {
            updateCommandResult("غير متصل بوحدة HC-05", false)
            return false
        }

        val seqId = commandSequenceCounter++
        val cmd = BluetoothProtocol.buildSetPositionsCommand(
            sequenceId = seqId,
            speedPct = _robotState.value.speedPercentage,
            angles = angles
        )

        _robotState.value = _robotState.value.copy(isCommandPending = true)
        val result = bluetoothClient.sendAndWaitAck(cmd, expectedSeqId = seqId, timeoutMs = 2200L)
        return result.fold(
            onSuccess = { (resp, latency) ->
                handleAckOrErrorResponse(resp, latency, "تم تنفيذ الأمر [#$seqId] وتأكيده من الأردوينو (${latency}ms)")
            },
            onFailure = { err ->
                _robotState.value = _robotState.value.copy(isCommandPending = false)
                updateCommandResult("خطأ اتصال بالبلوتوث: ${err.localizedMessage}", false)
                false
            }
        )
    }

    private fun handleAckOrErrorResponse(resp: ArduinoResponse, latency: Long, successMsg: String): Boolean {
        _robotState.value = _robotState.value.copy(isCommandPending = false)
        return when (resp) {
            is ArduinoResponse.Ack -> {
                applyConfirmedAngles(resp.angles)
                _robotState.value = _robotState.value.copy(lastAckSequenceId = resp.sequenceId)
                updateCommandResult(successMsg, true, latency)
                true
            }

            is ArduinoResponse.Status -> {
                applyConfirmedAngles(resp.angles)
                updateCommandResult(successMsg, true, latency)
                true
            }

            is ArduinoResponse.Error -> {
                val translated = BluetoothProtocol.translateErrorReasonAr(resp.reason)
                updateCommandResult(translated, false, latency)
                false
            }

            is ArduinoResponse.Unknown -> {
                updateCommandResult("استجابة غير معروفة: ${resp.rawLine}", false, latency)
                false
            }
        }
    }

    private fun handleIncomingResponse(response: ArduinoResponse) {
        when (response) {
            is ArduinoResponse.Status -> {
                applyConfirmedAngles(response.angles)
                if (response.isEmergencyStopped != _robotState.value.isEmergencyStopped) {
                    _robotState.value = _robotState.value.copy(
                        isEmergencyStopped = response.isEmergencyStopped
                    )
                }
            }

            is ArduinoResponse.Ack -> {
                applyConfirmedAngles(response.angles)
                if (response.isMotionCompleted) {
                    _robotState.value = _robotState.value.copy(
                        lastAckSequenceId = response.sequenceId,
                        lastCommandResult = "اكتملت الحركة الميكانيكية للأمر [#${response.sequenceId}]",
                        lastCommandSuccess = true
                    )
                }
            }

            is ArduinoResponse.Error -> {
                updateCommandResult(BluetoothProtocol.translateErrorReasonAr(response.reason), false)
            }

            is ArduinoResponse.Unknown -> Unit
        }
    }

    private fun applyConfirmedAngles(confirmed: List<Int>) {
        if (confirmed.size < 6) return
        _joints.value = _joints.value.mapIndexed { idx, joint ->
            joint.copy(confirmedAngle = confirmed[idx])
        }
    }

    // ----------------------------------------------------
    // Modes & HC-05 Bluetooth Connectivity
    // ----------------------------------------------------
    fun refreshBluetoothState() {
        val available = bluetoothClient.isBluetoothAvailable()
        val enabled = bluetoothClient.isBluetoothEnabled()
        val hasPerm = bluetoothClient.hasConnectPermission()
        val paired = if (hasPerm && enabled) bluetoothClient.getPairedDevices() else emptyList()

        // Auto-select first likely HC-05 device if nothing selected yet
        val currentAddr = _robotState.value.selectedDeviceAddress
        val matched = paired.find { it.address == currentAddr }
            ?: paired.firstOrNull { it.isLikelyHc05 }
            ?: paired.firstOrNull()

        _robotState.value = _robotState.value.copy(
            bluetoothAvailable = available,
            bluetoothEnabled = enabled,
            hasBluetoothPermission = hasPerm,
            pairedDevices = paired,
            selectedDeviceName = matched?.name ?: _robotState.value.selectedDeviceName,
            selectedDeviceAddress = matched?.address ?: currentAddr
        )
    }

    fun selectBluetoothDevice(device: BluetoothDeviceInfo) {
        repository.saveLastBluetoothAddress(device.address)
        _robotState.value = _robotState.value.copy(
            selectedDeviceName = device.name,
            selectedDeviceAddress = device.address,
            lastCommandResult = "تم اختيار جهاز: ${device.name} (${device.address})",
            lastCommandSuccess = true
        )
    }

    fun startBluetoothScan() {
        refreshBluetoothState()
        if (!bluetoothClient.hasScanPermission()) {
            updateCommandResult("يرجى منح صلاحية البحث عن أجهزة البلوتوث أولاً", false)
            return
        }
        val started = bluetoothClient.startDiscovery()
        if (!started) {
            updateCommandResult("تعذر بدء البحث؛ تأكد من تفعيل البلوتوث", false)
        } else {
            updateCommandResult("جارِ البحث عن وحدات HC-05 القريبة...", true)
        }
    }

    fun stopBluetoothScan() {
        bluetoothClient.stopDiscovery()
    }

    fun connectToSelectedDevice() {
        val addr = _robotState.value.selectedDeviceAddress
        if (addr.isBlank()) {
            refreshBluetoothState()
            val retryAddr = _robotState.value.selectedDeviceAddress
            if (retryAddr.isBlank()) {
                updateCommandResult("يرجى اختيار وحدة HC-05 من قائمة الأجهزة المقترنة أولاً", false)
                return
            }
        }
        connectToDeviceAddress(_robotState.value.selectedDeviceAddress)
    }

    fun connectToDevice(device: BluetoothDeviceInfo) {
        selectBluetoothDevice(device)
        connectToDeviceAddress(device.address)
    }

    private fun connectToDeviceAddress(address: String) {
        viewModelScope.launch {
            _robotState.value = _robotState.value.copy(
                connectionStatus = ConnectionStatus.CONNECTING,
                lastCommandResult = "جارِ فتح قناة SPP مع $address..."
            )
            val result = bluetoothClient.connect(address)
            result.onSuccess { info ->
                repository.saveLastBluetoothAddress(info.address)
                // Small delay for HC-05 serial stabilization, then PING to sync confirmed angles
                delay(250)
                pingAndSyncArduino()
            }.onFailure { err ->
                _robotState.value = _robotState.value.copy(
                    connectionStatus = ConnectionStatus.ERROR,
                    operatingMode = OperatingMode.SIMULATION,
                    lastCommandResult = err.localizedMessage ?: "فشل الاتصال بوحدة HC-05",
                    lastCommandSuccess = false
                )
            }
        }
    }

    fun pingAndSyncArduino() {
        if (_robotState.value.connectionStatus != ConnectionStatus.CONNECTED) return
        viewModelScope.launch {
            val res = bluetoothClient.sendAndWaitAck(
                command = BluetoothProtocol.buildPingCommand(),
                expectedSeqId = null,
                timeoutMs = 2000L
            )
            res.onSuccess { (resp, latency) ->
                if (resp is ArduinoResponse.Status && resp.angles.size == 6) {
                    // Synchronize app sliders with Arduino's current physical angles to prevent sudden movement
                    _joints.value = _joints.value.mapIndexed { idx, j ->
                        val clamped = j.clamp(resp.angles[idx])
                        j.copy(currentAngle = clamped, confirmedAngle = resp.angles[idx])
                    }
                    _robotState.value = _robotState.value.copy(
                        isEmergencyStopped = resp.isEmergencyStopped,
                        latencyMs = latency,
                        lastCommandResult = "تمت مزامنة الزوايا الستة مع الأردوينو (${latency}ms)",
                        lastCommandSuccess = true
                    )
                }
            }.onFailure { err ->
                updateCommandResult("تحذير: فشل فحص المزامنة (${err.localizedMessage})", false)
            }
        }
    }

    fun disconnectBluetooth() {
        stopPlayback()
        bluetoothClient.disconnect()
        _robotState.value = _robotState.value.copy(
            connectionStatus = ConnectionStatus.DISCONNECTED,
            operatingMode = OperatingMode.SIMULATION,
            latencyMs = null,
            lastCommandResult = "تم قطع اتصال البلوتوث - العودة لوضع المحاكاة",
            lastCommandSuccess = true
        )
    }

    fun setOperatingMode(mode: OperatingMode) {
        if (mode == OperatingMode.HARDWARE && _robotState.value.connectionStatus != ConnectionStatus.CONNECTED) {
            updateCommandResult("تنبيه: يجب الاتصال بوحدة HC-05 أولاً قبل تفعيل وضع العتاد", false)
            return
        }
        _robotState.value = _robotState.value.copy(
            operatingMode = mode,
            lastCommandResult = if (mode == OperatingMode.SIMULATION) {
                "تم تفعيل وضع المحاكاة ثلاثية الأبعاد"
            } else {
                "تم تفعيل وضع التحكم بالعتاد عبر البلوتوث"
            }
        )
    }

    fun setSpeedPercentage(speed: Int) {
        _robotState.value = _robotState.value.copy(speedPercentage = speed.coerceIn(10, 100))
    }

    // ----------------------------------------------------
    // Emergency Stop
    // ----------------------------------------------------
    fun triggerEmergencyStop() {
        stopPlayback()
        _robotState.value = _robotState.value.copy(
            isEmergencyStopped = true,
            isCommandPending = false,
            lastCommandResult = "🚨 إيقاف الطوارئ مفعل! تم إرسال أمر فصل السيرفوهات",
            lastCommandSuccess = false
        )
        if (_robotState.value.connectionStatus == ConnectionStatus.CONNECTED) {
            viewModelScope.launch {
                bluetoothClient.sendRawCommand(BluetoothProtocol.buildEmergencyStopCommand())
            }
        }
    }

    fun clearEmergencyStop() {
        if (_robotState.value.connectionStatus == ConnectionStatus.CONNECTED) {
            viewModelScope.launch {
                val res = bluetoothClient.sendAndWaitAck(
                    command = BluetoothProtocol.buildResumeCommand(),
                    expectedSeqId = null,
                    timeoutMs = 2000L
                )
                res.onSuccess {
                    _robotState.value = _robotState.value.copy(
                        isEmergencyStopped = false,
                        lastCommandResult = "تم إلغاء إيقاف الطوارئ وإعادة ربط السيرفوهات بأمان",
                        lastCommandSuccess = true
                    )
                }.onFailure { err ->
                    updateCommandResult("تعذر إلغاء الطوارئ على الأردوينو: ${err.localizedMessage}", false)
                }
            }
        } else {
            _robotState.value = _robotState.value.copy(
                isEmergencyStopped = false,
                lastCommandResult = "تم إلغاء إيقاف الطوارئ. النظام جاهز للتشغيل",
                lastCommandSuccess = true
            )
        }
    }

    private fun updateCommandResult(message: String, success: Boolean, latency: Long? = null) {
        _robotState.value = _robotState.value.copy(
            lastCommandResult = message,
            lastCommandSuccess = success,
            lastCommandTimestamp = System.currentTimeMillis(),
            latencyMs = latency ?: _robotState.value.latencyMs
        )
    }

    // ----------------------------------------------------
    // Recording & Sequence Management (6-DOF)
    // ----------------------------------------------------
    fun createNewSequence(name: String) {
        _currentRecordingSequence.value = MovementSequence(
            name = name.ifBlank { "تسلسل مخصص" },
            steps = emptyList()
        )
    }

    fun captureCurrentPoseAsStep(durationMs: Long = 1000L, delayMs: Long = 500L, label: String = "") {
        val currentAngles = _joints.value.map { it.currentAngle }
        val currentSteps = _currentRecordingSequence.value.steps.toMutableList()
        val newStep = MovementStep(
            stepIndex = currentSteps.size + 1,
            angles = currentAngles,
            durationMs = durationMs,
            delayMs = delayMs,
            label = label.ifBlank { "خطوة ${currentSteps.size + 1}" }
        )
        currentSteps.add(newStep)
        _currentRecordingSequence.value = _currentRecordingSequence.value.copy(steps = currentSteps)
        updateCommandResult("تم تسجيل وضعية الذراع (6 محاور) كخطوة رقم ${newStep.stepIndex}", true)
    }

    fun updateStep(index: Int, step: MovementStep) {
        val steps = _currentRecordingSequence.value.steps.toMutableList()
        if (index in steps.indices) {
            steps[index] = step
            _currentRecordingSequence.value = _currentRecordingSequence.value.copy(steps = steps)
        }
    }

    fun deleteStep(index: Int) {
        val steps = _currentRecordingSequence.value.steps.toMutableList()
        if (index in steps.indices) {
            steps.removeAt(index)
            val reIndexed = steps.mapIndexed { i, s -> s.copy(stepIndex = i + 1) }
            _currentRecordingSequence.value = _currentRecordingSequence.value.copy(steps = reIndexed)
        }
    }

    fun duplicateStep(index: Int) {
        val steps = _currentRecordingSequence.value.steps.toMutableList()
        if (index in steps.indices) {
            val toDupe = steps[index]
            steps.add(index + 1, toDupe.copy(label = "${toDupe.label} (نسخة)"))
            val reIndexed = steps.mapIndexed { i, s -> s.copy(stepIndex = i + 1) }
            _currentRecordingSequence.value = _currentRecordingSequence.value.copy(steps = reIndexed)
        }
    }

    fun applyStepPoseToJoints(step: MovementStep) {
        val current = _joints.value.toMutableList()
        for (i in 0 until minOf(current.size, step.angles.size)) {
            current[i] = current[i].copy(currentAngle = current[i].clamp(step.angles[i]))
        }
        _joints.value = current
        val allAngles = current.map { it.effectiveAngle }
        commandChannel.tryEmit(allAngles)
    }

    fun saveActiveSequence() {
        viewModelScope.launch {
            repository.saveSequence(_currentRecordingSequence.value)
            updateCommandResult("تم حفظ التسلسل: ${_currentRecordingSequence.value.name}", true)
        }
    }

    fun loadSequenceIntoEditor(sequence: MovementSequence) {
        stopPlayback()
        _currentRecordingSequence.value = sequence
        updateCommandResult("تم تحميل التسلسل: ${sequence.name}", true)
    }

    fun deleteSavedSequence(id: Long) {
        viewModelScope.launch {
            repository.deleteSequence(id)
            updateCommandResult("تم حذف التسلسل", true)
        }
    }

    fun exportSequenceJson(sequence: MovementSequence): String {
        return repository.exportToJson(sequence)
    }

    fun importSequenceFromJson(jsonText: String) {
        viewModelScope.launch {
            val ok = repository.importFromJson(jsonText)
            if (ok) {
                updateCommandResult("تم استيراد التسلسل بنجاح", true)
            } else {
                updateCommandResult("فشل الاستيراد: ملف JSON غير صالح", false)
            }
        }
    }

    // ----------------------------------------------------
    // Sequence Playback Engine
    // ----------------------------------------------------
    fun startPlayback(isHardwarePlayback: Boolean) {
        if (_robotState.value.isEmergencyStopped) return
        val sequence = _currentRecordingSequence.value
        if (sequence.steps.isEmpty()) {
            updateCommandResult("التسلسل فارغ! أضف خطوات أولاً", false)
            return
        }

        if (isHardwarePlayback && _robotState.value.connectionStatus != ConnectionStatus.CONNECTED) {
            updateCommandResult("لا يمكن التشغيل على العتاد لعدم الاتصال بوحدة HC-05", false)
            return
        }

        stopPlayback()
        _isPlaybackPaused.value = false

        playbackJob = viewModelScope.launch {
            _robotState.value = _robotState.value.copy(
                isExecutingSequence = true,
                totalSteps = sequence.steps.size,
                currentStepIndex = 0,
                playbackProgress = 0f,
                lastCommandResult = "بدأ تشغيل التسلسل: ${sequence.name}"
            )

            val steps = sequence.steps
            val mult = _playbackSpeedMultiplier.value.coerceIn(0.25f, 3.0f)

            for (idx in steps.indices) {
                val step = steps[idx]
                _robotState.value = _robotState.value.copy(
                    currentStepIndex = idx + 1,
                    playbackProgress = (idx + 1).toFloat() / steps.size.toFloat(),
                    lastCommandResult = "تشغيل الخطوة ${idx + 1}/${steps.size}: ${step.label}"
                )

                // Update joints & 3D model
                val clampedAngles = _joints.value.mapIndexed { jIdx, j ->
                    val raw = step.angles.getOrElse(jIdx) { j.homeAngle }
                    j.clamp(raw)
                }
                _joints.value = _joints.value.mapIndexed { jIdx, j ->
                    j.copy(currentAngle = clampedAngles[jIdx])
                }

                // If hardware playback requested, send over Bluetooth & verify ACK
                if (isHardwarePlayback && !_robotState.value.isEmergencyStopped) {
                    val effectiveAngles = _joints.value.map { it.effectiveAngle }
                    val ok = dispatchPositionsToHardware(effectiveAngles)
                    if (!ok) {
                        _robotState.value = _robotState.value.copy(
                            isExecutingSequence = false,
                            lastCommandResult = "توقف التشغيل التلقائي بسبب فشل استجابة الأردوينو"
                        )
                        return@launch
                    }
                }

                val adjustedDuration = (step.durationMs / mult).toLong()
                delay(adjustedDuration)

                val adjustedDelay = (step.delayMs / mult).toLong()
                if (adjustedDelay > 0) delay(adjustedDelay)

                while (_isPlaybackPaused.value && !_robotState.value.isEmergencyStopped) {
                    delay(100)
                }

                if (_robotState.value.isEmergencyStopped) break
            }

            _robotState.value = _robotState.value.copy(
                isExecutingSequence = false,
                currentStepIndex = 0,
                playbackProgress = 1.0f,
                lastCommandResult = "اكتمل تشغيل التسلسل بنجاح"
            )
        }
    }

    fun pausePlayback() {
        _isPlaybackPaused.value = true
        _robotState.value = _robotState.value.copy(lastCommandResult = "تم إيقاف التشغيل مؤقتاً")
    }

    fun resumePlayback() {
        _isPlaybackPaused.value = false
        _robotState.value = _robotState.value.copy(lastCommandResult = "تم استئناف التشغيل")
    }

    fun stopPlayback() {
        playbackJob?.cancel()
        playbackJob = null
        _isPlaybackPaused.value = false
        _robotState.value = _robotState.value.copy(
            isExecutingSequence = false,
            playbackProgress = 0f,
            currentStepIndex = 0
        )
    }

    fun setPlaybackMultiplier(multiplier: Float) {
        _playbackSpeedMultiplier.value = multiplier
    }

    // ----------------------------------------------------
    // Calibration Settings
    // ----------------------------------------------------
    fun updateJointConfig(config: JointConfig) {
        val list = _joints.value.toMutableList()
        val index = list.indexOfFirst { it.jointId == config.jointId }
        if (index != -1) {
            val safeCurrent = config.clamp(config.currentAngle)
            val safeHome = config.clamp(config.homeAngle)
            list[index] = config.copy(currentAngle = safeCurrent, homeAngle = safeHome)
            _joints.value = list

            // Sync new limits to Arduino if connected
            if (_robotState.value.connectionStatus == ConnectionStatus.CONNECTED) {
                viewModelScope.launch {
                    val cmd = BluetoothProtocol.buildLimitsCommand(
                        jointIndex0To5 = config.jointId - 1,
                        minAngle = config.minAngle,
                        maxAngle = config.maxAngle
                    )
                    bluetoothClient.sendRawCommand(cmd)
                }
            }
            updateCommandResult("تم حفظ إعدادات المفصل J${config.jointId} (${config.servoType.modelName})", true)
        }
    }

    fun updateCalibration(cal: RobotCalibration) {
        viewModelScope.launch {
            repository.saveCalibration(cal)
            updateCommandResult("تم تحديث أبعاد الذراع ومعاملات المعايرة", true)
        }
    }

    fun getFirmwareCode(): String {
        return ArduinoUnoFirmwareTemplate.getArduinoSourceCode(
            joints = _joints.value,
            hc05RxPin = 2,
            hc05TxPin = 4,
            baudRate = 9600
        )
    }

    override fun onCleared() {
        super.onCleared()
        bluetoothClient.release()
    }
}
