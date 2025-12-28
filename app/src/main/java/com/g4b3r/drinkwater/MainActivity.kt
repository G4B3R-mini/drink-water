// MainActivity: Tela principal do app. Permite ao usuário configurar hora de início, término e intervalo dos alarmes.
// Agenda múltiplos alarmes usando AlarmManager.setExactAndAllowWhileIdle.
// Cria NotificationChannel e solicita permissão de notificação (Android 13+).
package com.g4b3r.drinkwater

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.TimePicker
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

import java.util.Calendar

class MainActivity : ComponentActivity() {
    private lateinit var timePickerStart: TimePicker
    private lateinit var timePickerEnd: TimePicker
    private lateinit var editTextInterval: EditText
    private lateinit var btnStartAlarms: Button
    private lateinit var btnStopAlarms: Button
    private lateinit var radioGroupRepeat: RadioGroup

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        timePickerStart = findViewById(R.id.timePickerStart)
        timePickerEnd = findViewById(R.id.timePickerEnd)
        editTextInterval = findViewById(R.id.editTextInterval)
        btnStartAlarms = findViewById(R.id.btnStartAlarms)
        btnStopAlarms = findViewById(R.id.btnStopAlarms)
        radioGroupRepeat = findViewById(R.id.radioGroupRepeat)

        // Define modo 24h nos TimePickers
        timePickerStart.setIs24HourView(true)
        timePickerEnd.setIs24HourView(true)

        createNotificationChannel()
        requestNotificationPermissionIfNeeded()

        btnStartAlarms.setOnClickListener {
            agendarAlarmes()
        }

        btnStopAlarms.setOnClickListener {
            cancelarAlarmes()
        }
    }

    private fun agendarAlarmes() {
        val startHour = timePickerStart.hour
        val startMinute = timePickerStart.minute
        val endHour = timePickerEnd.hour
        val endMinute = timePickerEnd.minute
        val intervalMin = editTextInterval.text.toString().toIntOrNull() ?: 0
        val isDailyRepeat = radioGroupRepeat.checkedRadioButtonId == R.id.radioDailyAlarm

        if (intervalMin <= 0) {
            Toast.makeText(this, "Intervalo inválido", Toast.LENGTH_SHORT).show()
            return
        }

        val now = Calendar.getInstance()
        val calendarStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, startHour)
            set(Calendar.MINUTE, startMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val calendarEnd = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, endHour)
            set(Calendar.MINUTE, endMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(calendarStart)) add(Calendar.DAY_OF_YEAR, 1)
        }

        // Se o horário de início já passou hoje, começa do próximo múltiplo de intervalo a partir de agora
        var triggerTime = calendarStart.timeInMillis
        if (now.timeInMillis > triggerTime) {
            val diff = now.timeInMillis - triggerTime
            val intervalMs = intervalMin * 60 * 1000
            val next = ((diff / intervalMs) + 1) * intervalMs
            triggerTime = calendarStart.timeInMillis + next
            // Se já passou do horário de término, agenda para amanhã
            if (triggerTime > calendarEnd.timeInMillis) {
                calendarStart.add(Calendar.DAY_OF_YEAR, 1)
                calendarEnd.add(Calendar.DAY_OF_YEAR, 1)
                triggerTime = calendarStart.timeInMillis
            }
        }
        val endTime = if (isDailyRepeat) calendarEnd.timeInMillis + (86400000L) else calendarEnd.timeInMillis
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        var requestCode = 1000

        while (triggerTime <= endTime) {
            val intent = Intent(this, AlarmReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                this, requestCode++, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
            )
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerTime,
                pendingIntent
            )
            triggerTime += intervalMin * 60 * 1000
        }
        Toast.makeText(this, "Alarmes agendados!", Toast.LENGTH_SHORT).show()
    }

    private fun cancelarAlarmes() {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        // Cancela todos os alarmes agendados (requestCode de 1000 a 1100 por exemplo)
        for (requestCode in 1000..1100) {
            val intent = Intent(this, AlarmReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                this, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
            )
            alarmManager.cancel(pendingIntent)
        }
        // Envia broadcast para parar o som
        sendBroadcast(Intent("com.g4b3r.drinkwater.STOP_ALARM"))
        Toast.makeText(this, "Alarmes cancelados!", Toast.LENGTH_SHORT).show()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                "alarm_channel",
                "Alarmes DrinkWater",
                android.app.NotificationManager.IMPORTANCE_HIGH
            )
            channel.description = "Notificações de alarme sonoro"
            val notificationManager = getSystemService(android.app.NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 10)
            }
        }
    }
}