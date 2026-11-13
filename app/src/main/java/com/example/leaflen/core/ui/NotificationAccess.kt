package com.example.leaflen.core.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/** Trạng thái quyền gửi thông báo, tự đọc lại mỗi khi màn quay lại (người dùng có thể vừa bật trong Cài đặt). */
@Stable
class NotificationAccess internal constructor(enabled: Boolean) {
    var enabled by mutableStateOf(enabled)
        internal set

    internal var onRequest: () -> Unit = {}

    /** Hỏi quyền; đã bị từ chối hẳn (hệ thống không hiện hộp thoại nữa) thì mở trang cài đặt thông báo của app. */
    fun request() = onRequest()
}

@Composable
fun rememberNotificationAccess(): NotificationAccess {
    val context = LocalContext.current
    // Hỏi rồi mà bị từ chối thì lần sau mở Cài đặt: Android 13+ chỉ hiện hộp thoại tối đa hai lần
    var denied by rememberSaveable { mutableStateOf(false) }
    val access = remember { NotificationAccess(context.notificationsEnabled()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        access.enabled = context.notificationsEnabled()
        if (!granted) denied = true
    }
    access.onRequest = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !denied) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { access.enabled = context.notificationsEnabled() }
    return access
}

private fun Context.notificationsEnabled(): Boolean = NotificationManagerCompat.from(this).areNotificationsEnabled()
