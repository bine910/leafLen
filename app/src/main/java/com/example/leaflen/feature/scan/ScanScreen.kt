package com.example.leaflen.feature.scan

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as GeoSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.leaflen.ui.theme.ButtonShape
import com.example.leaflen.ui.theme.LeafLensTheme
import java.io.File

// Màu riêng của màn camera (artboard 04): nền tối để không lẫn với khung ngắm
private val ScanBackground = Color(0xFF121711)
private val ViewfinderBackground = Color(0xFF1C231B)
private val Scrim = Color(0x990C100B)
private val HintScrim = Color(0xB80C100B)
private val OnDark = Color.White
private val OnDarkMuted = Color(0xFFD7E3D7)

/** Ảnh chụp ~1920 px: đủ cho Pl@ntNet và mô hình (224 px), nhẹ hơn nhiều so với ảnh 12MP khi upload. */
private val CaptureResolution = ResolutionSelector.Builder()
    .setResolutionStrategy(ResolutionStrategy(Size(1920, 1440), ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER))
    .build()

@Composable
fun ScanScreen(
    onBack: () -> Unit,
    onScanCreated: (Long) -> Unit,
    viewModel: ScanViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.created.collect(onScanCreated) }

    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var askedOnce by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasPermission = it
        askedOnce = true
    }
    LaunchedEffect(Unit) { if (!hasPermission && !askedOnce) permission.launch(Manifest.permission.CAMERA) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(viewModel::onImagePicked)
    }
    val pickImage = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }

    DarkSystemBars()

    Column(Modifier.fillMaxSize().background(ScanBackground)) {
        Box(Modifier.weight(1f).fillMaxWidth().background(ViewfinderBackground)) {
            if (hasPermission) {
                CameraViewfinder(viewModel, uiState, pickImage)
            } else {
                PermissionPanel(
                    permanentlyDenied = askedOnce && !shouldShowRationale(context),
                    onRequest = { permission.launch(Manifest.permission.CAMERA) },
                    onOpenSettings = {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                        )
                    },
                    onPickImage = pickImage
                )
            }
            ScanTopBar(onBack)
        }
    }
}

@Composable
private fun CameraViewfinder(viewModel: ScanViewModel, uiState: ScanUiState, onPickImage: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var flashOn by rememberSaveable { mutableStateOf(false) }
    var backCamera by rememberSaveable { mutableStateOf(true) }
    var showTips by rememberSaveable { mutableStateOf(false) }
    val quota by viewModel.remainingQuota.collectAsStateWithLifecycle()

    val controller = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(LifecycleCameraController.IMAGE_CAPTURE)
            imageCaptureResolutionSelector = CaptureResolution
        }
    }
    DisposableEffect(lifecycleOwner) {
        controller.bindToLifecycle(lifecycleOwner)
        onDispose { controller.unbind() }
    }
    LaunchedEffect(flashOn) {
        controller.imageCaptureFlashMode = if (flashOn) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
    }
    LaunchedEffect(backCamera) {
        controller.cameraSelector = if (backCamera) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
    }

    fun capture() {
        val file: File = viewModel.captureTarget()
        controller.takePicture(
            ImageCapture.OutputFileOptions.Builder(file).build(),
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) = viewModel.onPhotoCaptured(file)
                override fun onError(exception: ImageCaptureException) {
                    file.delete()
                    viewModel.onCaptureFailed()
                }
            }
        )
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            // PreviewView có sẵn chạm để lấy nét và chụm để zoom
            AndroidView(
                factory = { PreviewView(it).apply { this.controller = controller; scaleType = PreviewView.ScaleType.FILL_CENTER } },
                modifier = Modifier.fillMaxSize()
            )
            LeafFrame(Modifier.align(Alignment.Center))
            CaptureHint(
                text = (uiState as? ScanUiState.Error)?.message ?: "Đặt một lá vào khung, nền càng đơn giản càng chính xác",
                isError = uiState is ScanUiState.Error,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp, start = 24.dp, end = 24.dp)
            )
            Row(
                Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 18.dp, end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RoundIcon(
                    if (flashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    if (flashOn) "Tắt đèn flash" else "Bật đèn flash"
                ) { flashOn = !flashOn }
                RoundIcon(Icons.AutoMirrored.Outlined.HelpOutline, "Mẹo chụp ảnh") { showTips = true }
            }
        }

        ShutterBar(
            busy = uiState == ScanUiState.Busy,
            quota = quota,
            onPickImage = onPickImage,
            onCapture = ::capture,
            onFlip = {
                val next = if (backCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                if (controller.hasCamera(next)) backCamera = !backCamera
            }
        )
    }

    if (showTips) CaptureTips { showTips = false }
}

@Composable
private fun ScanTopBar(onBack: () -> Unit) {
    Box(Modifier.statusBarsPadding().padding(top = 18.dp, start = 16.dp)) {
        RoundIcon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại", onBack)
    }
}

/** F1.11: khung ngắm một lá + vạch vàng giữa khung, như artboard 04. */
@Composable
private fun LeafFrame(modifier: Modifier) {
    val amber = LeafLensTheme.extendedColors.accent
    Canvas(modifier.size(268.dp)) {
        val arm = 38.dp.toPx()
        val stroke = 3.5.dp.toPx()
        val radius = CornerRadius(14.dp.toPx())
        val w = size.width
        val h = size.height
        // Bốn góc: vẽ hình chữ nhật bo góc rồi chỉ giữ phần góc bằng clip
        listOf(Offset(0f, 0f), Offset(w - arm, 0f), Offset(0f, h - arm), Offset(w - arm, h - arm)).forEach { corner ->
            clipRect(corner.x, corner.y, corner.x + arm, corner.y + arm) {
                drawRoundRect(
                    color = OnDark,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = GeoSize(w - stroke, h - stroke),
                    cornerRadius = radius,
                    style = Stroke(stroke)
                )
            }
        }
        drawLine(amber.copy(alpha = 0.85f), Offset(0f, h / 2), Offset(w, h / 2), strokeWidth = 2.dp.toPx())
    }
}

