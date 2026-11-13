package com.example.leaflen.core.common

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.leaflen.data.local.seed.AliasSeed
import com.example.leaflen.data.local.seed.PlantSeed
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Như ScientificNameTest nhưng trên regex ICU của Android — engine khác JVM. */
@RunWith(AndroidJUnit4::class)
class ScientificNameDeviceTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets

    private inline fun <reified T> asset(name: String): T =
        assets.open(name).bufferedReader().use { json.decodeFromString(it.readText()) }

    @Test
    fun matchesPythonNormalizeKeyOnDevice() {
        val pairs = asset<List<PlantSeed>>("plants_seed.json").map { it.scientificName to it.scientificNameNormalized } +
                asset<List<AliasSeed>>("plant_aliases.json").map { it.alias to it.aliasNormalized }
        val wrong = pairs.filter { (raw, expected) -> ScientificName.normalize(raw) != expected }
        assertTrue("${wrong.size} tên lệch, vd ${wrong.take(5)}", wrong.isEmpty())
        assertEquals("fragaria ananassa", ScientificName.normalize("Fragaria × ananassa"))
        assertEquals("aloe vera", ScientificName.normalize("  Aloe  vera "))
    }
}
