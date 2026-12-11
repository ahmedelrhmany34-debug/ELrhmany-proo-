package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BluetoothDeviceInfo
import com.example.data.model.ConnectionStatus
import com.example.data.model.JointConfig
import com.example.data.model.ServoType
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceHighlight
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.StatusConnected
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TechCyan
import com.example.viewmodel.RobotViewModel

@Composable
fun SettingsScreen(
    viewModel: RobotViewModel,
    modifier: Modifier = Modifier
) {
    val joints by viewModel.joints.collectAsState()
    val robotState by viewModel.robotState.collectAsState()
    val clipboardManager = LocalClipboardManager.current

    var showFirmwareDialog by remember { mutableStateOf(false) }
    var showSafetyGuideDialog by remember { mutableStateOf(false) }
    var editingJoint by remember { mutableStateOf<JointConfig?>(null) }

    val bluetoothPermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshBluetoothState()
    }

    LaunchedEffect(Unit) {
        viewModel.refreshBluetoothState()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))

            // Bluetooth HC-05 Connection & Device Picker Card
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(14.dp),
                border = CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(DarkBorder, DarkBorder))),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (robotState.connectionStatus == ConnectionStatus.CONNECTED) {
                                    Icons.Default.BluetoothConnected
                                } else {
                                    Icons.Default.Bluetooth
                                },
                                contentDescription = null,
                                tint = TechCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "اتصال البلوتوث وحدة HC-05 (Bluetooth SPP)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        IconButton(
                            onClick = { viewModel.refreshBluetoothState() },
                            modifier = Modifier
                                .size(30.dp)
                                .background(DarkSurfaceHighlight, CircleShape)
                                .testTag("bt_refresh_btn")
                        ) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = "تحديث", tint = TechCyan, modifier = Modifier.size(15.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (!robotState.bluetoothAvailable) {
                        Text(
                            text = "تنبيه: هذا الجهاز لا يحتوي على محول بلوتوث. يمكنك الاستمرار في وضع المحاكاة ثلاثية الأبعاد.",
                            fontSize = 11.sp,
                            color = StatusWarning
                        )
                    } else if (!robotState.hasBluetoothPermission) {
                        Text(
                            text = "يلزم منح صلاحية البلوتوث لاكتشاف وحدة HC-05 والاتصال بالأردوينو.",
                            fontSize = 11.sp,
                            color = StatusWarning
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { permissionLauncher.launch(bluetoothPermissions) },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("request_bt_permission_btn")
                        ) {
                            Text("منح صلاحية البلوتوث (HC-05)", fontSize = 12.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        if (!robotState.bluetoothEnabled) {
                            Text(
                                text = "البلوتوث مغلق حالياً على الهاتف. يرجى تفعيله من إعدادات النظام ثم الضغط على تحديث.",
                                fontSize = 11.sp,
                                color = EmergencyRed
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        // Paired Devices List
                        Text(
                            text = "الأجهزة المقترنة (اختر HC-05 للاتصال):",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        if (robotState.pairedDevices.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(DarkSurfaceHighlight, RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "لا توجد أجهزة مقترنة. قم بإقران وحدة HC-05 من إعدادات بلوتوث الهاتف (الرمز السري غالباً 1234 أو 0000) أو اضغط بحث.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                robotState.pairedDevices.forEach { device ->
                                    BluetoothDeviceRow(
                                        device = device,
                                        isSelected = device.address == robotState.selectedDeviceAddress,
                                        isConnected = robotState.connectionStatus == ConnectionStatus.CONNECTED &&
                                            device.address == robotState.selectedDeviceAddress,
                                        onClick = { viewModel.selectBluetoothDevice(device) }
                                    )
                                }
                            }
                        }

                        // Discovered Nearby Devices during scan
                        if (robotState.discoveredDevices.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "الأجهزة المكتشفة أثناء البحث:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TechCyan
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                robotState.discoveredDevices.forEach { device ->
                                    BluetoothDeviceRow(
                                        device = device,
                                        isSelected = device.address == robotState.selectedDeviceAddress,
                                        isConnected = false,
                                        onClick = { viewModel.connectToDevice(device) }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Connect / Disconnect / Scan Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (robotState.connectionStatus != ConnectionStatus.CONNECTED) {
                                Button(
                                    onClick = { viewModel.connectToSelectedDevice() },
                                    colors = ButtonDefaults.buttonColors(containerColor = TechCyan),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bt_connect_btn")
                                ) {
                                    Text(
                                        text = if (robotState.connectionStatus == ConnectionStatus.CONNECTING) {
                                            "جارِ الاتصال..."
                                        } else {
                                            "اتصال بـ ${robotState.selectedDeviceName}"
                                        },
                                        fontSize = 11.sp,
                                        color = Color.Black,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                Button(
                                    onClick = { viewModel.pingAndSyncArduino() },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bt_sync_btn")
                                ) {
                                    Text("مزامنة (PING)", fontSize = 11.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = { viewModel.disconnectBluetooth() },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bt_disconnect_btn")
                                ) {
                                    Text("فصل الاتصال", fontSize = 11.sp, color = EmergencyRed)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = {
                                if (robotState.isScanning) {
                                    viewModel.stopBluetoothScan()
                                } else {
                                    viewModel.startBluetoothScan()
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bt_scan_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.BluetoothSearching,
                                contentDescription = null,
                                tint = TechCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (robotState.isScanning) "جارِ البحث... (اضغط للإيقاف)" else "بحث عن وحدات HC-05 قريبة",
                                fontSize = 11.sp,
                                color = TechCyan
                            )
                        }
                    }

                    if (robotState.latencyMs != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "زمن استجابة البلوتوث (Latency): ${robotState.latencyMs} ms",
                            fontSize = 11.sp,
                            color = StatusConnected
                        )
                    }
                }
            }
        }

        // Arduino Uno Firmware & Safety Wiring Guide Tiles
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showFirmwareDialog = true }
                        .testTag("open_firmware_dialog_btn"),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(DarkBorder, DarkBorder)))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(GoldPrimary.copy(alpha = 0.15f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.Code, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("كود Arduino Uno", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("Servo.h + HC-05", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showSafetyGuideDialog = true }
                        .testTag("open_safety_guide_btn"),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(DarkBorder, DarkBorder)))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(TechCyan.copy(alpha = 0.15f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.ElectricBolt, contentDescription = null, tint = TechCyan, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("توصيلات الهاردوير", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("مقسم الجهد والقدرة", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Joint Hardware Calibration Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "معايرة المفاصل الستة والمنافذ (6-DOF Calibration)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "اضغط للتعديل",
                    fontSize = 11.sp,
                    color = GoldPrimary
                )
            }
        }

        // Calibration Cards for all 6 Joints
        joints.forEach { joint ->
            val accent = if (joint.servoType == ServoType.MG996R) GoldPrimary else TechCyan
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editingJoint = joint }
                        .testTag("calibrate_joint_${joint.jointId}"),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(12.dp),
                    border = CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(DarkBorder, DarkBorder)))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(accent.copy(alpha = 0.15f), CircleShape)
                                    .border(1.dp, accent, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("J${joint.jointId}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accent)
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column {
                                Text(
                                    text = "${joint.nameAr} • ${joint.servoType.modelName}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = "Arduino Pin D${joint.arduinoPin} • الحدود: [${joint.minAngle}° إلى ${joint.maxAngle}°]",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "زاوية الصفر: ${joint.homeAngle}° • الاتجاه: ${if (joint.isInverted) "معكوس" else "عادي"}",
                                    fontSize = 10.sp,
                                    color = TechCyan
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "تعديل",
                            tint = GoldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    editingJoint?.let { joint ->
        JointEditDialog(
            joint = joint,
            onSave = { updated ->
                viewModel.updateJointConfig(updated)
                editingJoint = null
            },
            onDismiss = { editingJoint = null }
        )
    }

    if (showFirmwareDialog) {
        val firmwareSource = remember(joints) { viewModel.getFirmwareCode() }
        AlertDialog(
            onDismissRequest = { showFirmwareDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Code, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("كود Arduino Uno (.ino)", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    Text(
                        text = "كود كامل للوحة Arduino Uno باستخدام Servo.h و SoftwareSerial (HC-05) متوافق مع المفاصل الستة:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .background(DarkSurfaceHighlight, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = firmwareSource,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            color = TechCyan
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(firmwareSource))
                        showFirmwareDialog = false
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("نسخ الكود بالكامل", color = GoldPrimary)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showFirmwareDialog = false }) { Text("إغلاق") }
            }
        )
    }

    if (showSafetyGuideDialog) {
        AlertDialog(
            onDismissRequest = { showSafetyGuideDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Security, contentDescription = null, tint = EmergencyRed, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("دليل توصيل الهاردوير والسلامة", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("1. تغذية المحركات (3×MG996R + 3×SG90):", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = GoldPrimary)
                    Text(
                        text = "لا تغذّ السيرفوهات أبداً من رجل 5V في Arduino Uno! استخدم مزود طاقة 5V خارجي مستقل (من بطاريتي 18650 عبر منظم 5V عالي التيار أو External 5V Power Supply) عبر مفتاح التشغيل On/Off.",
                        fontSize = 11.sp,
                        color = Color.White
                    )

                    Text("2. التأريض المشترك (Common Ground):", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = GoldPrimary)
                    Text(
                        text = "يجب ربط السالب (GND) لمصدر 5V الخارجي مع GND في لوحة Arduino Uno و HC-05 و Sensor Shield V5 معاً، وإلا سترتعش المحركات.",
                        fontSize = 11.sp,
                        color = Color.White
                    )

                    Text("3. مقسم الجهد لوحدة HC-05 (1KΩ + 2KΩ):", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = GoldPrimary)
                    Text(
                        text = "أرجل HC-05 تعمل بجهد منطقي 3.3V:\n• HC-05 TX -> مباشرة إلى Arduino D2 (RX)\n• Arduino D4 (TX) -> مقاومة 1KΩ -> HC-05 RX\n• HC-05 RX -> مقاومة 2KΩ -> GND",
                        fontSize = 11.sp,
                        color = Color.White
                    )

                    Text("4. توزيع الأرجل الافتراضي (Sensor Shield V5):", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = GoldPrimary)
                    Text(
                        text = "J1 القاعدة (MG996R): D3\nJ2 الكتف (MG996R): D5\nJ3 الكوع (MG996R): D6\nJ4 المعصم (SG90): D9\nJ5 تدوير المعصم (SG90): D10\nJ6 القابض (SG90): D11",
                        fontSize = 11.sp,
                        color = TechCyan
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showSafetyGuideDialog = false }) {
                    Text("فهمت ذلك", color = GoldPrimary)
                }
            }
        )
    }
}

@Composable
private fun BluetoothDeviceRow(
    device: BluetoothDeviceInfo,
    isSelected: Boolean,
    isConnected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = when {
        isConnected -> StatusConnected
        isSelected -> GoldPrimary
        device.isLikelyHc05 -> TechCyan.copy(alpha = 0.6f)
        else -> DarkBorder
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) GoldPrimary.copy(alpha = 0.12f) else DarkSurfaceHighlight)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("bt_device_${device.address}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isConnected) Icons.Default.CheckCircle else Icons.Default.Bluetooth,
                contentDescription = null,
                tint = if (isConnected) StatusConnected else if (device.isLikelyHc05) GoldPrimary else TechCyan,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = device.name,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = device.address,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (device.isLikelyHc05) {
            Box(
                modifier = Modifier
                    .background(GoldPrimary.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text("HC-05", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
            }
        }
    }
}

@Composable
private fun JointEditDialog(
    joint: JointConfig,
    onSave: (JointConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var minAngle by remember { mutableStateOf(joint.minAngle.toString()) }
    var maxAngle by remember { mutableStateOf(joint.maxAngle.toString()) }
    var homeAngle by remember { mutableStateOf(joint.homeAngle.toString()) }
    var arduinoPin by remember { mutableStateOf(joint.arduinoPin.toString()) }
    var isInverted by remember { mutableStateOf(joint.isInverted) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "معايرة ${joint.nameAr} (J${joint.jointId} • ${joint.servoType.modelName})",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "نوع المحرك: ${joint.servoType.modelName} (${joint.servoType.descriptionAr})",
                    fontSize = 11.sp,
                    color = TechCyan
                )

                OutlinedTextField(
                    value = arduinoPin,
                    onValueChange = { arduinoPin = it.filter { c -> c.isDigit() } },
                    label = { Text("منفذ Arduino Uno (Digital Pin)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minAngle,
                        onValueChange = { minAngle = it.filter { c -> c.isDigit() } },
                        label = { Text("أدنى زاوية (Min)") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = maxAngle,
                        onValueChange = { maxAngle = it.filter { c -> c.isDigit() } },
                        label = { Text("أقصى زاوية (Max)") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }

                OutlinedTextField(
                    value = homeAngle,
                    onValueChange = { homeAngle = it.filter { c -> c.isDigit() } },
                    label = { Text("زاوية الصفر (Home Angle)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("عكس اتجاه الحركة (Invert Direction):", fontSize = 11.sp, color = Color.White)
                    Switch(
                        checked = isInverted,
                        onCheckedChange = { isInverted = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = GoldPrimary)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val rawMin = (minAngle.toIntOrNull() ?: joint.minAngle).coerceIn(0, 179)
                    val rawMax = (maxAngle.toIntOrNull() ?: joint.maxAngle).coerceIn(rawMin + 1, 180)
                    val rawHome = (homeAngle.toIntOrNull() ?: joint.homeAngle).coerceIn(rawMin, rawMax)
                    val rawPin = (arduinoPin.toIntOrNull() ?: joint.arduinoPin).coerceIn(2, 19)
                    val updated = joint.copy(
                        minAngle = rawMin,
                        maxAngle = rawMax,
                        homeAngle = rawHome,
                        arduinoPin = rawPin,
                        isInverted = isInverted
                    )
                    onSave(updated)
                }
            ) {
                Text("حفظ المعايرة", color = GoldPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
