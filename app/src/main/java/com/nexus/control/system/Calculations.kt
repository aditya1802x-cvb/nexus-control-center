package com.nexus.control.system

import kotlin.math.pow
import kotlin.math.roundToInt

/** Pure functions, kept free of Android types so they can be unit tested. */
object Calculations {
    private const val GAMMA = 2.0f

    /** Raw brightness setting to 0..1 slider position (perceptual curve). */
    fun brightnessToFraction(value: Int, min: Int, max: Int): Float {
        if (max <= min) return 0f
        val linear = ((value - min).toFloat() / (max - min)).coerceIn(0f, 1f)
        return linear.pow(1f / GAMMA)
    }

    /** 0..1 slider position to raw brightness setting. */
    fun fractionToBrightness(fraction: Float, min: Int, max: Int): Int {
        if (max <= min) return min
        return (min + fraction.coerceIn(0f, 1f).pow(GAMMA) * (max - min)).roundToInt()
    }

    /** Null when the system does not report a usable level. */
    fun batteryPercent(level: Int, scale: Int): Int? =
        if (level < 0 || scale <= 0) null else (level * 100f / scale).roundToInt().coerceIn(0, 100)

    fun volumeFraction(current: Int, min: Int, max: Int): Float =
        if (max <= min) 0f else ((current - min).toFloat() / (max - min)).coerceIn(0f, 1f)

    fun fractionToVolume(fraction: Float, min: Int, max: Int): Int =
        (min + fraction.coerceIn(0f, 1f) * (max - min)).roundToInt()
}
