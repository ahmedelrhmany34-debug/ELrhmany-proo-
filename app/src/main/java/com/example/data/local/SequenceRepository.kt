package com.example.data.local

import android.content.Context
import com.example.data.model.MovementSequence
import com.example.data.model.MovementStep
import com.example.data.model.RobotCalibration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class SequenceRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("arm_control_prefs", Context.MODE_PRIVATE)
    private val sequencesFile = File(context.filesDir, "saved_sequences.json")

    private val _sequences = MutableStateFlow<List<MovementSequence>>(emptyList())
    val sequences: StateFlow<List<MovementSequence>> = _sequences.asStateFlow()

    private val _calibration = MutableStateFlow(RobotCalibration())
    val calibration: StateFlow<RobotCalibration> = _calibration.asStateFlow()

    init {
        loadCalibration()
        loadSequences()
    }

    private fun loadCalibration() {
        val l1 = prefs.getFloat("cal_l1", 75f)
        val l2 = prefs.getFloat("cal_l2", 120f)
        val l3 = prefs.getFloat("cal_l3", 110f)
        val l4 = prefs.getFloat("cal_l4", 55f)
        val l5 = prefs.getFloat("cal_l5", 25f)
        val l6 = prefs.getFloat("cal_l6", 45f)
        val rate = prefs.getInt("cal_rate", 10)
        val eStopDetach = prefs.getBoolean("cal_estop_detach", true)
        _calibration.value = RobotCalibration(l1, l2, l3, l4, l5, l6, rate, eStopDetach)
    }

    suspend fun saveCalibration(calibration: RobotCalibration) = withContext(Dispatchers.IO) {
        _calibration.value = calibration
        prefs.edit()
            .putFloat("cal_l1", calibration.link1BaseHeightMm)
            .putFloat("cal_l2", calibration.link2ShoulderMm)
            .putFloat("cal_l3", calibration.link3ElbowMm)
            .putFloat("cal_l4", calibration.link4WristMm)
            .putFloat("cal_l5", calibration.link5WristRotMm)
            .putFloat("cal_l6", calibration.link6GripperMm)
            .putInt("cal_rate", calibration.updateRateHz)
            .putBoolean("cal_estop_detach", calibration.emergencyStopDetachesServos)
            .apply()
    }

    fun getLastBluetoothAddress(): String {
        return prefs.getString("bt_last_address", "") ?: ""
    }

    fun saveLastBluetoothAddress(address: String) {
        prefs.edit().putString("bt_last_address", address).apply()
    }

    private fun loadSequences() {
        try {
            if (sequencesFile.exists()) {
                val jsonText = sequencesFile.readText()
                val jsonArray = JSONArray(jsonText)
                val list = mutableListOf<MovementSequence>()
                for (i in 0 until jsonArray.length()) {
                    list.add(MovementSequence.fromJson(jsonArray.getJSONObject(i)))
                }
                _sequences.value = list
            } else {
                val defaultList = createInitialSequences()
                _sequences.value = defaultList
                saveToFile(defaultList)
            }
        } catch (_: Exception) {
            val defaultList = createInitialSequences()
            _sequences.value = defaultList
        }
    }

    suspend fun saveSequence(sequence: MovementSequence) = withContext(Dispatchers.IO) {
        val current = _sequences.value.toMutableList()
        val index = current.indexOfFirst { it.id == sequence.id }
        if (index >= 0) {
            current[index] = sequence
        } else {
            current.add(sequence)
        }
        _sequences.value = current
        saveToFile(current)
    }

    suspend fun deleteSequence(id: Long) = withContext(Dispatchers.IO) {
        val current = _sequences.value.filter { it.id != id }
        _sequences.value = current
        saveToFile(current)
    }

    private fun saveToFile(list: List<MovementSequence>) {
        try {
            val jsonArray = JSONArray()
            list.forEach { jsonArray.put(it.toJson()) }
            sequencesFile.writeText(jsonArray.toString(2))
        } catch (_: Exception) {
        }
    }

    fun exportToJson(sequence: MovementSequence): String {
        return sequence.toJson().toString(2)
    }

    suspend fun importFromJson(jsonString: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val obj = JSONObject(jsonString)
            val imported = MovementSequence.fromJson(obj).copy(
                id = System.currentTimeMillis()
            )
            saveSequence(imported)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun createInitialSequences(): List<MovementSequence> {
        val pickAndPlace = MovementSequence(
            id = 2001L,
            name = "مهمة الالتقاط والتدوير (Pick & Rotate)",
            description = "تسلسل 6 محاور لنقل قطعة مع تدوير المعصم J5 وإغلاق القابض J6",
            steps = listOf(
                MovementStep(1, listOf(90, 90, 90, 90, 90, 80), 1000L, 400L, "موقع الاستعداد العلوي"),
                MovementStep(2, listOf(45, 90, 90, 90, 90, 80), 800L, 300L, "الدوران نحو القطعة"),
                MovementStep(3, listOf(45, 120, 110, 60, 45, 80), 1200L, 500L, "النزول ومحاذاة المعصم"),
                MovementStep(4, listOf(45, 120, 110, 60, 45, 15), 600L, 600L, "إغلاق القابض بإحكام"),
                MovementStep(5, listOf(45, 80, 80, 90, 90, 15), 1000L, 300L, "رفع الحمولة لأعلى"),
                MovementStep(6, listOf(135, 80, 80, 90, 135, 15), 1200L, 400L, "الدوران وتدوير المعصم"),
                MovementStep(7, listOf(135, 115, 105, 70, 135, 15), 1000L, 500L, "النزول لمنصة التفريغ"),
                MovementStep(8, listOf(135, 115, 105, 70, 135, 80), 500L, 500L, "تحرير القطعة"),
                MovementStep(9, listOf(90, 90, 90, 90, 90, 80), 1200L, 500L, "العودة إلى الوضع القياسي")
            )
        )

        val areaScan = MovementSequence(
            id = 2002L,
            name = "مسح المساحة البانورامي (6-DOF Scan)",
            description = "حركة استكشافية متناسقة للذراع تفحص زاوية 180 درجة مع تدوير المعصم",
            steps = listOf(
                MovementStep(1, listOf(30, 75, 100, 90, 45, 45), 1000L, 300L, "مسح الزاوية اليسرى"),
                MovementStep(2, listOf(90, 75, 100, 90, 90, 45), 1000L, 300L, "مسح المنتصف"),
                MovementStep(3, listOf(150, 75, 100, 90, 135, 45), 1000L, 300L, "مسح الزاوية اليمنى"),
                MovementStep(4, listOf(90, 90, 90, 90, 90, 30), 1000L, 500L, "العودة إلى المركز")
            )
        )

        return listOf(pickAndPlace, areaScan)
    }
}
