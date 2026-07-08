package com.despiertame.app.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.despiertame.app.service.AlarmForegroundService
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofenceStatusCodes
import com.google.android.gms.location.GeofencingEvent

class GeofenceBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val geofencingEvent = GeofencingEvent.fromIntent(intent)
        if (geofencingEvent == null) {
            return
        }

        if (geofencingEvent.hasError()) {
            val errorMessage = GeofenceStatusCodes.getStatusCodeString(geofencingEvent.errorCode)
            android.util.Log.e(TAG, "Geofence error: $errorMessage")
            return
        }

        val transitionType = geofencingEvent.geofenceTransition

        if (transitionType == Geofence.GEOFENCE_TRANSITION_ENTER) {
            android.util.Log.d(TAG, "¡Llegaste al destino! Disparando alarma.")

            // Remove geofences - ya cumplieron su función
            val geofenceHelper = GeofenceHelper(context)
            geofenceHelper.removeGeofences()

            // Iniciar servicio de alarma en foreground
            val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
                action = AlarmForegroundService.ACTION_TRIGGER_ALARM
            }
            context.startForegroundService(serviceIntent)
        }
    }

    companion object {
        private const val TAG = "GeofenceReceiver"
    }
}
