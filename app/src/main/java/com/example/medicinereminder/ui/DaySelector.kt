package com.example.medicinereminder.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.medicinereminder.view.theme.TealPrimary
import com.example.medicinereminder.view.theme.UnselectedChip

private val fullDayNames = mapOf(
    "SUN" to "Sunday", "MON" to "Monday", "TUE" to "Tuesday", "WED" to "Wednesday",
    "THU" to "Thursday", "FRI" to "Friday", "SAT" to "Saturday"
)

/**
 * Horizontally scrollable so it never squeezes below a safe touch-target width — the
 * previous fixed Row(SpaceEvenly) layout could overflow on narrow screens or larger
 * system font sizes and wrap "SAT" into stacked single letters.
 */
@Composable
fun DaySelector(selectedDays: MutableSet<String>, onSelectionChange: (Set<String>) -> Unit) {

    val days = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")

    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        days.forEach { day ->
            val selected = selectedDays.contains(day)

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .heightIn(min = 56.dp)
                    .widthIn(min = 64.dp)
                    .background(
                        if (selected) TealPrimary else UnselectedChip,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable {
                        val newSet = selectedDays.toMutableSet()
                        if (selected) newSet.remove(day) else newSet.add(day)
                        onSelectionChange(newSet)
                    }
                    .semantics {
                        contentDescription = fullDayNames.getValue(day)
                        this.selected = selected
                    }
            ) {
                Text(
                    text = day,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(min = 40.dp)
                )
            }
        }
    }
}
