package com.example.facenavi.service

import com.example.facenavi.domain.model.NavState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ServiceStateManager @Inject constructor() {

    private val _navState = MutableStateFlow(NavState.IDLE)
    val navState: StateFlow<NavState> = _navState

    private val _isPausedForCall = MutableStateFlow(false)
    val isPausedForCall: StateFlow<Boolean> = _isPausedForCall

    private val _emergencyStopFlow = MutableSharedFlow<String>()
    val emergencyStopFlow: SharedFlow<String> = _emergencyStopFlow

    companion object {
        // Singleton instance for BroadcastReceivers to access
        @Volatile
        private var instance: ServiceStateManager? = null

        fun getInstance(): ServiceStateManager? = instance

        internal fun setInstance(manager: ServiceStateManager) {
            instance = manager
        }

        internal fun clearInstance() {
            instance = null
        }
    }

    init {
        setInstance(this)
    }

    fun setState(state: NavState) {
        _navState.value = state
    }

    fun pauseForCall() {
        _isPausedForCall.value = true
        if (_navState.value == NavState.RUNNING) {
            _navState.value = NavState.PAUSED
        }
    }

    fun resumeFromCall() {
        _isPausedForCall.value = false
        if (_navState.value == NavState.PAUSED && !_isPausedForCall.value) {
            _navState.value = NavState.RUNNING
        }
    }

    suspend fun emergencyStop(reason: String = "Manual emergency stop") {
        _navState.value = NavState.IDLE
        _isPausedForCall.value = false
        _emergencyStopFlow.emit(reason)
    }
}
