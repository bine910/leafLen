package com.example.leaflen.feature.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
import com.example.leaflen.domain.model.Badge
import com.example.leaflen.domain.model.BadgeStatus
import com.example.leaflen.domain.model.CareType
import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.stats.ActivityStats
import com.example.leaflen.domain.stats.Bar
import com.example.leaflen.domain.stats.OnTimeRate
import com.example.leaflen.domain.stats.PlantProgress
import com.example.leaflen.domain.stats.ScanStats
import com.example.leaflen.domain.stats.StatsRange
import com.example.leaflen.domain.streak.DayStatus
import com.example.leaflen.domain.streak.StreakState
import com.example.leaflen.feature.badges.icon
import com.example.leaflen.feature.garden.PlantPhoto
import com.example.leaflen.ui.theme.ChipShape
import com.example.leaflen.ui.theme.LeafLenTheme
import com.example.leaflen.ui.theme.LeafLensTheme
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun ProgressScreen(
    onBack: () -> Unit,
    onPlant: (Long) -> Unit,
    viewModel: ProgressViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProgressContent(
        state,
        scrollToBadges = viewModel.scrollToBadges,
        onBack = onBack,
        onPlant = onPlant,
        onRange = viewModel::selectRange,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth
    )
}

/** Stateless để preview. Không có artboard: bám kiểu chữ, màu, bo góc của các màn đã dựng (planv4 9.45). */
@Composable
fun ProgressContent(
    state: ProgressUiState,
    scrollToBadges: Boolean = false,
    onBack: () -> Unit = {},
    onPlant: (Long) -> Unit = {},
    onRange: (StatsRange) -> Unit = {},
    onPreviousMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {}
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
            Text("Tiến trình", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 4.dp))
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (state) {
                ProgressUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                is ProgressUiState.Ready -> ProgressList(state, scrollToBadges, onPlant, onRange, onPreviousMonth, onNextMonth)
            }
        }
    }
}

@Composable
private fun ProgressList(
    state: ProgressUiState.Ready,
    scrollToBadges: Boolean,
    onPlant: (Long) -> Unit,
    onRange: (StatsRange) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val listState = rememberLazyListState()
    var scrolled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(scrollToBadges) {
        if (scrollToBadges && !scrolled) {
            listState.scrollToItem(BADGES_HEADER_INDEX)
            scrolled = true
        }
    }
    val hasGarden = state.streak.hasGarden
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Thứ tự cố định: BADGES_HEADER_INDEX trỏ vào tiêu đề huy hiệu
        item(key = "streak") { StreakSummary(state.streak) }
        item(key = "calendar") { CalendarCard(state.calendar, hasGarden, onPreviousMonth, onNextMonth) }
        item(key = "range") { RangeChips(state.range, onRange) }
        item(key = "rate") { RateCard(state.rate, state.range) }
        item(key = "activity") { ActivitySection(state.activity, state.range) }
        item(key = "scans") { ScanSection(state.scans) }
        item(key = "plants") { PlantsSection(state.plants, hasGarden, onPlant) }
        item(key = "badges-title") { SectionTitle("Huy hiệu · đã mở ${state.unlockedCount}/${state.badges.size}") }
        state.badges.chunked(2).forEach { pair ->
            item(key = "badges-${pair.first().badge.id}") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { BadgeTile(it, Modifier.weight(1f)) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

private const val BADGES_HEADER_INDEX = 7

// ---------------------------------------------------------------- chuỗi

@Composable
private fun StreakSummary(streak: StreakState) {
    val ext = LeafLensTheme.extendedColors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(ext.accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = ext.onAccent, modifier = Modifier.size(26.dp))
        }
        if (!streak.hasGarden) {
            Text(
                "Thêm cây vào vườn để bắt đầu chuỗi ngày chăm cây",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
        } else {
            BigNumber("Chuỗi hiện tại", "${streak.current} ngày", Modifier.weight(1f))
            BigNumber("Kỷ lục", "${streak.longest} ngày", Modifier.weight(1f))
        }
    }
}

@Composable
private fun BigNumber(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

// ---------------------------------------------------------------- lịch

@Composable
private fun CalendarCard(calendar: CalendarMonth, hasGarden: Boolean, onPrevious: () -> Unit, onNext: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, scheme.outline, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                monthTitle(calendar.month),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).padding(start = 4.dp)
            )
            IconButton(onClick = onPrevious, enabled = calendar.canPrevious) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Tháng trước")
            }
            IconButton(onClick = onNext, enabled = calendar.canNext) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Tháng sau")
            }
        }
        Row {
            WeekdayLabels.forEach {
                Text(
                    it,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        calendar.cells.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (0 until 7).forEach { i ->
                    Box(Modifier.weight(1f).height(40.dp)) {
                        week.getOrNull(i)?.let { DayCell(it) }
                    }
                }
            }
        }
        if (hasGarden) {
            Row(
                Modifier.padding(top = 4.dp, start = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendSwatch(scheme.primaryContainer, "Đúng lịch")
                LegendSwatch(LeafLensTheme.extendedColors.warningContainer, "Có cây trễ", LeafLensTheme.extendedColors.warningBorder)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(scheme.primary))
                    Text("Có tưới", fontSize = 11.5.sp, color = scheme.onSurfaceVariant)
                }
            }
        } else {
            Text(
                "Thêm cây vào vườn để bắt đầu theo dõi",
                fontSize = 13.sp,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
            )
        }
    }
}

