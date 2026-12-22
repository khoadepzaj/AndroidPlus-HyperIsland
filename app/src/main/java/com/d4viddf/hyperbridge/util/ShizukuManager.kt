// Android+ modification: adapted from HyperBridge, 2026.
package com.d4viddf.hyperbridge.util

// Android+ modification: standard notification dispatch only; no privileged workaround.
import android.app.Notification
import android.content.Context
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object ShizukuManager {
    val isShizukuRunning: StateFlow<Boolean> = MutableStateFlow(false)
    val isPermissionGranted: StateFlow<Boolean> = MutableStateFlow(false)
    fun isShizukuInstalled(context: Context) = false
    fun requestPermission(context: Context, requestCode: Int) = Unit
    @RequiresPermission(android.Manifest.permission.POST_NOTIFICATIONS)
    fun notify(context: Context, id: Int, notification: Notification) {
        NotificationManagerCompat.from(context).notify(id, notification)
    }
    @RequiresPermission(android.Manifest.permission.POST_NOTIFICATIONS)
    suspend fun notifyInPlace(context: Context, id: Int, notification: Notification) = notify(context, id, notification)
    fun cancel(context: Context, id: Int) = NotificationManagerCompat.from(context).cancel(id)
    @RequiresPermission(android.Manifest.permission.POST_NOTIFICATIONS)
    fun notifyWithCancel(context: Context, id: Int, notification: Notification) {
        cancel(context, id)
        notify(context, id, notification)
    }
}
