package com.zlyvo.notify.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zlyvo.notify.R

internal enum class Channel(val icon: Int) {
    Network(R.drawable.line_wifi), Polling(R.drawable.line_clock), Fcm(R.drawable.line_cloud);

    fun title(t: AppStrings) = when (this) {
        Network -> t.network
        Polling -> "Polling"
        Fcm -> "FCM"
    }

    fun hint(t: AppStrings) = when (this) {
        Network -> t.networkHint
        Polling -> t.pollingHint
        Fcm -> t.fcmHint
    }
}

@Composable
internal fun ChannelCard(channel: Channel, status: String, active: Boolean, open: () -> Unit) {
    val t = LocalStrings.current
    val colors = MaterialTheme.colorScheme
    Surface(onClick = open, shape = MaterialTheme.shapes.large) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(46.dp).background(if (active) colors.tertiary else colors.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center) {
                Glyph(channel.icon, 24, if (active) colors.onTertiary else colors.onSurface)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(channel.title(t), style = MaterialTheme.typography.titleMedium)
                Text(channel.hint(t), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                Text(status, style = MaterialTheme.typography.labelMedium)
            }
            Glyph(R.drawable.line_next, 18, colors.onSurfaceVariant)
        }
    }
}

@Composable
internal fun PollingGuide() {
    val t = LocalStrings.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    Surface(onClick = { expanded = !expanded }, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t.pollingGuide, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text(if (expanded) "−" else "+", style = MaterialTheme.typography.titleLarge)
            }
            if (expanded) t.guideSteps.forEachIndexed { index, step ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${index + 1}.", style = MaterialTheme.typography.labelLarge)
                    Text(step, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
