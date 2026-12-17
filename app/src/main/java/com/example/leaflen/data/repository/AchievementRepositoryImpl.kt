package com.example.leaflen.data.repository

import com.example.leaflen.data.local.dao.BadgeDao
import com.example.leaflen.data.local.dao.CareLogDao
import com.example.leaflen.data.local.dao.ScanHistoryDao
import com.example.leaflen.data.local.entity.BadgeEntity
import com.example.leaflen.domain.diagnosis.ScanDiagnoser
import com.example.leaflen.domain.model.AchievementStats
import com.example.leaflen.domain.model.Badge
import com.example.leaflen.domain.model.BadgeStatus
import com.example.leaflen.domain.model.CareType
import com.example.leaflen.domain.model.Diagnosis
import com.example.leaflen.domain.repository.AchievementRepository
import com.example.leaflen.domain.repository.GardenRepository
import com.example.leaflen.domain.repository.ScanRepository
import com.example.leaflen.domain.repository.SettingsRepository
import com.example.leaflen.domain.diagnosis.DiagnosisPolicy
import com.example.leaflen.domain.stats.CareLogPoint
import com.example.leaflen.domain.stats.ScanOutcome
import com.example.leaflen.domain.stats.ScanPoint
import com.example.leaflen.domain.streak.CareHistory
import com.example.leaflen.domain.streak.CareStreak
import com.example.leaflen.domain.streak.StreakState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import java.time.Clock
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
class AchievementRepositoryImpl @Inject constructor(
    private val garden: GardenRepository,
    private val settings: SettingsRepository,
    private val scans: ScanRepository,
    private val diagnoser: ScanDiagnoser,
    private val careLogDao: CareLogDao,
    private val scanHistoryDao: ScanHistoryDao,
    private val badgeDao: BadgeDao,
    private val clock: Clock
) : AchievementRepository {

    override fun observeHistory(): Flow<CareHistory> =
        combine(garden.observeGarden(), careLogDao.observeWaterLogs(), settings.region) { plants, logs, region ->
            val byPlant = logs.groupBy({ it.myPlantId }, { it.loggedAt })
            CareHistory(plants, byPlant, region, clock.millis(), clock.zone)
        }

    override fun observeStreak(): Flow<StreakState> = observeHistory().map(CareStreak::compute)

    override fun observeCareLogs(): Flow<List<CareLogPoint>> = careLogDao.observeBrief()
        .map { rows -> rows.map { CareLogPoint(it.myPlantId, it.type, it.loggedAt, it.hasPhoto) } }

    override fun observeScanPoints(): Flow<List<ScanPoint>> = scans.observeAll()
        .mapLatest { all ->
            all.map { scan ->
                val diagnosis = diagnoser.diagnose(scan).diagnosis
                val species = DiagnosisPolicy.selectedIndex(scan)?.let { scan.species!![it].plant.scientificName }
                when (diagnosis) {
                    is Diagnosis.Disease -> ScanPoint(scan.scannedAt, species, ScanOutcome.SICK, diagnosis.info.diseaseVi)
                    is Diagnosis.Healthy -> ScanPoint(scan.scannedAt, species, ScanOutcome.HEALTHY)
                    else -> ScanPoint(scan.scannedAt, species, ScanOutcome.UNDECIDED)
                }
            }
        }

    private fun observeDiseaseFound(): Flow<Boolean> = observeScanPoints()
        .map { points -> points.any { it.outcome == ScanOutcome.SICK } }
        .distinctUntilChanged()

    private val counts: Flow<AchievementStats> = combine(
        scanHistoryDao.observeCount(),
        scanHistoryDao.observeSpeciesNames(),
        careLogDao.observeCount(CareType.TREAT),
        careLogDao.observePhotoCount()
    ) { scanCount, species, treat, photos ->
        AchievementStats(scans = scanCount, distinctSpecies = species.size, treatLogs = treat, journalPhotos = photos)
    }

    override fun observeStats(): Flow<AchievementStats> =
        combine(counts, garden.observeGarden(), observeDiseaseFound(), observeStreak()) { c, plants, disease, streak ->
            c.copy(gardenSize = plants.size, diseaseFound = disease, longestStreak = streak.longest)
        }.distinctUntilChanged()

    override fun observeUnlocked(): Flow<Set<Badge>> =
        badgeDao.observeAll().map { rows -> rows.mapNotNull { Badge.fromId(it.id) }.toSet() }

    override fun observeBadges(): Flow<List<BadgeStatus>> =
        combine(observeStats(), badgeDao.observeAll()) { stats, rows ->
            val unlockedAt = rows.associate { it.id to it.unlockedAt }
            Badge.entries.map { BadgeStatus(it, unlockedAt[it.id], it.progress(stats)) }
        }

    override fun observeUnseen(): Flow<List<Badge>> = badgeDao.observeAll()
        .map { rows -> rows.filter { it.seenAt == null }.mapNotNull { Badge.fromId(it.id) } }
        .distinctUntilChanged()

    override suspend fun unlock(badges: List<Badge>) {
        val at = clock.millis()
        badgeDao.insertAll(badges.map { BadgeEntity(it.id, unlockedAt = at) })
    }

    override suspend fun markSeen(badges: List<Badge>) {
        badgeDao.markSeen(badges.map { it.id }, clock.millis())
    }
}
