package com.example.data.model

enum class ServoType(
    val modelName: String,
    val descriptionAr: String,
    val defaultMinPulseUs: Int,
    val defaultMaxPulseUs: Int
) {
    MG996R(
        modelName = "MG996R",
        descriptionAr = "عزم عالٍ (تروس معدنية)",
        defaultMinPulseUs = 544,
        defaultMaxPulseUs = 2400
    ),
    SG90(
        modelName = "SG90",
        descriptionAr = "مايكرو سيرفو خفيف",
        defaultMinPulseUs = 544,
        defaultMaxPulseUs = 2400
    )
}

data class JointConfig(
    val jointId: Int, // 1 to 6
    val nameAr: String,
    val nameEn: String,
    val servoType: ServoType,
    val minAngle: Int = 0,
    val maxAngle: Int = 180,
    val homeAngle: Int = 90,
    val currentAngle: Int = 90,
    val confirmedAngle: Int? = null,
    val isInverted: Boolean = false,
    val arduinoPin: Int,
    val offset: Int = 0
) {
    fun clamp(angle: Int): Int {
        return angle.coerceIn(minAngle, maxAngle)
    }

    val effectiveAngle: Int
        get() {
            val adjusted = if (isInverted) (maxAngle - (currentAngle - minAngle)) else currentAngle
            return (adjusted + offset).coerceIn(minAngle, maxAngle)
        }
}
