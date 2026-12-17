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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
    NotificationPreset("default", "Default", 4, true, true, "bell", "#FFFFFF"),
    NotificationPreset("chat", "Chat", 4, true, true, "chat", "#22C55E"),
    NotificationPreset("urgent", "Urgent", 5, true, true, "alert", "#EF4444"),
    NotificationPreset("silent", "Silent", 2, false, false, "check", "#64748B"),
    NotificationPreset("minimal", "Minimal", 3, false, false, "star", "#8B5CF6")
)

@Composable
fun SettingsScreen(settings: AppSettings, repo: SettingsRepository) {
    val context = LocalContext.current
    val t = LocalStrings.current
    var portText by remember(settings.port) { mutableStateOf(settings.port.toString()) }
    val portValue = portText.toIntOrNull()
    val portValid = portValue != null && portValue in 1024..65535
    var intervalText by remember(settings.inboxIntervalSec) {
        mutableStateOf(settings.inboxIntervalSec.toString())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Text(t.tabSettings, style = MaterialTheme.typography.headlineMedium) }
        item {
        Panel(t.server) {
            OutlinedTextField(
                value = portText,
                onValueChange = { value ->
                    val digits = value.filter { it.isDigit() }.take(5)
                    portText = digits
                    digits.toIntOrNull()?.let { port ->
                        if (port in 1024..65535) repo.update { it.copy(port = port) }
                    }
                },
                label = { Text(t.port) },
                isError = !portValid,
                supportingText = {
                    Text(if (portValid) t.portRange else t.invalidPort)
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
                label = { Text(t.customPath) },
                supportingText = { Text(t.customPathHint) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.publicUrl,
                onValueChange = { value -> repo.update { it.copy(publicUrl = value.trim()) } },
                label = { Text(t.customPublicUrlLabel) },
                supportingText = {
                    Text(t.customPublicUrlHint)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.token,
                onValueChange = { value -> repo.update { it.copy(token = value) } },
                label = { Text(t.tokenOptional) },
                supportingText = {
                    Text(t.tokenHint)
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            SwitchRow(
                title = t.autoStartOnBoot,
                subtitle = t.autoStartOnBootHint,
                checked = settings.autoStart,
                onCheckedChange = { value -> repo.update { it.copy(autoStart = value) } }
            )
            OutlinedButton(
                onClick = {
                    val powerManager = context.getSystemService(PowerManager::class.java)
                    val ignoring = powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
                    if (ignoring) {
                        Toast.makeText(
                            context,
                            t.batteryAlreadyDisabled,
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
                Text(t.disableBatteryOptimization)
            }
        }
        }

        item {
        Panel(t.inboxPollingPanel) {
            Text(
                text = t.inboxPollingDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SwitchRow(
                title = t.enableInboxPolling,
                subtitle = t.enableInboxPollingHint,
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
                label = { Text(t.inboxUrlLabel) },
                supportingText = {
                    Text(t.inboxUrlHint)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.inboxToken,
                onValueChange = { value -> repo.update { it.copy(inboxToken = value.trim()) } },
                label = { Text(t.inboxTokenLabel) },
                supportingText = { Text(t.inboxTokenHint) },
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
                label = { Text(t.routeLabel) },
                supportingText = { Text(t.routeHint) },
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
                label = { Text(t.pollIntervalLabel) },
                supportingText = { Text(t.pollIntervalHint) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        }

        item {
        Panel(t.notificationPanel) {
            Text(
                text = t.preset,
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
                        label = { Text(t.presetLabel(preset.id)) }
                    )
                }
            }

            OutlinedTextField(
                value = settings.titleTemplate,
                onValueChange = { value ->
                    repo.update { it.copy(titleTemplate = value, preset = "custom") }
                },
                label = { Text(t.titleTemplate) },
                supportingText = { Text(t.titleTemplateHint) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.bodyTemplate,
                onValueChange = { value ->
                    repo.update { it.copy(bodyTemplate = value, preset = "custom") }
                },
                label = { Text(t.bodyTemplate) },
                supportingText = {
                    Text(t.bodyTemplateHint)
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = t.importance,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = t.importanceLabel(settings.importance),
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
                title = t.sound,
                checked = settings.sound,
                onCheckedChange = { value ->
                    repo.update { it.copy(sound = value, preset = "custom") }
                }
            )
            SwitchRow(
                title = t.vibration,
                checked = settings.vibrate,
                onCheckedChange = { value ->
                    repo.update { it.copy(vibrate = value, preset = "custom") }
                }
            )
            SwitchRow(
                title = t.showRawInNotification,
                subtitle = t.showRawHint,
                checked = settings.showRaw,
                onCheckedChange = { value ->
                    repo.update { it.copy(showRaw = value, preset = "custom") }
                }
            )

            Text(
                text = t.notificationColorLed,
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
                text = t.icon,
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
                        label = { Text(t.iconLabel(key)) }
                    )
                }
            }

            OutlinedButton(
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
                Text(t.openSystemNotificationSettings)
            }
        }
        }

        item {
        Panel(t.appearance) {
            Text(
                text = t.theme,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            val themes = listOf("system" to t.themeSystem, "light" to t.themeLight, "dark" to t.themeDark)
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
                text = t.languageLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val languages = listOf("en" to t.languageEnglish, "id" to t.languageIndonesian)
                languages.forEach { (id, label) ->
                    FilterChip(
                        selected = settings.language == id,
                        onClick = { repo.update { it.copy(language = id) } },
                        label = { Text(label) }
                    )
                }
            }
            Text(
                text = t.accentColor,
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
                            .semantics { contentDescription = option.label }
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
        }

        item {
        Panel(t.about) {
            Text(
                text = "${t.appTitle} ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = t.aboutText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            var address by remember { mutableStateOf(Network.cachedPrimaryAddress()) }
            LaunchedEffect(Unit) {
                address = withContext(Dispatchers.IO) { Network.primaryAddress() }
            }
            val customUrl = settings.publicUrl.trim().ifBlank { null }
            val resolvedAddress = address
            val endpoint = customUrl ?: if (resolvedAddress != null) {
                Network.endpointUrl(resolvedAddress, settings.port, settings.endpoint)
            } else {
                "http://<device-ip>:${settings.port}${settings.endpoint}"
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                text = t.aboutPayloadHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = t.aboutPayloadExample,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
                    .semantics { contentDescription = option.label }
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
                checkedThumbColor = MaterialTheme.colorScheme.onTertiary,
                checkedTrackColor = MaterialTheme.colorScheme.tertiary,
                checkedBorderColor = MaterialTheme.colorScheme.tertiary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.background,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}
