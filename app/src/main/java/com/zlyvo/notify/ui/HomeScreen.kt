package com.zlyvo.notify.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zlyvo.notify.data.AppSettings
import com.zlyvo.notify.data.HistoryItem
import com.zlyvo.notify.data.HistoryStore
import com.zlyvo.notify.notify.NotificationHelper
import com.zlyvo.notify.server.InboxClient
import com.zlyvo.notify.server.ServerState
import com.zlyvo.notify.server.WebhookService
import com.zlyvo.notify.util.Network

@Composable
fun HomeScreen(settings: AppSettings) {
    val context = LocalContext.current
    val running by ServerState.running.collectAsStateWithLifecycle()
    val activePort by ServerState.port.collectAsStateWithLifecycle()
    val error by ServerState.error.collectAsStateWithLifecycle()
    val requests by ServerState.requests.collectAsStateWithLifecycle()
    val lastAt by ServerState.lastAt.collectAsStateWithLifecycle()
    val lastTitle by ServerState.lastTitle.collectAsStateWithLifecycle()
    val lastMessage by ServerState.lastMessage.collectAsStateWithLifecycle()
    val inboxPolling by ServerState.inboxPolling.collectAsStateWithLifecycle()
    val inboxError by ServerState.inboxError.collectAsStateWithLifecycle()
    val inboxLastPoll by ServerState.inboxLastPoll.collectAsStateWithLifecycle()

    val addresses = remember(running, settings.port) { Network.ipv4Addresses() }
    val port = if (running) activePort else settings.port
    val localEndpoints = addresses.map { Network.endpointUrl(it, port, settings.endpoint) }
    val customUrl = settings.publicUrl.trim().ifBlank { null }
    val inboxConfigured = settings.inboxEnabled &&
        settings.inboxUrl.isNotBlank() && settings.inboxToken.isNotBlank()
    val inboxWebhookUrl = if (inboxConfigured) InboxClient.webhookUrl(settings.inboxUrl) else null
    val primaryUrl = inboxWebhookUrl ?: customUrl ?: localEndpoints.firstOrNull()

    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingAction?.invoke()
        } else {
            Toast.makeText(context, "Notification permission is required", Toast.LENGTH_SHORT).show()
        }
        pendingAction = null
    }
    val withNotificationPermission: (() -> Unit) -> Unit = { action ->
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingAction = action
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    val sendTest: () -> Unit = {
        withNotificationPermission {
            val payload =
                """{"title":"Test notification","message":"If you can read this, Notify is working.","source":"manual test"}"""
            val outcome = NotificationHelper.show(context, settings, payload, "manual test")
            val now = System.currentTimeMillis()
            HistoryStore.get(context).add(
                HistoryItem(
                    id = now * 1000 + 1,
                    timestamp = now,
                    title = outcome.title,
                    message = outcome.message,
                    payload = payload,
                    source = "manual test",
                    delivered = outcome.delivered
                )
            )
            Toast.makeText(
                context,
                if (outcome.delivered) "Test notification sent" else "Enable notifications to see it",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Panel("Server") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(
                            if (running) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        )
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (running) "Running" else "Stopped",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${settings.endpoint} · port $port",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = running,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            withNotificationPermission { WebhookService.start(context) }
                        } else {
                            WebhookService.stop(context)
                        }
                    },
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
            error?.let { message ->
                Text(
                    text = "Error: $message",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (!running) {
                Text(
                    text = "Aktifkan server agar perangkat ini bisa menerima webhook dari jaringan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (inboxConfigured) {
                Text(
                    text = if (inboxPolling) {
                        "Inbox polling aktif · route ${settings.inboxRoute.ifBlank { "default" }} · tiap ${settings.inboxIntervalSec.coerceIn(2, 300)}s" +
                            (inboxLastPoll?.let { " · poll terakhir ${formatTimestamp(it)}" } ?: " · menunggu poll pertama")
                    } else {
                        "Inbox polling menunggu service berjalan"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                inboxError?.let { message ->
                    Text(
                        text = "Inbox error: $message",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Panel("Endpoint") {
            if (inboxWebhookUrl == null && customUrl == null && localEndpoints.isEmpty()) {
                Text(
                    text = "Tidak ada alamat LAN. Hubungkan perangkat ke Wi-Fi yang sama dengan pengirim webhook, atau isi Custom URL publik di Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                if (inboxWebhookUrl != null) {
                    Text(
                        text = "Webhook publik (inbox)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    EndpointRow(inboxWebhookUrl)
                }
                if (customUrl != null) {
                    Text(
                        text = "Custom / public URL",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    EndpointRow(customUrl)
                }
                if (localEndpoints.isNotEmpty()) {
                    if (customUrl != null) {
                        Text(
                            text = "Local URL",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    localEndpoints.forEach { url -> EndpointRow(url) }
                }
                if (settings.token.isNotBlank() && inboxWebhookUrl == null) {
                    Text(
                        text = "Token aktif. Kirim lewat header X-Webhook-Token, Authorization: Bearer, atau ?token=...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { primaryUrl?.let { shareText(context, it) } },
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Share endpoint")
                }
            }
            Button(
                onClick = sendTest,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Send test notification")
            }
        }

        Panel("Contoh request") {
            val sampleUrl = primaryUrl ?: "http://<ip-perangkat>:$port${settings.endpoint}"
            val curl = buildString {
                append("curl -X POST \"").append(sampleUrl).append("\" \\\n")
                append("  -H \"Content-Type: application/json\" \\\n")
                if (settings.token.isNotBlank() && inboxWebhookUrl == null) {
                    append("  -H \"X-Webhook-Token: ").append(settings.token).append("\" \\\n")
                }
                append("  -d '{\"title\":\"Hello\",\"message\":\"From the web\"}'")
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    text = curl,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(10.dp)
                )
            }
            OutlinedButton(
                onClick = { copyText(context, "curl", curl) },
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Copy curl")
            }
            Text(
                text = "Dari web, lakukan fetch/POST ke endpoint di atas. CORS sudah diizinkan.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Panel("Activity") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Stat("Received", requests.toString(), Modifier.weight(1f))
                Stat("Last", lastAt?.let { formatTimestamp(it) } ?: "-", Modifier.weight(1f))
            }
            lastTitle?.let { title ->
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            lastMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EndpointRow(url: String) {
    val context = LocalContext.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = url,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { copyText(context, "Endpoint", url) }) {
                Text("Copy")
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
