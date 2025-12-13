package com.example.facenavi.core.playback

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 影片播放狀態管理器
 *
 * 組合 MediaSession 播放狀態和全螢幕狀態，決定是否應該自動隱藏游標。
 *
 * 邏輯：
 * - 當 MediaSession PLAYING + 全螢幕 → shouldAutoHideCursor = true
 * - 其他情況 → shouldAutoHideCursor = false
 *
 * 包含防抖動機制：
 * - 隱藏：立即生效
 * - 顯示：延遲 300ms，避免短暫狀態變化造成游標閃爍
 */
@Singleton
class VideoPlaybackStateManager @Inject constructor(
    private val mediaSessionDetector: MediaSessionPlaybackDetector,
    private val fullscreenDetector: FullscreenDetector
) {
    private val _shouldAutoHideCursor = MutableStateFlow(false)
    val shouldAutoHideCursor: StateFlow<Boolean> = _shouldAutoHideCursor

    private val _isEnabled = MutableStateFlow(false)
    val isEnabled: StateFlow<Boolean> = _isEnabled

    // 除錯用：暴露各個狀態
    val isMediaPlaying: StateFlow<Boolean> = mediaSessionDetector.isMediaPlaying
    val isFullscreen: StateFlow<Boolean> = fullscreenDetector.isFullscreen

    private var debounceJob: Job? = null
    private var coroutineScope: CoroutineScope? = null
    private var isStarted = false

    /**
     * 啟動監聽
     *
     * @param scope 用於協程操作的 CoroutineScope
     */
    fun start(scope: CoroutineScope) {
        if (isStarted) {
            Log.d(TAG, "Already started, skipping")
            return
        }

        coroutineScope = scope
        isStarted = true

        scope.launch {
            combine(
                _isEnabled,
                mediaSessionDetector.isMediaPlaying,
                fullscreenDetector.isFullscreen
            ) { enabled, isPlaying, isFullscreen ->
                Triple(enabled, isPlaying, isFullscreen)
            }.collect { (enabled, isPlaying, isFullscreen) ->
                val shouldHide = enabled && isPlaying && isFullscreen
                updateState(shouldHide)

                Log.v(TAG, "State: enabled=$enabled, playing=$isPlaying, fullscreen=$isFullscreen → hide=$shouldHide")
            }
        }

        Log.i(TAG, "VideoPlaybackStateManager started")
    }

    private fun updateState(shouldHide: Boolean) {
        debounceJob?.cancel()

        if (shouldHide) {
            // 隱藏：立即生效
            if (!_shouldAutoHideCursor.value) {
                _shouldAutoHideCursor.value = true
                Log.d(TAG, "Auto-hiding cursor (video fullscreen playing)")
            }
        } else {
            // 顯示：延遲生效，避免閃爍
            if (_shouldAutoHideCursor.value) {
                debounceJob = coroutineScope?.launch {
                    delay(SHOW_CURSOR_DELAY_MS)
                    _shouldAutoHideCursor.value = false
                    Log.d(TAG, "Showing cursor (video not fullscreen or not playing)")
                }
            }
        }
    }

    /**
     * 設定功能啟用/停用
     */
    fun setEnabled(enabled: Boolean) {
        if (_isEnabled.value != enabled) {
            _isEnabled.value = enabled
            Log.d(TAG, "Video auto-hide cursor ${if (enabled) "enabled" else "disabled"}")

            if (!enabled) {
                // 停用時立即顯示游標
                debounceJob?.cancel()
                _shouldAutoHideCursor.value = false
            }
        }
    }

    /**
     * 停止監聽並釋放資源
     */
    fun stop() {
        debounceJob?.cancel()
        _shouldAutoHideCursor.value = false
        isStarted = false
        Log.i(TAG, "VideoPlaybackStateManager stopped")
    }

    companion object {
        private const val TAG = "VideoPlaybackManager"

        /** 顯示游標的延遲時間 (ms) */
        private const val SHOW_CURSOR_DELAY_MS = 300L
    }
}
