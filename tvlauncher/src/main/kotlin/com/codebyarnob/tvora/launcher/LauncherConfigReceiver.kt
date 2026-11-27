package com.codebyarnob.tvora.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class LauncherConfigReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == ACTION_APPLY_CONFIG) {
            LauncherConfigRepository.applyIntentConfig(context, intent)
        }
    }

    companion object {
        const val ACTION_APPLY_CONFIG = "com.codebyarnob.tvora.launcher.APPLY_CONFIG"
    }
}
