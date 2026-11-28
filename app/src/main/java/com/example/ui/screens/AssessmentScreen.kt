package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AssessmentEntity
import com.example.data.local.CurriculumSloEntity
import com.example.data.model.AssessmentRequest
import com.example.data.model.GeneratedAssessment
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
fun AssessmentGeneratorScreen(
    availableSlos: List<CurriculumSloEntity>,
    generationState: GenerationUiState,
    isUrdu: Boolean,
    onBack: () -> Unit,
    onGenerate: (AssessmentRequest) -> Unit,
    onCreatedNavigate: (String) -> Unit,
    onClearState: () -> Unit
) {
    val strings = rememberAppStrings(isUrdu)
    var grade by remember { mutableStateOf("Grade 5") }
    var subject by remember { mutableStateOf("General Science") }
    var chapters by remember { mutableStateOf("") }
    var topics by remember { mutableStateOf("") }
    var weekLabel by remember { mutableStateOf("Week 4") }
    var totalMarksStr by remember { mutableStateOf("25") }
    var durationStr by remember { mutableStateOf("45") }
    var language by remember { mutableStateOf(if (isUrdu) "Urdu" else "English") }
    var selectedSlos by remember { mutableStateOf(setOf<String>()) }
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

    Scaffold(topBar = { TeacherTopBar(strings.generateAssessment, onBack = onBack) }) { padding ->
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

            OutlinedTextField(
                value = weekLabel,
                onValueChange = { weekLabel = it },
                label = { Text("Week Label (e.g., Week 4)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                value = chapters,
                onValueChange = { chapters = it },
                label = { Text("Covered Chapters") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                value = topics,
                onValueChange = { topics = it; validationError = null },
                label = { Text("Topics *") },
                modifier = Modifier.fillMaxWidth().testTag("assessment_topics_input"),
                shape = RoundedCornerShape(14.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = totalMarksStr,
                    onValueChange = { totalMarksStr = it.filter(Char::isDigit) },
                    label = { Text("Total Marks") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = durationStr,
                    onValueChange = { durationStr = it.filter(Char::isDigit) },
                    label = { Text("Duration (min)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            DropdownSelectorField("Language", language, PakistanEducationCatalog.languages, { language = it })

            if (matchingSlos.isNotEmpty()) {
                Text("Map Curriculum SLOs", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    matchingSlos.forEach { slo ->
                        val text = "${slo.sloCode}: ${slo.topic}"
                        FilterChip(
                            selected = text in selectedSlos,
                            onClick = {
                                selectedSlos = if (text in selectedSlos) selectedSlos - text else selectedSlos + text
                            },
                            label = { Text(text) }
                        )
                    }
                }
            }

            if (validationError != null) {
                Text(validationError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    if (topics.isBlank()) {
                        validationError = "Please enter assessment topics."
                    } else {
                        onGenerate(
                            AssessmentRequest(
                                grade = grade,
                                subject = subject,
                                chapters = chapters.trim().ifBlank { "Selected Unit" },
                                topics = topics.trim(),
                                slos = selectedSlos.toList(),
                                totalMarks = totalMarksStr.toIntOrNull()?.coerceIn(10, 100) ?: 25,
                                durationMinutes = durationStr.toIntOrNull()?.coerceIn(15, 180) ?: 45,
                                language = language,
                                weekLabel = weekLabel.trim().ifBlank { "Weekly Test" }
                            )
                        )
                    }
                },
                enabled = generationState !is GenerationUiState.Loading,
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("assessment_generate_btn"),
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
fun AssessmentDetailScreen(
    entity: AssessmentEntity?,
    parsed: GeneratedAssessment?,
    isUrdu: Boolean,
    onBack: () -> Unit,
    onDelete: (String) -> Unit,
    onExportPdf: (title: String, meta: String, isUrduDoc: Boolean, sections: List<PdfSectionBlock>) -> Unit
) {
    val context = LocalContext.current
    val strings = rememberAppStrings(isUrdu)
    var selectedTab by remember { mutableIntStateOf(0) }

    if (entity == null || parsed == null) {
        Scaffold(topBar = { TeacherTopBar("Assessment", onBack = onBack) }) { p ->
            Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) {
                Text("Assessment not found.")
            }
        }
        return
    }

    val isUrduDoc = entity.language.equals("Urdu", true) || entity.language == "ur"

    fun buildPdfSections(): List<PdfSectionBlock> {
        val paperBlocks = parsed.sections.map { sec ->
            PdfSectionBlock("${sec.sectionTitle} (${sec.sectionMarks} Marks)", sec.questions.joinToString("\n"))
        }
        val practical = PdfSectionBlock("Practical Activity", parsed.practicalActivity)
        val scheme = PdfSectionBlock(
            "Marking Scheme & SLO Mapping",
            parsed.markingScheme.joinToString("\n\n") { "${it.criterion} (${it.marks}m • ${it.sloRef})\nKey: ${it.answerSummary}" }
        )
        return paperBlocks + practical + scheme
    }

    Scaffold(
        topBar = {
            TeacherTopBar(
                title = entity.weekLabel,
                onBack = onBack,
                actions = {
                    IconButton(onClick = {
                        onExportPdf(
                            parsed.title,
                            "${entity.grade} • ${entity.subject} • ${entity.totalMarks} Marks • ${entity.durationMinutes} min",
                            isUrduDoc,
                            buildPdfSections()
                        )
                    }) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = strings.exportPdf)
                    }
                    IconButton(onClick = {
                        val txt = buildPdfSections().joinToString("\n\n") { "${it.heading}\n${it.body}" }
                        PdfExportManager.sharePlainText(context, parsed.title, txt)
                    }) {
                        Icon(Icons.Outlined.Share, contentDescription = strings.share)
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

            Text(parsed.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                "${entity.grade} • ${entity.subject} • Total Marks: ${entity.totalMarks} • ${entity.durationMinutes} min",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Exam Paper") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Marking Scheme") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("SLO Map") })
            }

            when (selectedTab) {
                0 -> {
                    parsed.sections.forEach { sec ->
                        ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(sec.sectionTitle, style = MaterialTheme.typography.titleSmall)
                                    Text("${sec.sectionMarks} Marks", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                }
                                sec.questions.forEach { q ->
                                    Text(q, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                    ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Practical Activity", style = MaterialTheme.typography.titleSmall)
                            Text(parsed.practicalActivity, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                1 -> {
                    parsed.markingScheme.forEach { entry ->
                        ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(entry.criterion, style = MaterialTheme.typography.titleSmall)
                                    Text("${entry.marks} Marks", style = MaterialTheme.typography.labelMedium)
                                }
                                Text("SLO: ${entry.sloRef}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                Text(entry.answerSummary, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                else -> {
                    parsed.sloMappingSummary.forEach { slo ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                            Text(slo, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth().padding(14.dp))
                        }
                    }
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
