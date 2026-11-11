package com.example.leaflen.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.leaflen.domain.model.Region
import com.example.leaflen.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Vài khoá cài đặt nên dùng SharedPreferences, chưa đáng thêm DataStore. */
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context
) : SettingsRepository {

    private val prefs: SharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    override val region: Flow<Region> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_REGION) trySend(readRegion())
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        send(readRegion())
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()

    override suspend fun setRegion(region: Region) = withContext(Dispatchers.IO) {
        prefs.edit().putString(KEY_REGION, region.name).commit()
        Unit
    }

    // SharedPreferences đã nạp sẵn trong bộ nhớ sau lần đọc đầu: gọi trên main thread lúc dựng Activity được
    override fun isOnboardingDone(): Boolean = prefs.getBoolean(KEY_ONBOARDING_DONE, false)

    override suspend fun completeOnboarding() = withContext(Dispatchers.IO) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, true).commit()
        Unit
    }

    private fun readRegion(): Region =
        prefs.getString(KEY_REGION, null)?.let { name -> Region.entries.firstOrNull { it.name == name } } ?: Region.NORTH

    private companion object {
        const val KEY_REGION = "region"
        const val KEY_ONBOARDING_DONE = "onboarding_done"
    }
}
