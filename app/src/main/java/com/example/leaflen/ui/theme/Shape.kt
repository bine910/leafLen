package com.example.leaflen.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Ghi chú n1: R16 card · R12 nút · R28 FAB · R999 chip
val Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/** Button của Material 3 mặc định bo tròn hẳn; thiết kế dùng R12 nên truyền shape này vào. */
val ButtonShape = RoundedCornerShape(12.dp)
val ChipShape = RoundedCornerShape(percent = 50)
