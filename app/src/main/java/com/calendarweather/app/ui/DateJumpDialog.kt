package com.calendarweather.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calendarweather.app.calendar.PersianDate

/**
 * گفتگوی «پرش به تاریخ»: انتخاب تاریخ دلخواه شمسی با سه منوی بازشو
 */
@Composable
fun DateJumpDialog(onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val today = PersianDate.jdnToJalali(PersianDate.todayJdn())
    var year by remember { mutableStateOf(today.y) }
    var month by remember { mutableStateOf(today.m) }
    var day by remember { mutableStateOf(today.d) }

    val years = (1300..1500).toList()
    val maxDay = PersianDate.jalaliMonthLength(year, month)
    val effDay = day.coerceIn(1, maxDay)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("پرش به تاریخ") },
        text = {
            Column {
                Text(
                    text = "تاریخ شمسی دلخواه را انتخاب کنید",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpinnerField(
                        label = "سال",
                        options = years.map { PersianDate.faNum(it) },
                        selected = years.indexOf(year).coerceAtLeast(0),
                        onSelect = { year = years[it] },
                        modifier = Modifier.weight(1.1f)
                    )
                    SpinnerField(
                        label = "ماه",
                        options = PersianDate.jalaliMonths.toList(),
                        selected = month - 1,
                        onSelect = { month = it + 1 },
                        modifier = Modifier.weight(1.4f)
                    )
                    SpinnerField(
                        label = "روز",
                        options = (1..maxDay).map { PersianDate.faNum(it) },
                        selected = effDay - 1,
                        onSelect = { day = it + 1 },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "انتخاب: " + PersianDate.weekdayName(PersianDate.jalaliToJdn(year, month, effDay)) +
                        " — " + PersianDate.faNum(effDay) + " " +
                        PersianDate.jalaliMonths[month - 1] + " " + PersianDate.faNum(year),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(PersianDate.jalaliToJdn(year, month, effDay)) }) { Text("برو") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@Composable
private fun SpinnerField(
    label: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.heightIn(min = 40.dp)
            ) {
                Text(
                    text = options.getOrElse(selected) { options.firstOrNull() ?: "" },
                    fontSize = 14.sp,
                    maxLines = 1
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.heightIn(max = 260.dp)
            ) {
                options.forEachIndexed { i, opt ->
                    DropdownMenuItem(
                        text = { Text(text = opt, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 4.dp)) },
                        onClick = {
                            onSelect(i)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
