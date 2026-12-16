package com.zlyvo.notify.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zlyvo.notify.data.SettingsRepository
import com.zlyvo.notify.server.ServerState
import com.zlyvo.notify.server.WebhookService

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repo = SettingsRepository.get(this)
        setContent {
            val settings by repo.settings.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalStrings provides stringsFor(settings.language)) {
                NotifyTheme(settings.themeMode, settings.accent) {
                    AppBackground {
                        NotifyApp(repo)
                    }
                }
            }
        }
    }
}

private enum class Tab {
    Home,
    History,
    Settings
}

private fun Tab.icon(): ImageVector = when (this) {
    Tab.Home -> Icons.Default.Home
    Tab.History -> Icons.Default.List
    Tab.Settings -> Icons.Default.Settings
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotifyApp(repo: SettingsRepository) {
    val context = LocalContext.current
    val settings by repo.settings.collectAsStateWithLifecycle()
    val running by ServerState.running.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.Home.name) }
    val current = Tab.entries.firstOrNull { it.name == tab } ?: Tab.Home
    val t = LocalStrings.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Polling inbox berjalan di foreground service; nyalakan otomatis bila sudah dikonfigurasi.
    LaunchedEffect(settings.inboxEnabled, settings.inboxUrl, settings.inboxToken) {
        if (settings.inboxEnabled &&
            settings.inboxUrl.isNotBlank() &&
            settings.inboxToken.isNotBlank() &&
            !running
        ) {
            runCatching { WebhookService.start(context) }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Notify",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = (if (running) t.serverActive else t.serverStopped).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (running) MaterialTheme.colorScheme.onBackground
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 1.4.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    Tab.entries.forEach { item ->
                        val label = when (item) {
                            Tab.Home -> t.tabHome
                            Tab.History -> t.tabHistory
                            Tab.Settings -> t.tabSettings
                        }
                        NavigationBarItem(
                            selected = current == item,
                            onClick = { tab = item.name },
                            icon = { Icon(item.icon(), contentDescription = label) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (current) {
                Tab.Home -> HomeScreen(settings)
                Tab.History -> HistoryScreen()
                Tab.Settings -> SettingsScreen(settings, repo)
            }
        }
    }
}
