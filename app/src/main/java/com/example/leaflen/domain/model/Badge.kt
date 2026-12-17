package com.example.leaflen.domain.model

/**
 * Huy hiệu (F6.2, planv4 9.44). [id] là khoá lưu trong bảng badges: đổi là mất huy hiệu đã mở.
 *
 * @param target mức cần đạt của [progress]
 * @param unit đơn vị cho dòng tiến độ "3/5 cây"; null = huy hiệu một lần, không hiện tiến độ
 */
enum class Badge(
    val id: String,
    val title: String,
    val condition: String,
    val target: Int,
    val unit: String?
) {
    FIRST_SCAN("first_scan", "Lần quét đầu tiên", "Quét một chiếc lá", 1, null),
    FIRST_PLANT("first_plant", "Cây đầu tiên", "Thêm một cây vào vườn", 1, null),
    SMALL_GARDEN("small_garden", "Khu vườn nhỏ", "Có 5 cây cùng lúc trong vườn", 5, "cây"),
    BOTANIST("botanist", "Nhà thực vật học", "Quét được 10 loài khác nhau", 10, "loài"),
    PLANT_DOCTOR("plant_doctor", "Bác sĩ cây", "Phát hiện bệnh lần đầu", 1, null),
    HEALER("healer", "Chữa lành", "Ghi nhật ký chữa bệnh lần đầu", 1, null),
    PHOTO_JOURNAL("photo_journal", "Nhật ký ảnh", "Thêm 5 ảnh vào nhật ký cây", 5, "ảnh"),
    STREAK_3("streak_3", "Chuỗi 3 ngày", "Chăm cây đúng lịch 3 ngày liền", 3, "ngày"),
    STREAK_7("streak_7", "Chuỗi 7 ngày", "Chăm cây đúng lịch 7 ngày liền", 7, "ngày"),
    STREAK_30("streak_30", "Chuỗi 30 ngày", "Chăm cây đúng lịch 30 ngày liền", 30, "ngày");

    /** Giá trị hiện tại so với [target], chưa chặn trên. */
    fun progress(stats: AchievementStats): Int = when (this) {
        FIRST_SCAN -> stats.scans
        FIRST_PLANT, SMALL_GARDEN -> stats.gardenSize
        BOTANIST -> stats.distinctSpecies
        PLANT_DOCTOR -> if (stats.diseaseFound) 1 else 0
        HEALER -> stats.treatLogs
        PHOTO_JOURNAL -> stats.journalPhotos
        STREAK_3, STREAK_7, STREAK_30 -> stats.longestStreak
    }

    fun isMet(stats: AchievementStats): Boolean = progress(stats) >= target

    companion object {
        fun fromId(id: String): Badge? = entries.firstOrNull { it.id == id }

        /** Huy hiệu đã đủ điều kiện mà chưa mở. */
        fun newlyMet(stats: AchievementStats, unlocked: Set<Badge>): List<Badge> =
            entries.filter { it !in unlocked && it.isMet(stats) }
    }
}

/**
 * Số liệu để xét huy hiệu. [gardenSize] là số cây hiện có: huy hiệu đã mở thì giữ mãi, nên xoá
 * bớt cây không làm mất "Khu vườn nhỏ".
 */
data class AchievementStats(
    val scans: Int = 0,
    val gardenSize: Int = 0,
    val distinctSpecies: Int = 0,
    val diseaseFound: Boolean = false,
    val treatLogs: Int = 0,
    val journalPhotos: Int = 0,
    val longestStreak: Int = 0
)

/** Một huy hiệu kèm trạng thái để hiện ở màn Huy hiệu; [unlockedAt] null = chưa mở. */
data class BadgeStatus(val badge: Badge, val unlockedAt: Long?, val progress: Int) {
    val unlocked: Boolean get() = unlockedAt != null
}
