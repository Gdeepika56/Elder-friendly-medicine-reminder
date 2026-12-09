package com.example.medicinereminder.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.medicinereminder.data.db.AppDatabase
import com.example.medicinereminder.repository.MedicineRepository
import com.example.medicinereminder.util.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver: BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if(intent?.action == Intent.ACTION_BOOT_COMPLETED ||
            intent?.action == "android.intent.action.QUICKBOOT_POWERRON"){

            val dao = AppDatabase.getInstance(context).medicineDao()
            val repository = MedicineRepository(dao)

            CoroutineScope(Dispatchers.IO).launch {
                val medicines = repository.getMedicine().first()
                medicines.forEach { medicine->
                    ReminderScheduler.schedule(context,medicine)
                }
            }
        }
    }
}