package com.d4viddf.hyperbridge.ui.screens.home

import android.app.Activity
import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.d4viddf.hyperbridge.data.AppPreferences
import com.d4viddf.hyperbridge.service.lab.LabMode
import com.d4viddf.hyperbridge.service.lab.NativeEngineLab
import com.d4viddf.hyperbridge.util.XiaomiNotificationHelper
import com.d4viddf.hyperbridge.util.isNotificationServiceEnabled
import com.d4viddf.hyperbridge.util.isPostNotificationsEnabled
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val Ink = Color(0xFF11191D)
private val Paper = Color(0xFF0A1013)
private val Panel = Color(0xFF152127)
private val Edge = Color(0xFF31434A)
private val Aqua = Color(0xFF72DFC6)
private val Muted = Color(0xFF9BB0B6)
private val White = Color(0xFFEAF5F3)

private data class HardwareStatus(
    val notifications: Boolean = false, val listener: Boolean = false,
    val promoted: Boolean? = null, val focus: Boolean? = null, val protocol: Int? = null,
    val percent: Int? = null, val temp: Float? = null, val watts: Double? = null,
    val plugged: Boolean = false, val ramAvailable: Double? = null
)

private fun readStatus(context: Context): HardwareStatus {
    val nm = context.getSystemService(NotificationManager::class.java)
    val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val temp = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
    val volts = battery?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
    val current = context.getSystemService(BatteryManager::class.java)
        .getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
    val plugged = (battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
    val power = if (plugged && volts > 0 && current != Int.MIN_VALUE && current > 0)
        (volts.toDouble() * current / 1_000_000_000).takeIf { it in 0.1..250.0 } else null
    val memory = ActivityManager.MemoryInfo()
    context.getSystemService(ActivityManager::class.java).getMemoryInfo(memory)
    return HardwareStatus(
        isPostNotificationsEnabled(context) && nm.areNotificationsEnabled(),
        isNotificationServiceEnabled(context),
        if (Build.VERSION.SDK_INT >= 36) nm.canPostPromotedNotifications() else null,
        XiaomiNotificationHelper.hasFocusPermission(context),
        XiaomiNotificationHelper.getFocusProtocolVersion(context),
        if (level >= 0 && scale > 0) (100 * level / scale).coerceIn(0, 100) else null,
        temp?.takeIf { it != Int.MIN_VALUE }?.div(10f), power, plugged,
        memory.availMem / 1_073_741_824.0
    )
}

@Composable
fun HomeScreen(
    onSettingsClick: () -> Unit,
    onScreenRecordingConfigClick: () -> Unit = {},
    onSystemUpdateConfigClick: () -> Unit = {},
    onChargingConfigClick: () -> Unit = {},
    onVpnConfigClick: () -> Unit = {},
    onPrivacyIndicatorConfigClick: () -> Unit = {},
    onSystemTogglesConfigClick: () -> Unit = {},
    onAppConfigClick: (String) -> Unit = {},
    onNavConfigClick: (String) -> Unit = {},
    onCreateTranslatorForApp: (String) -> Unit = {},
    onEditTranslatorFromApp: (String) -> Unit = {}
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    if (page == 2) {
        BackHandler { page = 0 }
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            TextButton(onClick = { page = 0 }, modifier = Modifier.padding(start = 12.dp)) {
                Icon(Icons.Default.ArrowBack, contentDescription = null)
                Spacer(Modifier.width(8.dp)); Text("Android+")
            }
            Box(Modifier.weight(1f)) {
                LegacyHomeScreen(
                    onSettingsClick = onSettingsClick, onScreenRecordingConfigClick = onScreenRecordingConfigClick,
                    onSystemUpdateConfigClick = onSystemUpdateConfigClick, onChargingConfigClick = onChargingConfigClick,
                    onVpnConfigClick = onVpnConfigClick, onPrivacyIndicatorConfigClick = onPrivacyIndicatorConfigClick,
                    onSystemTogglesConfigClick = onSystemTogglesConfigClick, onAppConfigClick = onAppConfigClick,
                    onNavConfigClick = onNavConfigClick, onCreateTranslatorForApp = onCreateTranslatorForApp,
                    onEditTranslatorFromApp = onEditTranslatorFromApp
                )
            }
        }
        return
    }
    BackHandler(enabled = page != 0) { page = 0 }
    val context = LocalContext.current
    val activity = context as? Activity
    DisposableEffect(activity) {
        val controller = activity?.window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        val oldStatus = controller?.isAppearanceLightStatusBars
        val oldNav = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            oldStatus?.let { controller?.isAppearanceLightStatusBars = it }
            oldNav?.let { controller?.isAppearanceLightNavigationBars = it }
        }
    }
    val prefs = remember { AppPreferences(context) }
    val charging by prefs.chargingIslandEnabledFlow.collectAsState(initial = false)
    val scope = rememberCoroutineScope()
    val lab by NativeEngineLab.status.collectAsState()
    val owner = LocalLifecycleOwner.current
    val hw by produceState(HardwareStatus(), context, owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                value = withContext(Dispatchers.IO) { runCatching { readStatus(context) }.getOrDefault(HardwareStatus()) }
                delay(3000)
            }
        }
    }
    fun openSettings(action: String, packageExtra: Boolean = false) {
        runCatching {
            context.startActivity(Intent(action).apply {
                if (packageExtra) putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            })
        }.onFailure { Toast.makeText(context, "Cài đặt này không có trên ROM", Toast.LENGTH_SHORT).show() }
    }
    MaterialTheme(colorScheme = darkColorScheme(primary = Aqua, onPrimary = Ink, background = Paper, surface = Panel, onSurface = White, onBackground = White, outline = Edge)) {
        Scaffold(
            containerColor = Paper,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                Surface(color = Ink, tonalElevation = 0.dp) {
                    Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NavButton("Tổng quan", Icons.Default.Home, page == 0, Modifier.weight(1f)) { page = 0 }
                        NavButton("Native Lab", Icons.Default.Science, page == 1, Modifier.weight(1f)) { page = 1 }
                        NavButton("Nâng cao", Icons.Default.Tune, false, Modifier.weight(1f)) { page = 2 }
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF132629), Paper, Paper)))
                .padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("ANDROID+", color = Aqua, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                        Text(if (page == 0) "HyperIsland" else "Native Lab", color = White, fontSize = 32.sp, fontWeight = FontWeight.SemiBold)
                    }
                    IconButton(onClick = onSettingsClick) { Icon(Icons.Default.Settings, "Cài đặt", tint = White) }
                }
                if (page == 0) {
                    Surface(shape = RoundedCornerShape(24.dp), color = Panel, border = BorderStroke(1.dp, Edge)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text("THIẾT BỊ", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp)
                            Text(Build.MODEL, fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Metric("Pin", hw.percent?.let { "$it%" } ?: "—", Modifier.weight(1f))
                                Metric("Nhiệt độ", hw.temp?.let { String.format(Locale.US, "%.1f°", it) } ?: "—", Modifier.weight(1f))
                                Metric("RAM trống", hw.ramAvailable?.let { String.format(Locale.US, "%.1fG", it) } ?: "—", Modifier.weight(1f))
                            }
                            if (hw.percent != null) LinearProgressIndicator(progress = { (hw.percent ?: 0) / 100f }, modifier = Modifier.fillMaxWidth(), color = Aqua, trackColor = Edge)
                            Text(if (hw.plugged) hw.watts?.let { String.format(Locale.US, "%.1f W · ước tính vào pin", it) } ?: "Đang kết nối sạc · chưa có số W" else "Không kết nối sạc", color = Muted, fontSize = 13.sp)
                        }
                    }
                    Text("Quyền & kết nối", style = MaterialTheme.typography.titleLarge)
                    PanelCard {
                        StatusRow("Thông báo", hw.notifications) { openSettings(Settings.ACTION_APP_NOTIFICATION_SETTINGS, true) }
                        HorizontalDivider(color = Edge)
                        StatusRow("Đọc thông báo", hw.listener) { openSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }
                        HorizontalDivider(color = Edge)
                        StatusRow("Live Updates", hw.promoted) {
                            openSettings(Settings.ACTION_APP_NOTIFICATION_SETTINGS, true)
                        }
                        HorizontalDivider(color = Edge)
                        StatusRow("Xiaomi Focus", hw.focus) { openSettings(Settings.ACTION_APP_NOTIFICATION_SETTINGS, true) }
                    }
                    Text("Điều khiển", style = MaterialTheme.typography.titleLarge)
                    PanelCard {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Bolt, null, tint = Aqua, modifier = Modifier.size(30.dp))
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text("Island sạc", fontWeight = FontWeight.Medium)
                                Text("Bật bộ điều khiển sạc", color = Muted, fontSize = 12.sp)
                            }
                            Switch(checked = charging, onCheckedChange = { scope.launch { prefs.setChargingIslandEnabled(it) } })
                        }
                        TextButton(onClick = onChargingConfigClick) { Text("Cấu hình sạc") }
                        HorizontalDivider(color = Edge)
                        ActionRow(Icons.Default.Apps, "Ứng dụng & chuyển đổi thông báo") { page = 2 }
                        HorizontalDivider(color = Edge)
                        ActionRow(Icons.Default.Videocam, "Island ghi màn hình hệ thống", onScreenRecordingConfigClick)
                    }
                    Button(onClick = { page = 1 }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
                        Icon(Icons.Default.Science, null); Spacer(Modifier.width(8.dp)); Text("Kiểm tra Island trên màn hình thật")
                    }
                } else {
                    Text("So sánh 4 đường hiển thị", color = Muted)
                    PanelCard {
                        Text("Phiên kiểm thử 60 giây", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                        Text("Chọn một giao thức rồi về màn hình chính. Đây là thông báo hẹn giờ thử, không dùng dữ liệu ứng dụng khác.", color = Muted, fontSize = 13.sp)
                        var accent by rememberSaveable { mutableStateOf("#72DFC6") }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            listOf("#72DFC6", "#7EB6FF", "#F4AD79", "#D6A6FF").forEach { hex ->
                                val c = Color(android.graphics.Color.parseColor(hex))
                                Surface(shape = RoundedCornerShape(50), color = c, border = if (accent == hex) BorderStroke(3.dp, White) else BorderStroke(1.dp, Edge),
                                    modifier = Modifier.size(42.dp).clickable { accent = hex }) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (accent == hex) Icon(Icons.Default.Check, "Đã chọn $hex", tint = Ink)
                                    }
                                }
                            }
                        }
                        LabMode.entries.forEach { mode ->
                            val title = when(mode) {
                                LabMode.STANDARD -> "A · Thông báo chuẩn"
                                LabMode.LIVE -> "B · Live Updates"
                                LabMode.FOCUS -> "C · Xiaomi Focus"
                                LabMode.HYBRID -> "D · Kết hợp"
                            }
                            OutlinedButton(onClick = { NativeEngineLab.start(context, mode, accent) },
                                modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp),
                                enabled = !mode.live || Build.VERSION.SDK_INT >= 36) {
                                Text(title, modifier = Modifier.weight(1f))
                                Icon(Icons.Default.PlayArrow, null)
                            }
                        }
                        OutlinedButton(onClick = { NativeEngineLab.stop(context) }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Stop, null); Spacer(Modifier.width(8.dp)); Text("Dừng và xóa Island thử")
                        }
                    }
                    PanelCard {
                        Text("Kết quả hệ thống", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                        Text(lab.mode?.name ?: "Chưa chạy", color = Aqua)
                        if (lab.secondsLeft > 0) {
                            Text("${lab.secondsLeft}s", fontSize = 36.sp, fontWeight = FontWeight.SemiBold)
                            LinearProgressIndicator(progress = { lab.secondsLeft / 60f }, modifier = Modifier.fillMaxWidth(), color = Aqua)
                        }
                        Text(lab.outcome.ifEmpty { "Chọn một đường hiển thị để bắt đầu." }, color = Muted)
                        Text("Thông báo đang tồn tại: ${if(lab.posted) "Có" else "Không"}")
                        Text("Đủ điều kiện promotion: ${lab.promotable?.let { if(it) "Có" else "Không" } ?: "—"}")
                        Text("Được hệ thống promote: ${lab.promoted?.let { if(it) "Có" else "Không" } ?: "—"}")
                        Text("Focus protocol: ${hw.protocol?.takeIf { it > 0 } ?: "Không xác định"}")
                        Text("Các giá trị trên không chứng minh Island đã hiện. Cần quan sát trực tiếp.", color = Muted, fontSize = 13.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable private fun PanelCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = Panel, shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, Edge), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable private fun Metric(label: String, value: String, modifier: Modifier) {
    Column(modifier) {
        Text(value, color = White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(label, color = Muted, fontSize = 12.sp)
    }
}

@Composable private fun StatusRow(label: String, status: Boolean?, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Text(when(status) { true -> "Đã cấp"; false -> "Chưa xác nhận"; null -> "Không hỗ trợ" }, color = if (status == true) Aqua else Muted, fontSize = 12.sp)
        Icon(Icons.Default.ChevronRight, null, tint = Muted, modifier = Modifier.size(18.dp))
    }
}

@Composable private fun ActionRow(icon: ImageVector, text: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Aqua); Spacer(Modifier.width(12.dp))
        Text(text, modifier = Modifier.weight(1f)); Icon(Icons.Default.ChevronRight, null, tint = Muted)
    }
}

@Composable private fun NavButton(text: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(if (selected) Color(0xFF21433E) else Ink).clickable(onClick = onClick).padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, null, tint = if (selected) Aqua else Muted)
        Text(text, color = if (selected) Aqua else Muted, fontSize = 12.sp, maxLines = 1)
    }
}
