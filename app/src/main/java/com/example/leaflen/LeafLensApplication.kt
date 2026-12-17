package com.example.leaflen

import android.app.Application
import android.util.Log
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.example.leaflen.data.achievement.AchievementTracker
import com.example.leaflen.data.reminder.ReminderNotifications
import com.example.leaflen.data.reminder.ReminderSync
import com.example.leaflen.data.repository.SeedRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import javax.inject.Inject

@HiltAndroidApp
class LeafLensApplication : Application(), SingletonImageLoader.Factory {

    @Inject lateinit var seedRepository: SeedRepository
    @Inject lateinit var reminderNotifications: ReminderNotifications
    @Inject lateinit var reminderSync: ReminderSync
    @Inject lateinit var achievementTracker: AchievementTracker

    private val appScope = CoroutineScope(SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        reminderNotifications.createChannel()
        reminderSync.start(appScope)
        achievementTracker.start(appScope)
        // UI đọc DB qua Flow nên tự cập nhật khi seed xong
        appScope.launch {
            runCatching { seedRepository.seedIfNeeded() }
                .onFailure { Log.e("LeafLensSeed", "Seed failed", it) }
        }
    }

    /**
     * Ảnh seed lấy từ thumb.wikimedia.org, nơi trả 403 cho User-Agent mặc định "okhttp/x"
     * (chính sách UA của Wikimedia). Gắn UA riêng của app cho mọi request ảnh của Coil.
     */
    override fun newImageLoader(context: PlatformContext): ImageLoader {
        val client = OkHttpClient.Builder()
            .addNetworkInterceptor { chain ->
                chain.proceed(chain.request().newBuilder().header("User-Agent", USER_AGENT).build())
            }
            .build()
        return ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { client })) }
            .build()
    }

    private companion object {
        val USER_AGENT = "LeafLens/${BuildConfig.VERSION_NAME} (Android app)"
    }
}
