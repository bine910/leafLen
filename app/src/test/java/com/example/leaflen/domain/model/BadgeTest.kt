package com.example.leaflen.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BadgeTest {

    @Test
    fun `ids are unique`() = assertEquals(Badge.entries.size, Badge.entries.map { it.id }.toSet().size)

    @Test
    fun `nothing is met on a fresh install`() =
        assertTrue(Badge.newlyMet(AchievementStats(), emptySet()).isEmpty())

    @Test
    fun `first scan and first plant`() {
        val met = Badge.newlyMet(AchievementStats(scans = 1, gardenSize = 1), emptySet())
        assertEquals(listOf(Badge.FIRST_SCAN, Badge.FIRST_PLANT), met)
    }

    @Test
    fun `existing user unlocks everything already met at once`() {
        val stats = AchievementStats(
            scans = 40, gardenSize = 6, distinctSpecies = 12, diseaseFound = true,
            treatLogs = 2, journalPhotos = 5, longestStreak = 8
        )
        val met = Badge.newlyMet(stats, emptySet())
        assertEquals(Badge.entries - Badge.STREAK_30, met)
    }

    @Test
    fun `already unlocked badges are not repeated`() {
        val stats = AchievementStats(scans = 3, gardenSize = 2)
        assertEquals(listOf(Badge.FIRST_PLANT), Badge.newlyMet(stats, setOf(Badge.FIRST_SCAN)))
    }

    @Test
    fun `streak thresholds use the longest streak`() {
        assertFalse(Badge.STREAK_3.isMet(AchievementStats(longestStreak = 2)))
        assertTrue(Badge.STREAK_3.isMet(AchievementStats(longestStreak = 3)))
        assertFalse(Badge.STREAK_7.isMet(AchievementStats(longestStreak = 6)))
        assertTrue(Badge.STREAK_30.isMet(AchievementStats(longestStreak = 30)))
    }

    @Test
    fun `progress for counted badges`() {
        val stats = AchievementStats(gardenSize = 3, distinctSpecies = 4, journalPhotos = 7)
        assertEquals(3, Badge.SMALL_GARDEN.progress(stats))
        assertEquals(4, Badge.BOTANIST.progress(stats))
        assertTrue(Badge.PHOTO_JOURNAL.isMet(stats))
    }
}
