package com.example.leaflen.feature.plantdetail

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.leaflen.core.ui.TreatmentSheet
import com.example.leaflen.core.ui.isExactCare
import com.example.leaflen.core.ui.severityText
import com.example.leaflen.domain.model.Coverage
import com.example.leaflen.domain.model.DiseaseInfo
import com.example.leaflen.domain.model.MatchTier
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.model.PlantCare
import com.example.leaflen.domain.model.SpeciesLookup
import com.example.leaflen.ui.theme.ChipShape
import com.example.leaflen.ui.theme.LeafLensTheme

@Composable
fun PlantDetailScreen(
    onBack: () -> Unit,
    onPlantClick: (String) -> Unit,
    viewModel: PlantDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) { viewModel.messages.collect { snackbar.showSnackbar(it) } }

    PlantDetailContent(
        state = state,
        snackbar = snackbar,
        onBack = onBack,
        onPlantClick = onPlantClick,
        onAddToGarden = viewModel::addToGarden,
        onToggleFavorite = viewModel::toggleFavorite
    )
}

private enum class DetailTab(val label: String) { CARE("Chăm sóc"), ABOUT("Giới thiệu"), DISEASES("Bệnh hay gặp") }

/** Stateless để preview. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantDetailContent(
    state: PlantDetailUiState,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit = {},
    onPlantClick: (String) -> Unit = {},
    onAddToGarden: () -> Unit = {},
    onToggleFavorite: () -> Unit = {}
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var treatment by remember { mutableStateOf<DiseaseInfo?>(null) }

    Scaffold(
        // Ảnh đầu màn vẽ tràn dưới thanh trạng thái như thiết kế
        contentWindowInsets = WindowInsets(0),
        bottomBar = { if (state is PlantDetailUiState.Ready) Footer(state.gardenCount, onAddToGarden) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        when (state) {
            PlantDetailUiState.Loading -> Box(Modifier.fillMaxSize().padding(padding)) {
                BackButton(onBack, Modifier.statusBarsPadding().padding(16.dp))
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
            PlantDetailUiState.NotFound -> Column(Modifier.fillMaxSize().padding(padding)) {
                BackButton(onBack, Modifier.statusBarsPadding().padding(16.dp))
                Text(
                    "Không tìm thấy loài cây này.",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                )
            }
            is PlantDetailUiState.Ready -> Box(Modifier.fillMaxSize().padding(padding)) {
              val scroll = rememberScrollState()
              Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                val shown = state.gardenTarget
                Hero(shown.imageUrl ?: state.plant.imageUrl, onBack, state.isFavorite, onToggleFavorite)
                Header(shown, state.lookup.care)
                Tabs(selected = tab, onSelect = { tab = it })
                Column(
                    Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (DetailTab.entries[tab]) {
                        DetailTab.CARE -> CareTab(state.lookup, onPlantClick)
                        DetailTab.ABOUT -> AboutTab(shown, state.plant)
                        DetailTab.DISEASES -> DiseasesTab(state.lookup.seedPlant, state.diseases, onOpen = { treatment = it })
                    }
                }
              }
              StatusBarScrim(overContent = scroll.value >= with(LocalDensity.current) { HeroHeight.roundToPx() })
            }
        }
    }

    treatment?.let { info ->
        ModalBottomSheet(onDismissRequest = { treatment = null }) { TreatmentSheet(info) }
    }
}

// ---------------------------------------------------------------- đầu màn

private val HeroHeight = 226.dp

/**
 * Nền cho vùng thanh trạng thái: icon hệ thống luôn tối (MainActivity), nên trên ảnh cần lớp sáng mờ
 * cho dễ đọc; khi đã cuộn qua ảnh thì phủ đặc để chữ không chạy dưới đồng hồ.
 */
@Composable
private fun StatusBarScrim(overContent: Boolean) {
    val alpha by animateFloatAsState(if (overContent) 1f else 0.6f, label = "statusBarScrim")
    Box(
        Modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = alpha))
    )
}

