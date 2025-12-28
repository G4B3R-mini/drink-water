// AlarmReceiver: BroadcastReceiver que recebe o alarme do AlarmManager.
// Inicia o AlarmService para tocar o som e exibe notificação de alta prioridade com botão "Parar Alarme".
// Se receber a ação STOP_ALARM, para o serviço e remove a notificação.
package com.g4b3r.drinkwater

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Log.d("AlarmReceiver", "onReceive: action=${intent.action}")
        if (intent.action == "com.g4b3r.drinkwater.STOP_ALARM") {
            Log.d("AlarmReceiver", "Recebido STOP_ALARM, parando serviço e removendo notificação")
            // Para o serviço de alarme e remove notificação
            context.stopService(Intent(context, AlarmService::class.java))
            val nm = NotificationManagerCompat.from(context)
            nm.cancel(1001)
            return
        }

        // Inicia o serviço para tocar o som
        Log.d("AlarmReceiver", "Iniciando AlarmService para tocar som")
        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val serviceIntent = Intent(context, AlarmService::class.java).apply {
            data = alarmUri
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Log.d("AlarmReceiver", "startForegroundService chamado")
            context.startForegroundService(serviceIntent)
        } else {
            Log.d("AlarmReceiver", "startService chamado")
            context.startService(serviceIntent)
        }

        // Cria notificação de alta prioridade com ação para parar o alarme
        Log.d("AlarmReceiver", "Criando notificação de alarme")
        val stopIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.g4b3r.drinkwater.STOP_ALARM"
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            context, 1, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        )

        val notification = NotificationCompat.Builder(context, "alarm_channel")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Alarme!")
            .setContentText("Clique para parar o alarme.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .addAction(android.R.drawable.ic_media_pause, "Parar Alarme", stopPendingIntent)
            .setOngoing(true)
            .build()

        // Checa permissão antes de notificar (Android 13+)
        val canNotify = if (Build.VERSION.SDK_INT >= 33) {
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
        } else true

        if (canNotify) {
            Log.d("AlarmReceiver", "Exibindo notificação de alarme")
            with(NotificationManagerCompat.from(context)) {
                notify(1001, notification)
            }
        }
            Log.w("AlarmReceiver", "Permissão de notificação não concedida!")
        }
    }