@Composable
private fun DayCell(day: CalendarDay) {
    val scheme = MaterialTheme.colorScheme
    val ext = LeafLensTheme.extendedColors
    val shape = RoundedCornerShape(10.dp)
    val (background, text) = when (day.status) {
        DayStatus.GOOD -> scheme.primaryContainer to scheme.onPrimaryContainer
        DayStatus.LATE -> ext.warningContainer to ext.onWarningContainer
        DayStatus.PENDING -> Color.Transparent to scheme.onSurface
        DayStatus.NO_PLANTS -> Color.Transparent to scheme.onSurfaceVariant
        DayStatus.FUTURE -> Color.Transparent to scheme.onSurfaceVariant.copy(alpha = 0.5f)
    }
    val label = buildString {
        append("Ngày ${day.date.dayOfMonth}: ")
        append(
            when (day.status) {
                DayStatus.GOOD -> "đúng lịch"
                DayStatus.LATE -> "có cây trễ"
                DayStatus.PENDING -> "hôm nay, còn cây chưa tưới"
                DayStatus.NO_PLANTS -> "chưa có cây"
                DayStatus.FUTURE -> "chưa tới"
            }
        )
        if (day.watered) append(", có tưới")
    }
    Box(
        Modifier
            .fillMaxSize()
            .clip(shape)
            .background(background)
            .then(
                when {
                    day.status == DayStatus.PENDING -> Modifier.border(1.5.dp, ext.warning, shape)
                    day.status == DayStatus.LATE -> Modifier.border(1.dp, ext.warningBorder, shape)
                    day.isToday -> Modifier.border(1.5.dp, scheme.primary, shape)
                    else -> Modifier
                }
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Text(
            "${day.date.dayOfMonth}",
            fontSize = 13.sp,
            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium,
            color = text
        )
        if (day.watered) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(scheme.primary)
            )
        }
    }
}

