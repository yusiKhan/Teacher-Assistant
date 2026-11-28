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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.QuizEntity
import com.example.data.model.GeneratedQuiz
import com.example.data.model.QuizRequest
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.FirebaseAiNoticeBanner
import com.example.ui.components.TeacherTopBar
import com.example.ui.navigation.PakistanEducationCatalog
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.viewmodel.GenerationUiState
import com.example.util.PdfSectionBlock
import com.example.util.rememberAppStrings
import kotlinx.coroutines.delay

@Composable
fun QuizGeneratorScreen(
    generationState: GenerationUiState,
    isUrdu: Boolean,
    onBack: () -> Unit,
    onGenerate: (QuizRequest) -> Unit,
    onCreatedNavigate: (String) -> Unit,
    onClearState: () -> Unit
) {
    val strings = rememberAppStrings(isUrdu)
    var grade by remember { mutableStateOf("Grade 5") }
    var subject by remember { mutableStateOf("General Science") }
    var topic by remember { mutableStateOf("") }
    var countStr by remember { mutableStateOf("5") }
    var difficulty by remember { mutableStateOf("Standard / Grade-Level") }
    var timeLimitStr by remember { mutableStateOf("10") }
    var language by remember { mutableStateOf(if (isUrdu) "Urdu" else "English") }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(generationState) {
        if (generationState is GenerationUiState.Created) {
            val id = generationState.id
            onClearState()
            onCreatedNavigate(id)
        }
    }

    Scaffold(topBar = { TeacherTopBar(strings.createQuiz, onBack = onBack) }) { padding ->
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
                DropdownSelectorField("Class / Grade", grade, PakistanEducationCatalog.grades, { grade = it }, Modifier.weight(1f))
                DropdownSelectorField("Subject", subject, PakistanEducationCatalog.subjects, { subject = it }, Modifier.weight(1f))
            }

            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it; validationError = null },
                label = { Text("Quiz Topic *") },
                modifier = Modifier.fillMaxWidth().testTag("quiz_topic_input"),
                shape = RoundedCornerShape(14.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = countStr,
                    onValueChange = { countStr = it.filter(Char::isDigit) },
                    label = { Text("Questions (3–15)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = timeLimitStr,
                    onValueChange = { timeLimitStr = it.filter(Char::isDigit) },
                    label = { Text("Time Limit (min)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownSelectorField("Difficulty", difficulty, PakistanEducationCatalog.difficulties, { difficulty = it }, Modifier.weight(1f))
                DropdownSelectorField("Language", language, PakistanEducationCatalog.languages, { language = it }, Modifier.weight(1f))
            }

            if (validationError != null) {
                Text(validationError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    if (topic.isBlank()) {
                        validationError = "Please enter a quiz topic."
                    } else {
                        onGenerate(
                            QuizRequest(
                                grade = grade,
                                subject = subject,
                                topic = topic.trim(),
                                questionCount = countStr.toIntOrNull()?.coerceIn(3, 15) ?: 5,
                                difficulty = difficulty,
                                timeLimitMinutes = timeLimitStr.toIntOrNull()?.coerceIn(2, 60) ?: 10,
                                language = language
                            )
                        )
                    }
                },
                enabled = generationState !is GenerationUiState.Loading,
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("quiz_generate_btn"),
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
fun QuizDetailScreen(
    quiz: QuizEntity?,
    parsed: GeneratedQuiz?,
    attempts: List<QuizAttemptEntity>,
    isUrdu: Boolean,
    onBack: () -> Unit,
    onRecordAttempt: (QuizEntity, Int, Int, Int, String) -> Unit,
    onDeleteQuiz: (String) -> Unit,
    onExportPdf: (title: String, meta: String, isUrduDoc: Boolean, sections: List<PdfSectionBlock>) -> Unit
) {
    val strings = rememberAppStrings(isUrdu)
    var practiceActive by remember { mutableStateOf(false) }
    var quizSubmitted by remember { mutableStateOf(false) }
    var teacherKeyUnlocked by remember { mutableStateOf(false) }
    var selectedAnswers by remember { mutableStateOf<Map<Int, Set<Int>>>(emptyMap()) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    if (quiz == null || parsed == null) {
        Scaffold(topBar = { TeacherTopBar("Quiz", onBack = onBack) }) { p ->
            Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) {
                Text("Quiz not found.")
            }
        }
        return
    }

    LaunchedEffect(practiceActive, quizSubmitted) {
        if (practiceActive && !quizSubmitted) {
            while (true) {
                delay(1000)
                elapsedSeconds++
            }
        }
    }

    val isUrduDoc = quiz.language.equals("Urdu", true) || quiz.language == "ur"
    val quizAttempts = remember(attempts, quiz.id) { attempts.filter { it.quizId == quiz.id } }

    fun submitPractice() {
        val correctCount = parsed.questions.count { q ->
            val picked = selectedAnswers[q.number].orEmpty()
            picked == q.correctIndices.toSet()
        }
        quizSubmitted = true
        onRecordAttempt(
            quiz,
            correctCount,
            parsed.questions.size,
            elapsedSeconds,
            selectedAnswers.toString()
        )
    }

    Scaffold(
        topBar = {
            TeacherTopBar(
                title = if (practiceActive) "Student Practice Mode" else "Quiz Preview",
                onBack = onBack,
                actions = {
                    if (!practiceActive) {
                        IconButton(onClick = {
                            val sections = listOf(
                                PdfSectionBlock(
                                    "Quiz Questions",
                                    parsed.questions.joinToString("\n\n") { q ->
                                        "${q.number}. ${q.question}\n" + q.options.mapIndexed { i, opt -> "   ${'A' + i}) $opt" }.joinToString("\n")
                                    }
                                ),
                                PdfSectionBlock(
                                    "Teacher Answer Key",
                                    parsed.questions.joinToString("\n") { q ->
                                        "${q.number}. ${q.correctIndices.joinToString { ('A' + it).toString() }} — ${q.explanation}"
                                    }
                                )
                            )
                            onExportPdf(parsed.title, "${quiz.grade} • ${quiz.subject} • ${quiz.timeLimitMinutes} min", isUrduDoc, sections)
                        }) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = strings.exportPdf)
                        }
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
                "${quiz.grade} • ${quiz.subject} • ${quiz.questionCount} questions • ${quiz.timeLimitMinutes} min",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!practiceActive) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            practiceActive = true
                            quizSubmitted = false
                            selectedAnswers = emptyMap()
                            elapsedSeconds = 0
                            teacherKeyUnlocked = false
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("quiz_start_practice_btn")
                    ) {
                        Icon(Icons.Outlined.PlayArrow, null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.startPracticeQuiz)
                    }
                    OutlinedButton(
                        onClick = { teacherKeyUnlocked = !teacherKeyUnlocked },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(if (teacherKeyUnlocked) "Hide Key" else "Teacher Key")
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Student Mode (Key locked until submit)", style = MaterialTheme.typography.labelMedium)
                        Text("${elapsedSeconds / 60}m ${elapsedSeconds % 60}s", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (quizSubmitted) {
                val correct = parsed.questions.count { selectedAnswers[it.number].orEmpty() == it.correctIndices.toSet() }
                val pct = if (parsed.questions.isNotEmpty()) (correct * 100) / parsed.questions.size else 0
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SuccessGreenContainer
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Result Summary: $correct / ${parsed.questions.size} ($pct%)", style = MaterialTheme.typography.titleMedium, color = SuccessGreen)
                        Text("Time taken: ${elapsedSeconds}s • Attempt saved to history.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            parsed.questions.forEach { q ->
                val picked = selectedAnswers[q.number].orEmpty()
                ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Q${q.number}. ${q.question}", style = MaterialTheme.typography.titleSmall)
                        q.options.forEachIndexed { idx, opt ->
                            val isSelected = idx in picked
                            val showKey = (!practiceActive && teacherKeyUnlocked) || quizSubmitted
                            val isCorrect = idx in q.correctIndices
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (q.allowMultiple) {
                                    Checkbox(
                                        checked = isSelected,
                                        enabled = practiceActive && !quizSubmitted,
                                        onCheckedChange = { checked ->
                                            val next = if (checked) picked + idx else picked - idx
                                            selectedAnswers = selectedAnswers + (q.number to next)
                                        }
                                    )
                                } else {
                                    RadioButton(
                                        selected = isSelected,
                                        enabled = practiceActive && !quizSubmitted,
                                        onClick = {
                                            selectedAnswers = selectedAnswers + (q.number to setOf(idx))
                                        }
                                    )
                                }
                                Text(
                                    text = "${'A' + idx}) $opt" + if (showKey && isCorrect) "  ✓" else "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (showKey && isCorrect) SuccessGreen else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        if ((!practiceActive && teacherKeyUnlocked) || quizSubmitted) {
                            Text(
                                text = "Explanation: ${q.explanation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            if (practiceActive && !quizSubmitted) {
                Button(
                    onClick = { submitPractice() },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("quiz_submit_btn")
                ) { Text("Submit & Score Quiz") }
            } else if (practiceActive && quizSubmitted) {
                OutlinedButton(
                    onClick = { practiceActive = false },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Exit Practice Mode") }
            }

            if (quizAttempts.isNotEmpty()) {
                Text("Recent Attempts (${quizAttempts.size})", style = MaterialTheme.typography.titleMedium)
                quizAttempts.take(5).forEach { att ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${att.correctCount}/${att.totalQuestions} correct", style = MaterialTheme.typography.bodyMedium)
                            Text("${att.score}% • ${att.timeTakenSeconds}s", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            if (!practiceActive) {
                TextButton(
                    onClick = {
                        onDeleteQuiz(quiz.id)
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
