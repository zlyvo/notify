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
import androidx.compose.runtime.produceState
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(settings: AppSettings) {
    val context = LocalContext.current
    val t = LocalStrings.current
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

    val addresses by produceState(
        initialValue = Network.cachedIpv4Addresses(),
        running,
        settings.port
    ) {
        value = withContext(Dispatchers.IO) { Network.ipv4Addresses() }
    }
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
            Toast.makeText(context, t.notificationPermissionRequired, Toast.LENGTH_SHORT).show()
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
                """{"title":"${t.testNotificationTitle}","message":"${t.testNotificationMessage}","source":"${t.testNotificationSource}"}"""
            val outcome = NotificationHelper.show(context, settings, payload, t.testNotificationSource)
            val now = System.currentTimeMillis()
            HistoryStore.get(context).add(
                HistoryItem(
                    id = now * 1000 + 1,
                    timestamp = now,
                    title = outcome.title,
                    message = outcome.message,
                    payload = payload,
                    source = t.testNotificationSource,
                    delivered = outcome.delivered
                )
            )
            Toast.makeText(
                context,
                if (outcome.delivered) t.testNotificationSent else t.enableNotificationsToSee,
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
        Panel(t.server) {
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
                        text = if (running) t.running else t.stopped,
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
                    text = t.enableServerHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (inboxConfigured) {
                Text(
                    text = if (inboxPolling) {
                        t.inboxPollingSummary(
                            route = settings.inboxRoute.ifBlank { "default" },
                            interval = settings.inboxIntervalSec.coerceIn(2, 300),
                            lastPoll = inboxLastPoll?.let { formatTimestamp(it) }
                        )
                    } else {
                        t.inboxWaitingService
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                inboxError?.let { message ->
                    Text(
                        text = t.inboxErrorPrefix + message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Panel(t.endpoint) {
            if (inboxWebhookUrl == null && customUrl == null && localEndpoints.isEmpty()) {
                Text(
                    text = t.noLanHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                if (inboxWebhookUrl != null) {
                    Text(
                        text = t.webhookPublicInbox,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    EndpointRow(inboxWebhookUrl)
                }
                if (customUrl != null) {
                    Text(
                        text = t.customPublicUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    EndpointRow(customUrl)
                }
                if (localEndpoints.isNotEmpty()) {
                    if (customUrl != null) {
                        Text(
                            text = t.localUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    localEndpoints.forEach { url -> EndpointRow(url) }
                }
                if (settings.token.isNotBlank() && inboxWebhookUrl == null) {
                    Text(
                        text = t.tokenActiveHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { primaryUrl?.let { shareText(context, it) } },
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(t.shareEndpoint)
                }
            }
            Button(
                onClick = sendTest,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(t.sendTestNotification)
            }
        }

        Panel(t.sampleRequest) {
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
                Text(t.copyCurl)
            }
            Text(
                text = t.webRequestHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Panel(t.activity) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Stat(t.received, requests.toString(), Modifier.weight(1f))
                Stat(t.last, lastAt?.let { formatTimestamp(it) } ?: "-", Modifier.weight(1f))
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
    val t = LocalStrings.current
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
            TextButton(onClick = { copyText(context, t.endpoint, url) }) {
                Text(t.copy)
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
