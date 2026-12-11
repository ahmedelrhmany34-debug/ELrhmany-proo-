package com.example.ui.components

import android.graphics.Paint
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import com.example.data.model.JointConfig
import com.example.data.model.RobotCalibration
import com.example.ui.theme.DarkBg
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.TechCyan
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Point3D(val x: Float, val y: Float, val z: Float) {
    operator fun plus(other: Point3D) = Point3D(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Point3D) = Point3D(x - other.x, y - other.y, z - other.z)
    operator fun times(scalar: Float) = Point3D(x * scalar, y * scalar, z * scalar)

    fun normalized(): Point3D {
        val len = sqrt(x * x + y * y + z * z)
        return if (len > 0.0001f) Point3D(x / len, y / len, z / len) else Point3D(0f, 1f, 0f)
    }

    fun cross(other: Point3D): Point3D {
        return Point3D(
            x = y * other.z - z * other.y,
            y = z * other.x - x * other.z,
            z = x * other.y - y * other.x
        )
    }
}

@Composable
fun Robot3DCanvas(
    joints: List<JointConfig>,
    calibration: RobotCalibration,
    modifier: Modifier = Modifier,
    showAxes: Boolean = true,
    showGrid: Boolean = true,
    showLabels: Boolean = true,
    azimuthDeg: Float = 45f,
    elevationDeg: Float = 25f,
    zoomFactor: Float = 1.0f,
    onCameraChange: ((azimuth: Float, elevation: Float, zoom: Float) -> Unit)? = null
) {
    var azimuth by remember(azimuthDeg) { mutableFloatStateOf(azimuthDeg) }
    var elevation by remember(elevationDeg) { mutableFloatStateOf(elevationDeg) }
    var zoom by remember(zoomFactor) { mutableFloatStateOf(zoomFactor) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    // Smoothly animated joint angles (J1..J6)
    val a1 by animateFloatAsState(
        targetValue = joints.find { it.jointId == 1 }?.currentAngle?.toFloat() ?: 90f,
        animationSpec = tween(120),
        label = "j1"
    )
    val a2 by animateFloatAsState(
        targetValue = joints.find { it.jointId == 2 }?.currentAngle?.toFloat() ?: 90f,
        animationSpec = tween(120),
        label = "j2"
    )
    val a3 by animateFloatAsState(
        targetValue = joints.find { it.jointId == 3 }?.currentAngle?.toFloat() ?: 90f,
        animationSpec = tween(120),
        label = "j3"
    )
    val a4 by animateFloatAsState(
        targetValue = joints.find { it.jointId == 4 }?.currentAngle?.toFloat() ?: 90f,
        animationSpec = tween(120),
        label = "j4"
    )
    val a5 by animateFloatAsState(
        targetValue = joints.find { it.jointId == 5 }?.currentAngle?.toFloat() ?: 90f,
        animationSpec = tween(120),
        label = "j5"
    )
    val a6 by animateFloatAsState(
        targetValue = joints.find { it.jointId == 6 }?.currentAngle?.toFloat() ?: 30f,
        animationSpec = tween(120),
        label = "j6"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    if (gestureZoom == 1.0f) {
                        azimuth = (azimuth - pan.x * 0.4f) % 360f
                        if (azimuth < 0) azimuth += 360f
                        elevation = (elevation + pan.y * 0.3f).coerceIn(-10f, 85f)
                    } else {
                        zoom = (zoom * gestureZoom).coerceIn(0.5f, 3.5f)
                    }
                    onCameraChange?.invoke(azimuth, elevation, zoom)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f + panOffset.x
            val cy = size.height * 0.58f + panOffset.y
            val baseScale = (size.minDimension / 460f) * zoom

            fun project(p: Point3D): Offset {
                val azRad = Math.toRadians(azimuth.toDouble()).toFloat()
                val elRad = Math.toRadians(elevation.toDouble()).toFloat()

                val cosAz = cos(azRad)
                val sinAz = sin(azRad)
                val x1 = p.x * cosAz - p.z * sinAz
                val z1 = p.x * sinAz + p.z * cosAz
                val y1 = p.y

                val cosEl = cos(elRad)
                val sinEl = sin(elRad)
                val y2 = y1 * cosEl - z1 * sinEl
                val z2 = y1 * sinEl + z1 * cosEl
                val x2 = x1

                val fovFactor = 1000f / (1000f + z2)
                val scale = baseScale * fovFactor

                return Offset(
                    x = cx + x2 * scale,
                    y = cy - y2 * scale
                )
            }

            if (showGrid) {
                drawGridFloor(this, ::project)
            }
            if (showAxes) {
                drawAxes(this, ::project)
            }

            // 6-DOF Forward Kinematics using Calibration link lengths
            val l1 = calibration.link1BaseHeightMm * 0.68f
            val l2 = calibration.link2ShoulderMm * 0.68f
            val l3 = calibration.link3ElbowMm * 0.68f
            val l4 = calibration.link4WristMm * 0.68f
            val l5 = calibration.link5WristRotMm * 0.68f
            val l6 = calibration.link6GripperMm * 0.68f

            val j1Rad = Math.toRadians((a1 - 90.0)).toFloat()
            val j2Rad = Math.toRadians((a2 - 90.0)).toFloat()
            val j3Rad = Math.toRadians((a3 - 90.0)).toFloat()
            val j4Rad = Math.toRadians((a4 - 90.0)).toFloat()
            val j5RollRad = Math.toRadians((a5 - 90.0)).toFloat()

            val p0 = Point3D(0f, 0f, 0f)
            val p1 = Point3D(0f, l1, 0f)

            // J2 Shoulder
            val pitch2 = (PI.toFloat() / 2f) - j2Rad
            val r2 = l2 * cos(pitch2)
            val dy2 = l2 * sin(pitch2)
            val p2 = Point3D(
                x = p1.x + r2 * cos(j1Rad),
                y = p1.y + dy2,
                z = p1.z + r2 * sin(j1Rad)
            )

            // J3 Elbow
            val pitch3 = pitch2 - j3Rad
            val r3 = l3 * cos(pitch3)
            val dy3 = l3 * sin(pitch3)
            val p3 = Point3D(
                x = p2.x + r3 * cos(j1Rad),
                y = p2.y + dy3,
                z = p2.z + r3 * sin(j1Rad)
            )

            // J4 Wrist Pitch
            val pitch4 = pitch3 - j4Rad
            val r4 = l4 * cos(pitch4)
            val dy4 = l4 * sin(pitch4)
            val p4 = Point3D(
                x = p3.x + r4 * cos(j1Rad),
                y = p3.y + dy4,
                z = p3.z + r4 * sin(j1Rad)
            )

            // J5 Wrist Rotation Collar (along same pitch4 axis)
            val r5 = l5 * cos(pitch4)
            val dy5 = l5 * sin(pitch4)
            val p5 = Point3D(
                x = p4.x + r5 * cos(j1Rad),
                y = p4.y + dy5,
                z = p4.z + r5 * sin(j1Rad)
            )

            // J6 Gripper Tip Center & 3D Roll Orientation for J5
            val forwardDir = Point3D(
                x = cos(pitch4) * cos(j1Rad),
                y = sin(pitch4),
                z = cos(pitch4) * sin(j1Rad)
            ).normalized()

            // Base lateral axis perpendicular to turret yaw plane
            val lateralBase = Point3D(-sin(j1Rad), 0f, cos(j1Rad)).normalized()
            val upBase = lateralBase.cross(forwardDir).normalized()

            // Rotate lateral jaw vector around forwardDir by j5RollRad (J5 Wrist Rotation!)
            val jawAxis = (lateralBase * cos(j5RollRad)) + (upBase * sin(j5RollRad))

            val clawOpenMm = ((a6 / 90f) * 18f + 4f)
            val pTipCenter = p5 + (forwardDir * l6)
            val pWristBase = p5
            val pFingerLeftBase = pWristBase + (jawAxis * clawOpenMm)
            val pFingerRightBase = pWristBase - (jawAxis * clawOpenMm)
            val pFingerLeftTip = pTipCenter + (jawAxis * (clawOpenMm * 0.85f))
            val pFingerRightTip = pTipCenter - (jawAxis * (clawOpenMm * 0.85f))

            // Render Base & Links
            drawBasePedestal(this, ::project, l1)
            drawArmSegment(this, ::project, p1, p2, 14f * baseScale, Color(0xFF2A2E38), GoldPrimary)
            drawArmSegment(this, ::project, p2, p3, 11f * baseScale, Color(0xFF222630), GoldLight)
            drawArmSegment(this, ::project, p3, p4, 8.5f * baseScale, Color(0xFF1E2129), TechCyan)
            drawArmSegment(this, ::project, p4, p5, 6.5f * baseScale, Color(0xFF282E3A), TechCyan)

            // Joint Hubs (J1..J5)
            drawJointHub(this, ::project, p0, 15f * baseScale, "قاعدة J1", "${a1.toInt()}°", GoldPrimary, showLabels)
            drawJointHub(this, ::project, p1, 13f * baseScale, "كتف J2", "${a2.toInt()}°", GoldPrimary, showLabels)
            drawJointHub(this, ::project, p2, 11f * baseScale, "كوع J3", "${a3.toInt()}°", GoldPrimary, showLabels)
            drawJointHub(this, ::project, p3, 9.5f * baseScale, "معصم J4", "${a4.toInt()}°", TechCyan, showLabels)
            drawJointHub(this, ::project, p4, 8f * baseScale, "تدوير J5", "${a5.toInt()}°", TechCyan, showLabels)

            // Gripper Assembly (J6)
            drawGripperJaws(
                scope = this,
                project = ::project,
                wristCollar = p5,
                centerTip = pTipCenter,
                leftBase = pFingerLeftBase,
                rightBase = pFingerRightBase,
                leftTip = pFingerLeftTip,
                rightTip = pFingerRightTip,
                baseScale = baseScale,
                gripperAngle = a6.toInt(),
                showLabels = showLabels
            )

            drawEndEffectorHud(this, pTipCenter)
        }
    }
}

