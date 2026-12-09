package com.example.medicinereminder.viewmodel

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.medicinereminder.ApiState.States
import com.example.medicinereminder.domain.model.Medicine
import com.example.medicinereminder.repository.MedicineRepository
import com.example.medicinereminder.util.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class MedicineViewModel(private val repository: MedicineRepository): ViewModel() {

    private val _uiState = MutableStateFlow<States>(States.Loading)
    val uiState: StateFlow<States> = _uiState

    init {
        loadMedicines()
    }

    private fun loadMedicines(){
        viewModelScope.launch {
            repository.getMedicine()
                .catch {
                    _uiState.value=
                        States.Error("Unable to load medicines")
                }
                .collect { medicines->
                    _uiState.value =
                        if(medicines.isEmpty())
                            States.Empty
                        else
                            States.Success(medicines)
                }
        }
    }

    fun addMedicines(context: Context, medicine:Medicine){
       viewModelScope.launch {
           // Must schedule with the DB-generated id, not the placeholder 0 the new
           // medicine arrives with - two medicines added back-to-back would otherwise
           // both alarm-schedule under request code 0 and silently cancel each other.
           val newId = repository.addMedicine(medicine)
           val savedMedicine = medicine.copy(medicineId = newId.toInt())
           ReminderScheduler.ensureExactAlarmPermission(context)
           ReminderScheduler.schedule(context, savedMedicine)
       }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    fun onMedicineTaken(context:Context, medicine: Medicine){
        viewModelScope.launch {
            val today = java.time.LocalDate.now().toString()

            val takenList = if(medicine.takenDates.isBlank())
                mutableListOf()
            else
                medicine.takenDates.split(",").toMutableList()

            if(!takenList.contains(today)){
                takenList.add(today)
            }

            val updatedMedicine = medicine.copy(
                takenDates = takenList.joinToString(",")
            )

            repository.updateMedicine(updatedMedicine)

        }
    }

    fun updateMedicine(context: Context, medicine: Medicine){
        viewModelScope.launch{
            repository.updateMedicine(medicine)
            ReminderScheduler.schedule(context,medicine)
        }
    }

    fun snoozeMedicine(context: Context, medicine: Medicine,snoozeMinutes:Int = 5){
        viewModelScope.launch {
            val snoozeMs =snoozeMinutes * 60 * 1000L

//            val updated = medicine.copy(
//                medicineTime = System.currentTimeMillis() + snoozeMs
//            )
//
//            repository.updateMedicine(updated)

            ReminderScheduler.snooze(context,medicine,snoozeMs)
        }
    }

    fun cancelReminder(context: Context,medicine: Medicine){
        ReminderScheduler.cancel(context,medicine.medicineId)
    }

    fun getMedicineById(id: Long): Medicine? {
        val state = _uiState.value
        return if (state is States.Success) {
            state.medicines.find { it.medicineId.toLong() == id }
        } else null
    }


    fun deleteMedicine(context: Context, medicine: Medicine, day:String){
        viewModelScope.launch {
            // isNotBlank() matters here: "".split(",") returns [""], a one-element list,
            // not an empty one - without filtering that out, a medicine that already had
            // blank days could never take the fully-delete branch below.
            val remainingDays = medicine.medicineDays
                .split(",")
                .filter { it.isNotBlank() && it != day }

            if(remainingDays.isEmpty()){
                repository.deleteMedicine(medicine)
                ReminderScheduler.cancel(context,medicine.medicineId)
            }
            else{
                val updated = medicine.copy(
                    medicineDays = remainingDays.joinToString(",")
                )

                repository.updateMedicine(updated)
            }
        }
    }
}

class MedicineViewModelFactory(private val repository: MedicineRepository): ViewModelProvider.Factory{
    override fun <T : ViewModel> create(modelClass:Class<T>): T{
        if(modelClass.isAssignableFrom(MedicineViewModel::class.java)){
            @Suppress("UNCHECKED_CAST")
            return MedicineViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

