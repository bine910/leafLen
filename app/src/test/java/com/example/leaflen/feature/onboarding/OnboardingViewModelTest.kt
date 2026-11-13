package com.example.leaflen.feature.onboarding

import com.example.leaflen.domain.model.Region
import com.example.leaflen.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    private class FakeSettings : SettingsRepository {
        override val region = MutableStateFlow(Region.NORTH)
        var done = false
        override suspend fun setRegion(region: Region) { this.region.value = region }
        override fun isOnboardingDone() = done
        override suspend fun completeOnboarding() { done = true }
    }

    @Test
    fun choosingRegionSavesImmediately() = runTest {
        val settings = FakeSettings()
        val vm = OnboardingViewModel(settings)
        backgroundScope.launch { vm.region.collect {} }
        advanceUntilIdle()
        assertEquals(Region.NORTH, vm.region.value)

        vm.setRegion(Region.SOUTH)
        advanceUntilIdle()
        assertEquals(Region.SOUTH, settings.region.value)
        assertEquals(Region.SOUTH, vm.region.value)
        assertFalse("Chọn miền chưa phải là xong Onboarding", settings.done)
    }

    @Test
    fun finishMarksDoneBeforeNavigating() = runTest {
        val settings = FakeSettings()
        val vm = OnboardingViewModel(settings)
        var doneWhenNavigated: Boolean? = null
        vm.finish { doneWhenNavigated = settings.done }
        advanceUntilIdle()
        // Cờ phải ghi xong trước khi chuyển màn: tắt app ngay sau đó cũng không thấy Onboarding lại
        assertEquals(true, doneWhenNavigated)
    }

    @Test
    fun skipKeepsDefaultRegion() = runTest {
        val settings = FakeSettings()
        OnboardingViewModel(settings).finish {}
        advanceUntilIdle()
        assertTrue(settings.done)
        assertEquals(Region.NORTH, settings.region.value)
    }
}
