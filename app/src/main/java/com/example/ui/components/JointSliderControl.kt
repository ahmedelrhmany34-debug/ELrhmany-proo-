package com.example.ui.components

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.JointConfig
import com.example.data.model.ServoType
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceHighlight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.TechCyan

@Composable
fun JointSliderControl(
    joint: JointConfig,
    onAngleChange: (Int) -> Unit,
    onResetHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var textValue by remember(joint.currentAngle) { mutableStateOf(joint.currentAngle.toString()) }
    val servoAccent = if (joint.servoType == ServoType.MG996R) GoldPrimary else TechCyan

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("joint_control_card_${joint.jointId}"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(12.dp),
        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(DarkBorder))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(servoAccent.copy(alpha = 0.15f), CircleShape)
                            .border(1.dp, servoAccent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "J${joint.jointId}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = servoAccent
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = joint.nameAr,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .background(servoAccent.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                    .border(0.8.dp, servoAccent.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = joint.servoType.modelName,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = servoAccent
                                )
                            }
                        }
                        Text(
                            text = "${joint.nameEn} • Pin D${joint.arduinoPin}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(DarkSurfaceHighlight)
                            .clickable { onResetHome() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("reset_home_j${joint.jointId}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "وضع الصفر",
                                tint = TechCyan,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("الصفر ${joint.homeAngle}°", fontSize = 10.sp, color = TechCyan)
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .background(DarkSurfaceHighlight, RoundedCornerShape(8.dp))
                            .border(1.dp, GoldPrimary.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BasicTextField(
                                value = textValue,
                                onValueChange = { input ->
                                    textValue = input.filter { it.isDigit() }.take(3)
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        val parsed = textValue.toIntOrNull()
                                        if (parsed != null) {
                                            val clamped = joint.clamp(parsed)
                                            onAngleChange(clamped)
                                            textValue = clamped.toString()
                                        } else {
                                            textValue = joint.currentAngle.toString()
                                        }
                                        focusManager.clearFocus()
                                    }
                                ),
                                textStyle = TextStyle(
                                    color = GoldPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    textAlign = TextAlign.Center
                                ),
                                modifier = Modifier
                                    .width(36.dp)
                                    .testTag("numeric_input_j${joint.jointId}")
                            )
                            Text("°", color = GoldPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onAngleChange(joint.clamp(joint.currentAngle - 5)) },
                    modifier = Modifier
                        .size(36.dp)
                        .background(DarkSurfaceHighlight, CircleShape)
                        .testTag("step_minus_j${joint.jointId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "إنقاص 5 درجات",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Slider(
                        value = joint.currentAngle.toFloat(),
                        onValueChange = { newVal ->
                            onAngleChange(newVal.toInt())
                        },
                        valueRange = joint.minAngle.toFloat()..joint.maxAngle.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = GoldPrimary,
                            activeTrackColor = GoldPrimary,
                            inactiveTrackColor = DarkBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("slider_j${joint.jointId}")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${joint.minAngle}° أدنى",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (joint.confirmedAngle != null) {
                            Text(
                                text = "مؤكد من الأردوينو: ${joint.confirmedAngle}°",
                                fontSize = 10.sp,
                                color = TechCyan
                            )
                        }
                        Text(
                            text = "${joint.maxAngle}° أقصى",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(
                    onClick = { onAngleChange(joint.clamp(joint.currentAngle + 5)) },
                    modifier = Modifier
                        .size(36.dp)
                        .background(DarkSurfaceHighlight, CircleShape)
                        .testTag("step_plus_j${joint.jointId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "زيادة 5 درجات",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