@Composable
private fun CaptureHint(text: String, isError: Boolean, modifier: Modifier) {
    Row(
        modifier
            .clip(CircleShape)
            .background(HintScrim)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = if (isError) MaterialTheme.colorScheme.errorContainer else LeafLensTheme.extendedColors.accent, modifier = Modifier.size(17.dp))
        Text(text, color = OnDark, fontSize = 12.5.sp, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ShutterBar(busy: Boolean, quota: Int?, onPickImage: () -> Unit, onCapture: () -> Unit, onFlip: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(ScanBackground)
            .navigationBarsPadding()
            .height(176.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ShutterButtons(busy, onPickImage, onCapture, onFlip)
        if (quota != null) QuotaLine(quota)
    }
}

/** F1.6: số của cả API key, cập nhật sau mỗi lần gọi Pl@ntNet. */
@Composable
private fun QuotaLine(remaining: Int) {
    val low = remaining < LOW_QUOTA
    Text(
        if (remaining == 0) "Hết lượt nhận dạng loài hôm nay · vẫn kiểm tra bệnh được"
        else "Còn $remaining lượt nhận dạng loài hôm nay",
        color = if (low) LeafLensTheme.extendedColors.accent else OnDarkMuted,
        fontSize = 12.sp,
        style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 24.dp)
    )
}

private const val LOW_QUOTA = 50

@Composable
private fun ShutterButtons(busy: Boolean, onPickImage: () -> Unit, onCapture: () -> Unit, onFlip: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        SquareIcon(Icons.Outlined.PhotoLibrary, "Chọn ảnh từ thư viện", onPickImage)
        IconButton(
            onClick = onCapture,
            enabled = !busy,
            modifier = Modifier.size(78.dp).border(4.dp, OnDark, CircleShape)
        ) {
            Box(Modifier.size(60.dp).clip(CircleShape).background(OnDark), contentAlignment = Alignment.Center) {
                if (busy) CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 3.dp)
                else Icon(Icons.Default.Eco, contentDescription = "Chụp ảnh", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            }
        }
        SquareIcon(Icons.Default.Cameraswitch, "Đổi camera trước sau", onFlip)
    }
}

@Composable
private fun RoundIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(44.dp),
        colors = IconButtonDefaults.iconButtonColors(containerColor = Scrim, contentColor = OnDark)
    ) { Icon(icon, contentDescription = description, modifier = Modifier.size(21.dp)) }
}

@Composable
private fun SquareIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp).border(1.5.dp, OnDark.copy(alpha = 0.26f), RoundedCornerShape(14.dp))
    ) { Icon(icon, contentDescription = description, tint = OnDark, modifier = Modifier.size(22.dp)) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CaptureTips(onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Mẹo chụp để chẩn đoán chính xác", style = MaterialTheme.typography.titleLarge)
            // Kéo ảnh về gần ảnh lúc train: một lá, nền trơn (planv4 2.7)
            listOf(
                "Chụp một lá, để lá chiếm gần hết khung.",
                "Đặt lá lên nền trơn: tờ giấy trắng, lòng bàn tay hoặc mặt bàn.",
                "Đủ sáng, tránh nắng gắt chiếu thẳng và bóng đổ lên lá.",
                "Giữ máy yên, chạm vào lá trên màn hình để lấy nét."
            ).forEachIndexed { i, tip ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("${i + 1}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(tip, style = MaterialTheme.typography.bodyLarge)
                }
            }
            Button(onClick = onDismiss, shape = ButtonShape, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Đã hiểu") }
        }
    }
}

@Composable
private fun PermissionPanel(permanentlyDenied: Boolean, onRequest: () -> Unit, onOpenSettings: () -> Unit, onPickImage: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Cần quyền camera để chụp lá", color = OnDark, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(
            if (permanentlyDenied) "Bạn đã tắt quyền camera cho LeafLens. Bật lại trong Cài đặt, hoặc chọn một ảnh có sẵn."
            else "Ảnh chỉ dùng để nhận dạng loài và kiểm tra bệnh. Bạn cũng có thể chọn một ảnh có sẵn.",
            color = OnDarkMuted,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Button(
            onClick = if (permanentlyDenied) onOpenSettings else onRequest,
            shape = ButtonShape,
            colors = ButtonDefaults.buttonColors(containerColor = OnDark, contentColor = MaterialTheme.colorScheme.onSurface)
        ) { Text(if (permanentlyDenied) "Mở Cài đặt" else "Cho phép camera") }
        OutlinedButton(onClick = onPickImage, shape = ButtonShape, border = BorderStroke(1.5.dp, OnDark.copy(alpha = 0.4f))) {
            Text("Chọn ảnh từ thư viện", color = OnDark)
        }
    }
}

/** Nền camera tối: tạm đổi icon thanh hệ thống sang màu sáng, trả lại khi rời màn. */
@Composable
private fun DarkSystemBars() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as Activity).window
        val bars = WindowCompat.getInsetsController(window, view)
        val lightStatus = bars.isAppearanceLightStatusBars
        val lightNav = bars.isAppearanceLightNavigationBars
        bars.isAppearanceLightStatusBars = false
        bars.isAppearanceLightNavigationBars = false
        onDispose {
            bars.isAppearanceLightStatusBars = lightStatus
            bars.isAppearanceLightNavigationBars = lightNav
        }
    }
}

private fun shouldShowRationale(context: android.content.Context): Boolean =
    (context as? Activity)?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == true
