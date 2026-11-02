package com.example.leaflen.feature.result

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.leaflen.core.common.ErrorType
import com.example.leaflen.domain.model.Confidence
import com.example.leaflen.domain.model.Diagnosis
import com.example.leaflen.domain.model.DiseaseInfo
import com.example.leaflen.domain.model.MatchTier
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.model.SpeciesLookup
import com.example.leaflen.ui.theme.ButtonShape
import com.example.leaflen.ui.theme.LeafLensTheme
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ResultScreen(
    onBack: () -> Unit,
    onRetake: () -> Unit,
    onPlantDetail: (String) -> Unit,
    viewModel: ResultViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) { viewModel.messages.collect { snackbar.showSnackbar(it) } }

    ResultContent(
        state = state,
        snackbar = snackbar,
        onBack = onBack,
        onRetake = onRetake,
        onPlantDetail = onPlantDetail,
        onRetry = viewModel::retry,
        onSelectSpecies = viewModel::selectSpecies,
        onConfirm = viewModel::confirm,
        onAddToGarden = viewModel::addToGarden
    )
}

/** Stateless để preview từng artboard 05a–05h. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultContent(
    state: ResultUiState,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit = {},
    onRetake: () -> Unit = {},
    onPlantDetail: (String) -> Unit = {},
    onRetry: () -> Unit = {},
    onSelectSpecies: (Int) -> Unit = {},
    onConfirm: (Boolean) -> Unit = {},
    onAddToGarden: () -> Unit = {}
) {
    var treatment by remember { mutableStateOf<DiseaseInfo?>(null) }

    Scaffold(
        topBar = { ResultTopBar(onBack) },
        bottomBar = { Footer(state, onPlantDetail, onAddToGarden) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (state) {
                ResultUiState.NotFound -> Text(
                    "Không tìm thấy lần quét này.",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = 32.dp)
                )
                is ResultUiState.Loading -> {
                    PhotoRow(state.photoPath, state.scannedAt, onRetake)
                    SpeciesSkeleton()
                    DiseaseSkeleton()
                }
                is ResultUiState.Ready -> {
                    PhotoRow(state.photoPath, state.scannedAt, onRetake)
                    when (val species = state.species) {
                        is SpeciesSection.Found -> SpeciesCard(species, onSelectSpecies)
                        is SpeciesSection.Failed -> SpeciesFailedBanner(species, onRetry)
                    }
                    DiseaseCard(state.diagnosis, onTreatment = { treatment = it }, onConfirm = onConfirm, onRetake = onRetake)
                }
            }
        }
    }

    treatment?.let { info ->
        ModalBottomSheet(onDismissRequest = { treatment = null }) { TreatmentSheet(info) }
    }
}

// ---------------------------------------------------------------- khung

@Composable
private fun ResultTopBar(onBack: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 8.dp)
            .height(58.dp)
            .padding(start = 6.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
        }
        Text("Kết quả", style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp))
    }
}

private val timeFormat = SimpleDateFormat("dd/MM · HH:mm", Locale("vi"))

@Composable
private fun PhotoRow(photoPath: String, scannedAt: Long, onRetake: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
        AsyncImage(
            model = File(photoPath),
            contentDescription = "Ảnh vừa quét",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Ảnh của bạn", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(timeFormat.format(Date(scannedAt)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        OutlinedButton(onClick = onRetake, shape = ButtonShape, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Text("Chụp lại", color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

// ---------------------------------------------------------------- card loài

@Composable
private fun SpeciesCard(species: SpeciesSection.Found, onSelect: (Int) -> Unit) {
    val match = species.match
    val lookup = species.lookup
    OutlinedPanel {
        CardHeader("Loài cây", "Pl@ntNet", MaterialTheme.colorScheme.onSurfaceVariant)
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                lookup.seedPlant?.vietnameseName ?: match.plant.displayName,
                style = MaterialTheme.typography.titleLarge
            )
            Text(match.plant.scientificName, style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LinearProgressIndicator(
                progress = { match.score },
                modifier = Modifier.weight(1f).height(9.dp).clip(CircleShape),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                drawStopIndicator = {}
            )
            Text(percent(match.score), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
        TierLine(lookup)

        val others = species.matches.withIndex().filter { it.index != species.selected }
        if (others.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("Khả năng khác — chạm để chọn nếu đúng hơn", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
            others.forEach { (index, other) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable { onSelect(index) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(other.plant.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        if (other.plant.displayName != other.plant.scientificName) {
                            Text(other.plant.scientificName, style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text(percent(other.score), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** F5.3: luôn nói rõ hướng dẫn chăm sóc đang ở bậc nào của cascade. */
