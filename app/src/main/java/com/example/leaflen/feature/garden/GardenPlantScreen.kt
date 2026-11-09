package com.example.leaflen.feature.garden

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.leaflen.core.ui.TreatmentSheet
import com.example.leaflen.core.ui.severityText
import com.example.leaflen.domain.model.CareType
import com.example.leaflen.domain.model.DiseaseInfo
import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.model.PlantHealth
import com.example.leaflen.ui.theme.ButtonShape
import com.example.leaflen.ui.theme.ChipShape
import com.example.leaflen.ui.theme.LeafLensTheme
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Composable
fun GardenPlantScreen(
    onBack: () -> Unit,
    onSpeciesClick: (String) -> Unit,
    viewModel: GardenPlantViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) { viewModel.messages.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(viewModel) { viewModel.deleted.collect { onBack() } }

    GardenPlantContent(
        state = state,
        snackbar = snackbar,
        onBack = onBack,
        onSpeciesClick = onSpeciesClick,
        onWater = viewModel::water,
        onAddPhoto = viewModel::addPhoto,
        onSave = viewModel::save,
        onDelete = viewModel::delete
    )
}

/** Stateless để preview. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GardenPlantContent(
    state: GardenPlantUiState,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit = {},
    onSpeciesClick: (String) -> Unit = {},
    onWater: () -> Unit = {},
    onAddPhoto: (Uri, String?) -> Unit = { _, _ -> },
    onSave: (String, String?, Int?) -> Unit = { _, _, _ -> },
    onDelete: () -> Unit = {}
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var pendingPhoto by rememberSaveable { mutableStateOf<Uri?>(null) }
    var treatment by remember { mutableStateOf<DiseaseInfo?>(null) }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pendingPhoto = uri
    }

    Scaffold(
        // Ảnh đầu màn vẽ tràn dưới thanh trạng thái như màn Chi tiết
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbar, Modifier.navigationBarsPadding()) }
    ) { padding ->
        when (state) {
            GardenPlantUiState.Loading -> Box(Modifier.fillMaxSize().padding(padding)) {
                CircleButton(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại", onBack, Modifier.statusBarsPadding().padding(16.dp))
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
            GardenPlantUiState.NotFound -> Column(Modifier.fillMaxSize().padding(padding)) {
                CircleButton(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại", onBack, Modifier.statusBarsPadding().padding(16.dp))
                Text(
                    "Cây này không còn trong vườn.",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                )
            }
            is GardenPlantUiState.Ready -> Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
            ) {
                Hero(state.plant, onBack, onEdit = { editing = true })
                Title(state.plant, state.health, onSpeciesClick)
                WaterCard(state.plant, state.dueInDays, onClick = { editing = true })
                Actions(
                    onWater = onWater,
                    onAddPhoto = { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                )
                Journal(state.journal, state.now, onTreatment = { treatment = it })
            }
        }
    }

    val ready = state as? GardenPlantUiState.Ready
    if (editing && ready != null) {
        EditSheet(
            plant = ready.plant,
            onDismiss = { editing = false },
            onSave = { name, location, days -> onSave(name, location, days); editing = false },
            onDelete = { editing = false; onDelete() }
        )
    }
    pendingPhoto?.let { uri ->
        PhotoNoteDialog(
            onDismiss = { pendingPhoto = null },
            onConfirm = { note -> onAddPhoto(uri, note); pendingPhoto = null }
        )
    }
    treatment?.let { info ->
        ModalBottomSheet(onDismissRequest = { treatment = null }) { TreatmentSheet(info) }
    }
}

// ---------------------------------------------------------------- đầu màn

private val HeroHeight = 172.dp

@Composable
private fun Hero(plant: GardenPlant, onBack: () -> Unit, onEdit: () -> Unit) {
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(Modifier.fillMaxWidth().height(HeroHeight + statusBar)) {
        PlantPhoto(plant, MaterialTheme.colorScheme.primaryContainer, iconSize = 88.dp, modifier = Modifier.fillMaxSize())
        CircleButton(
            Icons.AutoMirrored.Filled.ArrowBack, "Quay lại", onBack,
            Modifier.align(Alignment.TopStart).statusBarsPadding().padding(start = 16.dp, top = 14.dp)
        )
        CircleButton(
            Icons.Outlined.Edit, "Sửa thông tin cây", onEdit,
            Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(end = 16.dp, top = 14.dp)
        )
    }
}

@Composable
private fun CircleButton(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.92f))
            .clickable(onClickLabel = label, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun Title(plant: GardenPlant, health: PlantHealth?, onSpeciesClick: (String) -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(plant.nickname, style = MaterialTheme.typography.titleLarge)
            val name = plant.scientificName
            if (name != null) {
                // Mở hướng dẫn chăm sóc đầy đủ của loài
                Text(
                    listOfNotNull(name, plant.location).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    fontStyle = FontStyle.Italic,
                    color = muted,
                    modifier = Modifier.clickable(onClickLabel = "Xem hướng dẫn chăm sóc", role = Role.Button) { onSpeciesClick(name) }
                )
            } else {
                Text(
                    listOfNotNull("Chưa rõ loài — thử lại lần quét ở Lịch sử", plant.location).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    color = muted
                )
            }
        }
        health?.let { HealthChip(it) }
    }
}

@Composable
private fun HealthChip(health: PlantHealth) {
    val ext = LeafLensTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val (text, colors, icon) = when (health) {
        PlantHealth.Healthy -> Triple("Khoẻ", scheme.primaryContainer to scheme.onPrimaryContainer, Icons.Default.Check)
        is PlantHealth.Sick -> Triple("Có bệnh", ext.warningContainer to ext.onWarningContainer, Icons.Outlined.Healing)
    }
    Row(
        Modifier
            .clip(ChipShape)
            .background(colors.first)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.second, modifier = Modifier.size(13.dp))
        Text(text, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp), fontWeight = FontWeight.SemiBold, color = colors.second)
    }
}

@Composable
private fun WaterCard(plant: GardenPlant, dueInDays: Int?, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val ext = LeafLensTheme.extendedColors
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .padding(start = 20.dp, end = 20.dp, top = 14.dp)
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, scheme.outline, shape)
            .clickable(onClickLabel = "Đổi lịch tưới", role = Role.Button, onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        IconTile(Icons.Outlined.WaterDrop, scheme.primaryContainer, scheme.primary, size = 42.dp, radius = 12.dp, iconSize = 21.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val interval = plant.waterIntervalDays
            Text(
                waterText(dueInDays) ?: "Chưa có lịch tưới",
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                color = if (dueInDays != null && dueInDays < 0) ext.onWarningContainer else scheme.onSurface
            )
            Text(
                when {
                    interval == null -> "Chạm để đặt số ngày giữa hai lần tưới"
                    plant.customWaterDays != null -> "Mỗi $interval ngày · bạn tự đặt"
                    else -> "Mỗi $interval ngày · theo hướng dẫn của loài"
                },
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun Actions(onWater: () -> Unit, onAddPhoto: () -> Unit) {
    Row(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Button(onClick = onWater, shape = ButtonShape, modifier = Modifier.weight(1f).heightIn(min = 46.dp)) {
            Icon(Icons.Outlined.WaterDrop, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Tưới ngay", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        }
        OutlinedButton(
            onClick = onAddPhoto,
            shape = ButtonShape,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            modifier = Modifier.weight(1f).heightIn(min = 46.dp)
        ) {
            Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Thêm ảnh", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

// ---------------------------------------------------------------- nhật ký

@Composable
private fun Journal(entries: List<JournalEntry>, now: Long, onTreatment: (DiseaseInfo) -> Unit) {
    Column(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Nhật ký", style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.5.sp))
            Text(
                journalSummary(entries, now),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        Column {
            entries.forEachIndexed { index, entry ->
                TimelineRow(entry, now, first = index == 0, last = index == entries.lastIndex, onTreatment)
            }
        }
    }
}

internal fun journalSummary(entries: List<JournalEntry>, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val oldest = entries.minOfOrNull { it.at } ?: return "chưa có mục nào"
    val days = ChronoUnit.DAYS.between(oldest.toDate(zone), now.toDate(zone))
    val span = when {
        days < 1 -> "từ hôm nay"
        days < 30 -> "$days ngày"
        days < 365 -> "${days / 30} tháng"
        else -> "${days / 365} năm"
    }
    return "${entries.size} mục · $span"
}

private val RailLine = Color(0xFFE0E8E0)
private val RailDot = Color(0xFFBFD2C4)
private val RailDotWarning = Color(0xFFD9A77A)
private val SickThumb = Color(0xFFF6E6D6)

@Composable
private fun TimelineRow(entry: JournalEntry, now: Long, first: Boolean, last: Boolean, onTreatment: (DiseaseInfo) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val sick = (entry as? JournalEntry.Scan)?.health as? PlantHealth.Sick
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(13.dp)) {
        Column(Modifier.width(14.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            val dot = Modifier.padding(top = 5.dp).size(11.dp).clip(CircleShape)
            if (first) Box(dot.background(scheme.primary))
            else Box(dot.background(Color.White).border(2.5.dp, if (sick != null) RailDotWarning else RailDot, CircleShape))
            if (!last) Box(Modifier.width(2.dp).weight(1f).background(RailLine))
        }
        Box(Modifier.weight(1f).padding(bottom = if (last) 0.dp else 16.dp)) {
            when (entry) {
                is JournalEntry.Log -> LogEntry(entry, now, first)
                is JournalEntry.Scan -> ScanEntry(entry, now, first, onTreatment)
                is JournalEntry.Added -> SmallEntry(
                    Icons.Default.Add, scheme.surfaceVariant, scheme.onSurfaceVariant,
                    dateLabel(entry.at, now), "Thêm vào vườn", highlight = first
                )
            }
        }
    }
}

@Composable
private fun LogEntry(entry: JournalEntry.Log, now: Long, highlight: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val log = entry.entry
    val date = dateLabel(log.loggedAt, now)
    val photo = log.photoPath
    when {
        photo != null -> PhotoEntry(
            photo = { Thumb(File(photo), scheme.surfaceVariant) },
            date = date,
            dateColor = if (highlight) scheme.primary else scheme.onSurfaceVariant,
            title = log.note ?: "Ảnh mới"
        )
        else -> {
            val (icon, title) = when (log.type) {
                CareType.WATER -> Icons.Outlined.WaterDrop to "Đã tưới"
                CareType.FERTILIZE -> Icons.Outlined.Eco to "Đã bón phân"
                CareType.PRUNE -> Icons.Outlined.Eco to "Đã cắt tỉa"
                CareType.REPOT -> Icons.Outlined.Eco to "Đã thay chậu"
                CareType.TREAT -> Icons.Outlined.Healing to "Đã xử lý bệnh"
                CareType.NOTE -> Icons.Outlined.EditNote to "Ghi chú"
            }
            SmallEntry(icon, scheme.primaryContainer, scheme.primary, date, title, body = log.note, highlight = highlight)
        }
    }
}

@Composable
private fun ScanEntry(entry: JournalEntry.Scan, now: Long, highlight: Boolean, onTreatment: (DiseaseInfo) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val ext = LeafLensTheme.extendedColors
    val sick = entry.health as? PlantHealth.Sick
    PhotoEntry(
        photo = { Thumb(File(entry.imagePath), if (sick != null) SickThumb else scheme.surfaceVariant) },
        date = "${dateLabel(entry.at, now)} · quét lá",
        dateColor = when {
            sick != null -> ext.onWarningContainer
            highlight -> scheme.primary
            else -> scheme.onSurfaceVariant
        },
        title = when (entry.health) {
            is PlantHealth.Sick -> "${entry.health.disease.diseaseVi} — ${severityText(entry.health.disease.severity).lowercase()}"
            PlantHealth.Healthy -> "Lá khoẻ mạnh"
            null -> "Đã quét lá"
        },
        action = sick?.let { { TextLink("Xem cách xử lý") { onTreatment(it.disease) } } }
    )
}

@Composable
private fun PhotoEntry(
    photo: @Composable () -> Unit,
    date: String,
    dateColor: Color,
    title: String,
    action: (@Composable () -> Unit)? = null
) {
    Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        photo()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(date, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp), fontWeight = FontWeight.SemiBold, color = dateColor)
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            action?.invoke()
        }
    }
}

@Composable
private fun Thumb(file: File, background: Color) {
    Box(
        Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Outlined.Eco, contentDescription = null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), modifier = Modifier.size(28.dp))
        AsyncImage(model = file, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun SmallEntry(
    icon: ImageVector,
    tileColor: Color,
    iconColor: Color,
    date: String,
    title: String,
    body: String? = null,
    highlight: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(icon, tileColor, iconColor, size = 34.dp, radius = 11.dp, iconSize = 17.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                date,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                fontWeight = FontWeight.SemiBold,
                color = if (highlight) scheme.primary else scheme.onSurfaceVariant
            )
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            body?.let { Text(it, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp), color = scheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun IconTile(icon: ImageVector, background: Color, tint: Color, size: Dp, radius: Dp, iconSize: Dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(radius)).background(background),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun TextLink(text: String, onClick: () -> Unit) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .heightIn(min = 32.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp)
    )
}

private val DayMonth = DateTimeFormatter.ofPattern("dd/MM")
private val DayMonthYear = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private fun Long.toDate(zone: ZoneId) = Instant.ofEpochMilli(this).atZone(zone).toLocalDate()

internal fun dateLabel(at: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val date = at.toDate(zone)
    val today = now.toDate(zone)
    return when {
        date == today -> "Hôm nay"
        date == today.minusDays(1) -> "Hôm qua"
        date.year == today.year -> date.format(DayMonth)
        else -> date.format(DayMonthYear)
    }
}

// ---------------------------------------------------------------- hộp thoại

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditSheet(
    plant: GardenPlant,
    onDismiss: () -> Unit,
    onSave: (String, String?, Int?) -> Unit,
    onDelete: () -> Unit
) {
    var nickname by rememberSaveable { mutableStateOf(plant.nickname) }
    var location by rememberSaveable { mutableStateOf(plant.location.orEmpty()) }
    var days by rememberSaveable { mutableStateOf(plant.customWaterDays?.toString().orEmpty()) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val range = GardenPlantViewModel.WATER_DAYS_RANGE
    val parsedDays = days.toIntOrNull()
    val daysError = days.isNotEmpty() && (parsedDays == null || parsedDays !in range)
    val canSave = nickname.isNotBlank() && !daysError

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Sửa thông tin cây", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it },
                label = { Text("Tên gọi") },
                singleLine = true,
                isError = nickname.isBlank(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Vị trí") },
                placeholder = { Text("Ví dụ: Ban công, Phòng khách") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = days,
                onValueChange = { value -> days = value.filter(Char::isDigit).take(2) },
                label = { Text("Tưới mỗi bao nhiêu ngày") },
                placeholder = {
                    Text(plant.careWaterDays?.let { "Để trống: theo loài, $it ngày" } ?: "Ví dụ: 5")
                },
                supportingText = {
                    Text(
                        if (daysError) "Nhập từ ${range.first} đến ${range.last} ngày"
                        else plant.careWaterDays?.let { "Để trống để theo hướng dẫn của loài ($it ngày)" }
                            ?: "Loài này chưa có hướng dẫn tưới, hãy tự đặt"
                    )
                },
                isError = daysError,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSave(nickname, location, parsedDays) },
                enabled = canSave,
                shape = ButtonShape,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("Lưu") }
            TextButton(
                onClick = { confirmDelete = true },
                shape = ButtonShape,
                colors = ButtonDefaults.textButtonColors(contentColor = LeafLensTheme.extendedColors.onWarningContainer),
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
            ) { Text("Xoá khỏi vườn") }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Xoá ${plant.nickname} khỏi vườn?") },
            text = { Text("Nhật ký và ảnh bạn thêm cho cây này sẽ bị xoá. Lần quét gốc vẫn còn trong Lịch sử.") },
            confirmButton = {
                TextButton(
                    onClick = { confirmDelete = false; onDelete() },
                    colors = ButtonDefaults.textButtonColors(contentColor = LeafLensTheme.extendedColors.onWarningContainer)
                ) { Text("Xoá") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Huỷ") } }
        )
    }
}

@Composable
private fun PhotoNoteDialog(onDismiss: () -> Unit, onConfirm: (String?) -> Unit) {
    var note by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm ảnh vào nhật ký") },
        text = {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = { Text("Ghi chú (không bắt buộc)") },
                placeholder = { Text("Ví dụ: Ra lá mới") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(note.ifBlank { null }) }) { Text("Lưu") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Huỷ") } }
    )
}