@Composable
private fun Hero(imageUrl: String?, onBack: () -> Unit, isFavorite: Boolean, onToggleFavorite: () -> Unit) {
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        Modifier
            .fillMaxWidth()
            .height(HeroHeight + statusBar)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        // Placeholder nằm dưới ảnh: chưa tải được hoặc lỗi thì vẫn thấy icon lá (F2.7)
        Icon(
            Icons.Outlined.Eco,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
            modifier = Modifier.padding(top = statusBar).size(96.dp)
        )
        if (imageUrl != null) {
            AsyncImage(
                model = imageUrl,
                contentDescription = "Ảnh loài cây",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        BackButton(
            onBack,
            Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(16.dp)
        )
        FavoriteButton(
            isFavorite,
            onToggleFavorite,
            Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp)
        )
    }
}

private val FavoriteRed = Color(0xFFE53935)

/** F4.2: nút "Lưu vào yêu thích" của artboard PlantDetail (artboard vẽ dấu trang, đã đổi sang trái tim). */
@Composable
private fun FavoriteButton(isFavorite: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val label = if (isFavorite) "Bỏ khỏi yêu thích" else "Lưu vào yêu thích"
    Box(
        modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.92f))
            .semantics { selected = isFavorite }
            .clickable(onClickLabel = label, role = Role.Button, onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = label,
            tint = if (isFavorite) FavoriteRed else LocalContentColor.current,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun BackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.92f))
            .clickable(onClickLabel = "Quay lại", role = Role.Button, onClick = onBack),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", modifier = Modifier.size(21.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Header(plant: Plant, care: PlantCare?) {
    Column(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            val muted = MaterialTheme.colorScheme.onSurfaceVariant
            val vi = plant.vietnameseName
            if (vi != null) {
                Text(vi, style = MaterialTheme.typography.headlineSmall)
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(plant.scientificName) }
                        plant.family?.let { append(" · họ $it") }
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = muted
                )
            } else {
                Text(plant.scientificName, style = MaterialTheme.typography.headlineSmall, fontStyle = FontStyle.Italic)
                val taxonomy = listOfNotNull(plant.genus?.let { "Chi $it" }, plant.family?.let { "họ $it" })
                if (taxonomy.isNotEmpty()) {
                    Text(
                        taxonomy.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        fontStyle = FontStyle.Italic,
                        color = muted
                    )
                }
            }
        }
        val chips = chipsFor(plant, care)
        if (chips.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                chips.forEach { it() }
            }
        }
    }
}

@Composable
private fun chipsFor(plant: Plant, care: PlantCare?): List<@Composable () -> Unit> {
    val ext = LeafLensTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    return buildList {
        if (care?.toxicToPets == true) add { Chip("Độc với chó mèo", ext.warningContainer, ext.onWarningContainer, Icons.Outlined.WarningAmber) }
        careLevelText(care?.careLevel)?.let { add { Chip(it, scheme.primaryContainer, scheme.onPrimaryContainer) } }
        groupText(plant.plantGroup)?.let { add { Chip(it, scheme.surfaceVariant, scheme.onSurfaceVariant) } }
    }
}

@Composable
private fun Chip(text: String, background: Color, content: Color, icon: ImageVector? = null) {
    Row(
        Modifier
            .clip(ChipShape)
            .background(background)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        icon?.let { Icon(it, contentDescription = null, tint = content, modifier = Modifier.size(13.dp)) }
        Text(text, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp), fontWeight = FontWeight.SemiBold, color = content)
    }
}

