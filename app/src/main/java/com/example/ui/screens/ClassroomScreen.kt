package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ClassroomEntity
import com.example.data.local.StudentRecordEntity
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TeacherTopBar
import com.example.ui.navigation.PakistanEducationCatalog
import com.example.util.rememberAppStrings

@Composable
fun ClassroomManagementScreen(
    classrooms: List<ClassroomEntity>,
    allStudents: List<StudentRecordEntity>,
    isUrdu: Boolean,
    onBack: () -> Unit,
    onSaveClassroom: (name: String, grade: String, subjectsCsv: String) -> Unit,
    onIncrementCompletedLessons: (String) -> Unit,
    onDeleteClassroom: (String) -> Unit,
    onSaveStudent: (classroomId: String, name: String, rollNo: String, grade: String, score: Int, remarks: String) -> Unit,
    onDeleteStudent: (String) -> Unit
) {
    val strings = rememberAppStrings(isUrdu)
    var selectedClassroom by remember { mutableStateOf<ClassroomEntity?>(null) }
    var showAddClassDialog by remember { mutableStateOf(false) }
    var showAddStudentDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TeacherTopBar(
                title = selectedClassroom?.className ?: strings.classroomsTitle,
                onBack = {
                    if (selectedClassroom != null) selectedClassroom = null else onBack()
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (selectedClassroom == null) showAddClassDialog = true else showAddStudentDialog = true
                },
                icon = { Icon(Icons.Outlined.Add, null) },
                text = { Text(if (selectedClassroom == null) "Add Class" else "Add Student") },
                modifier = Modifier.testTag("classroom_add_fab")
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectedClassroom == null) {
                if (classrooms.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.Groups,
                        title = "No Classes Added Yet",
                        subtitle = "Create a class (e.g., Grade 5 - Section A) to manage student rolls, lessons completed, and assessment marks.",
                        actionLabel = "Add Class",
                        onAction = { showAddClassDialog = true }
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(classrooms, key = { it.id }) { cls ->
                            val studentCount = allStudents.count { it.classroomId == cls.id }
                            ElevatedCard(
                                onClick = { selectedClassroom = cls },
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(cls.className, style = MaterialTheme.typography.titleMedium)
                                        Text("${cls.grade} • ${cls.subjectsCsv}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("$studentCount students • ${cls.completedLessonsCount} lessons completed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    IconButton(onClick = { onIncrementCompletedLessons(cls.id) }) {
                                        Icon(Icons.Outlined.AddTask, contentDescription = "Log completed lesson")
                                    }
                                    IconButton(onClick = { onDeleteClassroom(cls.id) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete class")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val currentClass = selectedClassroom!!
                val roster = remember(allStudents, currentClass.id) {
                    allStudents.filter { it.classroomId == currentClass.id }
                }
                val avgScore = remember(roster) {
                    if (roster.isEmpty()) 0 else roster.sumOf { it.latestAssessmentScore } / roster.size
                }

                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Students: ${roster.size}", style = MaterialTheme.typography.titleSmall)
                        Text("Class Avg: $avgScore%", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }

                if (roster.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.PersonAdd,
                        title = "No Students in ${currentClass.className}",
                        subtitle = "Store only essential academic fields (name, roll number, assessment score).",
                        actionLabel = "Add Student",
                        onAction = { showAddStudentDialog = true }
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(roster, key = { it.id }) { st ->
                            ElevatedCard(shape = RoundedCornerShape(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${st.rollNumber} — ${st.studentName}", style = MaterialTheme.typography.titleSmall)
                                        Text("Latest Assessment: ${st.latestAssessmentScore}% ${if (st.remarks.isNotBlank()) "• ${st.remarks}" else ""}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { onDeleteStudent(st.id) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete student")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddClassDialog) {
        var className by remember { mutableStateOf("") }
        var grade by remember { mutableStateOf("Grade 5") }
        var subjects by remember { mutableStateOf("General Science, Mathematics") }
        AlertDialog(
            onDismissRequest = { showAddClassDialog = false },
            title = { Text("Create Class") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("Class Name (e.g., Grade 5 - Iqbal)") }, modifier = Modifier.fillMaxWidth())
                    DropdownSelectorField("Grade", grade, PakistanEducationCatalog.grades, { grade = it })
                    OutlinedTextField(value = subjects, onValueChange = { subjects = it }, label = { Text("Subjects") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (className.isNotBlank()) {
                        onSaveClassroom(className, grade, subjects)
                        showAddClassDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddClassDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddStudentDialog && selectedClassroom != null) {
        var name by remember { mutableStateOf("") }
        var rollNo by remember { mutableStateOf("") }
        var scoreStr by remember { mutableStateOf("80") }
        var remarks by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddStudentDialog = false },
            title = { Text("Add Student Record") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Student Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rollNo, onValueChange = { rollNo = it }, label = { Text("Roll Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = scoreStr,
                        onValueChange = { scoreStr = it.filter(Char::isDigit) },
                        label = { Text("Assessment Score (0-100)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("Academic Remarks (Optional)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && rollNo.isNotBlank()) {
                        onSaveStudent(
                            selectedClassroom!!.id,
                            name,
                            rollNo,
                            selectedClassroom!!.grade,
                            scoreStr.toIntOrNull() ?: 0,
                            remarks
                        )
                        showAddStudentDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddStudentDialog = false }) { Text("Cancel") } }
        )
    }
}
