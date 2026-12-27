package com.mypomodoro.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mypomodoro.settings.Appearance
import com.mypomodoro.settings.ReminderOptions
import com.mypomodoro.settings.ReminderPermissions
import com.mypomodoro.settings.SocialApp
import com.mypomodoro.settings.reminderIntervals

@Composable
internal fun NavigationTop(title: String, back: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = back, modifier = Modifier.semantics { contentDescription = "Quay lại" }) {
            Text("‹", fontSize = 32.sp, color = MaterialTheme.colorScheme.primary)
        }
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun SettingsScreen(
    appearance: Appearance,
    selectAppearance: (Appearance) -> Unit,
    openSocial: () -> Unit,
    pinWidget: () -> Boolean,
    reset: () -> Unit,
    back: () -> Unit,
) {
    var widgetHelp by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NavigationTop("Cài đặt", back)
            SettingsAction("◷", "Nhắc mạng xã hội", action = openSocial)
            SettingsAction("⊞", "Thêm widget", end = "+") { widgetHelp = !pinWidget() }
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Giao diện", Modifier.padding(start = 4.dp), fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Appearance.entries.forEach { option ->
                            Choice(option.label, appearance == option, true, Modifier.weight(1f)) { selectAppearance(option) }
                        }
                    }
                }
            }
        }
        Box(Modifier.padding(top = 12.dp, bottom = 18.dp)) {
            SettingsAction("↻", "Đặt lại tiến độ", destructive = true, action = reset)
        }
    }
    if (widgetHelp) {
        AlertDialog(
            onDismissRequest = { widgetHelp = false },
            title = { Text("Thêm widget") },
            text = { Text("Nhấn giữ màn hình chính → Widget → Chuỗi tập trung.") },
            confirmButton = { TextButton(onClick = { widgetHelp = false }) { Text("Đóng") } },
        )
    }
}

@Composable
private fun SettingsAction(
    glyph: String,
    label: String,
    end: String = "›",
    destructive: Boolean = false,
    action: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = action, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        color = if (destructive) colors.errorContainer else colors.secondaryContainer,
        contentColor = if (destructive) colors.onErrorContainer else colors.onSecondaryContainer,
    ) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(glyph, Modifier.width(34.dp), fontSize = 24.sp)
            Text(label, Modifier.weight(1f), fontWeight = FontWeight.Bold)
            Text(end, fontSize = 24.sp)
        }
    }
}

@Composable
internal fun SocialSettingsScreen(
    options: ReminderOptions,
    running: Boolean,
    permissions: ReminderPermissions,
    toggleReminder: (Boolean) -> Boolean,
    setMinutes: (Int) -> Unit,
    setApp: (SocialApp, Boolean) -> Unit,
    grantUsage: () -> Unit,
    grantOverlay: () -> Unit,
    grantReminderNotification: () -> Unit,
    back: () -> Unit,
) {
    var error by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        NavigationTop("Nhắc mạng xã hội", back)
        SwitchRow("Bật nhắc", running, running || options.apps.isNotEmpty()) {
            error = !toggleReminder(it)
        }
        if (!permissions.usage || !permissions.overlay) {
            Text("Trong cài đặt Android, chọn My Pomodoro rồi bật quyền.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!permissions.usage) SettingsAction("1", "Quyền truy cập sử dụng", action = grantUsage)
        if (!permissions.overlay) {
            SettingsAction("2", "Hiển thị trên ứng dụng khác", action = grantOverlay)
            if (!permissions.notifications) {
                TextButton(onClick = grantReminderNotification) { Text("Dùng thông báo thay thế") }
            }
        }
        if (error) Text("Chưa bật được lời nhắc", color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(4.dp))
        Text("Nhắc sau", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            reminderIntervals.forEach { minutes ->
                Choice("$minutes phút", options.minutes == minutes, true, Modifier.weight(1f)) { setMinutes(minutes) }
            }
        }
        Spacer(Modifier.height(4.dp))
        SocialApp.entries.forEach { app ->
            SwitchRow(app.label, app in options.apps, true, app) { checked ->
                setApp(app, checked)
                if (!checked && running && options.apps == setOf(app)) toggleReminder(false)
                error = false
            }
        }
        Text(
            when {
                options.apps.isEmpty() -> "Chọn ít nhất một ứng dụng"
                running && !permissions.overlay -> "Đang nhắc bằng thông báo"
                else -> "Bỏ qua sẽ nhắc lại"
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    app: SocialApp? = null,
    change: (Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (app != null) {
                val (mark, background) = when (app) {
                    SocialApp.FACEBOOK -> "f" to Color(0xFF1766CE)
                    SocialApp.TIKTOK -> "♪" to Color(0xFF202027)
                    SocialApp.INSTAGRAM -> "◎" to Color(0xFFAE3B70)
                }
                Box(Modifier.size(34.dp).background(background, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                    Text(mark, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
            }
            Text(label, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            Switch(
                checked = checked, enabled = enabled, onCheckedChange = change,
                modifier = Modifier.semantics { contentDescription = label },
            )
        }
    }
}
