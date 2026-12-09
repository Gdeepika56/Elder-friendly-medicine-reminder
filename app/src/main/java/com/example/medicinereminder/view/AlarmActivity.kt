package com.example.medicinereminder.view

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.os.PowerManager
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.example.medicinereminder.data.AppTheme
import com.example.medicinereminder.data.UserPreferences
import com.example.medicinereminder.data.db.AppDatabase
import com.example.medicinereminder.receiver.AlarmReceiver
import com.example.medicinereminder.repository.MedicineRepository
import com.example.medicinereminder.service.AlarmForegroundService
import com.example.medicinereminder.ui.AlarmScreen
import com.example.medicinereminder.util.ReminderPhrases
import com.example.medicinereminder.util.TextToSpeechHelper
import com.example.medicinereminder.view.theme.MedicineReminderTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch


class AlarmActivity : AppCompatActivity() {
    private lateinit var tts: TextToSpeechHelper
    private val handler = android.os.Handler(Looper.getMainLooper())
    private lateinit var repository: MedicineRepository
    private lateinit var wakeLock: PowerManager.WakeLock
    // State-backed (not a plain var) so a medicine switch in onNewIntent() actually
    // recomposes AlarmScreen instead of silently updating a field nothing reads again.
    private var medicineName by mutableStateOf("")
    private var languageCode = "en"

    private val reminderRunnable = object: Runnable {
        override fun run(){
            speakReminder()
            handler.postDelayed(this,10000)
        }
    }

    @RequiresApi(Build.VERSION_CODES.O_MR1)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        turnScreenOn()

        val dao = AppDatabase.getInstance(this).medicineDao()
        repository = MedicineRepository(dao)
        medicineName = intent.getStringExtra("MEDICINE_NAME") ?: ""
        tts = TextToSpeechHelper(this)

         setContent {
             val prefs = remember { UserPreferences(this@AlarmActivity) }
             val appTheme by prefs.theme.collectAsState(initial = AppTheme.SYSTEM)
             val darkTheme = when (appTheme) {
                 AppTheme.LIGHT -> false
                 AppTheme.DARK -> true
                 AppTheme.SYSTEM -> isSystemInDarkTheme()
             }

             // Same bug MainActivity had: never wrapping content in MedicineReminderTheme
             // meant the full-screen alarm - the single most important screen to read
             // quickly - was rendering with Compose's stock type scale, not the enlarged one.
             MedicineReminderTheme(darkTheme = darkTheme) {
             AlarmScreen(
                 medicineName = medicineName,
                 onTaken = {
                     stopReminder()
                     AlarmForegroundService.stop(this@AlarmActivity)
                     lifecycleScope.launch {
                         val medicineId = intent.getIntExtra("MEDICINE_ID", -1)
                         val medicine = repository.getMedicineById(medicineId)

                         medicine?.let{
                             val today = java.time.LocalDate.now().toString()

                             val takenList =
                                 if(it.takenDates.isBlank())
                                     mutableListOf()
                                 else
                                     it.takenDates.split(",")
                                         .filter { date->date.isNotBlank() }
                                         .toMutableList()

                             if(!takenList.contains(today)){
                                 takenList.add(today)
                             }

                             repository.updateMedicine(
                                 it.copy(takenDates = takenList.joinToString(","))
                             )
//                             val updatedMedicine =it.copy(
//                                 takenDates = takenList.joinToString(",")
//                             )

                         }
                         delay(300)

                         val mainIntent = Intent(this@AlarmActivity, MainActivity::class.java)
                         mainIntent.addFlags(
                             Intent.FLAG_ACTIVITY_NEW_TASK or
                             Intent.FLAG_ACTIVITY_CLEAR_TASK
                         )

                         startActivity(mainIntent)
                         finish()
                     }
                 },
                 onSnooze ={
                     stopReminder()
                     AlarmForegroundService.stop(this@AlarmActivity)
                     snooze()
                 }
             )
             }
         }

        lifecycleScope.launch {
            languageCode = UserPreferences(this@AlarmActivity).languageCode.first()
            startVoiceReminder()
        }
    }

    // AlarmActivity is singleTop: if a second alarm (this medicine re-firing, or a
    // different medicine due at nearly the same time) arrives while this screen is
    // already showing, Android delivers it here instead of a new onCreate. Without this
    // override, getIntent() keeps returning the *first* alarm's extras forever - including
    // inside the Taken/Snooze handlers below, which read intent.getIntExtra("MEDICINE_ID", ...)
    // - so "Taken" could silently mark a different medicine than the one on screen.
    // setIntent() here keeps every later read of `intent` in sync with the latest alarm.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        medicineName = intent.getStringExtra("MEDICINE_NAME") ?: ""
        handler.removeCallbacks(reminderRunnable)
        startVoiceReminder()
    }

    private fun turnScreenOn(){
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager

        wakeLock = powerManager.newWakeLock(
            PowerManager.FULL_WAKE_LOCK or
            PowerManager.ACQUIRE_CAUSES_WAKEUP or
            PowerManager.ON_AFTER_RELEASE,
            "MedicineReminder::AlarmActivityWakeLock"
        )
        wakeLock.acquire(60_000L)


        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            keyguardManager.requestDismissKeyguard(this,null)
        }else{
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD

            )
        }
    }

    private fun startVoiceReminder(){
      speakReminder()
      handler.postDelayed(reminderRunnable,10000)
    }

    private fun speakReminder(){
        lifecycleScope.launch {
            val result = tts.speak(
                ReminderPhrases.reminderText(languageCode, medicineName),
                ReminderPhrases.localeFor(languageCode)
            )
            // No voice installed for the selected language on this device - better to be
            // heard in English than to say nothing at all.
            if (result == TextToSpeechHelper.SpeakResult.LANGUAGE_UNAVAILABLE && languageCode != "en") {
                tts.speak(ReminderPhrases.reminderText("en", medicineName))
            }
        }
    }

    private fun stopReminder(){
        handler.removeCallbacks(reminderRunnable)
        tts.shutdown()
    }

    @SuppressLint("ScheduleExactAlarm")
    private fun snooze() {
       val medicineId = intent.getIntExtra("MEDICINE_ID", -1)
       val medicineName = intent.getStringExtra("MEDICINE_NAME") ?:""

       val snoozeIntent = Intent(this,AlarmReceiver::class.java).apply{
           putExtra("MEDICINE_ID", medicineId)
           putExtra("MEDICINE_NAME", medicineName)
       }

       val pendingIntent = PendingIntent.getBroadcast(
           this,
           medicineId,
           snoozeIntent,
           PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
       )

       val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager

       alarmManager.setExactAndAllowWhileIdle(
           AlarmManager.RTC_WAKEUP,
           System.currentTimeMillis() + (5 * 60 * 1000),
           pendingIntent
       )

       finish()
    }

    override fun onDestroy(){
        tts.shutdown()
        handler.removeCallbacks(reminderRunnable)
        if(::wakeLock.isInitialized && wakeLock.isHeld){
            wakeLock.release()
        }
        super.onDestroy()
    }
}