@Composable
private fun LegendSwatch(color: Color, label: String, border: Color? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            Modifier
                .size(12.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
                .then(if (border != null) Modifier.border(1.dp, border, RoundedCornerShape(3.dp)) else Modifier)
        )
        Text(label, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private val WeekdayLabels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")

private fun monthTitle(month: YearMonth): String = "Tháng ${month.monthValue}, ${month.year}"

// ---------------------------------------------------------------- khoảng xem + tỉ lệ

@Composable
private fun RangeChips(current: StatsRange, onRange: (StatsRange) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatsRange.entries.forEach { range ->
            val selected = range == current
            Box(
                Modifier
                    .heightIn(min = 40.dp)
                    .clip(ChipShape)
                    .then(if (selected) Modifier.background(scheme.primary) else Modifier.border(1.dp, scheme.outline, ChipShape))
                    .semantics { this.selected = selected }
                    .clickable(role = Role.Tab) { onRange(range) }
                    .padding(horizontal = 15.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    range.label,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) scheme.onPrimary else scheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun RateCard(rate: OnTimeRate?, range: StatsRange) {
    val scheme = MaterialTheme.colorScheme
    val ext = LeafLensTheme.extendedColors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ext.successContainer)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("Tỉ lệ ngày đúng lịch", fontSize = 13.sp, color = scheme.onSurfaceVariant)
        when {
            rate == null -> Text("Thêm cây vào vườn để bắt đầu theo dõi", style = MaterialTheme.typography.bodyMedium)
            rate.tracked == 0 -> Text("Chưa có ngày nào để tính · hôm nay tưới xong sẽ được tính", style = MaterialTheme.typography.bodyMedium)
            else -> {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${rate.percent}%", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = ext.success)
                    Text(
                        "${rate.good}/${rate.tracked} ngày",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                rateNote(rate, range)?.let { Text(it, fontSize = 12.5.sp, color = scheme.onSurfaceVariant) }
                rate.deltaPoints?.let { delta ->
                    Text(
                        deltaText(delta, range),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (delta < 0) ext.warning else ext.success
                    )
                }
            }
        }
    }
}

/** Mẫu số ngắn hơn khoảng xem thì nói rõ, để "4/5 ngày" ở chip 30 ngày không gây hiểu nhầm. */
internal fun rateNote(rate: OnTimeRate, range: StatsRange): String? = when (val days = range.days) {
    null -> "Từ khi có cây đầu tiên"
    else -> if (rate.tracked < days) "Trong ${rate.tracked} ngày đã có cây" else null
}

internal fun deltaText(delta: Int, range: StatsRange): String {
    val period = "${range.days} ngày trước"
    return when {
        delta > 0 -> "↑ $delta% so với $period"
        delta < 0 -> "↓ ${-delta}% so với $period"
        else -> "Bằng $period"
    }
}

// ---------------------------------------------------------------- hoạt động chăm sóc

@Composable
private fun ActivitySection(activity: ActivityStats, range: StatsRange) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Hoạt động chăm sóc")
        val cells = listOf(
            "Tưới" to activity.counts[CareType.WATER],
            "Bón phân" to activity.counts[CareType.FERTILIZE],
            "Cắt tỉa" to activity.counts[CareType.PRUNE],
            "Thay chậu" to activity.counts[CareType.REPOT],
            "Chữa bệnh" to activity.counts[CareType.TREAT],
            "Ảnh" to activity.photos
        )
        cells.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (label, value) -> StatCell(label, "${value ?: 0}", Modifier.weight(1f)) }
            }
        }
        WaterChart(activity.waterBars, range)
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun WaterChart(bars: List<Bar>, range: StatsRange) {
    val scheme = MaterialTheme.colorScheme
    val max = bars.maxOfOrNull { it.value }?.coerceAtLeast(1) ?: 1
    val unit = when (range) {
        StatsRange.WEEK -> "theo ngày"
        StatsRange.MONTH -> "theo tuần"
        StatsRange.ALL -> "theo tháng"
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceVariant)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Số lần tưới $unit", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            bars.forEach { bar ->
                Column(
                    Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = "${bar.label}: ${bar.value} lần" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Khung cột cố định chiều cao, số nằm trong khung ngay trên đỉnh cột
                    Column(
                        Modifier.fillMaxWidth().height(ChartHeight),
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.Bottom),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (bar.value > 0) Text("${bar.value}", fontSize = 10.5.sp, color = scheme.onSurfaceVariant)
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(if (bar.value == 0) 3.dp else BarMaxHeight * (bar.value.toFloat() / max))
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(if (bar.value == 0) scheme.outline else scheme.primary)
                        )
                    }
                    Text(bar.label, fontSize = 10.sp, color = scheme.onSurfaceVariant, maxLines = 1)
                }
            }
        }
    }
}

