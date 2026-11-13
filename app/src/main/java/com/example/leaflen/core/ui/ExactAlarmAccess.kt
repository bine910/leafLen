package com.example.leaflen.core.ui

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/**
 * Quyền báo thức chính xác (nhắc tưới đúng giờ). Không có hộp thoại xin quyền: chỉ mở được trang Cài đặt
 * "Báo thức và lời nhắc" của app, nên đọc lại mỗi khi màn quay lại.
 */
@Stable
class ExactAlarmAccess internal constructor(enabled: Boolean, private val open: () -> Unit) {
    var enabled by mutableStateOf(enabled)
        internal set

    fun request() = open()
}

@Composable
fun rememberExactAlarmAccess(): ExactAlarmAccess {
    val context = LocalContext.current
    val access = remember {
        ExactAlarmAccess(context.canScheduleExact()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { access.enabled = context.canScheduleExact() }
    return access
}

private fun Context.canScheduleExact(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S || getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
