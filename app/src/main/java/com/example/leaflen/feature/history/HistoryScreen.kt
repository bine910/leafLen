package com.example.leaflen.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.leaflen.core.common.ErrorType
import com.example.leaflen.ui.theme.ChipShape
import com.example.leaflen.ui.theme.LeafLenTheme
import com.example.leaflen.ui.theme.LeafLensTheme
import com.example.leaflen.ui.theme.MistDeep
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HistoryScreen(
    onOpen: (Long) -> Unit,
    onRetry: (Long) -> Unit,
    onScan: () -> Unit,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    HistoryContent(
        state = state,
        snackbar = snackbar,
        onOpen = onOpen,
        onRetry = onRetry,
        onScan = onScan,
        onFilter = viewModel::setFilter,
        onQuery = viewModel::setQuery,
        onDelete = { id ->
            viewModel.delete(id)
            scope.launch {
                // Snackbar cũ còn đang hiện thì tắt đi: nó trả Dismissed nên lần xoá trước được chốt
                snackbar.currentSnackbarData?.dismiss()
                when (snackbar.showSnackbar("Đã xoá lần quét", actionLabel = "Hoàn tác", duration = SnackbarDuration.Short)) {
                    SnackbarResult.ActionPerformed -> viewModel.undoDelete(id)
                    SnackbarResult.Dismissed -> viewModel.commitDelete(id)
                }
            }
        }
    )
}

