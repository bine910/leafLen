package com.example.leaflen.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.feature.garden.PlantPhoto
import com.example.leaflen.ui.theme.ButtonShape
import com.example.leaflen.ui.theme.ChipShape
import com.example.leaflen.ui.theme.LeafLenTheme
import com.example.leaflen.ui.theme.LeafLensTheme
import java.time.LocalDateTime

@Composable
fun HomeScreen(
    onScan: () -> Unit,
    onGarden: () -> Unit,
    onPlant: (Long) -> Unit,
    onNotifications: () -> Unit,
    onProgress: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        state, onScan = onScan, onGarden = onGarden, onPlant = onPlant, onWater = viewModel::water,
        onNotifications = onNotifications, onProgress = onProgress
    )
}

/** Stateless để preview. */
@Composable
fun HomeContent(
    state: HomeUiState,
    onScan: () -> Unit = {},
    onGarden: () -> Unit = {},
    onPlant: (Long) -> Unit = {},
    onWater: (Long) -> Unit = {},
    onNotifications: () -> Unit = {},
    onProgress: () -> Unit = {}
) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).statusBarsPadding()) {
        when (state) {
            HomeUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            is HomeUiState.Ready -> Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            ) {
                Header(state.now, state.unread, onNotifications)
                Column(
                    Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    ScanCard(onScan)
                    DueSection(state, onPlant, onWater)
                    GardenSection(state, onGarden, onPlant, onScan)
                    state.streak?.let { StreakRow(it, onProgress) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- đầu màn

@Composable
private fun Header(now: LocalDateTime, unread: Int, onNotifications: () -> Unit) {
    Row(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                dateLine(now),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(greeting(now), style = MaterialTheme.typography.titleLarge)
        }
        BellButton(unread, onNotifications)
    }
}

@Composable
private fun BellButton(unread: Int, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val label = if (unread > 0) "Thông báo, $unread chưa xem" else "Thông báo"
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .border(1.dp, scheme.outline, CircleShape)
            .clickable(onClickLabel = "Mở thông báo", role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Outlined.Notifications, contentDescription = label, modifier = Modifier.size(21.dp))
        if (unread > 0) {
            // Chấm cam viền trắng như thiết kế
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-10).dp, y = 9.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(scheme.surface)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(LeafLensTheme.extendedColors.warning)
            )
        }
    }
}

@Composable
private fun ScanCard(onScan: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(scheme.primary)
            .clickable(onClickLabel = "Quét cây", role = Role.Button, onClick = onScan)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            Modifier.size(50.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(25.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Quét cây", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Text("Nhận dạng loài và kiểm tra bệnh", fontSize = 13.sp, color = ScanCardMuted, lineHeight = 18.sp)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = ScanCardMuted)
    }
}

// ---------------------------------------------------------------- cần chăm hôm nay

@Composable
private fun DueSection(state: HomeUiState.Ready, onPlant: (Long) -> Unit, onWater: (Long) -> Unit) {
    val ext = LeafLensTheme.extendedColors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle("Cần chăm hôm nay")
            if (state.due.isNotEmpty()) {
                Text(
                    "${state.due.size}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ext.warning,
                    modifier = Modifier.clip(ChipShape).background(DueBadge).padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
        when {
            state.gardenCount == 0 -> Hint("Thêm cây vào vườn để LeafLens nhắc lịch tưới.")
            state.due.isEmpty() -> Hint("Hôm nay không cây nào cần tưới.")
            else -> state.due.forEach { item -> DueRow(item, onClick = { onPlant(item.plant.id) }, onWater = { onWater(item.plant.id) }) }
        }
    }
}

@Composable
private fun DueRow(item: DueItem, onClick: () -> Unit, onWater: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val ext = LeafLensTheme.extendedColors
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(BorderStroke(1.dp, scheme.outline), shape)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        PlantPhoto(
            item.plant,
            background = scheme.surfaceVariant,
            iconSize = 30.dp,
            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp))
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                item.plant.nickname,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                dueText(item.dueInDays),
                fontSize = 12.5.sp,
                fontWeight = if (item.dueInDays < 0) FontWeight.Medium else FontWeight.Normal,
                color = if (item.dueInDays < 0) ext.warning else scheme.onSurfaceVariant
            )
        }
        Button(
            onClick = onWater,
            shape = ButtonShape,
            colors = ButtonDefaults.buttonColors(containerColor = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer),
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.heightIn(min = 44.dp)
        ) {
            Icon(Icons.Outlined.WaterDrop, contentDescription = null, modifier = Modifier.size(16.dp))
            Text("Tưới", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp))
        }
    }
}

