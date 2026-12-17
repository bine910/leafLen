package com.example.leaflen.feature.badges

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.leaflen.domain.model.Badge
import com.example.leaflen.domain.repository.AchievementRepository
import com.example.leaflen.ui.theme.LeafLenTheme
import com.example.leaflen.ui.theme.LeafLensTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BadgeCelebrationViewModel @Inject constructor(
    private val achievements: AchievementRepository
) : ViewModel() {
    /** Huy hiệu đã mở mà chưa báo; mở cùng lúc nhiều cái thì gộp một hộp. */
    val unseen: StateFlow<List<Badge>> = achievements.observeUnseen()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun dismiss(badges: List<Badge>) {
        viewModelScope.launch { achievements.markSeen(badges) }
    }
}

/** Đặt ở gốc giao diện để hộp hiện trên mọi màn (planv4 9.44). */
@Composable
fun BadgeCelebration(onOpenBadges: () -> Unit, viewModel: BadgeCelebrationViewModel = hiltViewModel()) {
    val unseen by viewModel.unseen.collectAsStateWithLifecycle()
    if (unseen.isEmpty()) return
    BadgeCelebrationDialog(
        badges = unseen,
        onDismiss = { viewModel.dismiss(unseen) },
        onOpenBadges = {
            viewModel.dismiss(unseen)
            onOpenBadges()
        }
    )
}

@Composable
fun BadgeCelebrationDialog(badges: List<Badge>, onDismiss: () -> Unit = {}, onOpenBadges: () -> Unit = {}) {
    val ext = LeafLensTheme.extendedColors
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(ext.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(badges.first().icon, contentDescription = null, tint = ext.onAccent, modifier = Modifier.size(30.dp))
            }
        },
        title = {
            Text(if (badges.size == 1) "Mở huy hiệu mới!" else "Mở ${badges.size} huy hiệu mới!")
        },
        text = {
            Column(
                Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                badges.forEach { BadgeLine(it, showIcon = badges.size > 1) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tuyệt") } },
        dismissButton = { TextButton(onClick = onOpenBadges) { Text("Xem huy hiệu") } }
    )
}

@Composable
private fun BadgeLine(badge: Badge, showIcon: Boolean) {
    val ext = LeafLensTheme.extendedColors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (showIcon) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(ext.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(badge.icon, contentDescription = null, tint = ext.onAccent, modifier = Modifier.size(19.dp))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(badge.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(badge.condition, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Preview(name = "Chúc mừng — một huy hiệu")
@Composable
private fun CelebrationOnePreview() = LeafLenTheme { BadgeCelebrationDialog(listOf(Badge.STREAK_7)) }

@Preview(name = "Chúc mừng — nhiều huy hiệu")
@Composable
private fun CelebrationManyPreview() = LeafLenTheme {
    BadgeCelebrationDialog(listOf(Badge.FIRST_SCAN, Badge.FIRST_PLANT, Badge.SMALL_GARDEN, Badge.STREAK_3))
}
