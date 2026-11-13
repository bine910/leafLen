package com.example.leaflen.feature.garden

import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderNoteTest {
    @Test
    fun noteMatchesHowTheAlarmWillActuallyFire() {
        assertEquals(
            "Nhắc đúng giờ đã chọn. Trễ lịch thì LeafLens nhắc lại mỗi ngày cùng giờ cho tới khi bạn tưới.",
            noteText(askNotifications = false, exactAlarms = true)
        )
        assertEquals(
            "Nhắc có thể trễ tới 10 phút. Trễ lịch thì LeafLens nhắc lại mỗi ngày cùng giờ cho tới khi bạn tưới.",
            noteText(askNotifications = false, exactAlarms = false)
        )
        assertEquals(
            "LeafLens sẽ xin quyền gửi thông báo khi bạn lưu. Nhắc đúng giờ đã chọn.",
            noteText(askNotifications = true, exactAlarms = true)
        )
    }
}
