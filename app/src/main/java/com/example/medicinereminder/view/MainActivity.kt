package com.example.medicinereminder.view

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.medicinereminder.data.AppTheme
import com.example.medicinereminder.data.UserPreferences
import com.example.medicinereminder.data.db.AppDatabase
import com.example.medicinereminder.repository.MedicineRepository
import com.example.medicinereminder.ui.AddMedicineScreen
import com.example.medicinereminder.ui.MedicineHomeScreen
import com.example.medicinereminder.ui.ScanMedicineScreen
import com.example.medicinereminder.ui.SettingsScreen
import com.example.medicinereminder.view.theme.MedicineReminderTheme
import com.example.medicinereminder.viewmodel.MedicineViewModel
import com.example.medicinereminder.viewmodel.MedicineViewModelFactory

class MainActivity : ComponentActivity() {
    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        createNotificationChannel()

        val database = AppDatabase.getInstance(applicationContext)
        val repository = MedicineRepository(database.medicineDao())
        val viewModelFactory = MedicineViewModelFactory(repository)

        enableEdgeToEdge()
        setContent {
            val viewModel: MedicineViewModel = viewModel(
                factory = viewModelFactory
            )

            val prefs = remember { UserPreferences(applicationContext) }
            val appTheme by prefs.theme.collectAsState(initial = AppTheme.SYSTEM)
            val darkTheme = when (appTheme) {
                AppTheme.LIGHT -> false
                AppTheme.DARK -> true
                AppTheme.SYSTEM -> isSystemInDarkTheme()
            }

            // This was never actually wrapping the app before - every MaterialTheme.typography/
            // colorScheme reference throughout the UI was silently falling back to Compose's
            // stock theme instead of the enlarged, high-contrast one built for this app.
            MedicineReminderTheme(darkTheme = darkTheme) {
                MedicineApp(viewModel)
            }
        }
    }

    @SuppressLint("ObsoleteSdkInt")
    @RequiresApi(Build.VERSION_CODES.O)
    private fun createNotificationChannel(){
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O){
            val channel = NotificationChannel(
                "medicine_channel",
                "PST",
                NotificationManager.IMPORTANCE_HIGH
            ).apply{
                description = "Medication reminder notifications"
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-checked on every resume (not just first launch) because these are
        // special-access grants the user can deny, back out of, or that Android
        // can silently revoke over time — a one-time check at cold start isn't enough.
        checkLockScreenPermissions()
    }

    private fun checkLockScreenPermissions() {
        if (!isIgnoringBatteryOptimizations()) {
            showBatteryOptimizationDialog { checkFullScreenIntentPermission() }
        } else {
            checkFullScreenIntentPermission()
        }
    }

    private fun isIgnoringBatteryOptimizations(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(packageName)
    }

    @SuppressLint("BatteryLife")
    private fun showBatteryOptimizationDialog(onDone: () -> Unit) {
        AlertDialog.Builder(this)
            .setTitle("Allow reminders to run")
            .setMessage(
                "To make sure your medicine reminder always rings on time, " +
                "please allow this app to run without battery restrictions on the next screen."
            )
            .setCancelable(false)
            .setPositiveButton("Continue") { _, _ ->
                startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:$packageName")
                })
            }
            .setNegativeButton("Not now", null)
            .setOnDismissListener { onDone() }
            .show()
    }

    private fun checkFullScreenIntentPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val notificationManager = getSystemService(NotificationManager::class.java)
            if (!notificationManager.canUseFullScreenIntent()) {
                showFullScreenIntentDialog { suggestOemAutostartSettings() }
                return
            }
        }
        suggestOemAutostartSettings()
    }

    private fun showFullScreenIntentDialog(onDone: () -> Unit) {
        AlertDialog.Builder(this)
            .setTitle("Allow full-screen reminders")
            .setMessage(
                "So your reminder screen can appear even when your phone is locked, " +
                "please turn on \"Full screen notifications\" for PST on the next screen."
            )
            .setCancelable(false)
            .setPositiveButton("Continue") { _, _ ->
                startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                    data = Uri.parse("package:$packageName")
                })
            }
            .setNegativeButton("Not now", null)
            .setOnDismissListener { onDone() }
            .show()
    }

    // Some manufacturers (common on devices used by our elderly target users in India)
    // kill background alarms unless the user separately whitelists the app in an
    // OEM-specific "Autostart"/"Startup manager" screen. No standard Android API can
    // grant or query this, so we can only point the user at it, and only once per
    // install since (unlike the two checks above) we cannot verify whether it's set.
    private fun suggestOemAutostartSettings() {
        val prefs = getSharedPreferences("reminder_permissions", Context.MODE_PRIVATE)
        if (prefs.getBoolean("autostart_hint_shown", false)) return

        val restrictiveOems = setOf("xiaomi", "oppo", "vivo", "realme", "honor", "huawei")
        if (Build.MANUFACTURER.lowercase() !in restrictiveOems) return

        AlertDialog.Builder(this)
            .setTitle("One more step for your phone")
            .setMessage(
                "Some phone brands stop reminder apps from running in the background " +
                "unless you allow \"Autostart\". Please turn on Autostart for PST " +
                "on the next screen, so reminders are never missed."
            )
            .setPositiveButton("Open settings") { _, _ -> openOemAutostartSettings() }
            .setNegativeButton("Not now", null)
            .setOnDismissListener {
                prefs.edit().putBoolean("autostart_hint_shown", true).apply()
            }
            .show()
    }

    private fun openOemAutostartSettings() {
        val intent = Intent().apply {
            when (Build.MANUFACTURER.lowercase()) {
                "xiaomi" -> setClassName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
                "oppo" -> setClassName(
                    "com.coloros.safecenter",
                    "com.coloros.safecenter.permission.startup.StartupAppListActivity"
                )
                "vivo" -> setClassName(
                    "com.vivo.permissionmanager",
                    "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"
                )
                "honor" -> setClassName(
                    "com.hihonor.systemmanager",
                    "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
                )
                else -> {
                    action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                    data = Uri.parse("package:$packageName")
                }
            }
        }
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
            })
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun MedicineApp(viewModel: MedicineViewModel){
    val navController = rememberNavController()
    val context = LocalContext.current

    LaunchedEffect (Unit){
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU){
            if(ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            )!= PackageManager.PERMISSION_GRANTED){
                ActivityCompat.requestPermissions(
                    context as Activity,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = "home"
    ){
        composable("home"){
            MedicineHomeScreen(
                viewModel = viewModel,
                onAddClick = { navController.navigate("add")},
                onEditClick = {medicineId->
                    navController.navigate("edit/$medicineId")
                },
                onSettingsClick = { navController.navigate("settings") }
            )
        }

        composable("settings") {
            SettingsScreen(onBack = { navController.popBackStack() })
        }

        // Scan only ever opens from the Add/Edit form (it fills that form's fields) - it
        // hands its result back via the caller's own SavedStateHandle rather than being a
        // destination in its own right.
        composable("scan") {
            ScanMedicineScreen(
                onBack = { navController.popBackStack() },
                onScanned = { name, dosage ->
                    navController.previousBackStackEntry?.savedStateHandle?.set("scanned_name", name)
                    navController.previousBackStackEntry?.savedStateHandle?.set("scanned_dosage", dosage)
                    navController.popBackStack()
                }
            )
        }

        composable("add") { backStack ->
            AddMedicineScreen(
                viewModel = viewModel,
                onSave = {
                    navController.popBackStack()
                },
                onBack = {
                    navController.popBackStack()
                },
                onScanClick = { navController.navigate("scan") },
                scanResultHandle = backStack.savedStateHandle
            )
        }

        composable("Edit/{medicineId}") {backStack->
            val id = backStack.arguments?.getString("medicineId")?.toLong()

            AddMedicineScreen(
                viewModel = viewModel,
                medicineId = id,
                onSave = { navController.popBackStack()},
                onBack = { navController.popBackStack()},
                onScanClick = { navController.navigate("scan") },
                scanResultHandle = backStack.savedStateHandle
            )
        }
    }
}

