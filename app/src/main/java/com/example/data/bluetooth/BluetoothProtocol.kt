package com.example.data.bluetooth

sealed class ArduinoResponse {
    data class Status(
        val stateLabel: String,
        val isEmergencyStopped: Boolean,
        val angles: List<Int>
    ) : ArduinoResponse()

    data class Ack(
        val sequenceId: Int,
        val angles: List<Int>,
        val isMotionCompleted: Boolean = false
    ) : ArduinoResponse()

    data class Error(
        val sequenceId: Int,
        val reason: String
    ) : ArduinoResponse()

    data class Unknown(val rawLine: String) : ArduinoResponse()
}

object BluetoothProtocol {

    const val SPP_UUID_STRING = "00001101-0000-1000-8000-00805F9B34FB"

    fun buildPingCommand(): String = "PING\n"

    fun buildEmergencyStopCommand(): String = "ESTOP\n"

    fun buildResumeCommand(): String = "RESUME\n"

    fun buildLimitsCommand(jointIndex0To5: Int, minAngle: Int, maxAngle: Int): String {
        val idx = jointIndex0To5.coerceIn(0, 5)
        val minA = minAngle.coerceIn(0, 180)
        val maxA = maxAngle.coerceIn(0, 180)
        return "LIMITS,$idx,$minA,$maxA\n"
    }

    fun buildSetPositionsCommand(
        sequenceId: Int,
        speedPct: Int,
        angles: List<Int>
    ): String {
        require(angles.size == 6) { "Expected exactly 6 joint angles, got ${angles.size}" }
        val safeSpeed = speedPct.coerceIn(10, 100)
        val clamped = angles.map { it.coerceIn(0, 180) }
        return "SET,$sequenceId,$safeSpeed,${clamped.joinToString(",")}\n"
    }

    fun buildHomeCommand(speedPct: Int, homeAngles: List<Int>): String {
        require(homeAngles.size == 6) { "Expected exactly 6 home angles, got ${homeAngles.size}" }
        val safeSpeed = speedPct.coerceIn(10, 100)
        val clamped = homeAngles.map { it.coerceIn(0, 180) }
        return "HOME,$safeSpeed,${clamped.joinToString(",")}\n"
    }

    fun parseResponse(rawLine: String): ArduinoResponse {
        val line = rawLine.trim()
        if (line.isEmpty()) return ArduinoResponse.Unknown(rawLine)

        val parts = line.split(",")
        val prefix = parts.firstOrNull()?.uppercase() ?: return ArduinoResponse.Unknown(rawLine)

        return when (prefix) {
            "STATUS" -> {
                // STATUS,<READY|ESTOP>,<0|1>,<a1>,<a2>,<a3>,<a4>,<a5>,<a6>
                if (parts.size >= 9) {
                    val stateLabel = parts[1]
                    val estop = parts[2] == "1"
                    val angles = parts.subList(3, 9).mapNotNull { it.toIntOrNull() }
                    if (angles.size == 6) {
                        ArduinoResponse.Status(stateLabel, estop, angles)
                    } else {
                        ArduinoResponse.Unknown(rawLine)
                    }
                } else {
                    ArduinoResponse.Unknown(rawLine)
                }
            }

            "ACK", "DONE" -> {
                // ACK,<seqId>,<a1>,<a2>,<a3>,<a4>,<a5>,<a6>
                if (parts.size >= 8) {
                    val seqId = parts[1].toIntOrNull() ?: return ArduinoResponse.Unknown(rawLine)
                    val angles = parts.subList(2, 8).mapNotNull { it.toIntOrNull() }
                    if (angles.size == 6) {
                        ArduinoResponse.Ack(
                            sequenceId = seqId,
                            angles = angles,
                            isMotionCompleted = (prefix == "DONE")
                        )
                    } else {
                        ArduinoResponse.Unknown(rawLine)
                    }
                } else {
                    ArduinoResponse.Unknown(rawLine)
                }
            }

            "ERR" -> {
                // ERR,<seqId>,<reason>
                val seqId = parts.getOrNull(1)?.toIntOrNull() ?: 0
                val reason = parts.getOrNull(2) ?: "UNKNOWN_ERROR"
                ArduinoResponse.Error(seqId, reason)
            }

            else -> ArduinoResponse.Unknown(rawLine)
        }
    }

    fun translateErrorReasonAr(reason: String): String {
        return when (reason.uppercase()) {
            "ESTOP_ACTIVE" -> "تم رفض الأمر: نظام إيقاف الطوارئ مفعل على الأردوينو"
            "OUT_OF_RANGE" -> "تم رفض الأمر: إحدى الزوايا خارج النطاق المسموح (0°-180°)"
            "INVALID_ARGS" -> "تم رفض الأمر: عدد أو صيغة المعاملات غير صحيحة"
            "INVALID_LIMITS" -> "خطأ في حدود الزوايا المرسلة"
            "LINE_OVERFLOW" -> "تجاوز طول سطر الأوامر في ذاكرة الأردوينو"
            "UNKNOWN_CMD" -> "أمر غير معروف من المتحكم"
            else -> "خطأ من الأردوينو: $reason"
        }
    }
}
