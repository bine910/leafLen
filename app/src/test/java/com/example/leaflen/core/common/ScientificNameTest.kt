package com.example.leaflen.core.common

import com.example.leaflen.data.local.seed.AliasSeed
import com.example.leaflen.data.local.seed.PlantSeed
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** normalize phải cho đúng khoá mà build_seed.py đã ghi vào assets, nếu không bậc 2–3 cascade trượt im lặng. */
class ScientificNameTest {

    private val json = Json { ignoreUnknownKeys = true }

    private inline fun <reified T> asset(name: String): T =
        json.decodeFromString(File("src/main/assets/$name").readText())

    @Test
    fun `matches python normalize_key on every seed name and alias`() {
        val plants = asset<List<PlantSeed>>("plants_seed.json")
        val aliases = asset<List<AliasSeed>>("plant_aliases.json")

        val mismatches = plants.map { it.scientificName to it.scientificNameNormalized } +
                aliases.map { it.alias to it.aliasNormalized }
        val wrong = mismatches.filter { (raw, expected) -> ScientificName.normalize(raw) != expected }

        assertTrue("${wrong.size} tên lệch, vd ${wrong.take(5)}", wrong.isEmpty())
        assertEquals(65 + 1198, mismatches.size)
    }

    @Test
    fun `hybrid marks and spacing`() {
        assertEquals("fragaria ananassa", ScientificName.normalize("Fragaria × ananassa"))
        assertEquals("fragaria ananassa", ScientificName.normalize("Fragaria ✕ ananassa"))
        assertEquals("petunia hybrida", ScientificName.normalize("Petunia x hybrida"))
        assertEquals("aloe vera", ScientificName.normalize("  Aloe  vera "))
        // Chỉ bỏ chữ x đứng riêng, không đụng x trong từ
        assertEquals("ixora coccinea", ScientificName.normalize("Ixora coccinea"))
    }
}
