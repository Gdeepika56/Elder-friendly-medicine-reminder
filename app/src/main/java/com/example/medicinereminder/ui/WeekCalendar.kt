package com.example.medicinereminder.ui

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.medicinereminder.view.theme.TealPrimary
import java.time.format.TextStyle
import java.util.Locale

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun WeekCalendar(selectedDate: java.time.LocalDate, onDaysSelected: (java.time.LocalDate) -> Unit) {

    val today = java.time.LocalDate.now()
    val weekDays = (0..6).map { today.plusDays(it.toLong()) }

    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        weekDays.forEach { date ->
            val selected = date == selectedDate
            val fullLabel = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .heightIn(min = 64.dp)
                    .widthIn(min = 56.dp)
                    .clickable { onDaysSelected(date) }
                    .semantics {
                        contentDescription = "$fullLabel, ${date.monthValue}/${date.dayOfMonth}"
                        this.selected = selected
                    }
                    .padding(vertical = 6.dp)
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .background(
                            color = if (selected) TealPrimary else Color.Transparent,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .widthIn(min = 44.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )

                Text(
                    text = date.dayOfWeek.name.take(3),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
