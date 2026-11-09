package com.example.leaflen.feature.garden

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Yard
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.leaflen.core.ui.rememberNotificationAccess
import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.model.PlantHealth
import com.example.leaflen.ui.theme.ButtonShape
import com.example.leaflen.ui.theme.ChipShape
import com.example.leaflen.ui.theme.LeafLensTheme
import java.io.File

@Composable
fun GardenScreen(
    onPlantClick: (Long) -> Unit,
    onScan: () -> Unit,
    onCatalog: () -> Unit,
    viewModel: GardenViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val notifications = rememberNotificationAccess()
    GardenContent(
        state = state,
        notificationsBlocked = !notifications.enabled,
        onEnableNotifications = notifications::request,
        onPlantClick = onPlantClick,
        onScan = onScan,
        onCatalog = onCatalog,
        onFilter = viewModel::setFilter,
        onSort = viewModel::setSort
    )
}

/** Stateless để preview. */
@Composable
fun GardenContent(
    state: GardenUiState,
    notificationsBlocked: Boolean = false,
    onEnableNotifications: () -> Unit = {},
    onPlantClick: (Long) -> Unit = {},
    onScan: () -> Unit = {},
    onCatalog: () -> Unit = {},
    onFilter: (GardenFilter) -> Unit = {},
    onSort: (GardenSort) -> Unit = {}
) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).statusBarsPadding()) {
        when (state) {
            GardenUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            GardenUiState.Empty -> EmptyGarden(onScan, onCatalog)
            is GardenUiState.Ready -> {
                Column(Modifier.fillMaxSize()) {
                    Header(state, onSort)
                    if (state.hasReminders && notificationsBlocked) NotificationBanner(onEnableNotifications)
                    Filters(state, onFilter)
                    if (state.items.isEmpty()) {
                        Text(
                            emptyFilterText(state.filter),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            // Chừa chỗ cho nút "Thêm cây" để ô cuối không bị che
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(state.items, key = { it.plant.id }) { item ->
                                PlantCard(item, onClick = { onPlantClick(item.plant.id) })
                            }
                        }
                    }
                }
                ExtendedFloatingActionButton(
                    onClick = onScan,
                    text = { Text("Thêm cây", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 20.dp, bottom = 18.dp)
                )
            }
        }
    }
}

// ---------------------------------------------------------------- đầu màn

@Composable
private fun Header(state: GardenUiState.Ready, onSort: (GardenSort) -> Unit) {
    Row(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Vườn của tôi", style = MaterialTheme.typography.titleLarge)
            Text(
                summaryText(state.total, state.needsWater),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SortButton(state.sort, onSort)
    }
}

/** Vườn có lịch nhắc nhưng app chưa được gửi thông báo: nhắc sẽ im lặng, phải nói ra. */
@Composable
private fun NotificationBanner(onEnable: () -> Unit) {
    val ext = LeafLensTheme.extendedColors
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .padding(start = 20.dp, end = 20.dp, bottom = 14.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(ext.warningContainer)
            .border(1.dp, ext.warningBorder, shape)
            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.Outlined.NotificationsOff, contentDescription = null, tint = ext.onWarningContainer, modifier = Modifier.size(19.dp))
        Text(
            "Chưa cho phép thông báo nên LeafLens không nhắc tưới được.",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
            color = ext.onWarningContainer,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onEnable, shape = ButtonShape) {
            Text("Bật", fontWeight = FontWeight.SemiBold, color = ext.onWarningContainer)
        }
    }
}

internal fun summaryText(total: Int, needsWater: Int): String =
    if (needsWater == 0) "$total cây · không cây nào cần tưới hôm nay"
    else "$total cây · $needsWater cần tưới hôm nay"

@Composable
private fun SortButton(current: GardenSort, onSort: (GardenSort) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                .clickable(onClickLabel = "Sắp xếp danh sách", role = Role.Button) { open = true },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sắp xếp: ${current.label}", modifier = Modifier.size(20.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            GardenSort.entries.forEach { sort ->
                DropdownMenuItem(
                    text = { Text(sort.label) },
                    onClick = { onSort(sort); open = false },
                    trailingIcon = if (sort == current) {
                        { Icon(Icons.Default.Check, contentDescription = "Đang chọn") }
                    } else null
                )
            }
        }
    }
}

@Composable
private fun Filters(state: GardenUiState.Ready, onFilter: (GardenFilter) -> Unit) {
    val ext = LeafLensTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .horizontalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GardenFilter.entries.forEach { filter ->
            val count = when (filter) {
                GardenFilter.ALL -> null
                GardenFilter.NEEDS_WATER -> state.needsWater.takeIf { it > 0 }?.let { it to (scheme.primaryContainer to scheme.onPrimaryContainer) }
                GardenFilter.SICK -> state.sick.takeIf { it > 0 }?.let { it to (SickBadge to ext.onWarningContainer) }
            }
            FilterPill(filter.label, selected = filter == state.filter, count = count) { onFilter(filter) }
        }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, count: Pair<Int, Pair<Color, Color>>?, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .heightIn(min = 40.dp)
            .clip(ChipShape)
            .then(
                if (selected) Modifier.background(scheme.primary)
                else Modifier.border(1.dp, scheme.outline, ChipShape)
            )
            .semantics { this.selected = selected }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) scheme.onPrimary else scheme.onSurface
        )
        count?.let { (n, colors) ->
            Text(
                "$n",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelSmall,
                color = colors.second,
                modifier = Modifier
                    .clip(ChipShape)
                    .background(colors.first)
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            )
        }
    }
}

