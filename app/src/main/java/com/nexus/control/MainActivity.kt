package com.nexus.control

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexus.control.media.MediaCommand
import com.nexus.control.system.SystemScreen
import com.nexus.control.system.VolumeStream
import com.nexus.control.tiles.NexusBatteryTileService
import com.nexus.control.tiles.NexusBluetoothTileService
import com.nexus.control.tiles.NexusFlashlightTileService
import com.nexus.control.tiles.NexusMediaTileService
import com.nexus.control.tiles.NexusWifiTileService
import com.nexus.control.ui.animations.LocalUserSettings
import com.nexus.control.ui.dashboard.DashboardActions
import com.nexus.control.ui.dashboard.DashboardScreen
import com.nexus.control.ui.dashboard.DashboardViewModel
import com.nexus.control.ui.dashboard.Destination
import com.nexus.control.ui.dashboard.SettingsScreen
import com.nexus.control.ui.theme.NexusTheme

private enum class Explain(val title: String, val body: String, val screen: SystemScreen) {
    BRIGHTNESS(
        "Allow brightness control",
        "Android will open \"Modify system settings\". Turn it on for NEXUS. It is used only " +
            "to set brightness (and manual mode) when you move the slider.",
        SystemScreen.WRITE_SETTINGS,
    ),
    MEDIA(
        "Allow media controls",
        "Android will open \"Notification access\". Turn it on for NEXUS media controls. It is " +
            "used to find the active media session; notification content is not read.\n\n" +
            "If the switch is greyed out: open App info for NEXUS, tap the ⋮ menu and choose " +
            "\"Allow restricted settings\", then try again.",
        SystemScreen.NOTIFICATION_ACCESS,
    ),
}

/** A named class: an anonymous delegate inside a composable crashes the Kotlin 2.0 backend. */
private class SettingsAwareActions(
    base: DashboardActions,
    private val onOpenSettings: () -> Unit,
) : DashboardActions by base {
    override fun openSettings() = onOpenSettings()
}

class MainActivity : ComponentActivity() {
    private val viewModel: DashboardViewModel by viewModels()
    private var destination by mutableStateOf<Destination?>(null)
    private var explaining by mutableStateOf<Explain?>(null)

    private val bluetoothRequest =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            viewModel.refresh()
            if (!granted) viewModel.show("Permission denied. You can allow it in App info.")
        }

    private val actions = object : DashboardActions {
        override fun openScreen(screen: SystemScreen) {
            if (!screen.open(this@MainActivity)) viewModel.show("That settings screen is unavailable")
        }

        override fun setBrightness(fraction: Float) = viewModel.setBrightness(fraction)
        override fun setVolume(stream: VolumeStream, fraction: Float) =
            viewModel.setVolume(stream, fraction)
        override fun toggleMute(stream: VolumeStream) = viewModel.toggleMute(stream)
        override fun mediaCommand(command: MediaCommand) = viewModel.mediaCommand(command)
        override fun toggleTorch() = viewModel.toggleTorch()

        override fun requestWriteSettings() {
            explaining = Explain.BRIGHTNESS
        }

        override fun requestNotificationAccess() {
            explaining = Explain.MEDIA
        }

        override fun requestBluetooth() {
            when {
                Build.VERSION.SDK_INT < Build.VERSION_CODES.S ->
                    viewModel.show("No permission is needed on this Android version")
                appContainer.permissions.hasBluetoothConnect() ->
                    openScreen(SystemScreen.APP_DETAILS)
                else -> bluetoothRequest.launch(Manifest.permission.BLUETOOTH_CONNECT)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        if (savedInstanceState == null) destination = destinationFrom(intent)
        setContent {
            NexusTheme {
                NexusRoot(
                    viewModel = viewModel,
                    actions = actions,
                    destination = destination,
                    onDestinationHandled = { destination = null },
                    explaining = explaining,
                    onExplanationClosed = { explaining = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        destination = destinationFrom(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    /** Re-read volume after the shade or volume panel closes. */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) viewModel.rereadVolume()
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            viewModel.rereadVolume()
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun destinationFrom(intent: Intent): Destination? {
        intent.getStringExtra(EXTRA_DESTINATION)?.let { name ->
            return Destination.entries.firstOrNull { it.name == name }
        }
        @Suppress("DEPRECATION")
        val tile = intent.getParcelableExtra<ComponentName>(Intent.EXTRA_COMPONENT_NAME)
        return when (tile?.className) {
            NexusWifiTileService::class.java.name,
            NexusBluetoothTileService::class.java.name -> Destination.CONNECTIVITY
            NexusBatteryTileService::class.java.name -> Destination.BATTERY
            NexusMediaTileService::class.java.name -> Destination.MEDIA
            NexusFlashlightTileService::class.java.name -> Destination.QUICK_ACTIONS
            else -> null
        }
    }

    companion object {
        const val EXTRA_DESTINATION = "com.nexus.control.DESTINATION"
    }
}

@Composable
private fun NexusRoot(
    viewModel: DashboardViewModel,
    actions: DashboardActions,
    destination: Destination?,
    onDestinationHandled: () -> Unit,
    explaining: Explain?,
    onExplanationClosed: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val screenActions = remember { SettingsAwareActions(actions) { showSettings = true } }

    LaunchedEffect(Unit) { viewModel.messages.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(destination) {
        destination?.let {
            showSettings = false
            listState.animateScrollToItem(it.ordinal)
            onDestinationHandled()
        }
    }
    BackHandler(showSettings) { showSettings = false }

    CompositionLocalProvider(LocalUserSettings provides state.settings) {
        Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
            AnimatedContent(
                targetState = showSettings,
                transitionSpec = {
                    (fadeIn() + scaleIn(initialScale = 0.96f)) togetherWith fadeOut()
                },
                label = "screen",
                modifier = Modifier.padding(padding),
            ) { settingsVisible ->
                if (settingsVisible) {
                    SettingsScreen(
                        state.settings, state.permissions, screenActions,
                        onBack = { showSettings = false },
                        onHaptics = viewModel::setHaptics,
                        onReduceMotion = viewModel::setReduceMotion,
                        onMessage = viewModel::show,
                    )
                } else {
                    DashboardScreen(state, screenActions, listState = listState)
                }
            }
        }
        explaining?.let { request ->
            AlertDialog(
                onDismissRequest = onExplanationClosed,
                title = { Text(request.title) },
                text = { Text(request.body) },
                confirmButton = {
                    TextButton(onClick = {
                        onExplanationClosed()
                        actions.openScreen(request.screen)
                    }) { Text("Continue") }
                },
                dismissButton = {
                    TextButton(onClick = onExplanationClosed) { Text("Not now") }
                },
            )
        }
    }
}