private fun drawGridFloor(scope: DrawScope, project: (Point3D) -> Offset) {
    val gridSize = 160f
    val step = 40f
    val gridColor = Color(0xFF1E232E)
    val centerLineColor = Color(0xFF2C3444)

    var cur = -gridSize
    while (cur <= gridSize) {
        val pStart = project(Point3D(cur, 0f, -gridSize))
        val pEnd = project(Point3D(cur, 0f, gridSize))
        val c = if (cur == 0f) centerLineColor else gridColor
        scope.drawLine(c, pStart, pEnd, strokeWidth = if (cur == 0f) 2f else 1f)

        val pStart2 = project(Point3D(-gridSize, 0f, cur))
        val pEnd2 = project(Point3D(gridSize, 0f, cur))
        scope.drawLine(c, pStart2, pEnd2, strokeWidth = if (cur == 0f) 2f else 1f)

        cur += step
    }
}

private fun drawAxes(scope: DrawScope, project: (Point3D) -> Offset) {
    val origin = project(Point3D(0f, 0f, 0f))
    val xTip = project(Point3D(60f, 0f, 0f))
    val yTip = project(Point3D(0f, 60f, 0f))
    val zTip = project(Point3D(0f, 0f, 60f))

    scope.drawLine(Color(0xFFFF3D00), origin, xTip, strokeWidth = 3f, cap = StrokeCap.Round)
    scope.drawLine(Color(0xFF00E676), origin, yTip, strokeWidth = 3f, cap = StrokeCap.Round)
    scope.drawLine(Color(0xFF2979FF), origin, zTip, strokeWidth = 3f, cap = StrokeCap.Round)
}

