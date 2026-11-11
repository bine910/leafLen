package com.example.leaflen.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Chạy trên file "settings" thật của app: giữ lại giá trị cũ của cờ và trả lại sau test, để chạy
 * bằng am instrument trên máy đang dùng không làm Onboarding hiện lại (hoặc mất đi).
 */
@RunWith(AndroidJUnit4::class)
class SettingsRepositoryTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private var saved: Boolean? = null

    @Before
    fun saveFlag() {
        saved = if (prefs.contains(KEY)) prefs.getBoolean(KEY, false) else null
        prefs.edit().remove(KEY).commit()
    }

    @After
    fun restoreFlag() {
        prefs.edit().apply { saved?.let { putBoolean(KEY, it) } ?: remove(KEY) }.commit()
    }

    @Test
    fun onboardingFlagPersistsAcrossInstances() = runBlocking {
        assertFalse(SettingsRepositoryImpl(context).isOnboardingDone())
        SettingsRepositoryImpl(context).completeOnboarding()
        // Bản mới đọc lại từ file, như lần mở app sau
        assertTrue(SettingsRepositoryImpl(context).isOnboardingDone())
    }

    private companion object {
        const val KEY = "onboarding_done"
    }
}