/** Stateless để preview. */
@Composable
fun HistoryContent(
    state: HistoryUiState,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    onOpen: (Long) -> Unit = {},
    onRetry: (Long) -> Unit = {},
    onScan: () -> Unit = {},
    onFilter: (HistoryFilter) -> Unit = {},
    onQuery: (String) -> Unit = {},
    onDelete: (Long) -> Unit = {}
) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).statusBarsPadding()) {
        when (state) {
            HistoryUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            HistoryUiState.Empty -> EmptyHistory(onScan)
            is HistoryUiState.Ready -> Column(Modifier.fillMaxSize()) {
                Header(state, onQuery)
                Filters(state.filter, onFilter)
                if (state.sections.isEmpty()) {
                    Text(
                        "Không có lần quét phù hợp.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)
                    )
                } else {
                    ScanList(state, onOpen, onRetry, onDelete)
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

// ---------------------------------------------------------------- đầu màn

@Composable
private fun Header(state: HistoryUiState.Ready, onQuery: (String) -> Unit) {
    // Đang có chữ tìm thì mở sẵn ô tìm (quay lại tab vẫn thấy mình đang lọc)
    var searching by rememberSaveable { mutableStateOf(state.query.isNotEmpty()) }
    Row(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 12.dp).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (searching) {
            val focus = remember { FocusRequester() }
            LaunchedEffect(Unit) { focus.requestFocus() }
            OutlinedTextField(
                value = state.query,
                onValueChange = onQuery,
                placeholder = { Text("Tìm theo tên cây") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).focusRequester(focus)
            )
            IconButton(onClick = { onQuery(""); searching = false }) {
                Icon(Icons.Default.Close, contentDescription = "Đóng tìm kiếm")
            }
        } else {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Lịch sử", style = MaterialTheme.typography.titleLarge)
                Text(
                    "${state.total} lần quét",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable(onClickLabel = "Tìm trong lịch sử", role = Role.Button) { searching = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Search, contentDescription = "Tìm trong lịch sử", modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun Filters(current: HistoryFilter, onFilter: (HistoryFilter) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .horizontalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HistoryFilter.entries.forEach { filter ->
            val selected = filter == current
            Box(
                Modifier
                    .heightIn(min = 40.dp)
                    .clip(ChipShape)
                    .then(if (selected) Modifier.background(scheme.primary) else Modifier.border(1.dp, scheme.outline, ChipShape))
                    .semantics { this.selected = selected }
                    .clickable(role = Role.Tab) { onFilter(filter) }
                    .padding(horizontal = 15.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    filter.label,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) scheme.onPrimary else scheme.onSurface
                )
            }
        }
    }
}

// ---------------------------------------------------------------- danh sách

@Composable
private fun ScanList(
    state: HistoryUiState.Ready,
    onOpen: (Long) -> Unit,
    onRetry: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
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
                    Column(Modifier.animateItem()) {
                        if (i > 0) HorizontalDivider(color = MistDivider)
                        SwipeToDelete(onDelete = { onDelete(item.id) }) {
                            ScanRow(item, onOpen = { onOpen(item.id) }, onRetry = { onRetry(item.id) })
                        }
                    }
                }
            }
        }
        item(key = "hint") {
            Row(
                Modifier.fillMaxWidth().padding(top = 18.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    "Vuốt trái một dòng để xoá",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SwipeToDelete(onDelete: () -> Unit, content: @Composable () -> Unit) {
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) onDelete()
            value == SwipeToDismissBoxValue.EndToStart
        }
    )
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(15.dp))
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(end = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(Icons.Outlined.Delete, contentDescription = "Xoá", tint = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
    ) { content() }
}

@Composable
private fun ScanRow(item: HistoryItem, onOpen: () -> Unit, onRetry: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val ext = LeafLensTheme.extendedColors
    Row(
        Modifier
            .fillMaxWidth()
            .background(scheme.surface)
            .clickable(onClick = onOpen)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Thumbnail(item)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                item.title ?: "Chưa xác định",
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                fontWeight = FontWeight.SemiBold,
                color = if (item.title == null) scheme.onSurfaceVariant else scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    subtitle(item),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                when {
                    item.diseaseName != null -> Tag(item.diseaseName, SickBadge, ext.onWarningContainer)
                    item.inGarden -> Tag("Đã lưu", scheme.primaryContainer, scheme.onPrimaryContainer)
                }
            }
        }
        when {
            item.canRetry -> OutlinedButton(
                onClick = onRetry,
                shape = RoundedCornerShape(11.dp),
                contentPadding = PaddingValues(horizontal = 13.dp),
                modifier = Modifier.heightIn(min = 44.dp)
            ) {
                Text("Thử lại", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
            }
            item.score != null -> Text(
                "${(item.score * 100).toInt()}%",
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                fontWeight = FontWeight.Bold,
                color = scheme.primary
            )
        }
    }
}

@Composable
private fun Thumbnail(item: HistoryItem) {
    val background = when {
        item.isSick -> SickPhotoBackground
        item.title == null -> MistDeep
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    Box(
        Modifier.size(58.dp).clip(RoundedCornerShape(15.dp)).background(background),
        contentAlignment = Alignment.Center
    ) {
        // Icon lá nằm dưới: ảnh chưa đọc được vẫn có placeholder
        Icon(Icons.Outlined.Eco, contentDescription = null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), modifier = Modifier.size(28.dp))
        AsyncImage(
            model = File(item.imagePath),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun Tag(text: String, background: Color, color: Color) {
    Text(
        text,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.SemiBold,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.clip(ChipShape).background(background).padding(horizontal = 7.dp, vertical = 2.dp)
    )
}

private val SickBadge = Color(0xFFFDEFE2)
private val SickPhotoBackground = Color(0xFFF6E6D6)
private val MistDivider = Color(0xFFF0F4EF)

private val Time = DateTimeFormatter.ofPattern("HH:mm")

internal fun subtitle(item: HistoryItem, zone: ZoneId = ZoneId.systemDefault()): String {
    val time = Instant.ofEpochMilli(item.scannedAt).atZone(zone).format(Time)
    val reason = if (item.title == null) item.error?.let(::errorReason) else null
    return if (reason != null) "$time · $reason" else time
}

internal fun errorReason(error: ErrorType): String = when (error) {
    ErrorType.NO_NETWORK -> "mất mạng"
    ErrorType.QUOTA_EXCEEDED -> "hết lượt nhận dạng"
    ErrorType.TIMEOUT -> "quá thời gian chờ"
    ErrorType.NOT_FOUND -> "không nhận ra loài"
    ErrorType.UNAUTHORIZED, ErrorType.SERVER, ErrorType.UNKNOWN -> "lỗi dịch vụ"
}

/** "HÔM NAY", "HÔM QUA", "21 THÁNG 10", khác năm thì thêm năm. */
internal fun dayLabel(day: LocalDate, today: LocalDate): String = when (day) {
    today -> "HÔM NAY"
    today.minusDays(1) -> "HÔM QUA"
    else -> buildString {
        append("${day.dayOfMonth} THÁNG ${day.monthValue}")
        if (day.year != today.year) append(", ${day.year}")
    }
}

// ---------------------------------------------------------------- trống

@Composable
private fun EmptyHistory(onScan: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text("Lịch sử", style = MaterialTheme.typography.titleLarge)
            Text(
                "Chưa có lần quét nào",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)
        ) {
            Box(
                Modifier.size(168.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.History,
                    contentDescription = "Minh hoạ danh sách lịch sử còn trống",
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    modifier = Modifier.size(80.dp)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Chưa có lần quét nào",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                    textAlign = TextAlign.Center
                )
                Text(
                    "Mỗi lần bạn quét, ảnh và kết quả sẽ lưu lại ở đây để xem lại bất cứ lúc nào — kể cả khi mất mạng.",
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            Button(
                onClick = onScan,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 26.dp),
                modifier = Modifier.heightIn(min = 54.dp)
            ) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.size(9.dp))
                Text("Quét ngay", fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ---------------------------------------------------------------- preview

private val previewToday: LocalDate = LocalDate.of(2026, 10, 22)
private fun at(day: LocalDate, hour: Int, minute: Int) =
    day.atTime(hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

@Preview(name = "Lịch sử", widthDp = 390, heightDp = 844)
@Composable
private fun HistoryPreview() = LeafLenTheme {
    val yesterday = previewToday.minusDays(1)
    HistoryContent(
        HistoryUiState.Ready(
            sections = listOf(
                HistorySection(
                    previewToday,
                    listOf(
                        HistoryItem(1, "", at(previewToday, 21, 14), "Trầu bà lá xẻ", "Monstera deliciosa", 0.94f, "Đốm lá", true, null),
                        HistoryItem(2, "", at(previewToday, 9, 2), "Lưỡi hổ", "Dracaena trifasciata", 0.97f, null, true, null)
                    )
                ),
                HistorySection(
                    yesterday,
                    listOf(
                        HistoryItem(3, "", at(yesterday, 18, 40), null, null, null, null, true, ErrorType.NO_NETWORK),
                        HistoryItem(4, "", at(yesterday, 11, 8), "Kim tiền", "Zamioculcas zamiifolia", 0.92f, null, false, null)
                    )
                )
            ),
            total = 4,
            filter = HistoryFilter.ALL,
            query = "",
            today = previewToday
        )
    )
}

@Preview(name = "Lịch sử trống", widthDp = 390, heightDp = 844)
@Composable
private fun EmptyHistoryPreview() = LeafLenTheme { HistoryContent(HistoryUiState.Empty) }
