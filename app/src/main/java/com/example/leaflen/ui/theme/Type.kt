package com.example.leaflen.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.leaflen.R

// Be Vietnam Pro đóng gói trong res/font (OFL, giấy phép ở assets/licenses) để chạy offline
val BeVietnamPro = FontFamily(
    Font(R.font.be_vietnam_pro_regular, FontWeight.Normal),
    Font(R.font.be_vietnam_pro_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.be_vietnam_pro_medium, FontWeight.Medium),
    Font(R.font.be_vietnam_pro_semibold, FontWeight.SemiBold),
    Font(R.font.be_vietnam_pro_bold, FontWeight.Bold)
)

private val Default = Typography()

private fun TextStyle.vn() = copy(fontFamily = BeVietnamPro)

// Cỡ chữ theo các artboard: tiêu đề màn 22–24, h2 16, thân 13.5–15, nhãn 11–12
val Typography = Typography(
    displayLarge = Default.displayLarge.vn(),
    displayMedium = Default.displayMedium.vn(),
    displaySmall = Default.displaySmall.vn(),
    headlineLarge = Default.headlineLarge.vn(),
    headlineMedium = Default.headlineMedium.vn(),
    headlineSmall = Default.headlineSmall.vn().copy(
        fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 28.sp, letterSpacing = (-0.02).em
    ),
    titleLarge = Default.titleLarge.vn().copy(
        fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.015).em
    ),
    titleMedium = Default.titleMedium.vn().copy(
        fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = (-0.01).em
    ),
    titleSmall = Default.titleSmall.vn().copy(
        fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp
    ),
    bodyLarge = Default.bodyLarge.vn().copy(fontSize = 15.sp, lineHeight = 23.sp, letterSpacing = 0.sp),
    bodyMedium = Default.bodyMedium.vn().copy(fontSize = 13.5.sp, lineHeight = 21.sp, letterSpacing = 0.sp),
    bodySmall = Default.bodySmall.vn().copy(fontSize = 12.sp, lineHeight = 17.sp, letterSpacing = 0.sp),
    labelLarge = Default.labelLarge.vn().copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 0.sp),
    labelMedium = Default.labelMedium.vn().copy(fontSize = 12.sp, letterSpacing = 0.sp),
    labelSmall = Default.labelSmall.vn().copy(fontSize = 11.sp, letterSpacing = 0.01.em)
)
