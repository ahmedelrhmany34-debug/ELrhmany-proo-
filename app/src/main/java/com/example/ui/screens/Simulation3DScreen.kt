package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.data.model.RobotCalibration
import com.example.ui.components.Robot3DCanvas
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.TechCyan
import com.example.viewmodel.RobotViewModel

@Composable
fun Simulation3DScreen(
    viewModel: RobotViewModel,
    modifier: Modifier = Modifier
) {
    val joints by viewModel.joints.collectAsState()
    val calibration by viewModel.calibration.collectAsState()

    var showGrid by remember { mutableStateOf(true) }
    var showAxes by remember { mutableStateOf(true) }
    var showLabels by remember { mutableStateOf(true) }
    var showJointQuickPanel by remember { mutableStateOf(false) }
    var showLinkDimensionDialog by remember { mutableStateOf(false) }

    var azimuth by remember { mutableFloatStateOf(45f) }
    var elevation by remember { mutableFloatStateOf(25f) }
    var zoom by remember { mutableFloatStateOf(1.0f) }

    Box(modifier = modifier.fillMaxSize()) {
        Robot3DCanvas(
            joints = joints,
            calibration = calibration,
            showAxes = showAxes,
            showGrid = showGrid,
            showLabels = showLabels,
            azimuthDeg = azimuth,
            elevationDeg = elevation,
            zoomFactor = zoom,
            onCameraChange = { az, el, z ->
                azimuth = az
                elevation = el
                zoom = z
            },
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface.copy(alpha = 0.9f)),
                    shape = RoundedCornerShape(10.dp),
                    border = CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(DarkBorder, DarkBorder)))
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CameraViewButton("متساوي القياس", active = (azimuth in 40f..50f && elevation in 20f..30f)) {
                            azimuth = 45f
                            elevation = 25f
                            zoom = 1.0f
                        }
                        CameraViewButton("أمامي", active = (azimuth in 355f..360f || azimuth in 0f..5f)) {
                            azimuth = 0f
                            elevation = 5f
                            zoom = 1.0f
                        }
                        CameraViewButton("جانبي", active = (azimuth in 85f..95f)) {
                            azimuth = 90f
                            elevation = 5f
                            zoom = 1.0f
                        }
                        CameraViewButton("علوي", active = (elevation >= 75f)) {
                            azimuth = 0f
                            elevation = 85f
                            zoom = 1.0f
                        }
                    }
                }

                IconButton(
                    onClick = { showLinkDimensionDialog = true },
                    modifier = Modifier
                        .size(38.dp)
                        .background(DarkSurface.copy(alpha = 0.9f), CircleShape)
                        .border(1.dp, TechCyan.copy(alpha = 0.5f), CircleShape)
                        .testTag("sim_dimensions_btn")
                ) {
                    Icon(imageVector = Icons.Default.Settings, contentDescription = "أبعاد الذراع", tint = TechCyan, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ViewToggleChip("الشبكة", showGrid, Icons.Default.GridOn) { showGrid = !showGrid }
                ViewToggleChip("المحاور", showAxes, Icons.Default.CameraAlt) { showAxes = !showAxes }
                ViewToggleChip("التسميات", showLabels, Icons.Default.Label) { showLabels = !showLabels }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = { zoom = (zoom + 0.2f).coerceAtMost(3.0f) },
                modifier = Modifier
                    .size(38.dp)
                    .background(DarkSurface.copy(alpha = 0.9f), CircleShape)
                    .border(1.dp, DarkBorder, CircleShape)
                    .testTag("sim_zoom_in")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "تقريب", tint = Color.White, modifier = Modifier.size(18.dp))
            }

            IconButton(
                onClick = { zoom = (zoom - 0.2f).coerceAtLeast(0.5f) },
                modifier = Modifier
                    .size(38.dp)
                    .background(DarkSurface.copy(alpha = 0.9f), CircleShape)
                    .border(1.dp, DarkBorder, CircleShape)
                    .testTag("sim_zoom_out")
            ) {
                Icon(imageVector = Icons.Default.Remove, contentDescription = "تبعيد", tint = Color.White, modifier = Modifier.size(18.dp))
            }

            IconButton(
                onClick = {
                    azimuth = 45f
                    elevation = 25f
                    zoom = 1.0f
                },
                modifier = Modifier
                    .size(38.dp)
                    .background(DarkSurface.copy(alpha = 0.9f), CircleShape)
                    .border(1.dp, TechCyan.copy(alpha = 0.5f), CircleShape)
                    .testTag("sim_reset_cam")
            ) {
                Icon(imageVector = Icons.Default.Refresh, contentDescription = "إعادة ضبط الكاميرا", tint = TechCyan, modifier = Modifier.size(18.dp))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .align(Alignment.BottomCenter)
        ) {
            AnimatedVisibility(visible = showJointQuickPanel) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface.copy(alpha = 0.95f)),
                    shape = RoundedCornerShape(16.dp),
                    border = CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(GoldPrimary.copy(alpha = 0.5f), DarkBorder))),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "التحكم المباشر بالمفاصل الستة (Live 6-DOF)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary
                            )
                            Text(
                                text = "إغلاق ✕",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clickable { showJointQuickPanel = false }
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        joints.forEach { joint ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "J${joint.jointId}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TechCyan,
                                    modifier = Modifier.width(26.dp)
                                )
                                Slider(
                                    value = joint.currentAngle.toFloat(),
                                    onValueChange = { newVal ->
                                        viewModel.updateJointAngle(joint.jointId, newVal.toInt())
                                    },
                                    valueRange = joint.minAngle.toFloat()..joint.maxAngle.toFloat(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = GoldPrimary,
                                        activeTrackColor = GoldPrimary,
                                        inactiveTrackColor = DarkBorder
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${joint.currentAngle}°",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.width(36.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface.copy(alpha = 0.85f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(
                        text = "اسحب بإصبع للتدوير • اقرص للتقريب • محاكاة بصرية 6-DOF",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                FloatingActionButton(
                    onClick = { showJointQuickPanel = !showJointQuickPanel },
                    containerColor = GoldPrimary,
                    contentColor = Color.Black,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("toggle_live_sliders_btn")
                ) {
                    Icon(imageVector = Icons.Default.Tune, contentDescription = "لوحة التحكم", modifier = Modifier.size(20.dp))
                }
            }
        }
    }

    if (showLinkDimensionDialog) {
        LinkDimensionsDialog(
            calibration = calibration,
            onSave = { updated ->
                viewModel.updateCalibration(updated)
                showLinkDimensionDialog = false
            },
            onDismiss = { showLinkDimensionDialog = false }
        )
    }
}

