package com.nexus.control.data

import com.nexus.control.system.BatteryManager
import com.nexus.control.system.BatteryState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged

class BatteryRepository(private val source: BatteryManager) {
    fun observe(): Flow<BatteryState> = source.observe().distinctUntilChanged()
}
