package com.example.leaflen.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.leaflen.core.ui.rememberExactAlarmAccess
import com.example.leaflen.core.ui.rememberNotificationAccess
import com.example.leaflen.domain.model.Region
import com.example.leaflen.feature.garden.Choice
import com.example.leaflen.ui.theme.ButtonShape
import com.example.leaflen.ui.theme.LeafLenTheme
import com.example.leaflen.ui.theme.LeafLensTheme
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(onDone: () -> Unit, viewModel: OnboardingViewModel = hiltViewModel()) {
    val region by viewModel.region.collectAsStateWithLifecycle()
    val notifications = rememberNotificationAccess()
    val exactAlarms = rememberExactAlarmAccess()
    OnboardingContent(
        region = region,
        notificationsEnabled = notifications.enabled,
        exactAlarmsEnabled = exactAlarms.enabled,
        onRegion = viewModel::setRegion,
        onEnableNotifications = notifications::request,
        onEnableExactAlarms = exactAlarms::request,
        onFinish = { viewModel.finish(onDone) }
    )
}

private const val PAGES = 3

/** Stateless để preview; [initialPage] chỉ dùng cho preview từng trang. */
@Composable
fun OnboardingContent(
    region: Region?,
    notificationsEnabled: Boolean,
    exactAlarmsEnabled: Boolean,
    initialPage: Int = 0,
    onRegion: (Region) -> Unit = {},
    onEnableNotifications: () -> Unit = {},
    onEnableExactAlarms: () -> Unit = {},
    onFinish: () -> Unit = {}
) {
    val pager = rememberPagerState(initialPage) { PAGES }
    val scope = rememberCoroutineScope()
    // settledPage, không phải currentPage: currentPage đổi khi trang mới vừa trượt quá nửa, nên bấm "Tiếp tục"
    // hai lần liên tiếp sẽ trúng "Bắt đầu" và bỏ qua trang cài đặt
    val last = pager.settledPage == PAGES - 1
    // Back lùi trang thay vì thoát app giữa chừng
    BackHandler(enabled = pager.settledPage > 0) {
        if (!pager.isScrollInProgress) scope.launch { pager.animateScrollToPage(pager.settledPage - 1) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            if (!last) {
                TextButton(onClick = onFinish, shape = ButtonShape, modifier = Modifier.heightIn(min = 44.dp)) {
                    Text("Bỏ qua", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.Top) { page ->
            when (page) {
                0 -> IntroPage(
                    step = 1,
                    title = "Nhận ra cây\nchỉ với một tấm ảnh",
                    body = "Chụp một chiếc lá, LeafLens tra loài và đối chiếu với 65 loài cây phổ biến ở Việt Nam để gợi ý cách chăm.",
                    frame = Icons.Outlined.CenterFocusWeak,
                    badge = null
                )
                1 -> IntroPage(
                    step = 2,
                    title = "Phát hiện bệnh\ntrước khi quá muộn",
                    body = "Chụp lá cây, mô hình chạy ngay trên máy và chỉ ra dấu hiệu bệnh cùng cách xử lý. Không cần mạng, không gửi ảnh đi đâu.",
                    frame = Icons.Outlined.CenterFocusWeak,
                    badge = Icons.Outlined.HealthAndSafety
                )
                else -> SetupPage(region, notificationsEnabled, exactAlarmsEnabled, onRegion, onEnableNotifications, onEnableExactAlarms)
            }
        }
        Column(
            Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp)
        ) {
            PageDots(pager.currentPage)
            Button(
                onClick = {
                    when {
                        pager.isScrollInProgress -> Unit   // đang trượt: bỏ qua cú bấm thứ hai
                        last -> onFinish()
                        else -> scope.launch { pager.animateScrollToPage(pager.settledPage + 1) }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
            ) {
                Text(if (last) "Bắt đầu" else "Tiếp tục", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(19.dp))
            }
        }
    }
}

// ---------------------------------------------------------------- trang giới thiệu

@Composable
private fun IntroPage(step: Int, title: String, body: String, frame: ImageVector, badge: ImageVector?) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(
            Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .height(318.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            // Minh hoạ: khung quét quanh chiếc lá; trang bệnh có thêm huy hiệu khiên
            Icon(frame, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(220.dp))
            Icon(Icons.Outlined.Eco, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(110.dp))
            if (badge != null) {
                Box(
                    Modifier
                        .offset(x = 62.dp, y = 58.dp)
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(badge, contentDescription = null, tint = LeafLensTheme.extendedColors.warning, modifier = Modifier.size(30.dp))
                }
            }
        }
        PageText(step, title, body)
    }
}

@Composable
private fun PageText(step: Int, title: String, body: String) {
    Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 32.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            "BƯỚC $step / $PAGES",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(title, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.headlineMedium)
        Text(body, fontSize = 15.sp, lineHeight = 24.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
    }
}

// ---------------------------------------------------------------- trang cài đặt

@Composable
private fun SetupPage(
    region: Region?,
    notificationsEnabled: Boolean,
    exactAlarmsEnabled: Boolean,
    onRegion: (Region) -> Unit,
    onEnableNotifications: () -> Unit,
    onEnableExactAlarms: () -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        PageText(
            step = 3,
            title = "Vườn của bạn",
            body = "Hai cài đặt nhỏ để lịch tưới đúng với nơi bạn ở. Đổi lại được bất cứ lúc nào trong bảng Nhắc tưới."
        )
        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("Khí hậu nơi bạn ở")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice("Miền Bắc", selected = region == Region.NORTH, Modifier.weight(1f)) { onRegion(Region.NORTH) }
                Choice("Miền Nam", selected = region == Region.SOUTH, Modifier.weight(1f)) { onRegion(Region.SOUTH) }
            }
            Text(
                "Mùa lạnh ở miền Bắc, lịch tưới tự giãn ra để cây không bị úng.",
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(14.dp))
            SectionLabel("Nhắc tưới")
            SetupRow(
                icon = Icons.Outlined.NotificationsActive,
                title = "Cho phép thông báo",
                subtitle = if (notificationsEnabled) "Đã bật" else "Để LeafLens nhắc khi tới lịch tưới",
                done = notificationsEnabled,
                onClick = onEnableNotifications
            )
            if (notificationsEnabled) {
                SetupRow(
                    icon = Icons.Outlined.AlarmOn,
                    title = "Nhắc đúng giờ",
                    subtitle = if (exactAlarmsEnabled) "Đã bật" else "Chưa bật thì nhắc có thể trễ tới 10 phút",
                    done = exactAlarmsEnabled,
                    onClick = onEnableExactAlarms
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun SetupRow(icon: ImageVector, title: String, subtitle: String, done: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, scheme.outline, shape)
            .then(if (done) Modifier else Modifier.clickable(onClickLabel = "Bật", role = Role.Button, onClick = onClick))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(scheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(21.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, fontSize = 12.5.sp, color = scheme.onSurfaceVariant)
        }
        if (done) {
            Icon(Icons.Filled.CheckCircle, contentDescription = "Đã bật", tint = scheme.primary, modifier = Modifier.size(22.dp))
        } else {
            Text("Bật", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = scheme.primary)
        }
    }
}

// ---------------------------------------------------------------- chấm trang

@Composable
private fun PageDots(current: Int) {
    Row(
        Modifier.fillMaxWidth().semantics { contentDescription = "Trang ${current + 1} trên $PAGES" },
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(PAGES) { i ->
            val width by animateDpAsState(if (i == current) 24.dp else 7.dp, label = "dot")
            Box(
                Modifier
                    .size(width = width, height = 7.dp)
                    .clip(CircleShape)
                    .background(if (i == current) MaterialTheme.colorScheme.primary else DotInactive)
            )
        }
    }
}

private val DotInactive = Color(0xFFC6D4C8)

// ---------------------------------------------------------------- preview

@Preview(name = "Onboarding 1", widthDp = 390, heightDp = 844)
@Composable
private fun Page1Preview() = LeafLenTheme { OnboardingContent(Region.NORTH, false, false, initialPage = 0) }

@Preview(name = "Onboarding 2", widthDp = 390, heightDp = 844)
@Composable
private fun Page2Preview() = LeafLenTheme { OnboardingContent(Region.NORTH, false, false, initialPage = 1) }

@Preview(name = "Onboarding 3", widthDp = 390, heightDp = 844)
@Composable
private fun Page3Preview() = LeafLenTheme { OnboardingContent(Region.SOUTH, true, false, initialPage = 2) }
