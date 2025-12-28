// AlarmService: Service responsável por tocar o som do alarme em foreground.
// Garante funcionamento em segundo plano e com tela desligada.
// Para o som ao ser destruído (quando usuário clica em "Parar Alarme").
package com.g4b3r.drinkwater

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat

class AlarmService : Service() {
    private var mediaPlayer: MediaPlayer? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("AlarmService", "onStartCommand chamado")
        val alarmUri = intent?.data
        if (mediaPlayer == null && alarmUri != null) {
            Log.d("AlarmService", "Iniciando MediaPlayer para tocar som")
            mediaPlayer = MediaPlayer.create(this, alarmUri)
            mediaPlayer?.isLooping = true
            mediaPlayer?.start()
        }

        // Foreground notification obrigatória para Android O+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Log.d("AlarmService", "startForeground chamado")
            val notification: Notification = NotificationCompat.Builder(this, "alarm_channel")
                .setContentTitle("Alarme ativo")
                .setContentText("O alarme está tocando.")
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            startForeground(2001, notification)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        Log.d("AlarmService", "onDestroy chamado, parando MediaPlayer")
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
        stopForeground(true)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_STOP = "com.g4b3r.drinkwater.STOP_ALARM"
    }
}