private val ChartHeight = 100.dp
private val BarMaxHeight = 80.dp

// ---------------------------------------------------------------- quét và sức khoẻ

@Composable
private fun ScanSection(scans: ScanStats) {
    val scheme = MaterialTheme.colorScheme
    val ext = LeafLensTheme.extendedColors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Quét và sức khoẻ")
        if (scans.scans == 0) {
            Hint("Chưa quét lần nào trong khoảng này")
            return@Column
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCell("Lần quét", "${scans.scans}", Modifier.weight(1f))
            StatCell("Loài", "${scans.species}", Modifier.weight(1f))
            StatCell("Có bệnh", "${scans.sick}", Modifier.weight(1f))
        }
        val healthyPercent = scans.healthyPercent
        if (healthyPercent != null) {
            Row(
                Modifier.fillMaxWidth().height(10.dp).clip(ChipShape),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (scans.healthy > 0) Box(Modifier.weight(scans.healthy.toFloat()).fillMaxSize().background(ext.success))
                if (scans.sick > 0) Box(Modifier.weight(scans.sick.toFloat()).fillMaxSize().background(ext.warning))
            }
            Text(
                buildString {
                    append("Lá khoẻ $healthyPercent% · có bệnh ${100 - healthyPercent}%")
                    if (scans.undecided > 0) append(" · ${scans.undecided} lần chưa kết luận")
                },
                fontSize = 12.5.sp,
                color = scheme.onSurfaceVariant
            )
        } else {
            Hint("Chưa có lần quét nào kết luận được khoẻ hay bệnh")
        }
        scans.topDisease?.let {
            Text(
                "Bệnh gặp nhiều nhất: ${it.replaceFirstChar(Char::lowercase)}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = ext.onWarningContainer
            )
        }
    }
}

// ---------------------------------------------------------------- từng cây

@Composable
private fun PlantsSection(plants: List<PlantProgress>, hasGarden: Boolean, onPlant: (Long) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Theo từng cây")
        if (!hasGarden) {
            Hint("Thêm cây vào vườn để bắt đầu theo dõi")
            return@Column
        }
        plants.firstOrNull()?.takeIf { it.lateDays > 0 }?.let {
            Text(
                "Cần để ý: ${it.plant.nickname} trễ ${it.lateDays} ngày",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = LeafLensTheme.extendedColors.warning
            )
        }
        plants.forEach { PlantRow(it, onClick = { onPlant(it.plant.id) }) }
    }
}

@Composable
private fun PlantRow(row: PlantProgress, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val ext = LeafLensTheme.extendedColors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, scheme.outline, RoundedCornerShape(16.dp))
            .clickable(onClickLabel = "Mở cây", role = Role.Button, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PlantPhoto(
            row.plant,
            background = scheme.surfaceVariant,
            iconSize = 24.dp,
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(row.plant.nickname, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(plantLine(row), fontSize = 12.sp, lineHeight = 16.sp, color = scheme.onSurfaceVariant)
        }
        row.percent?.let { percent ->
            Text(
                "$percent%",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = if (row.lateDays > 0) ext.warning else ext.success
            )
        }
    }
}

/** "3 lần tưới · tưới gần nhất 15/12 · 18 ngày trong vườn". */
internal fun plantLine(row: PlantProgress, zone: ZoneId = ZoneId.systemDefault()): String = buildList {
    if (row.tracked == null) add("Chưa có lịch tưới")
    add("${row.waterings} lần tưới")
    add(
        row.plant.lastWateredAt
            ?.let { "tưới gần nhất ${Instant.ofEpochMilli(it).atZone(zone).format(DayMonth)}" }
            ?: "chưa tưới lần nào"
    )
    add(if (row.daysInGarden == 0) "mới thêm hôm nay" else "${row.daysInGarden} ngày trong vườn")
}.joinToString(" · ")

