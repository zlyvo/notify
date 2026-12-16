package com.zlyvo.notify.ui

import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.zlyvo.notify.BuildConfig
import com.zlyvo.notify.data.AppSettings
import com.zlyvo.notify.data.SettingsRepository
import com.zlyvo.notify.notify.NotificationHelper
import com.zlyvo.notify.server.WebhookService
import com.zlyvo.notify.util.Network

private data class NotificationPreset(
    val id: String,
    val label: String,
    val importance: Int,
    val sound: Boolean,
    val vibrate: Boolean,
    val icon: String,
    val ledHex: String
)

private val presets = listOf(
    NotificationPreset("default", "Default", 4, true, true, "bell", "#3B82F6"),
    NotificationPreset("chat", "Chat", 4, true, true, "chat", "#22C55E"),
    NotificationPreset("urgent", "Urgent", 5, true, true, "alert", "#EF4444"),
    NotificationPreset("silent", "Silent", 2, false, false, "check", "#64748B"),
    NotificationPreset("minimal", "Minimal", 3, false, false, "star", "#8B5CF6")
)

private val iconLabels = mapOf(
    "bell" to "Bell",
    "chat" to "Chat",
    "check" to "Check",
    "alert" to "Alert",
    "star" to "Star",
    "download" to "Download"
)