@Composable
private fun TierLine(lookup: SpeciesLookup) {
    val exact = lookup.tier.isSpeciesLevel && lookup.care != null
    val text = when {
        exact -> "Có hướng dẫn chăm sóc cho đúng loài này"
        lookup.tier == MatchTier.GENUS && lookup.care != null -> "Hướng dẫn chung theo chi ${lookup.taxon}"
        lookup.tier == MatchTier.GENUS -> "Chưa có hướng dẫn riêng · có ${lookup.relatives.size} cây cùng chi ${lookup.taxon}"
        lookup.tier == MatchTier.FAMILY -> "Thuộc họ ${lookup.taxon} · chưa có hướng dẫn chăm sóc riêng"
        else -> "Chưa có hướng dẫn chăm sóc cho loài này"
    }
    val color = if (exact) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, tint = color, modifier = Modifier.size(15.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = color, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SpeciesSkeleton() {
    OutlinedPanel {
        CardHeader("Loài cây", "đang tra cứu…", MaterialTheme.colorScheme.onSurfaceVariant)
        Bone(0.64f, 22); Bone(0.44f, 14)
        Bone(1f, 9)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Bone(0.58f, 12); Bone(0.5f, 12)
    }
}

/** 05c: banner thay chỗ card loài, câu theo loại lỗi (planv4 9.32). */
@Composable
private fun SpeciesFailedBanner(failed: SpeciesSection.Failed, onRetry: () -> Unit) {
    val ext = LeafLensTheme.extendedColors
    val (title, body) = when (failed.error) {
        ErrorType.NO_NETWORK -> "Không nhận dạng được loài" to "Kiểm tra kết nối rồi thử lại"
        ErrorType.QUOTA_EXCEEDED -> "Hết lượt nhận dạng loài hôm nay" to "Thử lại vào ngày mai"
        ErrorType.NOT_FOUND -> "Không nhận ra loài trong ảnh" to "Chụp lại một lá, rõ nét, trên nền trơn"
        else -> "Không nhận dạng được loài" to "Dịch vụ nhận dạng đang chậm hoặc lỗi — thử lại sau"
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ext.infoContainer)
            .border(1.5.dp, ext.infoBorder, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        IconDot(if (failed.error == ErrorType.NO_NETWORK) Icons.Outlined.WifiOff else Icons.Outlined.Info, ext.info, ext.infoBorder.copy(alpha = 0.6f))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = ext.info)
        }
        if (failed.canRetry) {
            Button(onClick = onRetry, shape = ButtonShape, colors = ButtonDefaults.buttonColors(containerColor = ext.info)) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Thử lại")
            }
        }
    }
}

// ---------------------------------------------------------------- card bệnh

private data class Palette(val border: Color, val background: Color, val ink: Color, val dot: Color)

@Composable
private fun warningPalette() = LeafLensTheme.extendedColors.let { Palette(it.warningBorder, it.warningContainer, it.onWarningContainer, it.warningBorder.copy(alpha = 0.55f)) }

@Composable
private fun successPalette() = LeafLensTheme.extendedColors.let { Palette(it.successBorder, it.successContainer, it.success, MaterialTheme.colorScheme.primaryContainer) }

@Composable
private fun neutralPalette() = MaterialTheme.colorScheme.let { Palette(it.outline, it.surfaceVariant, it.onSurfaceVariant, it.surfaceContainerHighest) }

