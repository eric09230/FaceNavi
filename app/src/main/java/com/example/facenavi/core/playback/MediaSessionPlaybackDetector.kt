package com.example.facenavi.core.playback

import android.content.ComponentName
import android.content.Context
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 偵測 MediaSession 播放狀態
 *
 * 透過 MediaSessionManager 監聽所有活躍的媒體 session，
 * 當有任何 session 處於 PLAYING 狀態時，isMediaPlaying 為 true。
 *
 * 需要 NotificationListenerService 權限才能存取 getActiveSessions()
 */
@Singleton
class MediaSessionPlaybackDetector @Inject constructor() {

    private val _isMediaPlaying = MutableStateFlow(false)
    val isMediaPlaying: StateFlow<Boolean> = _isMediaPlaying

    private val _currentPlayingApp = MutableStateFlow<String?>(null)
    val currentPlayingApp: StateFlow<String?> = _currentPlayingApp

    private var mediaSessionManager: MediaSessionManager? = null
    private var listenerComponent: ComponentName? = null
    private var isInitialized = false

    private val sessionCallback = object : MediaSessionManager.OnActiveSessionsChangedListener {
        override fun onActiveSessionsChanged(controllers: List<MediaController>?) {
            updatePlaybackState(controllers)
        }
    }

    private val playbackCallbacks = mutableMapOf<MediaController, MediaController.Callback>()

    /**
     * 初始化偵測器
     *
     * @param context Application context
     * @param notificationListenerComponent NotificationListenerService 的 ComponentName
     */
    fun initialize(context: Context, notificationListenerComponent: ComponentName) {
        if (isInitialized) {
            Log.d(TAG, "Already initialized, skipping")
            return
        }

        mediaSessionManager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        listenerComponent = notificationListenerComponent

        try {
            mediaSessionManager?.addOnActiveSessionsChangedListener(
                sessionCallback,
                notificationListenerComponent
            )
            // 初始檢查
            val controllers = mediaSessionManager?.getActiveSessions(notificationListenerComponent)
            updatePlaybackState(controllers)
            isInitialized = true
            Log.i(TAG, "MediaSession detector initialized successfully")
        } catch (e: SecurityException) {
            Log.e(TAG, "NotificationListener permission not granted", e)
            _isMediaPlaying.value = false
        }
    }

    private fun updatePlaybackState(controllers: List<MediaController>?) {
        // 清理舊的 callbacks
        playbackCallbacks.forEach { (controller, callback) ->
            try {
                controller.unregisterCallback(callback)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to unregister callback", e)
            }
        }
        playbackCallbacks.clear()

        // 註冊新的 callbacks
        controllers?.forEach { controller ->
            val callback = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    checkAllSessions(controllers)
                }
            }
            try {
                controller.registerCallback(callback)
                playbackCallbacks[controller] = callback
            } catch (e: Exception) {
                Log.w(TAG, "Failed to register callback for ${controller.packageName}", e)
            }
        }

        checkAllSessions(controllers)
    }

    private fun checkAllSessions(controllers: List<MediaController>?) {
        val playingSession = controllers?.find { controller ->
            val state = controller.playbackState?.state
            state == PlaybackState.STATE_PLAYING
        }

        val wasPlaying = _isMediaPlaying.value
        _isMediaPlaying.value = playingSession != null
        _currentPlayingApp.value = playingSession?.packageName

        if (wasPlaying != _isMediaPlaying.value) {
            Log.d(TAG, "Media playing state changed: ${_isMediaPlaying.value}, app: ${_currentPlayingApp.value}")
        }
    }

    /**
     * 手動刷新播放狀態
     */
    fun refresh() {
        if (!isInitialized || listenerComponent == null) return

        try {
            val controllers = mediaSessionManager?.getActiveSessions(listenerComponent)
            checkAllSessions(controllers)
        } catch (e: SecurityException) {
            Log.w(TAG, "Cannot refresh - permission denied", e)
        }
    }

    /**
     * 釋放資源
     */
    fun release() {
        playbackCallbacks.forEach { (controller, callback) ->
            try {
                controller.unregisterCallback(callback)
            } catch (e: Exception) {
                // Ignore
            }
        }
        playbackCallbacks.clear()

        try {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionCallback)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to remove session listener", e)
        }

        _isMediaPlaying.value = false
        _currentPlayingApp.value = null
        isInitialized = false
        Log.i(TAG, "MediaSession detector released")
    }

    companion object {
        private const val TAG = "MediaSessionDetector"
    }
}
