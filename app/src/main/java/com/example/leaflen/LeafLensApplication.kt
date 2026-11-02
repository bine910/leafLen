package com.example.leaflen

import android.app.Application
import android.util.Log
import com.example.leaflen.data.repository.SeedRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class LeafLensApplication : Application() {

    @Inject lateinit var seedRepository: SeedRepository

    private val appScope = CoroutineScope(SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        // UI đọc DB qua Flow nên tự cập nhật khi seed xong
        appScope.launch {
            runCatching { seedRepository.seedIfNeeded() }
                .onFailure { Log.e("LeafLensSeed", "Seed failed", it) }
        }
    }
}
