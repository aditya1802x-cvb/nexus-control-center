package com.nexus.control.tiles

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.nexus.control.AppContainer
import com.nexus.control.MainActivity
import com.nexus.control.appContainer
import com.nexus.control.system.SystemScreen
import com.nexus.control.ui.dashboard.Destination
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class TileModel(
    val state: Int,
    val label: String,
    val subtitle: String,
    val icon: Int,
)

/** Observes state only while the shade is open, so tiles cost nothing in the background. */
abstract class BaseNexusTileService : TileService() {
    protected val container: AppContainer get() = appContainer
    private var scope: CoroutineScope? = null

    protected abstract fun models(): Flow<TileModel>

    override fun onStartListening() {
        super.onStartListening()
        scope?.cancel()
        scope = MainScope().also { s ->
            s.launch {
                models()
                    .catch {
                        emit(TileModel(Tile.STATE_INACTIVE, fallbackLabel(), "Tap to open",
                            android.R.drawable.stat_notify_error))
                    }
                    .collect { render(it) }
            }
        }
    }

    override fun onStopListening() {
        scope?.cancel()
        scope = null
        super.onStopListening()
    }

    override fun onDestroy() {
        scope?.cancel()
        super.onDestroy()
    }

    private fun fallbackLabel(): String =
        packageManager.getServiceInfo(android.content.ComponentName(this, javaClass), 0)
            .loadLabel(packageManager).toString()

    protected fun render(model: TileModel) {
        val tile = qsTile ?: return
        tile.state = model.state
        tile.label = model.label
        tile.subtitle = model.subtitle
        tile.icon = Icon.createWithResource(this, model.icon)
        tile.contentDescription = "${model.label}, ${model.subtitle}"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) tile.stateDescription = model.subtitle
        tile.updateTile()
    }

    protected fun openDashboard(destination: Destination) {
        val intent = Intent(this, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_DESTINATION, destination.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        unlockThen { launch(intent, destination.ordinal) }
    }

    protected fun openSystemScreen(screen: SystemScreen) {
        unlockThen {
            // No resolveActivity() pre-check: package visibility rules can hide Settings.
            launch(screen.intents(this).first(), 100 + screen.ordinal)
        }
    }

    private fun unlockThen(action: () -> Unit) {
        if (isLocked) unlockAndRun { action() } else action()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun launch(intent: Intent, requestCode: Int) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startActivityAndCollapse(
                    PendingIntent.getActivity(
                        this, requestCode, intent,
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    ),
                )
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        } catch (e: ActivityNotFoundException) {
            qsTile?.apply { subtitle = "Unavailable"; updateTile() }
        }
    }
}