private fun drawBasePedestal(scope: DrawScope, project: (Point3D) -> Offset, l1: Float) {
    val radius = 35f
    val segments = 16
    val bottomPoints = mutableListOf<Offset>()
    val topPoints = mutableListOf<Offset>()

    for (i in 0 until segments) {
        val rad = (i.toFloat() / segments) * 2f * PI.toFloat()
        val x = cos(rad) * radius
        val z = sin(rad) * radius
        bottomPoints.add(project(Point3D(x, 0f, z)))
        topPoints.add(project(Point3D(x, l1 * 0.45f, z)))
    }

    val basePath = Path()
    basePath.moveTo(bottomPoints[0].x, bottomPoints[0].y)
    for (i in 1 until segments) {
        basePath.lineTo(bottomPoints[i].x, bottomPoints[i].y)
    }
    basePath.close()
    scope.drawPath(basePath, color = Color(0xFF15181F))
    scope.drawPath(basePath, color = Color(0xFF353C4D), style = Stroke(width = 2f))

    for (i in 0 until segments step 2) {
        scope.drawLine(Color(0xFF2A3140), bottomPoints[i], topPoints[i], strokeWidth = 1.5f)
    }

    val topPath = Path()
    topPath.moveTo(topPoints[0].x, topPoints[0].y)
    for (i in 1 until segments) {
        topPath.lineTo(topPoints[i].x, topPoints[i].y)
    }
    topPath.close()
    scope.drawPath(topPath, color = Color(0xFF222834))
    scope.drawPath(topPath, color = GoldPrimary.copy(alpha = 0.7f), style = Stroke(width = 2.5f))
}