@Composable
private fun Tabs(selected: Int, onSelect: (Int) -> Unit) {
    Column {
        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            DetailTab.entries.forEachIndexed { index, tab ->
                val active = index == selected
                val color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Tab) { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        tab.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = color
                    )
                    if (active) {
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .background(color)
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

// ---------------------------------------------------------------- tab Chăm sóc

@Composable
private fun CareTab(lookup: SpeciesLookup, onPlantClick: (String) -> Unit) {
    if (!lookup.isExactCare) TierBanner(lookup)

    lookup.care?.let { care ->
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CareTile(Icons.Outlined.WaterDrop, "Tưới nước", "Khoảng ${care.waterIntervalDays} ngày / lần", Modifier.weight(1f))
                CareTile(Icons.Outlined.WbSunny, "Ánh sáng", lightText(care.lightLevel), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CareTile(Icons.Outlined.Thermostat, "Nhiệt độ", "${care.tempMinC}–${care.tempMaxC} °C", Modifier.weight(1f))
                CareTile(Icons.Outlined.Opacity, "Độ ẩm", humidityText(care.humidity), Modifier.weight(1f))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Lưu ý riêng", style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp))
            Note("Tưới nước", care.waterNote)
            Note("Ánh sáng", care.lightNote)
            Note("Đất", care.soilNote)
            if (care.toxicToPets) Note("Độc tính", care.toxicityNote)
        }
    }

    if (lookup.relatives.isNotEmpty()) {
        val title = when (lookup.tier) {
            MatchTier.FAMILY -> "Cây cùng họ ${lookup.taxon} trong danh mục"
            else -> "Cây cùng chi ${lookup.taxon} trong danh mục"
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp))
            lookup.relatives.forEach { PlantRow(it, onClick = { onPlantClick(it.scientificName) }) }
        }
    }
}

/** F5.3: nói rõ hướng dẫn đang lấy ở bậc nào khi không khớp đúng loài. */
@Composable
private fun TierBanner(lookup: SpeciesLookup) {
    val basis = lookup.careBasis
    val (title, subtitle) = when {
        lookup.tier == MatchTier.GENUS && lookup.care != null && basis != null -> Pair(
            buildAnnotatedString {
                append("Hướng dẫn chung cho chi ")
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(lookup.taxon.orEmpty()) }
            },
            buildAnnotatedString {
                append("Chưa có dữ liệu riêng cho loài này · lấy theo ")
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(basis.scientificName) }
                basis.vietnameseName?.let { append(" ($it)") }
                append(" cùng chi")
            }
        )
        lookup.tier == MatchTier.GENUS -> Pair(
            buildAnnotatedString { append("Chưa có hướng dẫn riêng cho loài này") },
            buildAnnotatedString {
                append("Chi ")
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(lookup.taxon.orEmpty()) }
                append(" có ${lookup.relatives.size} cây trong danh mục, mỗi cây chăm một kiểu — mở cây gần nhất để tham khảo")
            }
        )
        lookup.tier == MatchTier.FAMILY -> Pair(
            buildAnnotatedString { append("Chưa có hướng dẫn riêng cho loài này") },
            buildAnnotatedString { append("Thuộc họ ${lookup.taxon} · họ quá rộng để mượn số liệu chăm sóc") }
        )
        else -> Pair(
            buildAnnotatedString { append("Chưa có hướng dẫn chăm sóc cho loài này") },
            buildAnnotatedString { append("Loài này chưa có trong danh mục cây của LeafLens") }
        )
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            Icons.AutoMirrored.Outlined.MenuBook,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 1.dp).size(18.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CareTile(icon: ImageVector, label: String, value: String, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp), fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge, lineHeight = 18.sp)
    }
}

