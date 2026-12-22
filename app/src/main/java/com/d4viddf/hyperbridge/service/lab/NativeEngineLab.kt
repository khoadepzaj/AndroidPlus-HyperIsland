package com.d4viddf.hyperbridge.service.lab

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.util.isPostNotificationsEnabled
import io.github.d4viddf.hyperisland_kit.HyperIslandNotification
import io.github.d4viddf.hyperisland_kit.HyperPicture
import io.github.d4viddf.hyperisland_kit.models.ImageTextInfoLeft
import io.github.d4viddf.hyperisland_kit.models.ImageTextInfoRight
import io.github.d4viddf.hyperisland_kit.models.PicInfo
import io.github.d4viddf.hyperisland_kit.models.TextInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Original, explicit user-initiated test; no source notifications or personal data. */
enum class LabMode(val live: Boolean, val focus: Boolean) {
    STANDARD(false, false), LIVE(true, false), FOCUS(false, true), HYBRID(true, true)
}

data class LabState(
    val mode: LabMode? = null,
    val secondsLeft: Int = 0,
    val posted: Boolean = false,
    val promotable: Boolean? = null,
    val promoted: Boolean? = null,
    val outcome: String = ""
)

object NativeEngineLab {
    private const val CHANNEL = "androidplus_native_lab_v1"
    private const val ID = 184221
    private const val DURATION = 60
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val state = MutableStateFlow(LabState())
    val status = state.asStateFlow()
    private var job: Job? = null
    private var generation = 0L

    fun start(context: Context, mode: LabMode, accent: String) {
        val app = context.applicationContext
        stop(app)
        val manager = app.getSystemService(NotificationManager::class.java)
        if (!isPostNotificationsEnabled(app) || !manager.areNotificationsEnabled()) {
            state.value = LabState(mode, outcome = "Chưa có quyền thông báo")
            return
        }
        if (mode.live && Build.VERSION.SDK_INT < 36) {
            state.value = LabState(mode, outcome = "Live Updates cần Android 16 trở lên")
            return
        }
        val safeAccent = accent.takeIf { it.matches(Regex("#[0-9A-Fa-f]{6}")) } ?: "#68E1CD"
        val token = generation
        job = scope.launch {
            val deadline = SystemClock.elapsedRealtime() + DURATION * 1000L
            try {
                manager.createNotificationChannel(NotificationChannel(CHANNEL, "Android+ · Kiểm thử Native", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    setSound(null, null)
                    enableVibration(false)
                })
                if (manager.getNotificationChannel(CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE) {
                    state.value = LabState(mode, outcome = "Kênh kiểm thử đang bị chặn")
                    return@launch
                }
                var wasPosted = false
                while (true) {
                    if (wasPosted && manager.activeNotifications.none { it.id == ID }) {
                        state.value = state.value.copy(secondsLeft = 0, posted = false, outcome = "Thông báo đã bị xóa")
                        return@launch
                    }
                    val left = ((deadline - SystemClock.elapsedRealtime() + 999) / 1000).toInt().coerceIn(0, DURATION)
                    if (left == 0) break
                    val notification = build(app, mode, safeAccent, left)
                    if (!isPostNotificationsEnabled(app)) {
                        state.value = LabState(mode, outcome = "Quyền thông báo đã bị thu hồi")
                        return@launch
                    }
                    manager.notify(ID, notification)
                    delay(300)
                    val active = manager.activeNotifications.firstOrNull { it.id == ID }?.notification
                    wasPosted = active != null
                    state.value = LabState(
                        mode, left, active != null,
                        if (Build.VERSION.SDK_INT >= 36) notification.hasPromotableCharacteristics() else null,
                        if (Build.VERSION.SDK_INT >= 36 && active != null)
                            active.flags and Notification.FLAG_PROMOTED_ONGOING != 0 else null,
                        "Kiểm tra trên thanh trạng thái"
                    )
                    delay(1700)
                }
                state.value = state.value.copy(secondsLeft = 0, posted = false, outcome = "Đã kết thúc 60 giây")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                state.value = LabState(mode, outcome = "Không gửi được: " + e.javaClass.simpleName)
            } finally {
                if (token == generation) manager.cancel(ID)
            }
        }
    }

    fun stop(context: Context) {
        generation++
        job?.cancel()
        job = null
        context.getSystemService(NotificationManager::class.java).cancel(ID)
        state.value = LabState(outcome = "Đã dừng kiểm thử")
    }

    private fun build(context: Context, mode: LabMode, accent: String, left: Int): Notification {
        val title = "Android+ · Hẹn giờ thử"
        val text = "Còn ${left} giây · ${mode.name}"
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_charging_bolt)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setTimeoutAfter((left + 3) * 1000L)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setProgress(DURATION, DURATION - left, false)
            .setColor(android.graphics.Color.parseColor(accent))
        if (mode.live) {
            builder.setRequestPromotedOngoing(true)
            builder.setShortCriticalText("${left}s")
        }
        if (mode.focus) {
            val focus = HyperIslandNotification.Builder(context, "androidplus_lab", title)
            val key = "lab_icon"
            ContextCompat.getDrawable(context, R.drawable.ic_charging_bolt)?.let {
                focus.addPicture(HyperPicture(key, it.toBitmap(72, 72)))
            }
            focus.setChatInfo(title, text, key, context.packageName)
            focus.setProgressBar(((DURATION - left) * 100 / DURATION), accent)
            focus.setShowNotification(true)
            focus.setIslandFirstFloat(false)
            focus.setEnableFloat(false)
            focus.setIslandConfig(
                priority = 1, timeout = (left + 3) * 1000, dismissible = true,
                highlightColor = accent, expandedTimeMs = 5000
            )
            focus.setBigIslandInfo(
                left = ImageTextInfoLeft(type = 1, picInfo = PicInfo(type = 1, pic = key), textInfo = TextInfo(title = "Lab", content = "")),
                right = ImageTextInfoRight(type = 2, textInfo = TextInfo(title = "${left}s", content = ""))
            )
            focus.setSmallIslandCircularProgress(key, (DURATION - left) * 100 / DURATION, accent, isCCW = false)
            builder.addExtras(focus.buildResourceBundle())
            return builder.build().apply { extras.putString("miui.focus.param", focus.buildJsonParam()) }
        }
        return builder.build()
    }
}
