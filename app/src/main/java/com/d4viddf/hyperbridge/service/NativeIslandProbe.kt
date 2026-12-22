package com.d4viddf.hyperbridge.service

// Android+ original user-initiated probe. Success only means the notification was posted.
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.util.isPostNotificationsEnabled
import io.github.d4viddf.hyperisland_kit.HyperIslandNotification

object NativeIslandProbe {
    private const val CHANNEL = "androidplus_probe"
    private const val ID = 184210
    fun post(context: Context) {
        if (!isPostNotificationsEnabled(context)) {
            Toast.makeText(context, "Enable notifications first", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Android+ Island test", NotificationManager.IMPORTANCE_HIGH))
            val title = "Android+ HyperIsland"
            val message = "Native Focus test"
            val focus = HyperIslandNotification.Builder(context, "androidplus_probe", title)
            focus.setChatInfo(title, message, "androidplus_icon", context.packageName)
            focus.setShowNotification(true)
            focus.setIslandFirstFloat(true)
            val notification = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title).setContentText(message)
                .setTimeoutAfter(8000L)
                .addExtras(focus.buildResourceBundle())
                .build()
            notification.extras.putString("miui.focus.param", focus.buildJsonParam())
            manager.notify(ID, notification)
            Toast.makeText(context, "Test posted — look at the status bar", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Unable to post test notification", Toast.LENGTH_SHORT).show()
        }
    }
}
