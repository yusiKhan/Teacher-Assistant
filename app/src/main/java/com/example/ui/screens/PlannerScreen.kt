package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.PlannerTaskEntity
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.EmptyStateCard
import com.example.ui.navigation.PakistanEducationCatalog
import com.example.util.rememberAppStrings

private val weekDays = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT")

@Composable
fun PlannerScreen(
    tasks: List<PlannerTaskEntity>,
    isUrdu: Boolean,
    onAddTask: (day: String, title: String, grade: String, subject: String, timeSlot: String) -> Unit,
    onToggleTask: (PlannerTaskEntity) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    val strings = rememberAppStrings(isUrdu)
    var selectedDay by remember { mutableStateOf("MON") }
    var showAddDialog by remember { mutableStateOf(false) }

    val dayTasks = remember(tasks, selectedDay) {
        tasks.filter { it.dayOfWeek == selectedDay }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text(if (isUrdu) "نیا کام شامل کریں" else "Add Task") },
                modifier = Modifier.testTag("planner_add_fab")
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(strings.weeklyPlanner, style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Monday to Saturday teaching schedule",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(weekDays) { day ->
                    val count = tasks.count { it.dayOfWeek == day }
                    FilterChip(
                        selected = selectedDay == day,
                        onClick = { selectedDay = day },
                        label = { Text("$day ($count)") }
                    )
                }
            }

            if (dayTasks.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.CalendarMonth,
                    title = "No lessons scheduled for $selectedDay",
                    subtitle = "Tap Add Task to plan lessons, worksheets, or assessments for $selectedDay.",
                    actionLabel = "Add Task",
                    onAction = { showAddDialog = true }
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(dayTasks, key = { it.id }) { task ->
                        ElevatedCard(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = task.isCompleted,
                                    onCheckedChange = { onToggleTask(task) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    Text(
                                        text = "${task.grade} • ${task.subject} • ${task.timeSlot}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteTask(task.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete task")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var grade by remember { mutableStateOf(PakistanEducationCatalog.grades[4]) }
        var subject by remember { mutableStateOf(PakistanEducationCatalog.subjects[0]) }
        var timeSlot by remember { mutableStateOf("09:00 AM") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Schedule for $selectedDay") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Lesson / Task Title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownSelectorField(
                        label = "Grade",
                        selectedValue = grade,
                        options = PakistanEducationCatalog.grades,
                        onSelected = { grade = it }
                    )
                    DropdownSelectorField(
                        label = "Subject",
                        selectedValue = subject,
                        options = PakistanEducationCatalog.subjects,
                        onSelected = { subject = it }
                    )
                    OutlinedTextField(
                        value = timeSlot,
                        onValueChange = { timeSlot = it },
                        label = { Text("Time Slot (e.g., 09:00 AM)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onAddTask(selectedDay, title, grade, subject, timeSlot)
                            showAddDialog = false
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}