@Composable
private fun DiseaseCard(
    diagnosis: Diagnosis,
    onTreatment: (DiseaseInfo) -> Unit,
    onConfirm: (Boolean) -> Unit,
    onRetake: () -> Unit
) {
    // 05c: kết quả nếu đúng loài ứng viên + hộp hỏi xác nhận
    val shown = (diagnosis as? Diagnosis.Unverified)?.ifConfirmed ?: diagnosis
    val palette = when (shown) {
        is Diagnosis.Healthy -> successPalette()
        is Diagnosis.Disease, Diagnosis.Uncertain -> warningPalette()
        else -> if (diagnosis is Diagnosis.Unverified) warningPalette() else neutralPalette()
    }
    val right = when (shown) {
        is Diagnosis.ScopeHealthyOnly, is Diagnosis.ScopeDiseaseOnly -> "giới hạn mô hình"
        else -> "trên máy"
    }

    TintedPanel(palette) {
        CardHeader("Tình trạng lá", right, palette.ink)
        when (shown) {
            is Diagnosis.Disease -> {
                Verdict(palette, Icons.Outlined.WarningAmber, shown.info.diseaseVi, "${severityText(shown.info.severity)} · độ chắc chắn ${confidenceText(shown.confidence)}")
                SolidButton(palette, "Xem cách xử lý") { onTreatment(shown.info) }
            }
            is Diagnosis.Healthy -> Verdict(palette, Icons.Default.Check, "Cây khoẻ mạnh", "Không thấy dấu hiệu bệnh trên lá · độ chắc chắn ${confidenceText(shown.confidence)}")
            Diagnosis.Uncertain -> {
                Verdict(palette, Icons.AutoMirrored.Outlined.HelpOutline, "Có dấu hiệu bất thường nhưng chưa xác định rõ", null)
                Body(palette, "Thử chụp lại gần hơn: một lá, đặt trên nền trơn như tờ giấy trắng hoặc lòng bàn tay.")
                SolidButton(palette, "Chụp lại gần hơn", onRetake)
            }
            is Diagnosis.ScopeHealthyOnly -> {
                Verdict(palette, Icons.Outlined.Info, "Chưa kết luận được", null)
                Body(palette, "Mô hình chưa học bệnh nào trên ${shown.plant.viLower()} — chưa kết luận được tình trạng sức khoẻ.")
            }
            is Diagnosis.ScopeDiseaseOnly -> {
                Verdict(palette, Icons.Outlined.Info, "Chưa kết luận được", null)
                val disease = shown.disease?.diseaseVi?.replaceFirstChar { it.lowercase() } ?: "một bệnh"
                Body(palette, "Mô hình chỉ học duy nhất $disease trên ${shown.plant.viLower()}, không có lớp đối chứng khoẻ mạnh — chưa xác nhận được cây có bệnh này hay không.")
            }
            Diagnosis.Unsupported -> {
                Verdict(palette, Icons.Outlined.Info, "Chưa hỗ trợ chẩn đoán bệnh cho loài này", null)
                Body(palette, "Mô hình chẩn đoán hiện chỉ học 19 loài cây.")
            }
            is Diagnosis.Unverified -> Unit // không xảy ra: shown đã bóc lớp Unverified
        }
        if (diagnosis is Diagnosis.Unverified) ConfirmBox(diagnosis.candidate, palette, onConfirm)
    }
}

@Composable
private fun ConfirmBox(candidate: Plant, palette: Palette, onConfirm: (Boolean) -> Unit) {
    val name = candidate.viLower()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = null, tint = palette.ink, modifier = Modifier.size(18.dp))
            Text("Chưa xác minh được loài. Lá này có phải của $name không?", style = MaterialTheme.typography.bodyMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onConfirm(true) },
                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.ink)
            ) { Text("Đúng, $name", maxLines = 1) }
            OutlinedButton(
                onClick = { onConfirm(false) },
                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.border)
            ) { Text("Không phải", color = palette.ink) }
        }
    }
}

@Composable
private fun DiseaseSkeleton() {
    val palette = neutralPalette()
    TintedPanel(palette) {
        CardHeader("Tình trạng lá", "chờ kết quả loài", palette.ink)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(palette.dot))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Bone(0.56f, 15, palette.dot); Bone(0.38f, 11, palette.dot)
            }
        }
    }
}

