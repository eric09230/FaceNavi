package com.example.facenavi.service.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.facenavi.service.ServiceStateManager

class ScreenStateReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "ScreenStateReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_SCREEN_OFF -> {
                Log.i(TAG, "Screen turned OFF - pausing service")
                ServiceStateManager.getInstance()?.pauseForCall()
            }
            Intent.ACTION_SCREEN_ON -> {
                Log.i(TAG, "Screen turned ON - resuming service")
                ServiceStateManager.getInstance()?.resumeFromCall()
            }
        }
    }
}
