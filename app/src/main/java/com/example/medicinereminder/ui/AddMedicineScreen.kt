package com.example.medicinereminder.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import com.example.medicinereminder.domain.model.Medicine
import com.example.medicinereminder.util.TimeUtils
import com.example.medicinereminder.view.theme.TealPrimary
import com.example.medicinereminder.viewmodel.MedicineViewModel
import java.util.Calendar

@Composable
fun AddMedicineScreen(
    viewModel:MedicineViewModel,
    medicineId: Long? = null,
    onSave:() -> Unit,
    onBack:() -> Unit,
    onScanClick: () -> Unit,
    scanResultHandle: SavedStateHandle
) {

    val context = LocalContext.current

    val existingMedicine = medicineId?.let {
        viewModel.getMedicineById(it)
    }

    var name by remember { mutableStateOf(existingMedicine?.medicineName?: "") }
    var dosage by remember { mutableStateOf(existingMedicine?.medicineDosage?:"") }

    val scannedName by scanResultHandle.getLiveData<String>("scanned_name").observeAsState()
    val scannedDosage by scanResultHandle.getLiveData<String>("scanned_dosage").observeAsState()

    LaunchedEffect(scannedName, scannedDosage) {
        scannedName?.let {
            name = it
            scanResultHandle.remove<String>("scanned_name")
        }
        scannedDosage?.let {
            dosage = it
            scanResultHandle.remove<String>("scanned_dosage")
        }
    }
    var selectedTime by remember { mutableStateOf(existingMedicine?.medicineTime?:0L) }
    // Was always starting empty even when editing a medicine that already had days
    // selected - saving without re-tapping every chip silently wiped medicineDays to "",
    // which then matched no day filter on the home screen and made the medicine disappear.
    var selectedDays by remember {
        mutableStateOf(
            existingMedicine?.medicineDays
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet()
        )
    }
    val calendar = remember { Calendar.getInstance()}

    val canSave = name.isNotBlank() && dosage.isNotBlank() && selectedTime != 0L

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = TealPrimary,
        cursorColor = TealPrimary
    )

    Column (
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)

    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(TealPrimary)
                .padding(vertical = 16.dp, horizontal = 8.dp)
        ) {

                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
                {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.padding(4.dp)
                    )
                }

                Text(
                    text = if (existingMedicine == null) "Add Medicine" else "Edit Medicine",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onScanClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TealPrimary)
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = TealPrimary)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Scan Medicine Label", style = MaterialTheme.typography.labelLarge, color = TealPrimary)
            }

            Text(
                "Or enter the details yourself:",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 10.dp)
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Medicine Name", style = MaterialTheme.typography.bodyMedium) },
                textStyle = MaterialTheme.typography.bodyLarge,
                colors = fieldColors,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = dosage,
                onValueChange = { dosage = it },
                label = { Text("Dosage (e.g. 600mg)", style = MaterialTheme.typography.bodyMedium) },
                textStyle = MaterialTheme.typography.bodyLarge,
                colors = fieldColors,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    TimePickerDialog(
                        context,
                        { _, hour, minute ->
                            calendar.set(Calendar.HOUR_OF_DAY, hour)
                            calendar.set(Calendar.MINUTE, minute)
                            calendar.set(Calendar.SECOND, 0)
                            if (calendar.timeInMillis <= System.currentTimeMillis()) {
                                calendar.add(Calendar.DAY_OF_YEAR, 1)
                            }
                            selectedTime = calendar.timeInMillis
                        },
                        calendar.get(Calendar.HOUR_OF_DAY),
                        calendar.get(Calendar.MINUTE),
                        false

                    ).show()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealPrimary,
                    contentColor = Color.White
                )
            ) {
                Text(
                    if (selectedTime == 0L) "Select Time"
                    else "Change Time (${TimeUtils.formatTime(selectedTime)})",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                "Select Days",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            DaySelector(
                selectedDays = selectedDays.toMutableSet(),
                onSelectionChange = {
                    selectedDays = it
                })

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = {
                    val medicine = Medicine(
                        medicineId = existingMedicine?.medicineId ?: 0,
                        medicineName = name,
                        medicineDosage = dosage,
                        medicineTime = selectedTime,
                        medicineDays = selectedDays.joinToString(",")
                    )

                    if (existingMedicine == null) {
                        viewModel.addMedicines(context, medicine)
                    } else {
                        viewModel.updateMedicine(context, medicine)
                    }

                    onSave()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealPrimary,
                    contentColor = Color.White
                )
            ) {
                Text(
                    if (existingMedicine == null) "Save Medicine" else "Update Medicine",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            if (!canSave) {
                Text(
                    text = "Enter the medicine name, dosage, and select a time to save.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }
    }
}
