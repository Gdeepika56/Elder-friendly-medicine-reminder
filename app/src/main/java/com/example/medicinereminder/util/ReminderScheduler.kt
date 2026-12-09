package com.example.medicinereminder.util

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.medicinereminder.domain.model.Medicine
import com.example.medicinereminder.receiver.AlarmReceiver


object ReminderScheduler {

    private fun pendingIntent(context: Context, medicine: Medicine): PendingIntent{
        val intent = Intent(context, AlarmReceiver::class.java).apply{
            putExtra("MEDICINE_ID",medicine.medicineId)
            putExtra("MEDICINE_NAME",medicine.medicineName)
        }

        return PendingIntent.getBroadcast(
            context,
            medicine.medicineId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    @SuppressLint("ScheduleExactAlarm")
    fun schedule(context: Context, medicine: Medicine){
//        val delay = medicine.medicineTime
//        if(delay <= System.currentTimeMillis())return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        var triggerTime = medicine.medicineTime

        if(triggerTime <=System.currentTimeMillis()){
            triggerTime = System.currentTimeMillis() + 5000
        }

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerTime,
            pendingIntent(context,medicine)
        )
    }

    @SuppressLint("ScheduleExactAlarm")
    fun snooze(context:Context, medicine:Medicine, snoozeMs:Long){
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val triggerTime = System.currentTimeMillis() + snoozeMs

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerTime,
            pendingIntent(context,medicine)
        )
//        val newMedicine = medicine.copy(
//            medicineTime = System.currentTimeMillis() +snoozeMs
//        )
//
//        schedule(context, newMedicine)
    }

    fun cancel(context: Context,medicineId: Int){
        val intent = Intent(context, AlarmReceiver::class.java)

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            medicineId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        alarmManager.cancel(pendingIntent)
    }

    fun ensureExactAlarmPermission(context: Context){
        if(android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S){

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

            if(!alarmManager.canScheduleExactAlarms()){
                val intent = Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                context.startActivity(intent)
            }


        }
    }



}