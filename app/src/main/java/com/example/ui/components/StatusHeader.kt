package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ConnectionStatus
import com.example.data.model.OperatingMode
import com.example.data.model.RobotState
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceHighlight
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.StatusConnected
import com.example.ui.theme.StatusDisconnected
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TechCyan

@Composable
fun StatusHeader(
    robotState: RobotState,
    onToggleMode: (OperatingMode) -> Unit,
    onEmergencyStop: () -> Unit,
    onClearEmergencyStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showModeDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(DarkSurface)
            .border(1.dp, DarkBorder)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // App Title & 6-DOF Tag
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "ARM CONTROL PRO",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = GoldPrimary,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .background(TechCyan.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                            .border(1.dp, TechCyan.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "6-DOF",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TechCyan
                        )
                    }
                }
                Text(
                    text = "Arduino Uno • HC-05 • 3×MG996R + 3×SG90",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Emergency Stop Button
            if (robotState.isEmergencyStopped) {
                FilledTonalButton(
                    onClick = onClearEmergencyStop,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = GoldPrimary,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("resume_estop_button")
                ) {
                    Text("إلغاء الطوارئ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(EmergencyRed, Color(0xFFB71C1C))
                            )
                        )
                        .clickable { onEmergencyStop() }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("emergency_stop_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "طوارئ",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "إيقاف طوارئ E-STOP",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Status Row (Mode Pill, Bluetooth Connection Pill, Pending/Latency)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(DarkSurfaceHighlight)
                    .border(
                        1.dp,
                        if (robotState.operatingMode == OperatingMode.HARDWARE) GoldPrimary else TechCyan,
                        RoundedCornerShape(20.dp)
                    )
                    .clickable { showModeDialog = true }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("mode_toggle_pill")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                if (robotState.operatingMode == OperatingMode.HARDWARE) GoldPrimary else TechCyan,
                                CircleShape
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${robotState.operatingMode.labelAr} ▾",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            // Bluetooth Connection Indicator
            Row(verticalAlignment = Alignment.CenterVertically) {
                val (connColor, connIcon) = when (robotState.connectionStatus) {
                    ConnectionStatus.CONNECTED -> StatusConnected to Icons.Default.BluetoothConnected
                    ConnectionStatus.CONNECTING -> StatusWarning to Icons.Default.Bluetooth
                    ConnectionStatus.DISCONNECTED -> StatusDisconnected to Icons.Default.BluetoothDisabled
                    ConnectionStatus.ERROR -> EmergencyRed to Icons.Default.Warning
                }

                Icon(
                    imageVector = connIcon,
                    contentDescription = null,
                    tint = connColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (robotState.connectionStatus == ConnectionStatus.CONNECTED) {
                        "متصل: ${robotState.selectedDeviceName}"
                    } else {
                        robotState.connectionStatus.labelAr
                    },
                    fontSize = 11.sp,
                    color = connColor,
                    fontWeight = FontWeight.Medium
                )

                if (robotState.isCommandPending) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "• جاري التنفيذ",
                        fontSize = 10.sp,
                        color = StatusWarning
                    )
                } else if (robotState.connectionStatus == ConnectionStatus.CONNECTED && robotState.latencyMs != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "(${robotState.latencyMs}ms)",
                        fontSize = 10.sp,
                        color = TechCyan
                    )
                }
            }
        }

        // Emergency Alert Bar if triggered
        AnimatedVisibility(visible = robotState.isEmergencyStopped) {
            Card(
                colors = CardDefaults.cardColors(containerColor = EmergencyRed.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.PowerSettingsNew,
                        contentDescription = null,
                        tint = EmergencyRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "تم تفعيل إيقاف الطوارئ! تم فصل إشارات السيرفو وإيقاف كافة الحركات لحماية الذراع.",
                        fontSize = 11.sp,
                        color = Color.White
                    )
                }
            }
        }
    }

    if (showModeDialog) {
        AlertDialog(
            onDismissRequest = { showModeDialog = false },
            title = {
                Text(
                    text = "اختيار وضع التشغيل (Operating Mode)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column {
                    Text(
                        text = "حدد الوضع المطلوب للتحكم بالذراع الروبوتي:",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onToggleMode(OperatingMode.SIMULATION)
                                showModeDialog = false
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (robotState.operatingMode == OperatingMode.SIMULATION)
                                TechCyan.copy(alpha = 0.15f) else DarkSurfaceHighlight
                        ),
                        border = if (robotState.operatingMode == OperatingMode.SIMULATION)
                            ButtonDefaults.outlinedButtonBorder.copy(brush = Brush.linearGradient(listOf(TechCyan, TechCyan)))
                        else null
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "1. وضع المحاكاة ثلاثية الأبعاد (Simulation)",
                                fontWeight = FontWeight.Bold,
                                color = TechCyan,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "تجربة الذراع سداسي المحاور وحفظ التسلسلات بدون الحاجة لاتصال بلوتوث.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onToggleMode(OperatingMode.HARDWARE)
                                showModeDialog = false
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (robotState.operatingMode == OperatingMode.HARDWARE)
                                GoldPrimary.copy(alpha = 0.15f) else DarkSurfaceHighlight
                        ),
                        border = if (robotState.operatingMode == OperatingMode.HARDWARE)
                            ButtonDefaults.outlinedButtonBorder.copy(brush = Brush.linearGradient(listOf(GoldPrimary, GoldPrimary)))
                        else null
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "2. وضع العتاد الفعلي (Bluetooth HC-05)",
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "إرسال الأوامر مباشرة إلى لوحة Arduino Uno عبر البلوتوث HC-05 مع انتظار التأكيد.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showModeDialog = false }) {
                    Text("إغلاق", color = GoldPrimary)
                }
            }
        )
    }
}
