package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ConnectionStatus
import com.example.data.model.JointConfig
import com.example.data.model.OperatingMode
import com.example.data.model.ServoType
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceHighlight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.StatusConnected
import com.example.ui.theme.StatusDisconnected
import com.example.ui.theme.TechCyan
import com.example.viewmodel.RobotViewModel

@Composable
fun DashboardScreen(
    viewModel: RobotViewModel,
    onNavigateToControl: () -> Unit,
    onNavigateToSimulation: () -> Unit,
    onNavigateToRecording: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val joints by viewModel.joints.collectAsState()
    val robotState by viewModel.robotState.collectAsState()
    val savedSequences by viewModel.savedSequences.collectAsState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_hero_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = Brush.linearGradient(listOf(GoldPrimary.copy(alpha = 0.5f), DarkBorder))
                )
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(160.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.robot_arm_icon_1793304506222),
                        contentDescription = "مخطط الذراع الهندسي",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        alpha = 0.45f
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, DarkSurface.copy(alpha = 0.85f), DarkSurface)
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.Bottom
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
                                text = "مشروع هندسة الميكاترونكس • Arduino Uno + HC-05",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TechCyan
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "ذراع روبوتي سداسي المحاور (6-DOF ARM)",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Text(
                            text = "تحكم لاسلكي عبر البلوتوث HC-05 لـ 3×MG996R و 3×SG90 مع محاكاة 3D",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Live 6 Joint Positions Carousel
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الوضعيات الحالية للمفاصل (6 Joints)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "6 محركات فعالة",
                        fontSize = 11.sp,
                        color = GoldPrimary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(joints) { joint ->
                        JointMiniDialCard(joint = joint)
                    }
                }
            }
        }

        // Bluetooth HC-05 Telemetry Card
        item {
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
                        Text(
                            text = "حالة الاتصال والعتاد (Bluetooth HC-05)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.White
                        )

                        if (robotState.selectedDeviceAddress.isNotBlank()) {
                            Text(
                                text = robotState.selectedDeviceAddress,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = TechCyan
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            val isConn = robotState.connectionStatus == ConnectionStatus.CONNECTED
                            val isConnecting = robotState.connectionStatus == ConnectionStatus.CONNECTING
                            Icon(
                                imageVector = when {
                                    isConn -> Icons.Default.BluetoothConnected
                                    isConnecting -> Icons.Default.Bluetooth
                                    else -> Icons.Default.BluetoothDisabled
                                },
                                contentDescription = null,
                                tint = if (isConn) StatusConnected else StatusDisconnected,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = if (isConn) "متصل بـ ${robotState.selectedDeviceName}" else robotState.connectionStatus.labelAr,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isConn) StatusConnected else StatusDisconnected
                                )
                                Text(
                                    text = if (isConn) "قناة SPP نشطة مع Arduino Uno" else "العمل مستمر في وضع المحاكاة 3D",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (robotState.connectionStatus != ConnectionStatus.CONNECTED) {
                            OutlinedButton(
                                onClick = {
                                    if (robotState.selectedDeviceAddress.isNotBlank() && robotState.hasBluetoothPermission) {
                                        viewModel.connectToSelectedDevice()
                                    } else {
                                        onNavigateToSettings()
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                border = ButtonDefaults.outlinedButtonBorder.copy(brush = Brush.linearGradient(listOf(TechCyan, TechCyan))),
                                modifier = Modifier.testTag("dashboard_connect_btn")
                            ) {
                                Text(
                                    text = if (robotState.selectedDeviceAddress.isNotBlank()) "اتصال بـ HC-05" else "اختيار HC-05",
                                    fontSize = 11.sp,
                                    color = TechCyan
                                )
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { viewModel.pingAndSyncArduino() },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("dashboard_sync_btn")
                                ) {
                                    Text("مزامنة", fontSize = 11.sp, color = TechCyan)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.disconnectBluetooth() },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("dashboard_disconnect_btn")
                                ) {
                                    Text("فصل", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkSurfaceHighlight, RoundedCornerShape(8.dp))
                            .border(1.dp, DarkBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (robotState.lastCommandSuccess) Icons.Default.CheckCircle else Icons.Default.Info,
                                contentDescription = null,
                                tint = if (robotState.lastCommandSuccess) GoldPrimary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = robotState.lastCommandResult,
                                fontSize = 11.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Quick Navigation Tiles
        item {
            Text(
                text = "الوصول السريع لوحدات التحكم (Control Modules)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickNavCard(
                    title = "المحاكاة 3D",
                    subtitle = "عرض تفاعلي سداسي المحاور",
                    icon = Icons.Default.ViewInAr,
                    accentColor = TechCyan,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToSimulation
                )

                QuickNavCard(
                    title = "التحكم اليدوي",
                    subtitle = "مزلاجات المفاصل الستة",
                    icon = Icons.Default.Tune,
                    accentColor = GoldPrimary,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToControl
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickNavCard(
                    title = "تسجيل الحركات",
                    subtitle = "${savedSequences.size} تسلسلات محفوظة",
                    icon = Icons.Default.PlayArrow,
                    accentColor = Color(0xFF00E676),
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToRecording
                )

                QuickNavCard(
                    title = "الإعدادات والمعايرة",
                    subtitle = "HC-05 وكود Arduino Uno",
                    icon = Icons.Default.Refresh,
                    accentColor = Color(0xFFFF9100),
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToSettings
                )
            }
        }

        // Global Quick Actions (Home All, Apply All)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { viewModel.homeAllJoints() },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceHighlight),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_home_all_btn")
                ) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null, tint = TechCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("وضع الصفر (Home All)", fontSize = 12.sp, color = TechCyan)
                }

                Button(
                    onClick = { viewModel.applyAllPositions() },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_apply_all_btn")
                ) {
                    Text("تطبيق الزوايا على العتاد", fontSize = 12.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun JointMiniDialCard(joint: JointConfig) {
    val accent = if (joint.servoType == ServoType.MG996R) GoldPrimary else TechCyan
    Card(
        modifier = Modifier
            .width(114.dp)
            .testTag("mini_joint_card_${joint.jointId}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(DarkBorder, DarkBorder)))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .background(accent.copy(alpha = 0.15f), CircleShape)
                        .border(1.dp, accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("J${joint.jointId}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accent)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = joint.servoType.modelName,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = joint.nameAr,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${joint.currentAngle}°",
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = GoldPrimary
            )
            Text(
                text = "${joint.minAngle}° - ${joint.maxAngle}° • D${joint.arduinoPin}",
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun QuickNavCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .testTag("quick_nav_${title}"),
        shape = RoundedCornerShape(14.dp),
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
                    .background(accentColor.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                    .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color.White
                )
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