private fun drawArmSegment(
    scope: DrawScope,
    project: (Point3D) -> Offset,
    start: Point3D,
    end: Point3D,
    thickness: Float,
    bodyColor: Color,
    accentColor: Color
) {
    val s = project(start)
    val e = project(end)

    scope.drawLine(
        color = bodyColor,
        start = s,
        end = e,
        strokeWidth = thickness,
        cap = StrokeCap.Round
    )
    scope.drawLine(
        brush = Brush.linearGradient(listOf(accentColor.copy(alpha = 0.9f), accentColor.copy(alpha = 0.25f))),
        start = s,
        end = e,
        strokeWidth = thickness * 0.35f,
        cap = StrokeCap.Round
    )
}

private fun drawJointHub(
    scope: DrawScope,
    project: (Point3D) -> Offset,
    p: Point3D,
    radius: Float,
    name: String,
    angleStr: String,
    coreColor: Color,
    showLabels: Boolean
) {
    val pt = project(p)

    scope.drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(coreColor.copy(alpha = 0.45f), Color.Transparent),
            center = pt,
            radius = radius * 1.8f
        ),
        radius = radius * 1.8f,
        center = pt
    )
    scope.drawCircle(color = Color(0xFF1A1C22), radius = radius, center = pt)
    scope.drawCircle(color = coreColor, radius = radius * 0.55f, center = pt)
    scope.drawCircle(color = TechCyan, radius = radius, center = pt, style = Stroke(width = 1.6f))

    if (showLabels) {
        val paint = Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 22f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            setShadowLayer(4f, 0f, 0f, android.graphics.Color.BLACK)
        }
        scope.drawContext.canvas.nativeCanvas.drawText(
            "$name: $angleStr",
            pt.x,
            pt.y - radius - 9f,
            paint
        )
    }
}

private fun drawGripperJaws(
    scope: DrawScope,
    project: (Point3D) -> Offset,
    wristCollar: Point3D,
    centerTip: Point3D,
    leftBase: Point3D,
    rightBase: Point3D,
    leftTip: Point3D,
    rightTip: Point3D,
    baseScale: Float,
    gripperAngle: Int,
    showLabels: Boolean
) {
    val w = project(wristCollar)
    val c = project(centerTip)
    val lb = project(leftBase)
    val rb = project(rightBase)
    val lt = project(leftTip)
    val rt = project(rightTip)

    // Crossbar mounted on rotated wrist plane
    scope.drawLine(Color(0xFF37474F), lb, rb, strokeWidth = 5.5f * baseScale, cap = StrokeCap.Round)
    scope.drawLine(TechCyan.copy(alpha = 0.5f), w, c, strokeWidth = 2f * baseScale)

    // Dual articulated jaws
    scope.drawLine(GoldPrimary, lb, lt, strokeWidth = 4.2f * baseScale, cap = StrokeCap.Round)
    scope.drawLine(GoldPrimary, rb, rt, strokeWidth = 4.2f * baseScale, cap = StrokeCap.Round)

    if (showLabels) {
        val paint = Paint().apply {
            color = TechCyan.toArgb()
            textSize = 22f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            setShadowLayer(4f, 0f, 0f, android.graphics.Color.BLACK)
        }
        scope.drawContext.canvas.nativeCanvas.drawText(
            "قابض J6: $gripperAngle°",
            c.x,
            c.y + 34f,
            paint
        )
    }
}

private fun drawEndEffectorHud(scope: DrawScope, tip: Point3D) {
    val paint = Paint().apply {
        color = android.graphics.Color.argb(210, 0, 229, 255)
        textSize = 22f
        isAntiAlias = true
    }
    val xStr = String.format("%.1f", tip.x)
    val yStr = String.format("%.1f", tip.y)
    val zStr = String.format("%.1f", tip.z)

    scope.drawContext.canvas.nativeCanvas.drawText(
        "X: $xStr mm  |  Y: $yStr mm  |  Z: $zStr mm",
        28f,
        56f,
        paint
    )
}
