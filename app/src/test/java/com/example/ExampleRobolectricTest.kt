package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SequenceRepository
import com.example.data.model.MovementSequence
import com.example.data.model.MovementStep
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app_name from resources`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Arm Control Pro", appName)
    }

    @Test
    fun `repository initializes with 6-DOF demo sequences`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repository = SequenceRepository(context)
        val sequences = repository.sequences.value
        assertTrue("Repository should have default demo sequences", sequences.isNotEmpty())
        assertEquals(6, sequences.first().steps.first().angles.size)
    }

    @Test
    fun `movementSequence 6-DOF json serialization and legacy 5-DOF migration`() {
        val step1 = MovementStep(1, listOf(90, 80, 70, 60, 110, 30), 1000L, 500L, "وضع 1")
        val step2 = MovementStep(2, listOf(45, 90, 110, 60, 135, 80), 1500L, 400L, "وضع 2")

        val sequence = MovementSequence(
            id = 555L,
            name = "تسلسل 6 محاور",
            steps = listOf(step1, step2)
        )

        val json = sequence.toJson()
        val deserialized = MovementSequence.fromJson(json)

        assertEquals(sequence.id, deserialized.id)
        assertEquals(sequence.name, deserialized.name)
        assertEquals(2, deserialized.steps.size)
        assertEquals(listOf(90, 80, 70, 60, 110, 30), deserialized.steps[0].angles)
        assertEquals(listOf(45, 90, 110, 60, 135, 80), deserialized.steps[1].angles)

        // Verify backward compatibility with legacy 5-angle JSON
        val legacyJson = JSONObject().apply {
            put("step", 1)
            put("angles", JSONArray(listOf(40, 100, 120, 70, 25)))
            put("duration", 900L)
            put("delay", 300L)
            put("label", "legacy")
        }
        val migrated = MovementStep.fromJson(legacyJson)
        assertEquals(listOf(40, 100, 120, 70, 90, 25), migrated.angles)
    }
}
