package com.example.leaflen.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.leaflen.domain.model.DiseaseInfo

/** Nội dung bottom sheet "Xem cách xử lý" (artboard 05i), dùng ở màn Kết quả và Chi tiết cây. */
@Composable
fun TreatmentSheet(info: DiseaseInfo) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(info.diseaseVi, style = MaterialTheme.typography.titleLarge)
            Text(
                listOfNotNull(info.plantVi, info.agent, severityText(info.severity)).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SheetSection("Triệu chứng", info.symptoms)
        SheetSection("Cách xử lý", info.treatment)
        SheetSection("Phòng ngừa", info.prevention)
        Text(
            "Thông tin tham khảo, không thay thế tư vấn của cán bộ bảo vệ thực vật.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SheetSection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}

fun severityText(severity: String) = when (severity) {
    "low" -> "Mức độ nhẹ"
    "medium" -> "Mức độ vừa"
    "high" -> "Mức độ nặng"
    else -> "Chưa rõ mức độ"
}
