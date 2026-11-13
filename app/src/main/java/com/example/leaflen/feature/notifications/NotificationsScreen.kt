package com.example.leaflen.feature.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.leaflen.core.ui.dayLabel
import com.example.leaflen.ui.theme.ButtonShape
import com.example.leaflen.ui.theme.ChipShape
import com.example.leaflen.ui.theme.LeafLenTheme
import com.example.leaflen.ui.theme.LeafLensTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onPlant: (Long) -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    NotificationsContent(state, onBack = onBack, onPlant = onPlant, onWater = viewModel::water)
}

/** Stateless để preview. */
@Composable
fun NotificationsContent(
    state: NotificationsUiState,
    onBack: () -> Unit = {},
    onPlant: (Long) -> Unit = {},
    onWater: (Long) -> Unit = {}
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            Modifier.padding(start = 8.dp, end = 20.dp, top = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
            }
            Text("Thông báo", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 4.dp))
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (state) {
                NotificationsUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                NotificationsUiState.Empty -> EmptyNotifications(Modifier.align(Alignment.Center))
                is NotificationsUiState.Ready -> NotificationList(state, onPlant, onWater)
            }
        }
    }
}

@Composable
private fun NotificationList(state: NotificationsUiState.Ready, onPlant: (Long) -> Unit, onWater: (Long) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
        state.sections.forEachIndexed { index, section ->
            item(key = "day-${section.day}") {
                Text(
                    dayLabel(section.day, state.today),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp, letterSpacing = 0.7.sp),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = if (index == 0) 4.dp else 14.dp, bottom = 2.dp)
                )
            }
            section.items.forEachIndexed { i, item ->
                item(key = item.id) {
                    Column {
                        if (i > 0) HorizontalDivider(color = Divider)
                        NotificationRow(item, onClick = { onPlant(item.plantId) }, onWater = { onWater(item.plantId) })
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(item: NotificationItem, onClick: () -> Unit, onWater: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Box {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(scheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.WaterDrop, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(21.dp))
            }
            if (item.isNew) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(scheme.surface)
                        .padding(1.5.dp)
                        .clip(CircleShape)
                        .background(LeafLensTheme.extendedColors.warning)
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                item.title,
                fontSize = 14.5.sp,
                fontWeight = if (item.isNew) FontWeight.Bold else FontWeight.SemiBold
            )
            Text(
                "${time(item.postedAt)} · ${item.text}",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = scheme.onSurfaceVariant
            )
            StatusLine(item.status)
        }
        if ((item.status as? NotificationStatus.Pending)?.canWater == true) {
            Button(
                onClick = onWater,
                shape = ButtonShape,
                colors = ButtonDefaults.buttonColors(containerColor = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier.heightIn(min = 44.dp)
            ) {
                Text("Tưới", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun StatusLine(status: NotificationStatus) {
    val scheme = MaterialTheme.colorScheme
    val ext = LeafLensTheme.extendedColors
    val (text, colors) = when (status) {
        is NotificationStatus.Watered ->
            (status.at?.let { "Đã tưới ${dateTime(it)}" } ?: "Đã tưới") to (scheme.primaryContainer to scheme.onPrimaryContainer)
        is NotificationStatus.Snoozed -> "Đã hoãn tới ${dateTime(status.until)}" to (scheme.surfaceVariant to scheme.onSurfaceVariant)
        is NotificationStatus.Pending -> "Chưa tưới" to (PendingBadge to ext.onWarningContainer)
        NotificationStatus.None -> return
    }
    Text(
        text,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.SemiBold,
        style = MaterialTheme.typography.labelSmall,
        color = colors.second,
        modifier = Modifier.padding(top = 2.dp).clip(ChipShape).background(colors.first).padding(horizontal = 7.dp, vertical = 2.dp)
    )
}

@Composable
private fun EmptyNotifications(modifier: Modifier) {
    Column(
        modifier.padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            Modifier.size(120.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.NotificationsNone,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                modifier = Modifier.size(56.dp)
            )
        }
        Text("Chưa có thông báo nào", style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp), textAlign = TextAlign.Center)
        Text(
            "Khi tới lịch tưới, LeafLens sẽ nhắc bạn và lưu lại ở đây trong 30 ngày.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

private val Divider = Color(0xFFF0F4EF)
private val PendingBadge = Color(0xFFFDEFE2)
private val Time = DateTimeFormatter.ofPattern("HH:mm")
private val DayTime = DateTimeFormatter.ofPattern("HH:mm dd/MM")

private fun time(at: Long): String = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).format(Time)

/** "lúc 09:12" hôm nay, "09:12 08/11" ngày khác. */
private fun dateTime(at: Long): String {
    val dt = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault())
    return if (dt.toLocalDate() == LocalDate.now()) "lúc ${dt.format(Time)}" else dt.format(DayTime)
}

// ---------------------------------------------------------------- preview

@Preview(name = "Thông báo", widthDp = 390, heightDp = 844)
@Composable
private fun NotificationsPreview() = LeafLenTheme {
    val today = LocalDate.of(2026, 11, 10)
    fun at(day: LocalDate, h: Int) = day.atTime(h, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    NotificationsContent(
        NotificationsUiState.Ready(
            sections = listOf(
                NotificationSection(
                    today,
                    listOf(
                        NotificationItem(1, 1, "Đến lúc tưới Trầu bà", "Đã trễ 1 ngày · lịch mỗi 5 ngày", at(today, 8), true, NotificationStatus.Pending(true)),
                        NotificationItem(2, 2, "Đến lúc tưới Lưỡi hổ", "Hôm nay tới lịch tưới · mỗi 14 ngày", at(today, 8), true, NotificationStatus.Watered(at(today, 9)))
                    )
                ),
                NotificationSection(
                    today.minusDays(1),
                    listOf(NotificationItem(3, 1, "Đến lúc tưới Trầu bà", "Hôm nay tới lịch tưới · mỗi 5 ngày", at(today.minusDays(1), 8), false, NotificationStatus.Pending(false)))
                )
            ),
            today = today
        )
    )
}

@Preview(name = "Thông báo trống", widthDp = 390, heightDp = 844)
@Composable
private fun NotificationsEmptyPreview() = LeafLenTheme { NotificationsContent(NotificationsUiState.Empty) }
