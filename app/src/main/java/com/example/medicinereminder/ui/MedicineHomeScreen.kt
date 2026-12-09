package com.example.medicinereminder.ui

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.medicinereminder.ApiState.States
import com.example.medicinereminder.view.theme.TealPrimary
import com.example.medicinereminder.viewmodel.MedicineViewModel


@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun MedicineHomeScreen(
    viewModel: MedicineViewModel,
    onAddClick:() -> Unit,
    onEditClick:(Long)-> Unit,
    onSettingsClick: () -> Unit
) {

    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var selectedDay by remember { mutableStateOf(java.time.LocalDate.now()) }


    Scaffold (floatingActionButton = {
        ExtendedFloatingActionButton(
            onClick = onAddClick,
            containerColor = TealPrimary,
            contentColor = Color.White,
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("Add Medicine", style = MaterialTheme.typography.labelLarge) }
        )
    }
    ){ padding ->

        Column (modifier = Modifier
            .fillMaxSize()
            .padding(padding)
        ) {
            MedicineHeader(onSettingsClick = onSettingsClick)

            when (uiState) {
                is States.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {

                        CircularProgressIndicator(color = TealPrimary)
                    }
                }

                is States.Empty -> {
                    EmptyMedicineState()
                }

                is States.Success -> {
                    val medicines = (uiState as States.Success).medicines
                    val selectedDayString = selectedDay.dayOfWeek.name.take(3)
                    val filterMedicines = medicines.filter {
                        val days = it.medicineDays.split(",")
                        days.contains(selectedDayString) || it.medicineDays == "DAILY"
                    }

                    //WeekSelector
                    WeekCalendar(
                        selectedDate = selectedDay,
                        onDaysSelected = { date ->
                            selectedDay = date
                        }
                    )

                    if (filterMedicines.isEmpty()) {
                        EmptyMedicineState(forSelectedDay = true)
                    } else {
                        //MedicineList
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 88.dp)
                        ) {
                            items(filterMedicines) { medicines ->
                                MedicineItem(
                                    medicine = medicines,
                                    selectedDate = selectedDay,
                                    onTakenClick = {
                                        viewModel.onMedicineTaken(context, medicines)
                                    },
                                    onDeleteClick = {
                                        viewModel.deleteMedicine(context, medicines, selectedDayString)
                                    },
                                    onEditClick = {
                                        onEditClick(it.medicineId.toLong())
                                    },
                                    onSnoozeClick = {
                                        viewModel.snoozeMedicine(context, medicines)
                                    },
                                    onCancelClick = {
                                        viewModel.cancelReminder(context, medicines)
                                    }
                                )
                            }
                        }
                    }

                }

                is States.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Something went wrong. Please try again.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

}

@Composable
fun MedicineHeader(onSettingsClick: () -> Unit) {

    Box(modifier = Modifier
        .fillMaxWidth()
        .background(TealPrimary)
        .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center
    ){
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "PST",
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Pill. Spill. Take.",
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 8.dp)
                .size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Settings",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }


}

@Composable
private fun EmptyMedicineState(forSelectedDay: Boolean = false) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.MedicalServices,
                contentDescription = null,
                tint = TealPrimary,
                modifier = Modifier
                    .size(64.dp)
                    .padding(bottom = 16.dp)
            )
            Text(
                text = if (forSelectedDay)
                    "No medicines for this day"
                else
                    "No medicines added yet",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (!forSelectedDay) {
                Text(
                    text = "Tap \"Add Medicine\" below to create your first reminder",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}
