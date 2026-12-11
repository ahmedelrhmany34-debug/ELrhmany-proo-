package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

data class MovementStep(
    val stepIndex: Int,
    val angles: List<Int>, // 6 angles [J1, J2, J3, J4, J5, J6]
    val durationMs: Long = 1000L,
    val delayMs: Long = 500L,
    val label: String = ""
) {
    fun toJson(): JSONObject {
        return JSONObject().apply {
            put("step", stepIndex)
            put("angles", JSONArray(angles))
            put("duration", durationMs)
            put("delay", delayMs)
            put("label", label)
        }
    }

    companion object {
        fun fromJson(json: JSONObject): MovementStep {
            val anglesArray = json.optJSONArray("angles") ?: JSONArray()
            val rawList = mutableListOf<Int>()
            for (i in 0 until anglesArray.length()) {
                rawList.add(anglesArray.getInt(i))
            }
            // Backward-compatible migration if imported JSON had 5 angles
            val normalized = when {
                rawList.size >= 6 -> rawList.take(6)
                rawList.size == 5 -> listOf(rawList[0], rawList[1], rawList[2], rawList[3], 90, rawList[4])
                else -> {
                    val padded = rawList.toMutableList()
                    while (padded.size < 5) padded.add(90)
                    padded.add(30)
                    padded.take(6)
                }
            }
            return MovementStep(
                stepIndex = json.optInt("step", 1),
                angles = normalized,
                durationMs = json.optLong("duration", 1000L),
                delayMs = json.optLong("delay", 500L),
                label = json.optString("label", "")
            )
        }
    }
}

data class MovementSequence(
    val id: Long = System.currentTimeMillis(),
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val steps: List<MovementStep> = emptyList()
) {
    fun toJson(): JSONObject {
        val stepsArray = JSONArray()
        steps.forEach { stepsArray.put(it.toJson()) }
        return JSONObject().apply {
            put("id", id)
            put("name", name)
            put("description", description)
            put("createdAt", createdAt)
            put("steps", stepsArray)
        }
    }

    companion object {
        fun fromJson(json: JSONObject): MovementSequence {
            val stepsJson = json.optJSONArray("steps") ?: JSONArray()
            val parsedSteps = mutableListOf<MovementStep>()
            for (i in 0 until stepsJson.length()) {
                parsedSteps.add(MovementStep.fromJson(stepsJson.getJSONObject(i)))
            }
            return MovementSequence(
                id = json.optLong("id", System.currentTimeMillis()),
                name = json.optString("name", "تسلسل بدون اسم"),
                description = json.optString("description", ""),
                createdAt = json.optLong("createdAt", System.currentTimeMillis()),
                steps = parsedSteps
            )
        }
    }
}

data class RobotCalibration(
    val link1BaseHeightMm: Float = 75f,
    val link2ShoulderMm: Float = 120f,
    val link3ElbowMm: Float = 110f,
    val link4WristMm: Float = 55f,
    val link5WristRotMm: Float = 25f,
    val link6GripperMm: Float = 45f,
    val updateRateHz: Int = 10, // 10Hz = 100ms
    val emergencyStopDetachesServos: Boolean = true
)
