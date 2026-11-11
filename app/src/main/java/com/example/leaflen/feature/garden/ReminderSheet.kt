package com.example.leaflen.feature.garden

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.example.leaflen.ui.theme.LeafLensTheme
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.leaflen.domain.model.Region
import com.example.leaflen.domain.model.Reminders

/** Một lựa chọn "Lặp lại mỗi": [days] null = theo gợi ý của loài (giãn theo mùa). */
private data class Repeat(val label: String, val days: Int?)

/** Hai mốc cố định đứng cạnh gợi ý, tránh trùng với chính số gợi ý. */
internal fun repeatPresets(suggested: Int?): List<Int> =
    listOf(3, 5, 7, 14).filter { it != suggested }.take(if (suggested == null) 3 else 2)

/**
 * Artboard Reminder. Lưu thì ViewModel ghi DB, ReminderSync hẹn lại báo thức; bật nhắc mà chưa có quyền
 * thông báo thì xin quyền ngay lúc lưu như thiết kế hứa.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReminderSheet(
    state: GardenPlantUiState.Ready,
    notificationsEnabled: Boolean,
    onRequestNotifications: () -> Unit,
    exactAlarms: Boolean,
    onRequestExactAlarms: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (enabled: Boolean, waterDays: Int?, minuteOfDay: Int) -> Unit,
    onRegion: (Region) -> Unit
) {
    val plant = state.plant
    val suggested = state.suggestedDays
    val options = buildList {
        if (suggested != null) add(Repeat("Gợi ý\n$suggested ngày", null))
        repeatPresets(suggested).forEach { add(Repeat("$it ngày", it)) }
    }

    var enabled by rememberSaveable { mutableStateOf(plant.reminderEnabled) }
    // Đang dùng số tự đặt không nằm trong các mốc thì mở sẵn ô "Khác"
    val custom = plant.customWaterDays
    var other by rememberSaveable {
        mutableStateOf(custom != null && options.none { it.days == custom } || custom == null && suggested == null)
    }
    var chosen by rememberSaveable { mutableStateOf(custom) }
    var otherText by rememberSaveable { mutableStateOf(custom?.takeIf { other }?.toString().orEmpty()) }
    var minute by rememberSaveable { mutableIntStateOf(plant.reminderMinuteOfDay) }
    var pickingTime by rememberSaveable { mutableStateOf(false) }

    val range = GardenPlantViewModel.WATER_DAYS_RANGE
    val otherDays = otherText.toIntOrNull()
    val otherError = other && otherText.isNotEmpty() && (otherDays == null || otherDays !in range)
    val waterDays = if (other) otherDays else chosen
    // Không có gợi ý của loài thì bắt buộc phải có một số ngày
    val canSave = !otherError && (waterDays != null || suggested != null) && !(other && otherDays == null)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Header(plant.nickname, suggested, state.seasonStretched)

            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    .clickable(role = Role.Switch) { enabled = !enabled }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Bật nhắc nhở", style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp), modifier = Modifier.weight(1f))
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }

            Section("Lặp lại mỗi") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { option ->
                        Choice(option.label, selected = !other && chosen == option.days, Modifier.weight(1f)) {
                            other = false; chosen = option.days
                        }
                    }
                    Choice("Khác", selected = other, Modifier.weight(1f)) { other = true }
                }
                if (other) {
                    OutlinedTextField(
                        value = otherText,
                        onValueChange = { value -> otherText = value.filter(Char::isDigit).take(2) },
                        label = { Text("Số ngày giữa hai lần tưới") },
                        isError = otherError,
                        supportingText = if (otherError) {
                            { Text("Nhập từ ${range.first} đến ${range.last} ngày") }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Section("Giờ nhắc") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                        .clickable(onClickLabel = "Đổi giờ nhắc", role = Role.Button) { pickingTime = true }
                        .heightIn(min = 54.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Text(Reminders.formatTime(minute), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
                }
            }

            // Không có hộp thoại xin quyền báo thức chính xác: chỉ mở được trang Cài đặt (planv4 9.39)
            if (enabled && !exactAlarms) ExactAlarmRow(onRequestExactAlarms)

            // Hệ số mùa cần biết miền; chưa có Onboarding nên cho đổi ở đây (mặc định miền Bắc)
            if (suggested != null) {
                Section("Khí hậu nơi bạn ở") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Choice("Miền Bắc", selected = state.region == Region.NORTH, Modifier.weight(1f)) { onRegion(Region.NORTH) }
                        Choice("Miền Nam", selected = state.region == Region.SOUTH, Modifier.weight(1f)) { onRegion(Region.SOUTH) }
                    }
                }
            }

            Note(noteText(askNotifications = enabled && !notificationsEnabled, exactAlarms = exactAlarms))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                ) { Text("Huỷ", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface) }
                Button(
                    onClick = {
                        onSave(enabled, waterDays, minute)
                        if (enabled && !notificationsEnabled) onRequestNotifications()
                    },
                    enabled = canSave,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.3f).heightIn(min = 52.dp)
                ) { Text("Lưu lịch nhắc", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }

    if (pickingTime) {
        val picker = rememberTimePickerState(initialHour = minute / 60, initialMinute = minute % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            title = { Text("Giờ nhắc") },
            text = { TimePicker(state = picker) },
            confirmButton = {
                TextButton(onClick = { minute = picker.hour * 60 + picker.minute; pickingTime = false }) { Text("Chọn") }
            },
            dismissButton = { TextButton(onClick = { pickingTime = false }) { Text("Huỷ") } }
        )
    }
}

@Composable
private fun Header(nickname: String, suggested: Int?, stretched: Boolean) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Nhắc tưới nước", style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp))
            Text(
                when {
                    suggested == null -> "$nickname · loài này chưa có hướng dẫn tưới"
                    stretched -> "$nickname · gợi ý $suggested ngày, đã giãn cho mùa lạnh"
                    else -> "$nickname · gợi ý $suggested ngày cho loài này"
                },
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp), fontWeight = FontWeight.SemiBold, color = SectionLabel)
        content()
    }
}

private val SectionLabel = androidx.compose.ui.graphics.Color(0xFF3D4F42)

@Composable
internal fun Choice(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .heightIn(min = 46.dp)
            .clip(shape)
            .then(
                if (selected) Modifier.background(scheme.primaryContainer).border(2.dp, scheme.primary, shape)
                else Modifier.border(1.dp, scheme.outline, shape)
            )
            .semantics { this.selected = selected }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontSize = 14.sp,
            lineHeight = 17.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

/** Câu ghi chú cuối bảng: nói đúng cách báo thức sẽ kêu (đúng giờ hay trễ tới 10 phút). */
internal fun noteText(askNotifications: Boolean, exactAlarms: Boolean): String {
    val timing = if (exactAlarms) "Nhắc đúng giờ đã chọn." else "Nhắc có thể trễ tới 10 phút."
    return if (askNotifications) "LeafLens sẽ xin quyền gửi thông báo khi bạn lưu. $timing"
    else "$timing Trễ lịch thì LeafLens nhắc lại mỗi ngày cùng giờ cho tới khi bạn tưới."
}

@Composable
private fun ExactAlarmRow(onEnable: () -> Unit) {
    val ext = LeafLensTheme.extendedColors
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ext.warningContainer)
            .border(1.dp, ext.warningBorder, shape)
            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.Outlined.AlarmOn, contentDescription = null, tint = ext.onWarningContainer, modifier = Modifier.size(19.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Nhắc đúng giờ", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = ext.onWarningContainer)
            Text(
                "Chưa bật nên nhắc có thể trễ tới 10 phút",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = ext.onWarningContainer
            )
        }
        TextButton(onClick = onEnable) {
            Text("Bật", fontWeight = FontWeight.SemiBold, color = ext.onWarningContainer)
        }
    }
}

@Composable
private fun Note(text: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 13.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 17.sp), color = SectionLabel)
    }
}
