package com.zihadrizkyef.cucibaju

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class CuciReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Engine.ACTION_FIRE -> Engine.onFire(context)
            Engine.ACTION_SILENCE -> Engine.silence(context)
            Engine.ACTION_NEXT -> Engine.next(context)
            Engine.ACTION_STOP -> Engine.stop(context)
            Intent.ACTION_BOOT_COMPLETED -> Engine.restore(context)
        }
    }
}
