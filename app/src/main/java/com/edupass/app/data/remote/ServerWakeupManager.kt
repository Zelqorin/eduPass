package com.edupass.app.data.remote

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Tracks in-flight backend HTTP requests and raises [isServerWakingUp] if a request
 * remains pending beyond [wakeupDelayMs] (e.g. during a Render free-tier cold start).
 */
object ServerWakeupManager {

    const val DEFAULT_WAKEUP_DELAY_MS: Long = 3_000L

    private val lock = Any()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var activeRequests = 0
    private var timerJob: Job? = null

    @Volatile
    internal var wakeupDelayMs: Long = DEFAULT_WAKEUP_DELAY_MS

    private val _isServerWakingUp = MutableStateFlow(false)
    val isServerWakingUp: StateFlow<Boolean> = _isServerWakingUp.asStateFlow()

    fun onRequestStarted() {
        synchronized(lock) {
            activeRequests++
            if (activeRequests == 1) {
                timerJob?.cancel()
                val delayMs = wakeupDelayMs
                timerJob = scope.launch {
                    delay(delayMs)
                    synchronized(lock) {
                        if (activeRequests > 0) {
                            _isServerWakingUp.value = true
                        }
                    }
                }
            }
        }
    }

    fun onRequestFinished() {
        synchronized(lock) {
            if (activeRequests > 0) {
                activeRequests--
            }
            if (activeRequests == 0) {
                timerJob?.cancel()
                timerJob = null
                _isServerWakingUp.value = false
            }
        }
    }

    internal fun resetForTesting(delayMs: Long = DEFAULT_WAKEUP_DELAY_MS) {
        synchronized(lock) {
            activeRequests = 0
            timerJob?.cancel()
            timerJob = null
            wakeupDelayMs = delayMs
            _isServerWakingUp.value = false
        }
    }
}