@Composable
private fun CameraViewButton(
    title: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) GoldPrimary.copy(alpha = 0.2f) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = title,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            color = if (active) GoldPrimary else Color.White
        )
    }
}

@Composable
private fun ViewToggleChip(
    title: String,
    active: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) TechCyan.copy(alpha = 0.2f) else DarkSurface.copy(alpha = 0.7f))
            .border(
                1.dp,
                if (active) TechCyan else DarkBorder,
                RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) TechCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = title,
                fontSize = 10.sp,
                color = if (active) TechCyan else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LinkDimensionsDialog(
    calibration: RobotCalibration,
    onSave: (RobotCalibration) -> Unit,
    onDismiss: () -> Unit
) {
    var l1 by remember { mutableStateOf(calibration.link1BaseHeightMm.toString()) }
    var l2 by remember { mutableStateOf(calibration.link2ShoulderMm.toString()) }
    var l3 by remember { mutableStateOf(calibration.link3ElbowMm.toString()) }
    var l4 by remember { mutableStateOf(calibration.link4WristMm.toString()) }
    var l5 by remember { mutableStateOf(calibration.link5WristRotMm.toString()) }
    var l6 by remember { mutableStateOf(calibration.link6GripperMm.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "أبعاد الوصلات الميكانيكية (6-DOF Links)", fontSize = 15.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "أدخل الأبعاد الحقيقية لذراعك الميكانيكي بالميليمتر (mm):",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(value = l1, onValueChange = { l1 = it }, label = { Text("L1: ارتفاع القاعدة (mm)") })
                OutlinedTextField(value = l2, onValueChange = { l2 = it }, label = { Text("L2: طول الكتف (mm)") })
                OutlinedTextField(value = l3, onValueChange = { l3 = it }, label = { Text("L3: طول الساعد / الكوع (mm)") })
                OutlinedTextField(value = l4, onValueChange = { l4 = it }, label = { Text("L4: طول مفصل المعصم (mm)") })
                OutlinedTextField(value = l5, onValueChange = { l5 = it }, label = { Text("L5: عنق تدوير المعصم (mm)") })
                OutlinedTextField(value = l6, onValueChange = { l6 = it }, label = { Text("L6: طول القابض (mm)") })
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val updated = calibration.copy(
                        link1BaseHeightMm = l1.toFloatOrNull() ?: calibration.link1BaseHeightMm,
                        link2ShoulderMm = l2.toFloatOrNull() ?: calibration.link2ShoulderMm,
                        link3ElbowMm = l3.toFloatOrNull() ?: calibration.link3ElbowMm,
                        link4WristMm = l4.toFloatOrNull() ?: calibration.link4WristMm,
                        link5WristRotMm = l5.toFloatOrNull() ?: calibration.link5WristRotMm,
                        link6GripperMm = l6.toFloatOrNull() ?: calibration.link6GripperMm
                    )
                    onSave(updated)
                }
            ) {
                Text("حفظ الأبعاد", color = GoldPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