@Composable
private fun TreatmentSheet(info: DiseaseInfo) {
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

// ---------------------------------------------------------------- nút cuối màn

@Composable
private fun Footer(state: ResultUiState, onPlantDetail: (String) -> Unit, onAddToGarden: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 16.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val ready = state as? ResultUiState.Ready
        when (val species = ready?.species) {
            is SpeciesSection.Failed -> {
                Text(
                    "Lưu tạm để không mất ảnh — tên loài điền sau, khi bạn thử lại từ Lịch sử",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                GardenButton(ready.inGarden, "Lưu tạm vào vườn", onAddToGarden, Modifier.fillMaxWidth(), outlined = true)
            }
            else -> {
                if (ready == null) {
                    Text(
                        "Đang phân tích ảnh…",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val found = species as? SpeciesSection.Found
                    OutlinedButton(
                        onClick = { found?.let { onPlantDetail((it.lookup.seedPlant ?: it.match.plant).scientificName) } },
                        enabled = found != null,
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, if (found != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                    ) { Text("Chi tiết loài") }
                    GardenButton(ready?.inGarden == true, "Thêm vào vườn", onAddToGarden, Modifier.weight(1f), enabled = found != null)
                }
            }
        }
    }
}

@Composable
private fun GardenButton(inGarden: Boolean, label: String, onClick: () -> Unit, modifier: Modifier, outlined: Boolean = false, enabled: Boolean = true) {
    val content: @Composable () -> Unit = {
        Icon(if (inGarden) Icons.Default.Check else Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(7.dp))
        Text(if (inGarden) "Đã ở trong vườn" else label)
    }
    val shape = RoundedCornerShape(14.dp)
    val sized = modifier.heightIn(min = 52.dp)
    if (outlined) {
        OutlinedButton(onClick, sized, enabled = enabled && !inGarden, shape = shape, border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)) { content() }
    } else {
        Button(onClick, sized, enabled = enabled && !inGarden, shape = shape) { content() }
    }
}

// ---------------------------------------------------------------- mảnh nhỏ

@Composable
private fun OutlinedPanel(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) { content() }
}

@Composable
private fun TintedPanel(palette: Palette, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.background)
            .border(1.5.dp, palette.border, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) { content() }
}

@Composable
private fun CardHeader(label: String, right: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = color, modifier = Modifier.weight(1f))
        Text(right, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
private fun Verdict(palette: Palette, icon: ImageVector, title: String, subtitle: String?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconDot(icon, palette.ink, palette.dot)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.ink) }
        }
    }
}

@Composable
private fun Body(palette: Palette, text: String) =
    Text(text, style = MaterialTheme.typography.bodyMedium, color = palette.ink)

@Composable
private fun SolidButton(palette: Palette, text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
        shape = ButtonShape,
        colors = ButtonDefaults.buttonColors(containerColor = palette.ink)
    ) { Text(text) }
}

@Composable
private fun IconDot(icon: ImageVector, tint: Color, background: Color) {
    Box(Modifier.size(42.dp).clip(CircleShape).background(background), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun Bone(widthFraction: Float, heightDp: Int, color: Color = MaterialTheme.colorScheme.surfaceContainerHighest) {
    Box(Modifier.fillMaxWidth(widthFraction).height(heightDp.dp).clip(RoundedCornerShape(6.dp)).background(color))
}

// ---------------------------------------------------------------- chữ

private fun percent(score: Float) = "${(score * 100).toInt()}%"

private fun Plant.viLower(): String = (vietnameseName ?: displayName).replaceFirstChar { it.lowercase() }

private fun severityText(severity: String) = when (severity) {
    "low" -> "Mức độ nhẹ"
    "medium" -> "Mức độ vừa"
    "high" -> "Mức độ nặng"
    else -> "Chưa rõ mức độ"
}

private fun confidenceText(confidence: Confidence) = when (confidence) {
    Confidence.HIGH -> "cao"
    Confidence.MEDIUM -> "trung bình"
}
