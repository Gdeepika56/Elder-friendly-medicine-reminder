package com.example.medicinereminder.receiver

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.RequiresApi
import com.example.medicinereminder.service.AlarmForegroundService


class AlarmReceiver: BroadcastReceiver() {
    @RequiresApi(Build.VERSION_CODES.O)
    @SuppressLint("Wakelock")
    override fun onReceive(context: Context, intent: Intent) {

        val medicineId = intent.getIntExtra("MEDICINE_ID",-1)
        val medicineName = intent.getStringExtra("MEDICINE_NAME") ?: ""

        AlarmForegroundService.start(context, medicineId, medicineName)

    }

}