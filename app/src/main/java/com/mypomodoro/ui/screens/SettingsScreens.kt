package com.mypomodoro.ui.screens

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.activity.compose.BackHandler
import android.widget.ImageView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mypomodoro.settings.Appearance
import com.mypomodoro.settings.ReminderOptions
import com.mypomodoro.settings.ReminderPermissions
import com.mypomodoro.settings.InstalledApp
import com.mypomodoro.settings.installedReminderApps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
            SettingsAction("◷", "Nhắc ứng dụng", action = openSocial)
            SettingsAction("⊞", "Thêm widget", end = "+") { widgetHelp = !pinWidget() }
            TextButton(onClick = { widgetHelp = true }) { Text("Cách thêm widget thủ công") }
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
            text = {
                Text(
                    "Nhấn giữ chỗ trống trên màn hình chính (hoặc chụm hai ngón tay), rồi chọn " +
                        "Widget → My Pomodoro → Chuỗi tập trung. Kéo widget ra màn hình chính.\n\n" +
                        "Để tăng chiều cao, nhấn giữ widget rồi kéo tay nắm trên hoặc dưới.",
                )
            },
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
    setApps: (Set<String>) -> Unit,
    grantUsage: () -> Unit,
    grantReminderNotification: () -> Unit,
    back: () -> Unit,
) {
    var error by remember { mutableStateOf(false) }
    var choosingApps by rememberSaveable { mutableStateOf(false) }
    if (choosingApps) {
        ReminderAppPicker(options.apps, { choosingApps = false }) { packages ->
            val enableFirstSelection = options.apps.isEmpty() && packages.isNotEmpty()
            setApps(packages)
            error = when {
                packages.isEmpty() -> !toggleReminder(false)
                enableFirstSelection -> !toggleReminder(true)
                else -> false
            }
            choosingApps = false
        }
        return
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        NavigationTop("Nhắc ứng dụng", back)
        SettingsAction("⊞", "Chọn ứng dụng", end = "${options.apps.size}  ›") { choosingApps = true }
        SwitchRow("Bật nhắc", running, running || options.apps.isNotEmpty()) {
            error = !toggleReminder(it)
        }
        if (options.apps.isNotEmpty() && !permissions.usage) {
            Text("Cấp quyền truy cập sử dụng cho My Pomodoro để tính thời gian trên các ứng dụng đã chọn.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            SettingsAction("1", "Quyền truy cập sử dụng", action = grantUsage)
        }
        if (options.apps.isNotEmpty() && !permissions.notifications) {
            SettingsAction("2", "Cho phép thông báo", action = grantReminderNotification)
        }
        if (error) Text("Chưa bật được lời nhắc", color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(4.dp))
        Text("Nhắc sau", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            reminderIntervals.forEach { minutes ->
                Choice("$minutes phút", options.minutes == minutes, true, Modifier.weight(1f)) { setMinutes(minutes) }
            }
        }
        Text("Trừ XP sau mỗi 30 phút sử dụng liên tục: −2, −4, −6 rồi −8 XP. Tối đa 20 XP/ngày.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(
            when {
                options.apps.isEmpty() -> "Chọn ít nhất một ứng dụng"
                running -> "Đang nhắc bằng thông báo"
                else -> "Bật nhắc để nhận thông báo khi đến mốc đã chọn."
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
            Text(label, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            Switch(
                checked = checked, enabled = enabled, onCheckedChange = change,
                modifier = Modifier.semantics { contentDescription = label },
            )
        }
    }
}

@Composable
private fun ReminderAppPicker(selected: Set<String>, back: () -> Unit, save: (Set<String>) -> Unit) {
    val context = LocalContext.current
    val installed by produceState<List<InstalledApp>?>(null, context) {
        value = withContext(Dispatchers.IO) { installedReminderApps(context.applicationContext) }
    }
    var search by rememberSaveable { mutableStateOf("") }
    var draft by rememberSaveable { mutableStateOf(ArrayList(selected)) }
    val apps = installed
    val visible = remember(apps, search) {
        val query = search.trim()
        apps.orEmpty().filter {
            it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
        }
    }
    BackHandler(onBack = back)
    Column(Modifier.fillMaxSize().padding(vertical = 12.dp)) {
        NavigationTop("Chọn ứng dụng", back)
        OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(),
            singleLine = true, label = { Text("Tìm ứng dụng") })
        Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)) {
            when {
                apps == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                visible.isEmpty() -> Text("Không tìm thấy ứng dụng", Modifier.align(Alignment.Center))
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(visible, key = { it.packageName }) { app ->
                        val checked = app.packageName in draft
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 56.dp)
                                .toggleable(checked, role = Role.Checkbox) { wanted ->
                                    draft = ArrayList(if (wanted) draft + app.packageName else draft - app.packageName)
                                }.padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AndroidView(factory = { ImageView(it) }, modifier = Modifier.size(34.dp),
                                update = { it.setImageDrawable(app.icon) })
                            Spacer(Modifier.width(12.dp))
                            Text(app.label, Modifier.weight(1f))
                            Checkbox(checked, onCheckedChange = null)
                        }
                    }
                }
            }
        }
        Button(
            enabled = apps != null,
            onClick = { save(apps.orEmpty().map(InstalledApp::packageName).toSet().intersect(draft.toSet())) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) { Text("Lưu") }
    }
}
