package com.example.leaflen.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.leaflen.domain.repository.QuotaRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject

class QuotaRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context
) : QuotaRepository {

    private val prefs: SharedPreferences = context.getSharedPreferences("quota", Context.MODE_PRIVATE)

    override val remainingToday: Flow<Int?> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_REMAINING || key == KEY_DAY) trySend(read())
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        send(read())
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()

    override suspend fun record(remaining: Int) = withContext(Dispatchers.IO) {
        prefs.edit()
            .putInt(KEY_REMAINING, remaining.coerceAtLeast(0))
            .putLong(KEY_DAY, LocalDate.now().toEpochDay())
            .commit()
        Unit
    }

    private fun read(): Int? =
        if (prefs.getLong(KEY_DAY, -1) == LocalDate.now().toEpochDay()) prefs.getInt(KEY_REMAINING, 0) else null

    private companion object {
        const val KEY_REMAINING = "remaining"
        const val KEY_DAY = "epoch_day"
    }
}
