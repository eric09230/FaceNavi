package com.example.facenavi.service

import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.facenavi.core.playback.MediaSessionPlaybackDetector
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * NotificationListenerService 實現
 *
 * 此服務的主要目的是獲取 MediaSessionManager.getActiveSessions() 的存取權限。
 * Android 要求必須有 NotificationListenerService 權限才能存取活躍的媒體 session。
 *
 * 用戶需要在系統設定中手動授權此服務存取通知。
 */
@AndroidEntryPoint
class FaceNaviNotificationListenerService : NotificationListenerService() {

    @Inject
    lateinit var mediaSessionDetector: MediaSessionPlaybackDetector

    override fun onListenerConnected() {
        super.onListenerConnected()
        Log.i(TAG, "NotificationListener connected")

        val componentName = ComponentName(this, FaceNaviNotificationListenerService::class.java)
        mediaSessionDetector.initialize(this, componentName)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        Log.i(TAG, "NotificationListener disconnected")
        mediaSessionDetector.release()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // 不需要處理通知，此服務僅用於獲取 MediaSession 存取權限
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // 不需要處理通知，此服務僅用於獲取 MediaSession 存取權限
    }

    companion object {
        private const val TAG = "NotificationListener"

        /**
         * 獲取此服務的 ComponentName
         */
        fun getComponentName(context: Context): ComponentName {
            return ComponentName(context, FaceNaviNotificationListenerService::class.java)
        }

        /**
         * 檢查 NotificationListener 權限是否已授權
         *
         * @param context Application context
         * @return true 如果用戶已授權此服務存取通知
         */
        fun isEnabled(context: Context): Boolean {
            val enabledListeners = android.provider.Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            )
            val componentName = getComponentName(context).flattenToString()
            return enabledListeners?.contains(componentName) == true
        }
    }
}
