package com.nexus.control.system

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Resources
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlin.math.max

data class BrightnessState(
    val fraction: Float? = null,
    val automatic: Boolean = false,
    val canWrite: Boolean = false,
)

class BrightnessManager(private val context: Context) {
    private val resolver = context.contentResolver
    private val minValue = 1
    // Many Xiaomi builds use a range larger than 0..255.
    private var maxValue = deviceMaximum()

    fun observe(): Flow<BrightnessState> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(read())
            }
        }
        listOf(Settings.System.SCREEN_BRIGHTNESS, Settings.System.SCREEN_BRIGHTNESS_MODE).forEach {
            resolver.registerContentObserver(Settings.System.getUriFor(it), false, observer)
        }
        trySend(read())
        awaitClose { resolver.unregisterContentObserver(observer) }
    }.conflate()

    fun read(): BrightnessState {
        val raw = Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS, -1)
        maxValue = max(maxValue, raw)
        return BrightnessState(
            fraction = if (raw < 0) null
            else Calculations.brightnessToFraction(raw, minValue, maxValue),
            automatic = Settings.System.getInt(
                resolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC,
            canWrite = Settings.System.canWrite(context),
        )
    }

    /** Called only from a user gesture. Switches to manual mode so the value takes effect. */
    fun setFraction(fraction: Float): Boolean {
        if (!Settings.System.canWrite(context)) return false
        return try {
            Settings.System.putInt(
                resolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
            Settings.System.putInt(
                resolver,
                Settings.System.SCREEN_BRIGHTNESS,
                Calculations.fractionToBrightness(fraction, minValue, maxValue),
            )
        } catch (e: SecurityException) {
            false
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    @SuppressLint("DiscouragedApi")
    private fun deviceMaximum(): Int {
        val res = Resources.getSystem()
        val id = res.getIdentifier("config_screenBrightnessSettingMaximum", "integer", "android")
        return if (id != 0) res.getInteger(id).coerceAtLeast(255) else 255
    }
}
