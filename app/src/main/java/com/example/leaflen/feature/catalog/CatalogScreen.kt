package com.example.leaflen.feature.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.leaflen.ui.theme.ChipShape
import com.example.leaflen.ui.theme.LeafLenTheme
import com.example.leaflen.ui.theme.LeafLensTheme

@Composable
fun CatalogScreen(
    onPlant: (String) -> Unit,
    onScan: () -> Unit,
    viewModel: CatalogViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CatalogContent(state, onPlant = onPlant, onScan = onScan, onQuery = viewModel::setQuery, onFilter = viewModel::setFilter)
}

/** Stateless để preview. */
@Composable
fun CatalogContent(
    state: CatalogUiState,
    onPlant: (String) -> Unit = {},
    onScan: () -> Unit = {},
    onQuery: (String) -> Unit = {},
    onFilter: (CatalogFilter) -> Unit = {}
) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).statusBarsPadding()) {
        when (state) {
            CatalogUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            is CatalogUiState.Ready -> Column(Modifier.fillMaxSize()) {
                Header(state)
                SearchField(state.query, onQuery)
                if (!state.noSearchResult) Filters(state.filter, onFilter)
                when {
                    state.noSearchResult -> NoResult(state.suggestions, onScan, onSuggestion = onQuery)
                    state.isEmpty -> Text(
                        if (state.filter == CatalogFilter.FAVORITES) "Chưa có cây yêu thích. Bấm hình trái tim ở trang chi tiết cây để lưu vào đây."
                        else "Không có cây nào khớp bộ lọc.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)
                    )
                    else -> PlantGrid(state, onPlant)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- đầu màn

@Composable
private fun Header(state: CatalogUiState.Ready) {
    Column(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text("Danh mục", style = MaterialTheme.typography.titleLarge)
        Text(
            when {
                state.noSearchResult -> "Không có kết quả phù hợp"
                state.scannedCount > 0 -> "${state.seedCount} loài đã lưu trên máy · ${state.scannedCount} loài đã quét"
                else -> "${state.seedCount} loài đã lưu trên máy"
            },
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val active = focused || query.isNotEmpty()
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
            .fillMaxWidth()
            .clip(shape)
            .border(if (active) 1.5.dp else 1.dp, if (active) scheme.primary else scheme.outline, shape)
            .padding(start = 14.dp, end = 10.dp)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            Icons.Default.Search,
            contentDescription = null,
            tint = if (active) scheme.primary else scheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp)
        )
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text("Tìm theo tên thường hoặc tên khoa học", fontSize = 14.sp, color = Placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, color = scheme.onSurface),
                cursorBrush = SolidColor(scheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                interactionSource = interaction,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Tìm cây theo tên" }
            )
        }
        if (query.isNotEmpty()) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(ClearBackground)
                    .clickable(onClickLabel = "Xoá nội dung tìm kiếm", role = Role.Button) { onQuery("") },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Close, contentDescription = "Xoá nội dung tìm kiếm", tint = ClearIcon, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun Filters(current: CatalogFilter, onFilter: (CatalogFilter) -> Unit) {
    Row(
        Modifier
            .horizontalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CatalogFilter.entries.forEach { filter ->
            Pill(filter.label, selected = filter == current, role = Role.Tab) { onFilter(filter) }
        }
    }
}

@Composable
private fun Pill(label: String, selected: Boolean, role: Role, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .heightIn(min = 40.dp)
            .clip(ChipShape)
            .then(if (selected) Modifier.background(scheme.primary) else Modifier.border(1.dp, scheme.outline, ChipShape))
            .semantics { this.selected = selected }
            .clickable(role = role, onClick = onClick)
            .padding(horizontal = 15.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) scheme.onPrimary else scheme.onSurface
        )
    }
}

// ---------------------------------------------------------------- lưới

@Composable
private fun PlantGrid(state: CatalogUiState.Ready, onPlant: (String) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(state.plants, key = { "seed-${it.scientificName}" }) { card ->
            PlantCard(card, subtitle = card.scientificName, italic = true) { onPlant(card.scientificName) }
        }
        if (state.scanned.isNotEmpty()) {
            item(key = "scanned-title", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    "ĐÃ QUÉT",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp, letterSpacing = 0.7.sp),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = if (state.plants.isEmpty()) 0.dp else 8.dp)
                )
            }
            items(state.scanned, key = { "scan-${it.scientificName}" }) { card ->
                PlantCard(card, subtitle = "Chưa có hướng dẫn chăm sóc", italic = false) { onPlant(card.scientificName) }
            }
        }
    }
}