private val DayMonth = DateTimeFormatter.ofPattern("dd/MM")

// ---------------------------------------------------------------- huy hiệu

@Composable
private fun BadgeTile(status: BadgeStatus, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val ext = LeafLensTheme.extendedColors
    val badge = status.badge
    val line = status.unlockedAt?.let { "Mở ngày ${Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(FullDate)}" }
        ?: lockedLine(badge, status.progress)
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, scheme.outline, RoundedCornerShape(16.dp))
            .padding(14.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "${badge.title}, ${if (status.unlocked) "đã mở" else "chưa mở"}. $line"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier.size(52.dp).clip(CircleShape).background(if (status.unlocked) ext.accent else scheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                badge.icon,
                contentDescription = null,
                tint = if (status.unlocked) ext.onAccent else scheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(26.dp)
            )
        }
        Text(
            badge.title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            color = if (status.unlocked) scheme.onSurface else scheme.onSurfaceVariant
        )
        Text(line, fontSize = 12.sp, lineHeight = 16.sp, textAlign = TextAlign.Center, color = scheme.onSurfaceVariant)
    }
}

private val FullDate = DateTimeFormatter.ofPattern("dd/MM/yyyy")

// ---------------------------------------------------------------- chung

@Composable
private fun SectionTitle(text: String) {
    Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

// ---------------------------------------------------------------- preview

@Preview(name = "Tiến trình", widthDp = 390, heightDp = 1800)
@Composable
private fun ProgressPreview() = LeafLenTheme {
    val today = LocalDate.of(2026, 12, 17)
    val month = YearMonth.from(today)
    val cells = List(month.atDay(1).dayOfWeek.value - 1) { null } + (1..month.lengthOfMonth()).map { d ->
        val date = month.atDay(d)
        val status = when {
            date.isAfter(today) -> DayStatus.FUTURE
            d < 3 -> DayStatus.NO_PLANTS
            d in 9..10 -> DayStatus.LATE
            date == today -> DayStatus.PENDING
            else -> DayStatus.GOOD
        }
        CalendarDay(date, status, watered = d % 3 == 0 && !date.isAfter(today), isToday = date == today)
    }
    val plant = GardenPlant(id = 1, nickname = "Trầu bà lá xẻ", scientificName = null, addedAt = 0, lastWateredAt = 1_797_000_000_000)
    val opened = setOf(Badge.FIRST_SCAN, Badge.FIRST_PLANT, Badge.STREAK_3)
    ProgressContent(
        ProgressUiState.Ready(
            streak = StreakState(current = 6, longest = 9, pendingToday = emptyList(), hasGarden = true),
            calendar = CalendarMonth(month, cells, canPrevious = true, canNext = false),
            range = StatsRange.MONTH,
            rate = OnTimeRate(good = 13, tracked = 15, deltaPoints = 12),
            activity = ActivityStats(
                counts = mapOf(CareType.WATER to 9, CareType.FERTILIZE to 1, CareType.TREAT to 1),
                photos = 2,
                waterBars = listOf(Bar("17/11", 0), Bar("23/11", 1), Bar("30/11", 2), Bar("07/12", 3), Bar("14/12", 3))
            ),
            scans = ScanStats(scans = 6, species = 3, healthy = 2, sick = 3, undecided = 1, topDisease = "Bệnh mốc sương"),
            plants = listOf(
                PlantProgress(plant, onTime = 10, tracked = 15, lateDays = 5, waterings = 4, daysInGarden = 18),
                PlantProgress(plant.copy(id = 2, nickname = "Mandrinette"), onTime = 15, tracked = 15, lateDays = 0, waterings = 5, daysInGarden = 18)
            ),
            badges = Badge.entries.map { BadgeStatus(it, if (it in opened) 1_790_000_000_000 else null, 3) }
        )
    )
}
