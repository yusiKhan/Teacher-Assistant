package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.ui.components.EmptyStateCard
import com.example.ui.navigation.PakistanEducationCatalog
import com.example.util.rememberAppStrings

enum class LibraryCategory(val label: String) {
    LESSONS("Lesson Plans"),
    WORKSHEETS("Worksheets"),
    QUIZZES("Quizzes"),
    ASSESSMENTS("Assessments"),
    AI_NOTES("AI Notes")
}

@Composable
fun LibraryScreen(
    lessons: List<LessonPlanEntity>,
    worksheets: List<WorksheetEntity>,
    quizzes: List<QuizEntity>,
    assessments: List<AssessmentEntity>,
    conversations: List<ConversationEntity>,
    isUrdu: Boolean,
    onOpenLesson: (String) -> Unit,
    onOpenWorksheet: (String) -> Unit,
    onOpenQuiz: (String) -> Unit,
    onOpenAssessment: (String) -> Unit,
    onOpenAssistant: () -> Unit,
    onDeleteLesson: (String) -> Unit,
    onDeleteWorksheet: (String) -> Unit,
    onDeleteQuiz: (String) -> Unit,
    onDeleteAssessment: (String) -> Unit
) {
    val strings = rememberAppStrings(isUrdu)
    var category by remember { mutableStateOf(LibraryCategory.LESSONS) }
    var searchQuery by remember { mutableStateOf("") }
    var gradeFilter by remember { mutableStateOf("All Grades") }
    var subjectFilter by remember { mutableStateOf("All Subjects") }

    val gradeOptions = remember { listOf("All Grades") + PakistanEducationCatalog.grades }
    val subjectOptions = remember { listOf("All Subjects") + PakistanEducationCatalog.subjects }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(if (isUrdu) "میری لائبریری" else "My Library", style = MaterialTheme.typography.headlineMedium)

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.searchLibrary) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("library_search_input"),
            shape = RoundedCornerShape(14.dp)
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(LibraryCategory.entries) { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat.label) }
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                var exp by remember { mutableStateOf(false) }
                Box {
                    AssistChip(onClick = { exp = true }, label = { Text(gradeFilter) })
                    DropdownMenu(expanded = exp, onDismissRequest = { exp = false }) {
                        gradeOptions.forEach { g ->
                            DropdownMenuItem(text = { Text(g) }, onClick = { gradeFilter = g; exp = false })
                        }
                    }
                }
            }
            item {
                var exp by remember { mutableStateOf(false) }
                Box {
                    AssistChip(onClick = { exp = true }, label = { Text(subjectFilter) })
                    DropdownMenu(expanded = exp, onDismissRequest = { exp = false }) {
                        subjectOptions.forEach { s ->
                            DropdownMenuItem(text = { Text(s) }, onClick = { subjectFilter = s; exp = false })
                        }
                    }
                }
            }
        }

        val q = searchQuery.trim().lowercase()

        when (category) {
            LibraryCategory.LESSONS -> {
                val filtered = lessons.filter {
                    (q.isEmpty() || it.title.lowercase().contains(q) || it.topic.lowercase().contains(q)) &&
                        (gradeFilter == "All Grades" || it.grade == gradeFilter) &&
                        (subjectFilter == "All Subjects" || it.subject == subjectFilter)
                }
                if (filtered.isEmpty()) {
                    EmptyStateCard(Icons.AutoMirrored.Outlined.MenuBook, strings.noItemsYet, "Generated lesson plans appear here.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filtered, key = { it.id }) { item ->
                            LibraryItemCard(
                                title = item.title,
                                subtitle = "${item.grade} • ${item.subject} • ${item.durationMinutes} min • ${item.status}",
                                onOpen = { onOpenLesson(item.id) },
                                onDelete = { onDeleteLesson(item.id) }
                            )
                        }
                    }
                }
            }
            LibraryCategory.WORKSHEETS -> {
                val filtered = worksheets.filter {
                    (q.isEmpty() || it.title.lowercase().contains(q) || it.topic.lowercase().contains(q)) &&
                        (gradeFilter == "All Grades" || it.grade == gradeFilter) &&
                        (subjectFilter == "All Subjects" || it.subject == subjectFilter)
                }
                if (filtered.isEmpty()) {
                    EmptyStateCard(Icons.Outlined.Description, strings.noItemsYet, "Generated worksheets appear here.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filtered, key = { it.id }) { item ->
                            LibraryItemCard(
                                title = item.title,
                                subtitle = "${item.grade} • ${item.subject} • ${item.questionCount} questions",
                                onOpen = { onOpenWorksheet(item.id) },
                                onDelete = { onDeleteWorksheet(item.id) }
                            )
                        }
                    }
                }
            }
            LibraryCategory.QUIZZES -> {
                val filtered = quizzes.filter {
                    (q.isEmpty() || it.title.lowercase().contains(q) || it.topic.lowercase().contains(q)) &&
                        (gradeFilter == "All Grades" || it.grade == gradeFilter) &&
                        (subjectFilter == "All Subjects" || it.subject == subjectFilter)
                }
                if (filtered.isEmpty()) {
                    EmptyStateCard(Icons.Outlined.Quiz, strings.noItemsYet, "Generated quizzes appear here.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filtered, key = { it.id }) { item ->
                            LibraryItemCard(
                                title = item.title,
                                subtitle = "${item.grade} • ${item.subject} • ${item.questionCount} MCQs",
                                onOpen = { onOpenQuiz(item.id) },
                                onDelete = { onDeleteQuiz(item.id) }
                            )
                        }
                    }
                }
            }
            LibraryCategory.ASSESSMENTS -> {
                val filtered = assessments.filter {
                    (q.isEmpty() || it.title.lowercase().contains(q) || it.weekLabel.lowercase().contains(q)) &&
                        (gradeFilter == "All Grades" || it.grade == gradeFilter) &&
                        (subjectFilter == "All Subjects" || it.subject == subjectFilter)
                }
                if (filtered.isEmpty()) {
                    EmptyStateCard(Icons.AutoMirrored.Outlined.Assignment, strings.noItemsYet, "Weekly assessments appear here.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filtered, key = { it.id }) { item ->
                            LibraryItemCard(
                                title = item.title,
                                subtitle = "${item.weekLabel} • ${item.grade} • ${item.totalMarks} Marks",
                                onOpen = { onOpenAssessment(item.id) },
                                onDelete = { onDeleteAssessment(item.id) }
                            )
                        }
                    }
                }
            }
            LibraryCategory.AI_NOTES -> {
                val filtered = conversations.filter { q.isEmpty() || it.title.lowercase().contains(q) }
                if (filtered.isEmpty()) {
                    EmptyStateCard(Icons.Outlined.AutoAwesome, strings.noItemsYet, "Saved AI Assistant chats appear here.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filtered, key = { it.id }) { conv ->
                            LibraryItemCard(
                                title = conv.title,
                                subtitle = "${conv.teachingLevel} • ${conv.language.uppercase()}",
                                onOpen = onOpenAssistant,
                                onDelete = {}
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryItemCard(
    title: String,
    subtitle: String,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    ElevatedCard(
        onClick = onOpen,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete item")
            }
        }
    }
}