@Composable
private fun Note(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PlantRow(plant: Plant, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(plant.vietnameseName ?: plant.displayName, style = MaterialTheme.typography.labelLarge)
            Text(plant.scientificName, style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ---------------------------------------------------------------- tab Giới thiệu

@Composable
private fun AboutTab(shown: Plant, opened: Plant) {
    val description = shown.description
    if (description != null) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(description, style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp))
            // planv4 3.4: mô tả lấy từ vi.wikipedia phải ghi nguồn
            if (shown.descriptionSource == "vi.wikipedia") {
                Text("Mô tả: Wikipedia (CC BY-SA)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    } else {
        Text("Chưa có mô tả cho loài này.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Phân loại", style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp))
        Fact("Tên khoa học", opened.scientificName, italic = true)
        opened.genus?.let { Fact("Chi", it, italic = true) }
        opened.family?.let { Fact("Họ", it) }
        val otherNames = opened.commonNames.filter { it != opened.vietnameseName }.take(3)
        if (otherNames.isNotEmpty()) Fact("Tên khác", otherNames.joinToString(", "))
    }
}

@Composable
private fun Fact(label: String, value: String, italic: Boolean = false) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(96.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal, modifier = Modifier.weight(1f))
    }
}

// ---------------------------------------------------------------- tab Bệnh hay gặp

@Composable
private fun DiseasesTab(seed: Plant?, diseases: List<DiseaseInfo>, onOpen: (DiseaseInfo) -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val name = (seed?.vietnameseName ?: seed?.displayName)?.replaceFirstChar { it.lowercase() }
    // F1.10: với loài một chiều chỉ nói giới hạn mô hình; healthy_only không được có chữ "khoẻ mạnh"
    val intro = when {
        seed == null || seed.modelPrefix == null ->
            "LeafLens chưa chẩn đoán được bệnh cho loài này: mô hình trên máy chỉ học 19 loài cây."
        seed.coverage == Coverage.HEALTHY_ONLY ->
            "Mô hình chưa học bệnh nào trên $name — chưa chẩn đoán được bệnh cho loài này."
        seed.coverage == Coverage.DISEASE_ONLY ->
            "Mô hình chỉ học các bệnh dưới đây trên $name, không có lớp đối chứng khoẻ mạnh — khi quét, LeafLens chỉ nêu giới hạn này, không kết luận cây có bệnh."
        else -> "Các bệnh LeafLens nhận ra khi bạn quét lá $name."
    }
    Text(intro, style = MaterialTheme.typography.bodyMedium, color = muted)

    diseases.forEach { info ->
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                .clickable(onClickLabel = "Xem cách xử lý") { onOpen(info) }
                .heightIn(min = 56.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(info.diseaseVi, style = MaterialTheme.typography.labelLarge)
                Text(
                    listOfNotNull(info.agent, severityText(info.severity)).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = muted
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = muted)
        }
    }
}

// ---------------------------------------------------------------- nút cuối màn

@Composable
private fun Footer(gardenCount: Int, onAddToGarden: () -> Unit) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (gardenCount > 0) {
                Text(
                    "Bạn đã có $gardenCount cây này trong vườn",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onAddToGarden,
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (gardenCount > 0) "Thêm một cây nữa" else "Thêm vào vườn của tôi", style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.5.sp))
            }
        }
    }
}

// ---------------------------------------------------------------- chữ

private fun lightText(level: String) = when (level) {
    "direct_full" -> "Nắng trực tiếp"
    "direct_partial" -> "Nắng một phần"
    "indirect_bright" -> "Sáng gián tiếp mạnh"
    "low_tolerant" -> "Chịu được bóng râm"
    else -> "Chưa rõ"
}

private fun humidityText(humidity: String) = when (humidity) {
    "low" -> "Thấp, ưa khô"
    "medium" -> "Vừa"
    "high" -> "Cao, ưa ẩm"
    else -> "Chưa rõ"
}

private fun careLevelText(level: String?) = when (level) {
    "easy" -> "Dễ chăm"
    "medium" -> "Chăm vừa"
    "hard" -> "Khó chăm"
    else -> null
}

private fun groupText(group: String?) = when (group) {
    "indoor" -> "Trong nhà"
    "balcony" -> "Ban công"
    "herb" -> "Rau thơm"
    else -> null
}
