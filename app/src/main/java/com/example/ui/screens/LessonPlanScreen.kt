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
import com.example.data.local.CurriculumSloEntity
import com.example.data.local.LessonPlanEntity
import com.example.data.model.GeneratedLessonPlan
import com.example.data.model.LessonPlanRequest
import com.example.ui.components.*
import com.example.ui.navigation.PakistanEducationCatalog
import com.example.ui.viewmodel.GenerationUiState
import com.example.util.PdfExportManager
import com.example.util.PdfSectionBlock
import com.example.util.rememberAppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LessonPlanGeneratorScreen(
    availableSlos: List<CurriculumSloEntity>,
    generationState: GenerationUiState,
    isUrdu: Boolean,
    onBack: () -> Unit,
    onGenerate: (LessonPlanRequest) -> Unit,
    onCreatedNavigate: (String) -> Unit,
    onClearState: () -> Unit
) {
    val strings = rememberAppStrings(isUrdu)
    var grade by remember { mutableStateOf("Grade 5") }
    var subject by remember { mutableStateOf("General Science") }
    var topic by remember { mutableStateOf("") }
    var curriculum by remember { mutableStateOf("Punjab Curriculum / SNC") }
    var chapter by remember { mutableStateOf("") }
    var durationStr by remember { mutableStateOf("40") }
    var language by remember { mutableStateOf(if (isUrdu) "Urdu" else "English") }
    var studentCountStr by remember { mutableStateOf("35") }
    var abilityLevel by remember { mutableStateOf("Mixed Ability") }
    var resources by remember { mutableStateOf("Whiteboard, Textbook, Chart paper") }
    var objectives by remember { mutableStateOf("") }
    var customSlo by remember { mutableStateOf("") }
    var selectedSloCodes by remember { mutableStateOf(setOf<String>()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(generationState) {
        if (generationState is GenerationUiState.Created) {
            val id = generationState.id
            onClearState()
            onCreatedNavigate(id)
        }
    }

    val matchingSlos = remember(availableSlos, grade, subject) {
        availableSlos.filter { it.grade == grade && it.subject.equals(subject, ignoreCase = true) }
    }

    Scaffold(
        topBar = { TeacherTopBar(title = strings.createLessonPlan, onBack = onBack) }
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

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownSelectorField(
                    label = "Grade / Class",
                    selectedValue = grade,
                    options = PakistanEducationCatalog.grades,
                    onSelected = { grade = it },
                    modifier = Modifier.weight(1f)
                )
                DropdownSelectorField(
                    label = "Subject",
                    selectedValue = subject,
                    options = PakistanEducationCatalog.subjects,
                    onSelected = { subject = it },
                    modifier = Modifier.weight(1f)
                )
            }

            DropdownSelectorField(
                label = "Curriculum",
                selectedValue = curriculum,
                options = PakistanEducationCatalog.curricula,
                onSelected = { curriculum = it }
            )

            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it; validationError = null },
                label = { Text("Topic *") },
                placeholder = { Text("e.g., Human Respiratory System") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lesson_topic_input"),
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = chapter,
                onValueChange = { chapter = it },
                label = { Text("Chapter / Unit") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = durationStr,
                    onValueChange = { durationStr = it.filter(Char::isDigit) },
                    label = { Text("Duration (min)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = studentCountStr,
                    onValueChange = { studentCountStr = it.filter(Char::isDigit) },
                    label = { Text("Students (Opt)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownSelectorField(
                    label = "Language",
                    selectedValue = language,
                    options = PakistanEducationCatalog.languages,
                    onSelected = { language = it },
                    modifier = Modifier.weight(1f)
                )
                DropdownSelectorField(
                    label = "Ability Level",
                    selectedValue = abilityLevel,
                    options = PakistanEducationCatalog.abilityLevels,
                    onSelected = { abilityLevel = it },
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = resources,
                onValueChange = { resources = it },
                label = { Text("Available Teaching Resources") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = objectives,
                onValueChange = { objectives = it },
                label = { Text("Learning Objectives") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            if (matchingSlos.isNotEmpty()) {
                Text("Select Curriculum SLOs", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    matchingSlos.forEach { slo ->
                        val label = "${slo.sloCode}: ${slo.topic}"
                        FilterChip(
                            selected = label in selectedSloCodes,
                            onClick = {
                                selectedSloCodes = if (label in selectedSloCodes) selectedSloCodes - label else selectedSloCodes + label
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = customSlo,
                onValueChange = { customSlo = it },
                label = { Text("Custom SLO (Optional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            if (validationError != null) {
                Text(validationError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            if (generationState is GenerationUiState.Error) {
                Text(generationState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    if (topic.isBlank()) {
                        validationError = "Please enter a lesson topic."
                    } else {
                        val allSlos = (selectedSloCodes + listOfNotNull(customSlo.takeIf { it.isNotBlank() })).toList()
                        onGenerate(
                            LessonPlanRequest(
                                grade = grade,
                                subject = subject,
                                topic = topic.trim(),
                                curriculum = curriculum,
                                chapter = chapter.trim(),
                                durationMinutes = durationStr.toIntOrNull()?.coerceIn(15, 180) ?: 40,
                                language = language,
                                studentCount = studentCountStr.toIntOrNull(),
                                abilityLevel = abilityLevel,
                                resourcesAvailable = resources.trim(),
                                learningObjectives = objectives.trim(),
                                selectedSlos = allSlos
                            )
                        )
                    }
                },
                enabled = generationState !is GenerationUiState.Loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("lesson_generate_btn"),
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
fun LessonPlanDetailScreen(
    entity: LessonPlanEntity?,
    parsed: GeneratedLessonPlan?,
    isUrdu: Boolean,
    onBack: () -> Unit,
    onSaveEdit: (LessonPlanEntity, GeneratedLessonPlan) -> Unit,
    onDuplicate: (LessonPlanEntity) -> Unit,
    onToggleCompleted: (LessonPlanEntity) -> Unit,
    onDelete: (String) -> Unit,
    onExportPdf: (title: String, meta: String, isUrduDoc: Boolean, sections: List<PdfSectionBlock>) -> Unit
) {
    val context = LocalContext.current
    val strings = rememberAppStrings(isUrdu)
    var isEditing by remember { mutableStateOf(false) }

    if (entity == null || parsed == null) {
        Scaffold(topBar = { TeacherTopBar(title = "Lesson Plan", onBack = onBack) }) { p ->
            Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) {
                Text("Lesson plan not found.")
            }
        }
        return
    }

    var editedTitle by remember(parsed) { mutableStateOf(parsed.lessonTitle) }
    var editedWarmUp by remember(parsed) { mutableStateOf(parsed.warmUpIntroduction) }
    var editedMethodology by remember(parsed) { mutableStateOf(parsed.teachingMethodology) }
    var editedHomework by remember(parsed) { mutableStateOf(parsed.homework) }
    var editedReflection by remember(parsed) { mutableStateOf(parsed.teacherReflection) }

    val isUrduDoc = entity.language.equals("Urdu", true) || entity.language == "ur"

    fun buildPdfSections(): List<PdfSectionBlock> = listOf(
        PdfSectionBlock("Notice & Verification", parsed.verificationNotice.ifBlank { strings.curriculumDisclaimer }),
        PdfSectionBlock("Learning Objectives", parsed.learningObjectives.joinToString("\n• ", prefix = "• ")),
        PdfSectionBlock("Relevant SLOs", parsed.relevantSlos.joinToString("\n• ", prefix = "• ")),
        PdfSectionBlock("Required Materials", parsed.requiredMaterials.joinToString(", ")),
        PdfSectionBlock("Previous Knowledge & Warm-Up", "${parsed.previousKnowledge}\n\n${parsed.warmUpIntroduction}"),
        PdfSectionBlock("Teaching Methodology", parsed.teachingMethodology),
        PdfSectionBlock(
            "Step-by-Step Teaching & Student Activities",
            parsed.steps.joinToString("\n\n") { step ->
                "${step.phaseTitle} (${step.estimatedMinutes} min)\nTeacher: ${step.teacherActivity}\nStudents: ${step.studentActivity}"
            }
        ),
        PdfSectionBlock("Differentiated Learning Strategies", parsed.differentiatedStrategies),
        PdfSectionBlock("Formative & Assessment Questions", "${parsed.formativeAssessment}\n\n" + parsed.assessmentQuestions.joinToString("\n• ", prefix = "• ")),
        PdfSectionBlock("Homework & Conclusion", "Homework: ${parsed.homework}\n\nConclusion: ${parsed.lessonConclusion}"),
        PdfSectionBlock("Teacher Reflection", parsed.teacherReflection)
    )

    Scaffold(
        topBar = {
            TeacherTopBar(
                title = if (isEditing) "Edit Lesson Plan" else "Lesson Plan",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { isEditing = !isEditing }) {
                        Icon(if (isEditing) Icons.Outlined.Close else Icons.Outlined.Edit, contentDescription = strings.edit)
                    }
                    IconButton(onClick = {
                        onExportPdf(
                            parsed.lessonTitle,
                            "${entity.grade} • ${entity.subject} • ${entity.durationMinutes} min",
                            isUrduDoc,
                            buildPdfSections()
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
            FirebaseAiNoticeBanner(
                title = strings.aiNoticeTitle,
                body = parsed.verificationNotice.ifBlank { strings.curriculumDisclaimer }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VerificationBadge(isVerifiedOfficial = false, label = "Sample AI • Review Required")
                AssistChip(
                    onClick = { onToggleCompleted(entity) },
                    label = { Text(if (entity.status == "COMPLETED") strings.completed else strings.markCompleted) },
                    leadingIcon = { Icon(Icons.Outlined.CheckCircle, null, modifier = Modifier.size(16.dp)) }
                )
            }

            if (isEditing) {
                OutlinedTextField(value = editedTitle, onValueChange = { editedTitle = it }, label = { Text("Lesson Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = editedWarmUp, onValueChange = { editedWarmUp = it }, label = { Text("Introduction / Warm-Up") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = editedMethodology, onValueChange = { editedMethodology = it }, label = { Text("Teaching Methodology") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = editedHomework, onValueChange = { editedHomework = it }, label = { Text("Homework") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = editedReflection, onValueChange = { editedReflection = it }, label = { Text("Teacher Reflection") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onSaveEdit(
                            entity,
                            parsed.copy(
                                lessonTitle = editedTitle.trim(),
                                warmUpIntroduction = editedWarmUp.trim(),
                                teachingMethodology = editedMethodology.trim(),
                                homework = editedHomework.trim(),
                                teacherReflection = editedReflection.trim()
                            )
                        )
                        isEditing = false
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text("Save Lesson Changes") }
            } else {
                Text(parsed.lessonTitle, style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${entity.grade} • ${entity.subject} • ${entity.curriculum} • ${parsed.totalMinutes} min",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LessonSectionCard("Learning Objectives", parsed.learningObjectives.joinToString("\n• ", prefix = "• "))
                LessonSectionCard("Relevant SLOs", parsed.relevantSlos.joinToString("\n• ", prefix = "• "))
                LessonSectionCard("Teaching Materials", parsed.requiredMaterials.joinToString(", "))
                LessonSectionCard("Previous Knowledge", parsed.previousKnowledge)
                LessonSectionCard("Warm-Up & Introduction", parsed.warmUpIntroduction)
                LessonSectionCard("Teaching Methodology", parsed.teachingMethodology)

                Text("Step-by-Step Activities (${parsed.totalMinutes} min)", style = MaterialTheme.typography.titleMedium)
                parsed.steps.forEach { step ->
                    ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(step.phaseTitle, style = MaterialTheme.typography.titleSmall)
                                Text("${step.estimatedMinutes} min", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                            }
                            Text("Teacher: ${step.teacherActivity}", style = MaterialTheme.typography.bodySmall)
                            Text("Students: ${step.studentActivity}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                LessonSectionCard("Differentiated Learning", parsed.differentiatedStrategies)
                LessonSectionCard("Formative Assessment", parsed.formativeAssessment)
                LessonSectionCard("Assessment Questions", parsed.assessmentQuestions.joinToString("\n• ", prefix = "• "))
                LessonSectionCard("Homework", parsed.homework)
                LessonSectionCard("Conclusion", parsed.lessonConclusion)
                LessonSectionCard("Reflection", parsed.teacherReflection)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onDuplicate(entity) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.duplicate)
                    }
                    OutlinedButton(
                        onClick = {
                            val textBody = buildPdfSections().joinToString("\n\n") { "${it.heading}\n${it.body}" }
                            PdfExportManager.sharePlainText(context, parsed.lessonTitle, textBody)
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

@Composable
private fun LessonSectionCard(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Text(body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
