package com.moodtrack.app.ui.components.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodtrack.app.R
import com.moodtrack.app.data.CustomMoodItem
import com.moodtrack.app.data.CustomTagItem
import com.moodtrack.app.data.MoodEntry
import com.moodtrack.app.ui.components.resolveTagIcon
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val EDIT_ENTRY_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val EDIT_ENTRY_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EditMoodEntryDialog(
    entry: MoodEntry,
    moods: List<CustomMoodItem>,
    places: List<CustomTagItem>,
    peopleOptions: List<CustomTagItem>,
    activities: List<CustomTagItem>,
    onSave: (MoodEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val zone = remember { ZoneId.systemDefault() }
    val initialZdt = remember(entry.id, entry.date, zone) {
        runCatching { Instant.parse(entry.date).atZone(zone) }
            .getOrElse { Instant.ofEpochMilli(entry.id).atZone(zone) }
    }

    val sortedMoods = remember(moods) { moods.sortedByDescending { it.score } }
    var selectedScore by rememberSaveable(entry.id) { mutableIntStateOf(entry.score) }
    var selectedPlace by rememberSaveable(entry.id) { mutableStateOf(entry.place) }
    var selectedPeople by rememberSaveable(entry.id) { mutableStateOf(entry.people) }
    var selectedActivity by rememberSaveable(entry.id) { mutableStateOf(entry.activity) }
    var note by rememberSaveable(entry.id) { mutableStateOf(entry.note) }

    val localDateSaver = remember {
        Saver<LocalDate, String>(save = { it.toString() }, restore = { LocalDate.parse(it) })
    }
    val localTimeSaver = remember {
        Saver<LocalTime, String>(save = { it.toString() }, restore = { LocalTime.parse(it) })
    }
    var selectedDate by rememberSaveable(entry.id, stateSaver = localDateSaver) {
        mutableStateOf(initialZdt.toLocalDate())
    }
    var selectedTime by rememberSaveable(entry.id, stateSaver = localTimeSaver) {
        mutableStateOf(initialZdt.toLocalTime().withSecond(0).withNano(0))
    }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var pendingUpdatedEntry by remember { mutableStateOf<MoodEntry?>(null) }

    val selectedMoodObj = remember(sortedMoods, selectedScore) {
        sortedMoods.find { it.score == selectedScore } ?: sortedMoods.firstOrNull()
    }
    val moodRows = remember(sortedMoods) { sortedMoods.chunked(5) }
    val dateFormatter = EDIT_ENTRY_DATE_FORMATTER
    val timeFormatter = EDIT_ENTRY_TIME_FORMATTER
    val maxDialogHeight = (LocalConfiguration.current.screenHeightDp * 0.60f).dp.coerceIn(220.dp, 480.dp)

    val placeChoices = remember(places, entry.place) {
        if (entry.place.isNotBlank() && places.none { it.label == entry.place }) {
            places + CustomTagItem(id = "legacy_place_${entry.id}", label = entry.place, icon = "fa-star")
        } else places
    }
    val peopleChoices = remember(peopleOptions, entry.people) {
        if (entry.people.isNotBlank() && peopleOptions.none { it.label == entry.people }) {
            peopleOptions + CustomTagItem(id = "legacy_people_${entry.id}", label = entry.people, icon = "fa-star")
        } else peopleOptions
    }
    val activityChoices = remember(activities, entry.activity) {
        if (entry.activity.isNotBlank() && activities.none { it.label == entry.activity }) {
            activities + CustomTagItem(id = "legacy_act_${entry.id}", label = entry.activity, icon = "fa-star")
        } else activities
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("edit_entry_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.edit_entry_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${selectedMoodObj?.emoji ?: "🙂"} $selectedScore/10",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = maxDialogHeight)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Mood Grid
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    moodRows.forEach { rowMoods ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowMoods.forEach { mood ->
                                val isSelected = selectedScore == mood.score
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedScore = mood.score }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(text = mood.emoji, fontSize = 18.sp)
                                        Text(
                                            text = "${mood.score}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            repeat(5 - rowMoods.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Date & Time
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.section_datetime),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(selectedDate.format(dateFormatter), style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { showTimePicker = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccessTime,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(selectedTime.format(timeFormatter), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                EditTagSection(
                    title = stringResource(R.string.section_place),
                    options = placeChoices,
                    selected = selectedPlace,
                    onSelect = { selectedPlace = if (selectedPlace == it) "" else it }
                )

                EditTagSection(
                    title = stringResource(R.string.section_people),
                    options = peopleChoices,
                    selected = selectedPeople,
                    onSelect = { selectedPeople = if (selectedPeople == it) "" else it }
                )

                EditTagSection(
                    title = stringResource(R.string.section_activity),
                    options = activityChoices,
                    selected = selectedActivity,
                    onSelect = { selectedActivity = if (selectedActivity == it) "" else it }
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.section_note),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        placeholder = { Text(stringResource(R.string.note_placeholder)) },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_entry_note_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updatedIso = LocalDateTime.of(selectedDate, selectedTime)
                        .atZone(zone)
                        .toInstant()
                        .toString()
                    pendingUpdatedEntry = entry.copy(
                        date = updatedIso,
                        score = selectedScore,
                        place = selectedPlace,
                        people = selectedPeople,
                        activity = selectedActivity,
                        note = note.trim()
                    )
                },
                modifier = Modifier.testTag("edit_entry_save_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.btn_save_changes))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("edit_entry_cancel_button")
            ) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )

    val entryToConfirm = pendingUpdatedEntry
    if (entryToConfirm != null) {
        AlertDialog(
            onDismissRequest = { pendingUpdatedEntry = null },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.confirm_edit_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(stringResource(R.string.confirm_edit_body))
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingUpdatedEntry = null
                        onSave(entryToConfirm)
                    },
                    modifier = Modifier.testTag("confirm_edit_save_button")
                ) {
                    Text(stringResource(R.string.btn_confirm_save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingUpdatedEntry = null },
                    modifier = Modifier.testTag("cancel_edit_save_button")
                ) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        selectedDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) {
                    Text(stringResource(R.string.btn_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = selectedTime.hour,
            initialMinute = selectedTime.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.pick_time)) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(onClick = {
                    selectedTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                    showTimePicker = false
                }) {
                    Text(stringResource(R.string.btn_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditTagSection(
    title: String,
    options: List<CustomTagItem>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = selected == option.label,
                    onClick = { onSelect(option.label) },
                    leadingIcon = {
                        Icon(
                            imageVector = resolveTagIcon(option.icon),
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = { Text(option.label, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }
    }
}
