package com.example

import com.example.data.bluetooth.ArduinoResponse
import com.example.data.bluetooth.BluetoothProtocol
import com.example.data.firmware.ArduinoUnoFirmwareTemplate
import com.example.data.model.JointConfig
import com.example.data.model.ServoType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun jointAngleClamping_rejectsInvalidAnglesForBothServoTypes() {
        val mg996rShoulder = JointConfig(
            jointId = 2,
            nameAr = "مفصل الكتف",
            nameEn = "Shoulder",
            servoType = ServoType.MG996R,
            minAngle = 15,
            maxAngle = 165,
            homeAngle = 90,
            currentAngle = 90,
            arduinoPin = 5
        )
        assertEquals(15, mg996rShoulder.clamp(-10))
        assertEquals(15, mg996rShoulder.clamp(10))
        assertEquals(165, mg996rShoulder.clamp(180))
        assertEquals(100, mg996rShoulder.clamp(100))

        val sg90Gripper = JointConfig(
            jointId = 6,
            nameAr = "القابض",
            nameEn = "Gripper",
            servoType = ServoType.SG90,
            minAngle = 10,
            maxAngle = 90,
            homeAngle = 30,
            currentAngle = 30,
            arduinoPin = 11
        )
        assertEquals(10, sg90Gripper.clamp(0))
        assertEquals(90, sg90Gripper.clamp(120))
        assertEquals(45, sg90Gripper.clamp(45))
    }

    @Test
    fun jointDirectionInversion_calculatesEffectiveAngleProperly() {
        val normalJoint = JointConfig(
            jointId = 5,
            nameAr = "تدوير المعصم",
            nameEn = "Wrist Rotation",
            servoType = ServoType.SG90,
            minAngle = 0,
            maxAngle = 180,
            currentAngle = 30,
            isInverted = false,
            arduinoPin = 10
        )
        assertEquals(30, normalJoint.effectiveAngle)

        val invertedJoint = normalJoint.copy(isInverted = true)
        assertEquals(150, invertedJoint.effectiveAngle)
    }

    @Test
    fun bluetoothProtocol_formatsCommandsCorrectly() {
        val setCmd = BluetoothProtocol.buildSetPositionsCommand(
            sequenceId = 42,
            speedPct = 75,
            angles = listOf(90, 110, 80, 95, 120, 35)
        )
        assertEquals("SET,42,75,90,110,80,95,120,35\n", setCmd)

        val homeCmd = BluetoothProtocol.buildHomeCommand(50, listOf(90, 90, 90, 90, 90, 30))
        assertEquals("HOME,50,90,90,90,90,90,30\n", homeCmd)

        assertEquals("ESTOP\n", BluetoothProtocol.buildEmergencyStopCommand())
        assertEquals("RESUME\n", BluetoothProtocol.buildResumeCommand())
        assertEquals("PING\n", BluetoothProtocol.buildPingCommand())
        assertEquals("LIMITS,1,15,165\n", BluetoothProtocol.buildLimitsCommand(1, 15, 165))
    }

    @Test
    fun bluetoothProtocol_parsesStatusAckDoneAndErrorResponses() {
        val statusResp = BluetoothProtocol.parseResponse("STATUS,READY,0,90,95,85,90,100,30")
        assertTrue(statusResp is ArduinoResponse.Status)
        statusResp as ArduinoResponse.Status
        assertEquals("READY", statusResp.stateLabel)
        assertFalse(statusResp.isEmergencyStopped)
        assertEquals(listOf(90, 95, 85, 90, 100, 30), statusResp.angles)

        val ackResp = BluetoothProtocol.parseResponse("ACK,12,45,100,110,70,90,25")
        assertTrue(ackResp is ArduinoResponse.Ack)
        ackResp as ArduinoResponse.Ack
        assertEquals(12, ackResp.sequenceId)
        assertFalse(ackResp.isMotionCompleted)
        assertEquals(listOf(45, 100, 110, 70, 90, 25), ackResp.angles)

        val doneResp = BluetoothProtocol.parseResponse("DONE,12,45,100,110,70,90,25")
        assertTrue(doneResp is ArduinoResponse.Ack)
        assertTrue((doneResp as ArduinoResponse.Ack).isMotionCompleted)

        val errResp = BluetoothProtocol.parseResponse("ERR,12,ESTOP_ACTIVE")
        assertTrue(errResp is ArduinoResponse.Error)
        errResp as ArduinoResponse.Error
        assertEquals(12, errResp.sequenceId)
        assertEquals("ESTOP_ACTIVE", errResp.reason)

        val badResp = BluetoothProtocol.parseResponse("GARBAGE_DATA")
        assertTrue(badResp is ArduinoResponse.Unknown)
    }

    @Test
    fun arduinoUnoFirmware_containsRequiredLibrariesAndZeroEsp32Code() {
        val sampleJoints = listOf(
            JointConfig(1, "J1", "Base", ServoType.MG996R, arduinoPin = 3),
            JointConfig(2, "J2", "Shoulder", ServoType.MG996R, arduinoPin = 5),
            JointConfig(3, "J3", "Elbow", ServoType.MG996R, arduinoPin = 6),
            JointConfig(4, "J4", "Wrist", ServoType.SG90, arduinoPin = 9),
            JointConfig(5, "J5", "WristRot", ServoType.SG90, arduinoPin = 10),
            JointConfig(6, "J6", "Gripper", ServoType.SG90, arduinoPin = 11)
        )
        val firmware = ArduinoUnoFirmwareTemplate.getArduinoSourceCode(sampleJoints)

        assertTrue(firmware.contains("#include <Servo.h>"))
        assertTrue(firmware.contains("#include <SoftwareSerial.h>"))
        assertTrue(firmware.contains("{3, 5, 6, 9, 10, 11}"))
        assertFalse(firmware.contains("WiFi.h"))
        assertFalse(firmware.contains("ESP32Servo"))
        assertFalse(firmware.contains("WebServer"))
    }
}
