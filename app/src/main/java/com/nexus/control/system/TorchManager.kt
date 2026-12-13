package com.nexus.control.system

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TorchState(
    val hasTorch: Boolean = true,
    val available: Boolean = false,
    val enabled: Boolean = false,
)

/**
 * Torch control via CameraManager. setTorchMode() needs no CAMERA permission.
 * One app-lifetime callback keeps state in step with the system torch tile.
 */
class TorchManager(context: Context) {
    private val camera = context.getSystemService(CameraManager::class.java)
    private val torchId: String? = findTorchCamera()

    private val _state = MutableStateFlow(TorchState(hasTorch = torchId != null))
    val state: StateFlow<TorchState> = _state.asStateFlow()

    private val callback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchId) _state.value = TorchState(available = true, enabled = enabled)
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId == torchId) _state.value = TorchState(available = false, enabled = false)
        }
    }

    init {
        if (torchId != null) camera?.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
    }

    /** Returns false if the torch could not be switched (for example, the camera is in use). */
    fun setEnabled(enabled: Boolean): Boolean {
        val id = torchId ?: return false
        return try {
            camera?.setTorchMode(id, enabled) ?: return false
            true
        } catch (e: CameraAccessException) {
            false
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    fun toggle(): Boolean = setEnabled(!_state.value.enabled)

    private fun findTorchCamera(): String? = try {
        val withFlash = camera?.cameraIdList.orEmpty().filter {
            camera!!.getCameraCharacteristics(it)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
        withFlash.firstOrNull {
            camera!!.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) ==
                CameraCharacteristics.LENS_FACING_BACK
        } ?: withFlash.firstOrNull()
    } catch (e: CameraAccessException) {
        null
    }
}
