package com.example.overlay

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class OverlayRuntimeStatus(
    val isServiceRunning: Boolean = false,
    val isScanning: Boolean = false,
    val lastMessageBn: String = "",
    val lastMessageEn: String = "",
    val lastDirection: String? = null,
    val lastProbability: Int? = null
)

object OverlayStateBridge {
    private val _status = MutableStateFlow(OverlayRuntimeStatus())
    val status: StateFlow<OverlayRuntimeStatus> = _status.asStateFlow()

    fun update(transform: (OverlayRuntimeStatus) -> OverlayRuntimeStatus) {
        _status.value = transform(_status.value)
    }

    fun reset() {
        _status.value = OverlayRuntimeStatus()
    }
}