@Composable
private fun PlantCard(card: CatalogCard, subtitle: String, italic: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .clip(shape)
            .border(1.dp, CardBorder, shape)
            .clickable(onClick = onClick)
    ) {
        Box(Modifier.fillMaxWidth().height(100.dp).background(scheme.primaryContainer), contentAlignment = Alignment.Center) {
            // Icon lá nằm dưới: chưa tải được ảnh (lần đầu cần mạng, planv4 6.2) vẫn có placeholder — F2.7
            Icon(Icons.Outlined.Eco, contentDescription = null, tint = scheme.primary.copy(alpha = 0.28f), modifier = Modifier.size(46.dp))
            if (card.imageUrl != null) {
                AsyncImage(
                    model = card.imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (card.toxic) ToxicBadge(Modifier.align(Alignment.TopEnd).padding(7.dp))
        }
        Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(card.title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                fontSize = 11.sp,
                fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ToxicBadge(modifier: Modifier) {
    Box(
        modifier.size(22.dp).clip(CircleShape).background(ToxicBackground),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Outlined.WarningAmber,
            contentDescription = "Độc với vật nuôi",
            tint = LeafLensTheme.extendedColors.onWarningContainer,
            modifier = Modifier.size(13.dp)
        )
    }
}

// ---------------------------------------------------------------- không tìm thấy

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoResult(suggestions: List<String>, onScan: () -> Unit, onSuggestion: (String) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterVertically)
    ) {
        Box(
            Modifier.size(150.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.SearchOff,
                contentDescription = "Minh hoạ tìm kiếm không có kết quả",
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                modifier = Modifier.size(70.dp)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Không tìm thấy loài này", style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp), textAlign = TextAlign.Center)
            Text(
                "Danh mục mới có 65 loài phổ biến. Quét trực tiếp sẽ tra được rộng hơn nhiều và loài đó sẽ tự thêm vào danh mục.",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        Button(
            onClick = onScan,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 24.dp),
            modifier = Modifier.heightIn(min = 54.dp)
        ) {
            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(Modifier.size(9.dp))
            Text("Quét cây này", fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
        }
        if (suggestions.isNotEmpty()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Có thể bạn tìm", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    suggestions.forEach { name -> Pill(name, selected = false, role = Role.Button) { onSuggestion(name) } }
                }
            }
        }
    }
}

private val Placeholder = Color(0xFF6B7A6E)
private val ClearBackground = Color(0xFFEDF1EC)
private val ClearIcon = Color(0xFF3D4F42)
private val CardBorder = Color(0xFFE7EDE7)
private val ToxicBackground = Color(0xFFFDEFE2)

// ---------------------------------------------------------------- preview

private val previewCards = listOf(
    CatalogCard("Monstera deliciosa", "Trầu bà lá xẻ (Monstera)", null, toxic = true),
    CatalogCard("Dracaena trifasciata", "Lưỡi hổ", null, toxic = true),
    CatalogCard("Zamioculcas zamiifolia", "Kim tiền", null, toxic = true),
    CatalogCard("Rhapis excelsa", "Trúc mây", null)
)

@Preview(name = "Danh mục", widthDp = 390, heightDp = 776)
@Composable
private fun CatalogPreview() = LeafLenTheme {
    CatalogContent(
        CatalogUiState.Ready(
            seedCount = 65, scannedCount = 1, query = "", filter = CatalogFilter.ALL,
            plants = previewCards, scanned = listOf(CatalogCard("Bellis perennis", "Daisy", null))
        )
    )
}

@Preview(name = "Danh mục — không tìm thấy", widthDp = 390, heightDp = 776)
@Composable
private fun CatalogNoResultPreview() = LeafLenTheme {
    CatalogContent(
        CatalogUiState.Ready(
            seedCount = 65, scannedCount = 0, query = "xương rồng tai thỏ đỏ", filter = CatalogFilter.ALL,
            plants = emptyList(), scanned = emptyList(), suggestions = listOf("Xương rồng tai thỏ", "Lưỡi hổ", "Kim tiền")
        )
    )
}