// ---------------------------------------------------------------- vườn của tôi

@Composable
private fun GardenSection(state: HomeUiState.Ready, onGarden: () -> Unit, onPlant: (Long) -> Unit, onScan: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("Vườn của tôi", Modifier.weight(1f))
            if (state.gardenCount > 0) {
                TextButton(onClick = onGarden, modifier = Modifier.heightIn(min = 44.dp).offset(x = 12.dp)) {
                    Text("Xem tất cả", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        if (state.gardenCount == 0) Hint("Vườn còn trống. Quét một cây để bắt đầu.")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            state.garden.forEach { plant -> GardenTile(plant, onClick = { onPlant(plant.id) }) }
            AddTile(onScan)
        }
    }
}

@Composable
private fun GardenTile(plant: GardenPlant, onClick: () -> Unit) {
    Column(
        Modifier.width(74.dp).clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PlantPhoto(
            plant,
            background = TileBackground,
            iconSize = 34.dp,
            modifier = Modifier.size(74.dp).clip(RoundedCornerShape(18.dp))
        )
        Text(
            plant.nickname,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun AddTile(onClick: () -> Unit) {
    val dash = MaterialTheme.colorScheme.outline
    Box(
        Modifier
            .size(74.dp)
            .clip(RoundedCornerShape(18.dp))
            .drawBehind {
                drawRoundRect(
                    color = dash,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))
                )
            }
            .clickable(onClickLabel = "Thêm cây mới", role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Default.Add, contentDescription = "Thêm cây mới", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
    }
}

// ---------------------------------------------------------------- chuỗi ngày chăm cây

@Composable
private fun StreakRow(card: StreakCard, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClickLabel = "Xem tiến trình", role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(LeafLensTheme.extendedColors.accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = LeafLensTheme.extendedColors.onAccent, modifier = Modifier.size(21.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(card.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(card.subtitle, fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

// ---------------------------------------------------------------- chung

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium, modifier = modifier)
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private val ScanCardMuted = Color(0xFFBFD8C6)
private val DueBadge = Color(0xFFFDEFE2)
private val TileBackground = Color(0xFFE7EFE7)

// ---------------------------------------------------------------- preview

private val previewNow = LocalDateTime.of(2026, 10, 22, 8, 30)
private fun previewPlant(id: Long, name: String) = GardenPlant(id = id, nickname = name, scientificName = null, addedAt = 0)

@Preview(name = "Trang chủ", widthDp = 390, heightDp = 776)
@Composable
private fun HomePreview() = LeafLenTheme {
    HomeContent(
        HomeUiState.Ready(
            now = previewNow,
            due = listOf(DueItem(previewPlant(1, "Trầu bà cửa sổ"), -1), DueItem(previewPlant(2, "Lưỡi hổ"), 0)),
            garden = listOf(previewPlant(1, "Trầu bà"), previewPlant(2, "Lưỡi hổ"), previewPlant(3, "Kim tiền")),
            gardenCount = 5,
            unread = 2,
            streak = StreakCard("Chuỗi 6 ngày chăm cây", "Thêm 1 ngày nữa để mở huy hiệu mới")
        )
    )
}

@Preview(name = "Trang chủ — vườn trống", widthDp = 390, heightDp = 776)
@Composable
private fun HomeEmptyPreview() = LeafLenTheme {
    HomeContent(HomeUiState.Ready(now = previewNow, due = emptyList(), garden = emptyList(), gardenCount = 0))
}
