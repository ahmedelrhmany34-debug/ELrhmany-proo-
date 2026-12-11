package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.OperatingMode
import com.example.ui.components.JointSliderControl
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceHighlight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.TechCyan
import com.example.viewmodel.RobotViewModel

@Composable
fun ControlScreen(
    viewModel: RobotViewModel,
    modifier: Modifier = Modifier
) {
    val joints by viewModel.joints.collectAsState()
    val robotState by viewModel.robotState.collectAsState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(12.dp),
                border = CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(DarkBorder, DarkBorder))),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Speed, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "سرعة الحركة التدريجية (Gradual Speed):",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Text(
                            text = "${robotState.speedPercentage}%",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = GoldPrimary
                        )
                    }

                    Slider(
                        value = robotState.speedPercentage.toFloat(),
                        onValueChange = { viewModel.setSpeedPercentage(it.toInt()) },
                        valueRange = 10f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = GoldPrimary,
                            activeTrackColor = GoldPrimary,
                            inactiveTrackColor = DarkBorder
                        ),
                        modifier = Modifier.testTag("speed_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "حركة تدريجية تحمي محركات MG996R و SG90",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "معدل HC-05: ${robotState.commandThrottleMs}ms",
                            fontSize = 10.sp,
                            color = TechCyan
                        )
                    }
                }
            }
        }

        // Preset Poses Bar (6-DOF)
        item {
            Column {
                Text(
                    text = "أوضاع جاهزة سريعة (6-DOF Presets)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        PresetPoseButton("وضع الصفر (Home)") {
                            viewModel.homeAllJoints()
                        }
                    }
                    item {
                        PresetPoseButton("الامتداد الأفقي (Reach)") {
                            setJoints(viewModel, listOf(90, 60, 120, 90, 90, 50))
                        }
                    }
                    item {
                        PresetPoseButton("تدوير المعصم (Twist)") {
                            setJoints(viewModel, listOf(90, 85, 100, 75, 160, 30))
                        }
                    }
                    item {
                        PresetPoseButton("وضع التخزين (Park)") {
                            setJoints(viewModel, listOf(90, 150, 150, 30, 90, 10))
                        }
                    }
                    item {
                        PresetPoseButton("التقاط عمودي (Pick)") {
                            setJoints(viewModel, listOf(90, 110, 110, 70, 90, 80))
                        }
                    }
                }
            }
        }

        // Global Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { viewModel.homeAllJoints() },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceHighlight),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).testTag("control_home_all_btn")
                ) {
                    Icon(imageVector = Icons.Default.Home, contentDescription = null, tint = TechCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إعادة للمركز (Home)", fontSize = 12.sp, color = TechCyan)
                }

                Button(
                    onClick = { viewModel.applyAllPositions() },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).testTag("control_apply_all_btn")
                ) {
                    Icon(imageVector = Icons.Default.FlashOn, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (robotState.operatingMode == OperatingMode.HARDWARE) "إرسال للأردوينو" else "تطبيق في المحاكاة",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
            }
        }

        // 6 Individual Joint Slider Controls
        items(joints) { joint ->
            JointSliderControl(
                joint = joint,
                onAngleChange = { newAngle ->
                    viewModel.updateJointAngle(joint.jointId, newAngle)
                },
                onResetHome = {
                    viewModel.resetJointToHome(joint.jointId)
                }
            )
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun setJoints(viewModel: RobotViewModel, angles: List<Int>) {
    angles.forEachIndexed { index, angle ->
        viewModel.updateJointAngle(index + 1, angle)
    }
}

@Composable
private fun PresetPoseButton(
    title: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(DarkSurfaceHighlight)
            .border(1.dp, DarkBorder, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("preset_${title}"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            color = Color.White,
            fontWeight = FontWeight.Medium
        )
    }
}
