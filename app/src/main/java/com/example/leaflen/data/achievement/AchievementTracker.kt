package com.example.leaflen.data.achievement

import android.util.Log
import com.example.leaflen.domain.model.Badge
import com.example.leaflen.domain.repository.AchievementRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Một chỗ duy nhất mở huy hiệu: theo dõi số liệu trong DB suốt vòng đời app, đủ điều kiện thì ghi
 * vào bảng badges. Màn nào làm gì (quét, thêm cây, tưới…) cũng không phải tự nhớ gọi.
 * Lần chạy đầu sau khi cập nhật app sẽ mở một lượt mọi huy hiệu đã đủ điều kiện.
 */
@Singleton
class AchievementTracker @Inject constructor(
    private val achievements: AchievementRepository
) {
    fun start(scope: CoroutineScope) {
        scope.launch {
            combine(achievements.observeStats(), achievements.observeUnlocked()) { stats, unlocked ->
                Badge.newlyMet(stats, unlocked)
            }
                .catch { Log.e("LeafLensBadges", "Badge tracking failed", it) }
                .collectLatest { met -> if (met.isNotEmpty()) achievements.unlock(met) }
        }
    }
}
