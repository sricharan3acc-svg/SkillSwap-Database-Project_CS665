package edu.wsu.skillswap.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import edu.wsu.skillswap.data.WEEK_ORDER

@Composable
fun FieldLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
}

@Composable
fun ProblemText(message: String?) {
    if (message != null) {
        Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun ChoiceRow(options: List<String>, picked: String?, onPick: (String) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            FilterChip(selected = option == picked, onClick = { onPick(option) }, label = { Text(option) })
        }
    }
}

@Composable
fun DayPicker(chosenDays: Set<String>, onToggle: (String) -> Unit) {
    Column {
        WEEK_ORDER.chunked(4).forEach { rowOfDays ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowOfDays.forEach { day ->
                    FilterChip(selected = day in chosenDays, onClick = { onToggle(day) }, label = { Text(day) })
                }
            }
        }
    }
}
