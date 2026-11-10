package com.example.leaflen.data.repository

import com.example.leaflen.data.local.dao.NotificationLogDao
import com.example.leaflen.data.local.entity.NotificationLogEntity
import com.example.leaflen.domain.repository.NotificationEntry
import com.example.leaflen.domain.repository.NotificationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class NotificationRepositoryImpl @Inject constructor(
    private val dao: NotificationLogDao
) : NotificationRepository {

    override fun observeAll(): Flow<List<NotificationEntry>> = dao.observeAll().map { rows ->
        rows.map { NotificationEntry(it.id, it.myPlantId, it.title, it.text, it.postedAt, it.readAt != null) }
    }

    override fun observeUnreadCount(): Flow<Int> = dao.observeUnreadCount()

    override suspend fun record(plantId: Long, title: String, text: String, at: Long) {
        dao.insert(NotificationLogEntity(myPlantId = plantId, title = title, text = text, postedAt = at))
        dao.deleteOlderThan(at - TimeUnit.DAYS.toMillis(NotificationRepository.RETENTION_DAYS.toLong()))
    }

    override suspend fun markAllRead(at: Long) = dao.markAllRead(at)
}