@Composable
fun SettingsScreen(settings: AppSettings, repo: SettingsRepository) {
    val context = LocalContext.current
    var portText by remember(settings.port) { mutableStateOf(settings.port.toString()) }
    val portValue = portText.toIntOrNull()
    val portValid = portValue != null && portValue in 1024..65535
    var intervalText by remember(settings.inboxIntervalSec) {
        mutableStateOf(settings.inboxIntervalSec.toString())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Panel("Server") {
            OutlinedTextField(
                value = portText,
                onValueChange = { value ->
                    val digits = value.filter { it.isDigit() }.take(5)
                    portText = digits
                    digits.toIntOrNull()?.let { port ->
                        if (port in 1024..65535) repo.update { it.copy(port = port) }
                    }
                },
                label = { Text("Port") },
                isError = !portValid,
                supportingText = {
                    Text(if (portValid) "1024 - 65535" else "Gunakan port 1024-65535")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.path,
                onValueChange = { raw ->
                    val prefixed = if (raw.startsWith("/")) raw else "/$raw"
                    if (prefixed.matches(Regex("^/[A-Za-z0-9_./~-]*$"))) {
                        repo.update { it.copy(path = prefixed) }
                    }
                },
                label = { Text("Custom path") },
                supportingText = { Text("Bebas, contoh: /webhook atau /api/v1/hooks/abc") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.publicUrl,
                onValueChange = { value -> repo.update { it.copy(publicUrl = value.trim()) } },
                label = { Text("Custom URL publik (opsional)") },
                supportingText = {
                    Text("Untuk tunnel/reverse proxy, mis. https://notify.domain.com/webhook. Dipakai untuk share & contoh curl.")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.token,
                onValueChange = { value -> repo.update { it.copy(token = value) } },
                label = { Text("Token (opsional)") },
                supportingText = {
                    Text("Kirim lewat X-Webhook-Token, Authorization: Bearer, atau ?token=")
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            SwitchRow(
                title = "Start otomatis saat boot",
                subtitle = "Server dijalankan lagi setelah perangkat restart",
                checked = settings.autoStart,
                onCheckedChange = { value -> repo.update { it.copy(autoStart = value) } }
            )
            OutlinedButton(
                shape = RoundedCornerShape(6.dp),
                onClick = {
                    val powerManager = context.getSystemService(PowerManager::class.java)
                    val ignoring = powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
                    if (ignoring) {
                        Toast.makeText(
                            context,
                            "Battery optimization is already disabled",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    AndroidSettings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                    Uri.parse("package:${context.packageName}")
                                )
                            )
                        }.onFailure {
                            runCatching {
                                context.startActivity(
                                    Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                )
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Disable battery optimization")
            }
        }

        Panel("Inbox (polling)") {
            Text(
                text = "Alternatif tanpa tunnel: web POST ke server publik (mis. https://codespace.cv/api/webhook), event disimpan di D1, lalu aplikasi ini polling dan menampilkan notifikasi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SwitchRow(
                title = "Aktifkan polling inbox",
                subtitle = "Service akan dinyalakan otomatis saat polling aktif",
                checked = settings.inboxEnabled,
                onCheckedChange = { value ->
                    val next = repo.update { it.copy(inboxEnabled = value) }
                    if (value && next.inboxUrl.isNotBlank() && next.inboxToken.isNotBlank()) {
                        runCatching { WebhookService.start(context) }
                    }
                }
            )
            OutlinedTextField(
                value = settings.inboxUrl,
                onValueChange = { value -> repo.update { it.copy(inboxUrl = value.trim()) } },
                label = { Text("Inbox URL / base URL") },
                supportingText = {
                    Text("Contoh: https://codespace.cv (otomatis pakai /api/inbox dan /api/inbox/ack)")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.inboxToken,
                onValueChange = { value -> repo.update { it.copy(inboxToken = value.trim()) } },
                label = { Text("Inbox token") },
                supportingText = { Text("Sama dengan WEBHOOK_INBOX_TOKEN di wrangler.toml") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.inboxRoute,
                onValueChange = { raw ->
                    if (raw.matches(Regex("^[A-Za-z0-9_./-]*$"))) {
                        repo.update { it.copy(inboxRoute = raw) }
                    }
                },
                label = { Text("Route") },
                supportingText = { Text("Default: default. Bisa juga multi-segmen, mis. order/paid") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = intervalText,
                onValueChange = { value ->
                    val digits = value.filter { it.isDigit() }.take(3)
                    intervalText = digits
                    digits.toIntOrNull()?.let { seconds ->
                        if (seconds in 2..300) repo.update { it.copy(inboxIntervalSec = seconds) }
                    }
                },
                label = { Text("Interval polling (detik)") },
                supportingText = { Text("2 - 300 detik") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Panel("Notification") {
            Text(
                text = "Preset",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { preset ->
                    FilterChip(
                        selected = settings.preset == preset.id,
                        onClick = {
                            repo.update {
                                it.copy(
                                    preset = preset.id,
                                    importance = preset.importance,
                                    sound = preset.sound,
                                    vibrate = preset.vibrate,
                                    icon = preset.icon,
                                    ledColor = preset.ledHex
                                )
                            }
                        },
                        label = { Text(preset.label) }
                    )
                }
            }

            OutlinedTextField(
                value = settings.titleTemplate,
                onValueChange = { value ->
                    repo.update { it.copy(titleTemplate = value, preset = "custom") }
                },
                label = { Text("Title template") },
                supportingText = { Text("Placeholder: {{title}}, {{field}}, {{source}}, {{time}}") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.bodyTemplate,
                onValueChange = { value ->
                    repo.update { it.copy(bodyTemplate = value, preset = "custom") }
                },
                label = { Text("Body template") },
                supportingText = {
                    Text("Placeholder: {{message}}, {{field.nested}}, {{json}}, {{raw}}")
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Importance",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = importanceLabel(settings.importance),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = settings.importance.coerceIn(2, 5).toFloat(),
                    onValueChange = { value ->
                        repo.update {
                            it.copy(importance = value.toInt().coerceIn(2, 5), preset = "custom")
                        }
                    },
                    valueRange = 2f..5f,
                    steps = 2
                )
            }

            SwitchRow(
                title = "Sound",
                checked = settings.sound,
                onCheckedChange = { value ->
                    repo.update { it.copy(sound = value, preset = "custom") }
                }
            )
            SwitchRow(
                title = "Vibration",
                checked = settings.vibrate,
                onCheckedChange = { value ->
                    repo.update { it.copy(vibrate = value, preset = "custom") }
                }
            )
            SwitchRow(
                title = "Show raw JSON in notification",
                subtitle = "Payload lengkap tampil saat notifikasi diperluas",
                checked = settings.showRaw,
                onCheckedChange = { value ->
                    repo.update { it.copy(showRaw = value, preset = "custom") }
                }
            )

            Text(
                text = "Notification color & LED",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            ColorSwatches(
                selectedHex = settings.ledColor,
                onSelect = { hex ->
                    repo.update { it.copy(ledColor = hex, preset = "custom") }
                }
            )

            Text(
                text = "Icon",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NotificationHelper.iconKeys.forEach { key ->
                    FilterChip(
                        selected = settings.icon == key,
                        onClick = {
                            repo.update { it.copy(icon = key, preset = "custom") }
                        },
                        label = { Text(iconLabels[key] ?: key) }
                    )
                }
            }

            OutlinedButton(
                shape = RoundedCornerShape(6.dp),
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open system notification settings")
            }
        }

        Panel("Appearance") {
            Text(
                text = "Theme",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            val themes = listOf("system" to "System", "light" to "Light", "dark" to "Dark")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                themes.forEach { (id, label) ->
                    FilterChip(
                        selected = settings.themeMode == id,
                        onClick = { repo.update { it.copy(themeMode = id) } },
                        label = { Text(label) }
                    )
                }
            }
            Text(
                text = "Accent color",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                accentOptions.forEach { option ->
                    val selected = settings.accent == option.id
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(option.color)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            )
                            .clickable { repo.update { it.copy(accent = option.id) } }
                    )
                }
            }
        }

        Panel("About") {
            Text(
                text = "Notify ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Aplikasi ini menjalankan HTTP server kecil di perangkat. Pengirim webhook harus bisa menjangkau IP perangkat (jaringan yang sama), atau gunakan tunnel publik ke port ini.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val address = remember { Network.primaryAddress() }
            val customUrl = settings.publicUrl.trim().ifBlank { null }
            val endpoint = customUrl ?: if (address != null) {
                Network.endpointUrl(address, settings.port, settings.endpoint)
            } else {
                "http://<ip-perangkat>:${settings.port}${settings.endpoint}"
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    text = endpoint,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                )
            }
            Text(
                text = "Payload JSON: field title/message dipakai otomatis, atau atur template sendiri. Field lain bisa diakses dengan {{namaField}}.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Contoh payload: {\"title\":\"Order baru\",\"message\":\"Pesanan #123\",\"amount\":50000}",
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ColorSwatches(selectedHex: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        accentOptions.forEach { option ->
            val selected = selectedHex.equals(option.hex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(option.color)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    )
                    .clickable { onSelect(option.hex) }
            )
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    subtitle: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedBorderColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.background,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}

private fun importanceLabel(value: Int): String = when (value.coerceIn(2, 5)) {
    2 -> "Low"
    3 -> "Default"
    4 -> "High"
    else -> "Max"
}
