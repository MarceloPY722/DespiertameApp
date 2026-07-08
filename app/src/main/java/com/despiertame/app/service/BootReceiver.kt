package com.despiertame.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.despiertame.app.data.DestinationDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val dataStore = DestinationDataStore(context)
            CoroutineScope(Dispatchers.IO).launch {
                val isActive = dataStore.isAlarmActiveFlow.first()
                if (isActive) {
                    val dest = dataStore.destinationFlow.first()
                    if (dest != null) {
                        val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
                            action = AlarmForegroundService.ACTION_START
                            putExtra(AlarmForegroundService.EXTRA_LAT, dest.lat)
                            putExtra(AlarmForegroundService.EXTRA_LNG, dest.lng)
                            putExtra(AlarmForegroundService.EXTRA_RADIUS, dest.radius * 1000f)
                        }
                        context.startForegroundService(serviceIntent)
                    }
                }
            }
        }
    }
}
