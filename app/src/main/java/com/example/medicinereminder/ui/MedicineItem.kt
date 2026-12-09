package com.example.medicinereminder.ui

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.medicinereminder.domain.model.Medicine
import com.example.medicinereminder.util.AccessibilityUtils.accessibleDescription
import com.example.medicinereminder.util.TimeUtils
import com.example.medicinereminder.view.theme.DangerRed
import com.example.medicinereminder.view.theme.TealPrimary


@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun MedicineItem(medicine: Medicine,
                 selectedDate: java.time.LocalDate,
                 onTakenClick:() -> Unit,
                 onDeleteClick:() ->Unit,
                 onEditClick:(Medicine) -> Unit,
                 onSnoozeClick: () -> Unit,
                 onCancelClick: () -> Unit
) {
    // Must compare against the day tab being viewed, not always real "today" - the week
    // strip lets you preview upcoming days, and this same row renders on every day it's
    // scheduled for. Comparing against LocalDate.now() unconditionally made marking today's
    // dose taken show as taken on every future day tab too, since it's the same takenDates
    // string being checked regardless of which tab is open.
    val isToday = selectedDate == java.time.LocalDate.now()
    val takenOnSelectedDate =
        medicine.takenDates
            .takeIf{ it.isNotBlank() }
            ?.split(",")
            ?.any{ it == selectedDate.toString() }
            ?: false

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clickable{ onEditClick(medicine)},
        elevation = CardDefaults.cardElevation(4.dp)
    ){
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ){
            Column (modifier = Modifier.weight(1f)){
                Text(
                    text = medicine.medicineName,
                    style = MaterialTheme.typography.titleLarge,
                    textDecoration =
                        if(takenOnSelectedDate)
                            TextDecoration.LineThrough
                        else
                            TextDecoration.None,
                    color =
                        if(takenOnSelectedDate)
                            MaterialTheme.colorScheme.outline
                        else
                            MaterialTheme.colorScheme.onBackground
                )

                Text(
                    text = "Dosage: ${medicine.medicineDosage}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Text(
                    text = "Time: ${TimeUtils.formatTime(medicine.medicineTime)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (takenOnSelectedDate) {
                    Text(
                        text = if (isToday) "✓ Taken today" else "✓ Taken",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = TealPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            Checkbox(
                checked = takenOnSelectedDate,
                // Only today's tab can be marked taken - a future day tab is just a
                // schedule preview, and there's no real dose to mark taken yet.
                enabled = isToday && !takenOnSelectedDate,
                onCheckedChange ={ checked->
                    if(checked && isToday && !takenOnSelectedDate ){
                        onTakenClick()
                    }
                },
                colors = CheckboxDefaults.colors(checkedColor = TealPrimary),
                modifier = Modifier
                    .size(40.dp)
                    .accessibleDescription(
                        if(takenOnSelectedDate)
                           "Medicine taken"
                        else if (isToday)
                           "Mark ${medicine.medicineName} as taken"
                        else
                           "${medicine.medicineName}, scheduled, not yet due"
                    )
            )

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete ${medicine.medicineName}",
                    tint = DangerRed,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }

}
