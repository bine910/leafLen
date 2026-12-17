package com.example.leaflen.feature.badges

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Yard
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.leaflen.domain.model.Badge

/** Biểu tượng của từng huy hiệu; dùng chung cho màn Huy hiệu và hộp chúc mừng. */
val Badge.icon: ImageVector
    get() = when (this) {
        Badge.FIRST_SCAN -> Icons.Outlined.CameraAlt
        Badge.FIRST_PLANT -> Icons.Outlined.Eco
        Badge.SMALL_GARDEN -> Icons.Outlined.Yard
        Badge.BOTANIST -> Icons.Outlined.MenuBook
        Badge.PLANT_DOCTOR -> Icons.Outlined.MedicalServices
        Badge.HEALER -> Icons.Outlined.Healing
        Badge.PHOTO_JOURNAL -> Icons.Outlined.PhotoLibrary
        Badge.STREAK_3, Badge.STREAK_7, Badge.STREAK_30 -> Icons.Outlined.LocalFireDepartment
    }
