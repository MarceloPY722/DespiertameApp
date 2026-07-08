package com.despiertame.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.despiertame.app.MainActivity
import com.despiertame.app.R

class AlarmForegroundService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val lat = intent.getDoubleExtra(EXTRA_LAT, 0.0)
                val lng = intent.getDoubleExtra(EXTRA_LNG, 0.0)
                val radius = intent.getFloatExtra(EXTRA_RADIUS, 3000f)
                startForeground(NOTIFICATION_ID_FOREGROUND, createForegroundNotification())
                startGeofencing(lat, lng, radius)
            }
            ACTION_TRIGGER_ALARM -> {
                triggerAlarm()
            }
            ACTION_STOP -> {
                stopAlarm()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopAlarm()
        super.onDestroy()
    }

    private fun createNotificationChannels() {
        val foregroundChannel = NotificationChannel(
            CHANNEL_FOREGROUND,
            getString(R.string.foreground_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.foreground_channel_desc)
        }

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARM,
            getString(R.string.alarm_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = getString(R.string.alarm_channel_desc)
            enableVibration(true)
            setShowBadge(true)
        }

        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(foregroundChannel)
        nm.createNotificationChannel(alarmChannel)
    }

    private fun createForegroundNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_FOREGROUND)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.foreground_notif_text))
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    private fun startGeofencing(lat: Double, lng: Double, radius: Float) {
        val geofenceHelper = com.despiertame.app.geofence.GeofenceHelper(this)
        geofenceHelper.addGeofence(lat, lng, radius)
            .addOnSuccessListener {
                android.util.Log.d(TAG, "Geofence added successfully")
            }
            .addOnFailureListener { e ->
                android.util.Log.e(TAG, "Failed to add geofence", e)
            }
    }

    private fun triggerAlarm() {
        // Full-screen intent to open MainActivity showing alarm screen
        val fullScreenIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra(EXTRA_SHOW_ALARM, true)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this, 0, fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmNotification = NotificationCompat.Builder(this, CHANNEL_ALARM)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.alarm_notif_text))
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setAutoCancel(true)
            .build()

        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID_ALARM, alarmNotification)

        // Start alarm sound
        startAlarmSound()

        // Start vibration in loop
        startVibration()
    }

    private fun startAlarmSound() {
        try {
            /*
             * =====================================================================
             *  SONIDO DE ALARMA
             * =====================================================================
             * Por defecto usa el tono de alarma del sistema.
             *
             * Para usar un sonido personalizado:
             *   1. Coloca un archivo .wav, .mp3 u .ogg en res/raw/alarm_sound.wav
             *   2. Descomenta la línea de abajo y comenta la del RingtoneManager
             * =====================================================================
             */
            // Usar tono de alarma del sistema (funciona sin archivo raw)
            val alarmUri: Uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            mediaPlayer = MediaPlayer().apply {
                setDataSource(this@AlarmForegroundService, alarmUri)
                isLooping = true
                setVolume(1.0f, 1.0f)
                prepare()
                start()
            }

            // Alternativa con archivo raw personalizado:
            // mediaPlayer = MediaPlayer.create(this, R.raw.alarm_sound)
            // mediaPlayer?.isLooping = true
            // mediaPlayer?.start()
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Error playing alarm sound", e)
        }
    }

    private fun startVibration() {
        try {
            val pattern = longArrayOf(0, 500, 500)
            val vibrationEffect = VibrationEffect.createWaveform(pattern, 1)
            vibrator?.vibrate(vibrationEffect)
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Error starting vibration", e)
        }
    }

    private fun stopAlarm() {
        mediaPlayer?.apply {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer = null
        vibrator?.cancel()

        val nm = getSystemService(NotificationManager::class.java)
        nm.cancel(NOTIFICATION_ID_ALARM)
    }

    companion object {
        const val ACTION_START = "com.despiertame.app.action.START"
        const val ACTION_TRIGGER_ALARM = "com.despiertame.app.action.TRIGGER_ALARM"
        const val ACTION_STOP = "com.despiertame.app.action.STOP"
        const val EXTRA_LAT = "extra_lat"
        const val EXTRA_LNG = "extra_lng"
        const val EXTRA_RADIUS = "extra_radius"
        const val EXTRA_SHOW_ALARM = "extra_show_alarm"

        private const val CHANNEL_FOREGROUND = "foreground_service"
        private const val CHANNEL_ALARM = "alarm_triggered"
        private const val NOTIFICATION_ID_FOREGROUND = 1
        private const val NOTIFICATION_ID_ALARM = 2
        private const val TAG = "AlarmService"
    }
}
