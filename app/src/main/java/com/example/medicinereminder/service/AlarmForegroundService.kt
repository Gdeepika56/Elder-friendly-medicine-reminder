package com.example.medicinereminder.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import com.example.medicinereminder.R
import com.example.medicinereminder.view.AlarmActivity

class AlarmForegroundService:Service() {

    private lateinit var wakeLock: PowerManager.WakeLock

    companion object {
        const val CHANNEL_ID = "alarm_foreground_channel"
        const val ACTION_STOP = "ACTION_STOP"

        @SuppressLint("ObsoleteSdkInt")
        fun start(context: Context, medicineId:Int, medicineName:String){
            val intent = Intent(context, AlarmForegroundService::class.java).apply{
                putExtra("MEDICINE_ID", medicineId)
                putExtra("MEDICINE_NAME", medicineName)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O){
                context.startForegroundService(intent)
            }else{
                context.startService(intent)
            }
        }

        @SuppressLint("ImplicitSamInstance")
        fun stop(context: Context){
            context.stopService(Intent(context, AlarmForegroundService::class.java))
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.FULL_WAKE_LOCK or
                    PowerManager.ACQUIRE_CAUSES_WAKEUP or
                    PowerManager.ON_AFTER_RELEASE,
            "MedicineReminder::ServiceWakeLock"
        )
        wakeLock.acquire(60_000L)
    }


    override  fun onStartCommand(intent:Intent?, flags:Int, startId:Int):Int{
        if(intent?.action == ACTION_STOP){
            stopSelf()
            return START_NOT_STICKY
        }

        val medicineId = intent?.getIntExtra("MEDICINE_ID", -1) ?: -1
        val medicineName = intent?.getStringExtra("MEDICINE_NAME") ?: ""

        startForeground(1, buildNotification(medicineId,medicineName))
        launchAlarmActivity(medicineId, medicineName)

        return START_STICKY
    }

    // Launched directly (not just via the notification's full-screen intent) because
    // some OEM skins (confirmed on this Samsung build via "isWakeUpPreventionNeededForEdgeLighting")
    // delay the notification/full-screen-intent pipeline by ~10s to choreograph their own
    // edge-lighting wake animation. A foreground service started from an alarm broadcast still
    // carries a short background-activity-launch exemption, so we use it to show the reminder
    // immediately instead of waiting on that OEM delay. The full-screen intent notification stays
    // as-is below as the fallback path for devices/situations where this direct launch is blocked.
    private fun launchAlarmActivity(medicineId: Int, medicineName: String) {
        val activityIntent = Intent(this, AlarmActivity::class.java).apply {
            putExtra("MEDICINE_ID", medicineId)
            putExtra("MEDICINE_NAME", medicineName)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        try {
            startActivity(activityIntent)
        } catch (e: SecurityException) {
            // Background activity launch was blocked; the full-screen-intent
            // notification remains as the fallback path.
        }
    }

    private fun buildNotification(medicineId: Int, medicineName: String): Notification {
//        val stopIntent = PendingIntent.getService(
//            this, 0,
//            Intent(this, AlarmForegroundService::class.java).apply {
//                action = ACTION_STOP
//            },
//            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
//        )

        val fullScreenIntent =Intent(this,AlarmActivity::class.java).apply {
            putExtra("MEDICINE_ID", medicineId)
            putExtra("MEDICINE_NAME",medicineName)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            medicineId,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("PST")
            .setContentText("Time to take $medicineName")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPendingIntent,true)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel(){
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Alarm_Service",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description ="Medicine alarm foreground service"
                setSound(null,null)
                enableVibration(false)
                lockscreenVisibility =Notification.VISIBILITY_PUBLIC

            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        if(::wakeLock.isInitialized && wakeLock.isHeld){
            wakeLock.release()
        }
        super.onDestroy()
//        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O){
//            val channel = NotificationChannel(
//                CHANNEL_ID,
//                "Alarm Service",
//                NotificationManager.IMPORTANCE_LOW
//            ).apply {
//                description = "Medicine alarm foreground service"
//                setSound(null, null)
//                enableVibration(false)
//                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
//            }
//            val manager = getSystemService(NotificationManager::class.java)
//            manager.createNotificationChannel(channel)
//        }
    }
    override fun onBind(intent: Intent?): IBinder? = null
}