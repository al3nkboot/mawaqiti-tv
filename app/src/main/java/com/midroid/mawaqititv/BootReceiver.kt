package com.midroid.mawaqititv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.midroid.mawaqititv.data.SettingsRepo

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        if (!SettingsRepo(context).state.value.autoStartOnBoot) return
        context.startActivity(
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
