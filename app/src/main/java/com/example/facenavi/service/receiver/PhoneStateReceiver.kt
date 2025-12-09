package com.example.facenavi.service.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import android.util.Log
import com.example.facenavi.service.ServiceStateManager

class PhoneStateReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "PhoneStateReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) {
            return
        }

        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)

        when (state) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                // Incoming call ringing
                Log.i(TAG, "Phone RINGING - pausing service")
                ServiceStateManager.getInstance()?.pauseForCall()
            }
            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                // Call is active (answered or making a call)
                Log.i(TAG, "Phone OFFHOOK - pausing service")
                ServiceStateManager.getInstance()?.pauseForCall()
            }
            TelephonyManager.EXTRA_STATE_IDLE -> {
                // No call activity
                Log.i(TAG, "Phone IDLE - resuming service")
                ServiceStateManager.getInstance()?.resumeFromCall()
            }
        }
    }
}
