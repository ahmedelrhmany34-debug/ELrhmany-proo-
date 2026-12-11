package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MovementStep
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceHighlight
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.TechCyan
import com.example.viewmodel.RobotViewModel

@Composable
fun RecordingScreen(
    viewModel: RobotViewModel,
    modifier: Modifier = Modifier
) {
    val joints by viewModel.joints.collectAsState()
    val robotState by viewModel.robotState.collectAsState()
    val activeSequence by viewModel.currentRecordingSequence.collectAsState()
    val savedSequences by viewModel.savedSequences.collectAsState()
    val isPaused by viewModel.isPlaybackPaused.collectAsState()
    val speedMult by viewModel.playbackSpeedMultiplier.collectAsState()

    val clipboardManager = LocalClipboardManager.current

    var showLoadDialog by remember { mutableStateOf(false) }
    var showNewSeqDialog by remember { mutableStateOf(false) }
    var showHardwareConfirmDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var editingStepPair by remember { mutableStateOf<Pair<Int, MovementStep>?>(null) }
    var exportJsonText by remember { mutableStateOf("") }
    var importJsonText by remember { mutableStateOf("") }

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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تسلسل الحركة الحالي (6-DOF):",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = activeSequence.name,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary
                            )
                        }

                        Row {
                            IconButton(
                                onClick = { showNewSeqDialog = true },
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(DarkSurfaceHighlight, CircleShape)
                                    .testTag("seq_new_btn")
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = "تسلسل جديد", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = { showLoadDialog = true },
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(DarkSurfaceHighlight, CircleShape)
                                    .testTag("seq_load_btn")
                            ) {
                                Icon(imageVector = Icons.Default.FolderOpen, contentDescription = "فتح تسلسل", tint = TechCyan, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = { viewModel.saveActiveSequence() },
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(DarkSurfaceHighlight, CircleShape)
                                    .testTag("seq_save_btn")
                            ) {
                                Icon(imageVector = Icons.Default.Save, contentDescription = "حفظ", tint = GoldPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = { viewModel.captureCurrentPoseAsStep(1000L, 500L) },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("capture_pose_button")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "تسجيل الوضعية الحالية (${joints.joinToString(",") { it.currentAngle.toString() }})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                exportJsonText = viewModel.exportSequenceJson(activeSequence)
                                showExportDialog = true
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.Upload, contentDescription = null, tint = TechCyan, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تصدير JSON", fontSize = 11.sp, color = TechCyan)
                        }

                        OutlinedButton(
                            onClick = {
                                importJsonText = ""
                                showImportDialog = true
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.Download, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("استيراد JSON", fontSize = 11.sp, color = GoldPrimary)
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(14.dp),
                border = CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(DarkBorder, DarkBorder))),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "محرك التشغيل التلقائي (Playback Engine)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    if (robotState.isExecutingSequence) {
                        LinearProgressIndicator(
                            progress = { robotState.playbackProgress },
                            color = GoldPrimary,
                            trackColor = DarkSurfaceHighlight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "الخطوة: ${robotState.currentStepIndex} من ${robotState.totalSteps}",
                                fontSize = 11.sp,
                                color = TechCyan
                            )
                            Text(
                                text = "${(robotState.playbackProgress * 100).toInt()}%",
                                fontSize = 11.sp,
                                color = GoldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!robotState.isExecutingSequence) {
                            Button(
                                onClick = { viewModel.startPlayback(false) },
                                colors = ButtonDefaults.buttonColors(containerColor = TechCyan),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("playback_sim_btn")
                            ) {
                                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تشغيل محاكاة", fontSize = 11.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { showHardwareConfirmDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("playback_hw_btn")
                            ) {
                                Icon(imageVector = Icons.Default.PlayCircle, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تشغيل على العتاد", fontSize = 11.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (isPaused) viewModel.resumePlayback() else viewModel.pausePlayback()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceHighlight),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("playback_pause_btn")
                            ) {
                                Icon(
                                    imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = null,
                                    tint = TechCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isPaused) "استئناف" else "إيقاف مؤقت", fontSize = 11.sp, color = TechCyan)
                            }

                            Button(
                                onClick = { viewModel.stopPlayback() },
                                colors = ButtonDefaults.buttonColors(containerColor = EmergencyRed),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("playback_stop_btn")
                            ) {
                                Icon(imageVector = Icons.Default.Stop, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إيقاف تام", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "مضاعف سرعة التشغيل:",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { mult ->
                                val active = speedMult == mult
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (active) GoldPrimary else DarkSurfaceHighlight)
                                        .clickable { viewModel.setPlaybackMultiplier(mult) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "${mult}x",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.Black else Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "قائمة خطوات الحركة (${activeSequence.steps.size} خطوة)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                if (activeSequence.steps.isNotEmpty()) {
                    Text(
                        text = "اضغط على الخطوة لتطبيق وضعيتها",
                        fontSize = 10.sp,
                        color = TechCyan
                    )
                }
            }
        }

        if (activeSequence.steps.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "لا توجد خطوات مسجلة بعد في هذا التسلسل",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "حرك المفاصل الستة ثم اضغط 'تسجيل الوضعية الحالية'",
                            fontSize = 11.sp,
                            color = TechCyan
                        )
                    }
                }
            }
        }

        itemsIndexed(activeSequence.steps) { index, step ->
            val isCurrent = robotState.isExecutingSequence && robotState.currentStepIndex == index + 1
            StepTimelineItem(
                step = step,
                isCurrent = isCurrent,
                onApply = { viewModel.applyStepPoseToJoints(step) },
                onEdit = { editingStepPair = index to step },
                onDuplicate = { viewModel.duplicateStep(index) },
                onDelete = { viewModel.deleteStep(index) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showNewSeqDialog) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewSeqDialog = false },
            title = { Text("إنشاء تسلسل جديد", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("اسم تسلسل الحركة (مثال: نقل وتدوير المكعب)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createNewSequence(newName)
                        showNewSeqDialog = false
                    }
                ) {
                    Text("إنشاء", color = GoldPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewSeqDialog = false }) { Text("إلغاء") }
            }
        )
    }

    editingStepPair?.let { (idx, step) ->
        var labelText by remember { mutableStateOf(step.label) }
        var durationText by remember { mutableStateOf(step.durationMs.toString()) }
        var delayText by remember { mutableStateOf(step.delayMs.toString()) }

        AlertDialog(
            onDismissRequest = { editingStepPair = null },
            title = { Text("تعديل الخطوة رقم ${step.stepIndex}", fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = labelText,
                        onValueChange = { labelText = it },
                        label = { Text("وصف الخطوة") }
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { c -> c.isDigit() } },
                        label = { Text("مدة الحركة (ms)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = delayText,
                        onValueChange = { delayText = it.filter { c -> c.isDigit() } },
                        label = { Text("زمن الانتظار قبل الخطوة التالية (ms)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateStep(
                            idx,
                            step.copy(
                                label = labelText,
                                durationMs = durationText.toLongOrNull()?.coerceAtLeast(100L) ?: step.durationMs,
                                delayMs = delayText.toLongOrNull()?.coerceAtLeast(0L) ?: step.delayMs
                            )
                        )
                        editingStepPair = null
                    }
                ) {
                    Text("حفظ", color = GoldPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingStepPair = null }) { Text("إلغاء") }
            }
        )
    }

    if (showLoadDialog) {
        AlertDialog(
            onDismissRequest = { showLoadDialog = false },
            title = { Text("اختر تسلسلاً محفوظاً", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(savedSequences) { _, seq ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.loadSequenceIntoEditor(seq)
                                    showLoadDialog = false
                                },
                            colors = CardDefaults.cardColors(containerColor = DarkSurfaceHighlight)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(seq.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                                    Text("${seq.steps.size} خطوة", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { viewModel.deleteSavedSequence(seq.id) }) {
                                    Icon(imageVector = Icons.Default.Delete, contentDescription = "حذف", tint = EmergencyRed, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLoadDialog = false }) { Text("إغلاق", color = GoldPrimary) }
            }
        )
    }

    if (showHardwareConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showHardwareConfirmDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تأكيد التشغيل على العتاد الفعلي", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    Text(
                        text = "أنت على وشك تشغيل التسلسل على محركات (3×MG996R و 3×SG90) عبر Arduino Uno وبلوتوث HC-05.",
                        fontSize = 12.sp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "• تأكد من خلو محيط حركة الذراع من العوائق.\n• تأكد من تشغيل مصدر التغذية الخارجي (5V / 2×18650) والأرضي المشترك.\n• زر الطوارئ E-STOP متاح أعلى الشاشة لإيقاف المحركات فوراً.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showHardwareConfirmDialog = false
                        viewModel.startPlayback(true)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary)
                ) {
                    Text("تأكيد والبدء", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showHardwareConfirmDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("تصدير التسلسل كـ JSON", fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = "يمكنك نسخ كود JSON لمشاركته أو حفظه احتياطياً:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .background(DarkSurfaceHighlight, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = exportJsonText,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = TechCyan
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(exportJsonText))
                        showExportDialog = false
                    }
                ) {
                    Text("نسخ إلى الحافظة", color = GoldPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text("إغلاق") }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("استيراد تسلسل من JSON", fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = "الصق محتوى ملف JSON هنا لاستيراد التسلسل:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = importJsonText,
                        onValueChange = { importJsonText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.importSequenceFromJson(importJsonText)
                        showImportDialog = false
                    }
                ) {
                    Text("استيراد", color = GoldPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun StepTimelineItem(
    step: MovementStep,
    isCurrent: Boolean,
    onApply: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("step_item_${step.stepIndex}")
            .clickable { onApply() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrent) GoldPrimary.copy(alpha = 0.15f) else DarkSurface
        ),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = if (isCurrent) Brush.linearGradient(listOf(GoldPrimary, GoldPrimary))
            else Brush.linearGradient(listOf(DarkBorder, DarkBorder))
        )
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
                        .size(30.dp)
                        .background(
                            if (isCurrent) GoldPrimary else TechCyan.copy(alpha = 0.2f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${step.stepIndex}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isCurrent) Color.Black else TechCyan
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Text(
                        text = step.label.ifBlank { "خطوة ${step.stepIndex}" },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isCurrent) GoldPrimary else Color.White
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "الزوايا: [${step.angles.joinToString(", ")}°]",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "المدة: ${step.durationMs}ms • التأخير: ${step.delayMs}ms",
                        fontSize = 10.sp,
                        color = TechCyan
                    )
                }
            }

            Row {
                IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                    Icon(imageVector = Icons.Default.Edit, contentDescription = "تعديل", tint = TechCyan, modifier = Modifier.size(14.dp))
                }
                IconButton(onClick = onDuplicate, modifier = Modifier.size(28.dp)) {
                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "تكرار", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = "حذف", tint = EmergencyRed, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}
