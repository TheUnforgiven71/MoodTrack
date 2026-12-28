package com.moodtrack.app.ui.components.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.moodtrack.app.R
import com.moodtrack.app.data.CustomMoodItem
import com.moodtrack.app.data.CustomTagItem
import com.moodtrack.app.ui.components.resolveTagIcon

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomChoicesCard(
    moods: List<CustomMoodItem>,
    places: List<CustomTagItem>,
    people: List<CustomTagItem>,
    activities: List<CustomTagItem>,
    onUpdateMoods: (List<CustomMoodItem>) -> Unit,
    onUpdatePlaces: (List<CustomTagItem>) -> Unit,
    onUpdatePeople: (List<CustomTagItem>) -> Unit,
    onUpdateActivities: (List<CustomTagItem>) -> Unit
) {
    var newMoodEmoji by rememberSaveable { mutableStateOf("🤩") }
    var newMoodLabel by rememberSaveable { mutableStateOf("") }
    var newMoodScore by rememberSaveable { mutableIntStateOf(10) }
    var scoreMenuExpanded by remember { mutableStateOf(false) }

    var newPlaceLabel by rememberSaveable { mutableStateOf("") }
    var newPeopleLabel by rememberSaveable { mutableStateOf("") }
    var newActivityLabel by rememberSaveable { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.custom_choices),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = stringResource(R.string.custom_moods),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                moods.forEachIndexed { idx, mood ->
                    AssistChip(
                        onClick = {},
                        label = { Text("${mood.emoji} ${mood.label} (${mood.score}/10)") },
                        trailingIcon = if (moods.size > 3) {
                            {
                                IconButton(
                                    onClick = { onUpdateMoods(moods.filterIndexed { i, _ -> i != idx }) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.remove_item_desc, mood.label),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else null
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newMoodEmoji,
                    onValueChange = { if (it.length <= 4) newMoodEmoji = it },
                    singleLine = true,
                    modifier = Modifier.width(58.dp)
                )
                OutlinedTextField(
                    value = newMoodLabel,
                    onValueChange = { newMoodLabel = it },
                    placeholder = { Text(stringResource(R.string.hint_mood_name)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Box {
                    OutlinedButton(onClick = { scoreMenuExpanded = true }) {
                        Text("$newMoodScore")
                    }
                    DropdownMenu(
                        expanded = scoreMenuExpanded,
                        onDismissRequest = { scoreMenuExpanded = false }
                    ) {
                        (10 downTo 1).forEach { s ->
                            DropdownMenuItem(
                                text = { Text("$s / 10") },
                                onClick = {
                                    newMoodScore = s
                                    scoreMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                IconButton(onClick = {
                    val trimmed = newMoodLabel.trim()
                    if (trimmed.isNotEmpty()) {
                        onUpdateMoods(
                            moods + CustomMoodItem(
                                score = newMoodScore,
                                emoji = newMoodEmoji.trim().ifEmpty { "😊" },
                                label = trimmed
                            )
                        )
                        newMoodLabel = ""
                    }
                }) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_reminder))
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            CustomTagEditorSection(
                title = stringResource(R.string.custom_places),
                hint = stringResource(R.string.hint_place),
                items = places,
                inputValue = newPlaceLabel,
                onInputChange = { newPlaceLabel = it },
                onAdd = {
                    val trimmed = newPlaceLabel.trim()
                    if (trimmed.isNotEmpty()) {
                        onUpdatePlaces(places + newCustomTag(trimmed))
                        newPlaceLabel = ""
                    }
                },
                onRemove = { idx ->
                    if (places.size > 1) onUpdatePlaces(places.filterIndexed { i, _ -> i != idx })
                }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            CustomTagEditorSection(
                title = stringResource(R.string.custom_people),
                hint = stringResource(R.string.hint_people),
                items = people,
                inputValue = newPeopleLabel,
                onInputChange = { newPeopleLabel = it },
                onAdd = {
                    val trimmed = newPeopleLabel.trim()
                    if (trimmed.isNotEmpty()) {
                        onUpdatePeople(people + newCustomTag(trimmed))
                        newPeopleLabel = ""
                    }
                },
                onRemove = { idx ->
                    if (people.size > 1) onUpdatePeople(people.filterIndexed { i, _ -> i != idx })
                }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            CustomTagEditorSection(
                title = stringResource(R.string.custom_activities),
                hint = stringResource(R.string.hint_activity),
                items = activities,
                inputValue = newActivityLabel,
                onInputChange = { newActivityLabel = it },
                onAdd = {
                    val trimmed = newActivityLabel.trim()
                    if (trimmed.isNotEmpty()) {
                        onUpdateActivities(activities + newCustomTag(trimmed))
                        newActivityLabel = ""
                    }
                },
                onRemove = { idx ->
                    if (activities.size > 1) onUpdateActivities(activities.filterIndexed { i, _ -> i != idx })
                }
            )
        }
    }
}

private fun newCustomTag(label: String): CustomTagItem = CustomTagItem(
    id = "custom_${System.currentTimeMillis()}",
    label = label,
    icon = "fa-star"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomTagEditorSection(
    title: String,
    hint: String,
    items: List<CustomTagItem>,
    inputValue: String,
    onInputChange: (String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEachIndexed { idx, item ->
                AssistChip(
                    onClick = {},
                    leadingIcon = {
                        Icon(
                            imageVector = resolveTagIcon(item.icon),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(item.label) },
                    trailingIcon = if (items.size > 1) {
                        {
                            IconButton(
                                onClick = { onRemove(idx) }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.remove_item_desc, item.label),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    } else null
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputValue,
                onValueChange = onInputChange,
                placeholder = { Text(hint) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onAdd,
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}
