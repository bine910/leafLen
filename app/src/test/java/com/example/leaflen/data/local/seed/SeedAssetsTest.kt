package com.example.leaflen.data.local.seed

import com.example.leaflen.data.mapper.toEntity
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Đọc 4 file seed thật trong assets/ bằng đúng DTO và cấu hình Json của app. */
class SeedAssetsTest {

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    private inline fun <reified T> asset(name: String): T =
        json.decodeFromString(File("src/main/assets/$name").readText())

    private val plants = asset<List<PlantSeed>>("plants_seed.json")
    private val aliases = asset<List<AliasSeed>>("plant_aliases.json")
    private val care = asset<List<CareSeed>>("plant_care.json")
    private val diseases = asset<List<DiseaseSeed>>("diseases.json")

    @Test
    fun `record counts match planv4`() {
        assertEquals(65, plants.size)
        assertEquals(1198, aliases.size)
        assertEquals(65, care.size)
        assertEquals(54, diseases.size)
    }

    @Test
    fun `every care row joins a plant by inputName`() {
        val inputNames = plants.map { it.inputName }.toSet()
        assertTrue(care.filterNot { it.inputName in inputNames }.toString(),
            care.all { it.inputName in inputNames })
    }

    @Test
    fun `every alias points at a seeded plant`() {
        val gbifIds = plants.map { it.gbifId }.toSet()
        assertTrue(aliases.all { it.canonicalGbifId in gbifIds })
    }

    @Test
    fun `diseases cover exactly the model labels`() {
        val labels = asset<List<String>>("classes.json")
        assertEquals(labels.toSet(), diseases.map { it.label }.toSet())
    }

    @Test
    fun `primary keys are unique after mapping`() {
        assertEquals(plants.size, plants.map { it.toEntity().scientificName }.toSet().size)
        assertEquals(aliases.size, aliases.map { it.toEntity().aliasNormalized }.toSet().size)
        assertEquals(care.size, care.map { it.toEntity().inputName }.toSet().size)
        assertEquals(diseases.size, diseases.map { it.toEntity().label }.toSet().size)
    }
}
