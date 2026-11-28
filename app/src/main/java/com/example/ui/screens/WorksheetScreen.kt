package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.WorksheetEntity
import com.example.data.model.GeneratedWorksheet
import com.example.data.model.WorksheetRequest
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.FirebaseAiNoticeBanner
import com.example.ui.components.TeacherTopBar
import com.example.ui.navigation.PakistanEducationCatalog
import com.example.ui.viewmodel.GenerationUiState
import com.example.util.PdfExportManager
import com.example.util.PdfSectionBlock
import com.example.util.rememberAppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorksheetGeneratorScreen(
    generationState: GenerationUiState,
    isUrdu: Boolean,
    onBack: () -> Unit,
    onGenerate: (WorksheetRequest) -> Unit,
    onCreatedNavigate: (String) -> Unit,
    onClearState: () -> Unit
) {
    val strings = rememberAppStrings(isUrdu)
    var grade by remember { mutableStateOf("Grade 5") }
    var subject by remember { mutableStateOf("General Science") }
    var topic by remember { mutableStateOf("") }
    var chapter by remember { mutableStateOf("") }
    var curriculum by remember { mutableStateOf("Punjab Curriculum / SNC") }
    var difficulty by remember { mutableStateOf("Standard / Grade-Level") }
    var language by remember { mutableStateOf(if (isUrdu) "Urdu" else "English") }
    var questionCountStr by remember { mutableStateOf("6") }
    var selectedTypes by remember { mutableStateOf(setOf("MCQs", "Fill in the blanks", "Short questions")) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(generationState) {
        if (generationState is GenerationUiState.Created) {
            val id = generationState.id
            onClearState()
            onCreatedNavigate(id)
        }
    }

    Scaffold(topBar = { TeacherTopBar(title = strings.generateWorksheet, onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FirebaseAiNoticeBanner(title = strings.aiNoticeTitle, body = strings.aiNoticeBody)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownSelectorField("Grade", grade, PakistanEducationCatalog.grades, { grade = it }, Modifier.weight(1f))
                DropdownSelectorField("Subject", subject, PakistanEducationCatalog.subjects, { subject = it }, Modifier.weight(1f))
            }

            DropdownSelectorField("Curriculum", curriculum, PakistanEducationCatalog.curricula, { curriculum = it })

            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it; validationError = null },
                label = { Text("Topic *") },
                modifier = Modifier.fillMaxWidth().testTag("worksheet_topic_input"),
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                value = chapter,
                onValueChange = { chapter = it },
                label = { Text("Chapter") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownSelectorField("Difficulty", difficulty, PakistanEducationCatalog.difficulties, { difficulty = it }, Modifier.weight(1f))
                DropdownSelectorField("Language", language, PakistanEducationCatalog.languages, { language = it }, Modifier.weight(1f))
            }

            OutlinedTextField(
                value = questionCountStr,
                onValueChange = { questionCountStr = it.filter(Char::isDigit) },
                label = { Text("Number of Questions (3–20)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Text("Question Types", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PakistanEducationCatalog.worksheetQuestionTypes.forEach { qType ->
                    FilterChip(
                        selected = qType in selectedTypes,
                        onClick = {
                            selectedTypes = if (qType in selectedTypes && selectedTypes.size > 1) selectedTypes - qType else selectedTypes + qType
                        },
                        label = { Text(qType) }
                    )
                }
            }

            if (validationError != null) {
                Text(validationError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    if (topic.isBlank()) {
                        validationError = "Please enter a worksheet topic."
                    } else {
                        onGenerate(
                            WorksheetRequest(
                                grade = grade,
                                subject = subject,
                                topic = topic.trim(),
                                chapter = chapter.trim(),
                                curriculum = curriculum,
                                difficulty = difficulty,
                                language = language,
                                questionCount = questionCountStr.toIntOrNull()?.coerceIn(3, 20) ?: 6,
                                questionTypes = selectedTypes.toList()
                            )
                        )
                    }
                },
                enabled = generationState !is GenerationUiState.Loading,
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("worksheet_generate_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (generationState is GenerationUiState.Loading) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Text(strings.generateNow)
                }
            }
        }
    }
}

@Composable
fun WorksheetDetailScreen(
    entity: WorksheetEntity?,
    parsed: GeneratedWorksheet?,
    isUrdu: Boolean,
    onBack: () -> Unit,
    onUpdate: (WorksheetEntity, GeneratedWorksheet) -> Unit,
    onDuplicate: (WorksheetEntity) -> Unit,
    onDelete: (String) -> Unit,
    onExportPdf: (title: String, meta: String, isUrduDoc: Boolean, sections: List<PdfSectionBlock>) -> Unit
) {
    val context = LocalContext.current
    val strings = rememberAppStrings(isUrdu)
    var showTeacherKey by remember { mutableStateOf(false) }
    var isEditing by remember { mutableStateOf(false) }

    if (entity == null || parsed == null) {
        Scaffold(topBar = { TeacherTopBar("Worksheet", onBack = onBack) }) { p ->
            Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) {
                Text("Worksheet not found.")
            }
        }
        return
    }

    var editedTitle by remember(parsed) { mutableStateOf(parsed.title) }
    var editedInstructions by remember(parsed) { mutableStateOf(parsed.instructions) }
    val isUrduDoc = entity.language.equals("Urdu", true) || entity.language == "ur"

    fun buildSections(includeAnswers: Boolean): List<PdfSectionBlock> {
        val header = PdfSectionBlock("Instructions", parsed.instructions)
        val questionsBlock = PdfSectionBlock(
            if (includeAnswers) "Teacher Copy (Questions & Answer Key)" else "Student Worksheet",
            parsed.items.joinToString("\n\n") { item ->
                buildString {
                    append("${item.number}. [${item.questionType}] (${item.marks}m) ${item.prompt}")
                    if (item.options.isNotEmpty()) append("\n   " + item.options.joinToString("   |   "))
                    if (item.matchingPairs.isNotEmpty()) append("\n   " + item.matchingPairs.joinToString("\n   "))
                    if (includeAnswers) append("\n   Answer: ${item.answer}")
                }
            }
        )
        return listOf(header, questionsBlock)
    }

    Scaffold(
        topBar = {
            TeacherTopBar(
                title = if (showTeacherKey) strings.teacherKeyVersion else strings.studentVersion,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { isEditing = !isEditing }) {
                        Icon(if (isEditing) Icons.Outlined.Close else Icons.Outlined.Edit, contentDescription = strings.edit)
                    }
                    IconButton(onClick = {
                        onExportPdf(
                            if (showTeacherKey) "${parsed.title} (Key)" else "${parsed.title} (Student)",
                            "${entity.grade} • ${entity.subject} • ${entity.difficulty}",
                            isUrduDoc,
                            buildSections(showTeacherKey)
                        )
                    }) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = strings.exportPdf)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FirebaseAiNoticeBanner(title = strings.aiNoticeTitle, body = strings.aiNoticeBody)

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !showTeacherKey,
                    onClick = { showTeacherKey = false },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text(strings.studentVersion) }
                SegmentedButton(
                    selected = showTeacherKey,
                    onClick = { showTeacherKey = true },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text(strings.teacherKeyVersion) }
            }

            if (isEditing) {
                OutlinedTextField(value = editedTitle, onValueChange = { editedTitle = it }, label = { Text("Worksheet Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = editedInstructions, onValueChange = { editedInstructions = it }, label = { Text("Instructions") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onUpdate(entity, parsed.copy(title = editedTitle.trim(), instructions = editedInstructions.trim()))
                        isEditing = false
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Save Worksheet Changes") }
            } else {
                Text(parsed.title, style = MaterialTheme.typography.headlineSmall)
                Text(parsed.instructions, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                parsed.items.forEach { item ->
                    ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Q${item.number} • ${item.questionType}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                Text("${item.marks} marks", style = MaterialTheme.typography.labelSmall)
                            }
                            Text(item.prompt, style = MaterialTheme.typography.bodyMedium)
                            item.options.forEach { opt ->
                                Text("  $opt", style = MaterialTheme.typography.bodySmall)
                            }
                            item.matchingPairs.forEach { pair ->
                                Text("  $pair", style = MaterialTheme.typography.bodySmall)
                            }
                            if (showTeacherKey) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                                ) {
                                    Text(
                                        text = "Answer: ${item.answer}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onDuplicate(entity) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.duplicate)
                    }
                    OutlinedButton(
                        onClick = {
                            val txt = buildSections(showTeacherKey).joinToString("\n\n") { "${it.heading}\n${it.body}" }
                            PdfExportManager.sharePlainText(context, parsed.title, txt)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Share, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.share)
                    }
                }

                TextButton(
                    onClick = {
                        onDelete(entity.id)
                        onBack()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.Outlined.Delete, null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.delete)
                }
            }
        }
    }
}