private fun emptyFilterText(filter: GardenFilter) = when (filter) {
    GardenFilter.ALL -> ""
    GardenFilter.NEEDS_WATER -> "Hôm nay không cây nào cần tưới."
    GardenFilter.SICK -> "Không cây nào đang có bệnh theo lần quét gần nhất."
}

// ---------------------------------------------------------------- ô cây

private val SickBadge = Color(0xFFFDEFE2)
private val SickPhotoBackground = Color(0xFFF6E6D6)

@Composable
private fun PlantCard(item: GardenItem, onClick: () -> Unit) {
    val ext = LeafLensTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val sick = item.health as? PlantHealth.Sick
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .clip(shape)
            .border(
                if (sick != null) BorderStroke(1.5.dp, ext.warningBorder) else BorderStroke(1.dp, scheme.outlineVariant),
                shape
            )
            .clickable(onClick = onClick)
    ) {
        Box(Modifier.fillMaxWidth().height(108.dp)) {
            PlantPhoto(
                item.plant,
                background = if (sick != null) SickPhotoBackground else scheme.primaryContainer,
                iconSize = 48.dp,
                modifier = Modifier.fillMaxSize()
            )
            cardBadge(item)?.let { (text, colors) ->
                Text(
                    text,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.second,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(ChipShape)
                        .background(colors.first)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Column(
            Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                item.plant.nickname,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val (text, color, weight) = cardSubtitle(item)
            Text(
                text,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = color,
                fontWeight = weight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun cardBadge(item: GardenItem): Pair<String, Pair<Color, Color>>? {
    val ext = LeafLensTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val due = item.dueInDays
    return when {
        item.isSick -> "Có bệnh" to (ext.onWarningContainer to Color.White)
        due != null && due < 0 -> "Quá hạn" to (Color.White to ext.onWarningContainer)
        due == 0 -> "Hôm nay" to (Color.White to scheme.onPrimaryContainer)
        else -> null
    }
}

@Composable
private fun cardSubtitle(item: GardenItem): Triple<String, Color, FontWeight> {
    val ext = LeafLensTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val sick = item.health as? PlantHealth.Sick
    val due = item.dueInDays
    return when {
        sick != null -> Triple("${sick.disease.diseaseVi} · theo dõi", ext.onWarningContainer, FontWeight.Medium)
        due != null && due < 0 -> Triple(waterText(due)!!, ext.onWarningContainer, FontWeight.Medium)
        due == 0 -> Triple(waterText(due)!!, scheme.primary, FontWeight.Medium)
        due != null -> Triple(waterText(due)!!, scheme.onSurfaceVariant, FontWeight.Normal)
        item.plant.scientificName == null -> Triple("Chưa rõ loài", scheme.onSurfaceVariant, FontWeight.Normal)
        else -> Triple("Chưa có lịch tưới", scheme.onSurfaceVariant, FontWeight.Normal)
    }
}

/**
 * Ảnh của chậu: ảnh riêng (ảnh quét / ảnh thêm), không có thì ảnh loài; icon lá nằm dưới để
 * chưa tải được ảnh hoặc lỗi vẫn có placeholder (F2.7).
 */
@Composable
internal fun PlantPhoto(plant: GardenPlant, background: Color, iconSize: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    Box(modifier.background(background), contentAlignment = Alignment.Center) {
        Icon(
            Icons.Outlined.Eco,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
            modifier = Modifier.size(iconSize)
        )
        val model: Any? = plant.photoPath?.let(::File) ?: plant.speciesImageUrl
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = "Ảnh ${plant.nickname}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

// ---------------------------------------------------------------- vườn trống

@Composable
private fun EmptyGarden(onScan: () -> Unit, onCatalog: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text("Vườn của tôi", style = MaterialTheme.typography.titleLarge)
            Text(
                "Chưa có cây nào",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)
        ) {
            Box(
                Modifier
                    .size(172.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Yard,
                    contentDescription = "Minh hoạ chậu cây còn trống",
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    modifier = Modifier.size(84.dp)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Vườn của bạn còn trống",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                    textAlign = TextAlign.Center
                )
                Text(
                    "Quét một cây để thêm vào đây. LeafLens sẽ nhớ lịch tưới và nhắc bạn đúng ngày.",
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Button(
                    onClick = onScan,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 26.dp),
                    modifier = Modifier.heightIn(min = 54.dp)
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.size(9.dp))
                    Text("Quét cây đầu tiên", fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onCatalog, shape = ButtonShape, modifier = Modifier.heightIn(min = 44.dp)) {
                    Text("Hoặc chọn từ danh mục", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
