package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LessonPlanRequest(
    val grade: String,
    val subject: String,
    val topic: String,
    val curriculum: String,
    val chapter: String,
    val durationMinutes: Int,
    val language: String, // "English" or "Urdu"
    val studentCount: Int?,
    val abilityLevel: String,
    val resourcesAvailable: String,
    val learningObjectives: String,
    val selectedSlos: List<String>
)

@JsonClass(generateAdapter = true)
data class LessonStepActivity(
    val phaseTitle: String,
    val estimatedMinutes: Int,
    val teacherActivity: String,
    val studentActivity: String
)

@JsonClass(generateAdapter = true)
data class GeneratedLessonPlan(
    val lessonTitle: String,
    val grade: String,
    val subject: String,
    val topic: String,
    val learningObjectives: List<String>,
    val relevantSlos: List<String>,
    val requiredMaterials: List<String>,
    val previousKnowledge: String,
    val warmUpIntroduction: String,
    val teachingMethodology: String,
    val steps: List<LessonStepActivity>,
    val differentiatedStrategies: String,
    val assessmentQuestions: List<String>,
    val formativeAssessment: String,
    val homework: String,
    val lessonConclusion: String,
    val teacherReflection: String,
    val totalMinutes: Int,
    val isPlaceholderAi: Boolean = true,
    val verificationNotice: String = ""
)

@JsonClass(generateAdapter = true)
data class WorksheetRequest(
    val grade: String,
    val subject: String,
    val topic: String,
    val chapter: String,
    val curriculum: String,
    val difficulty: String,
    val language: String,
    val questionCount: Int,
    val questionTypes: List<String>
)

@JsonClass(generateAdapter = true)
data class WorksheetItem(
    val number: Int,
    val questionType: String,
    val prompt: String,
    val options: List<String> = emptyList(),
    val matchingPairs: List<String> = emptyList(),
    val answer: String,
    val marks: Int = 1
)

@JsonClass(generateAdapter = true)
data class GeneratedWorksheet(
    val title: String,
    val instructions: String,
    val items: List<WorksheetItem>,
    val isPlaceholderAi: Boolean = true
)

@JsonClass(generateAdapter = true)
data class QuizRequest(
    val grade: String,
    val subject: String,
    val topic: String,
    val questionCount: Int,
    val difficulty: String,
    val timeLimitMinutes: Int,
    val language: String
)

@JsonClass(generateAdapter = true)
data class QuizQuestionItem(
    val number: Int,
    val question: String,
    val options: List<String>,
    val correctIndices: List<Int>,
    val allowMultiple: Boolean = false,
    val explanation: String
)

@JsonClass(generateAdapter = true)
data class GeneratedQuiz(
    val title: String,
    val questions: List<QuizQuestionItem>,
    val isPlaceholderAi: Boolean = true
)

@JsonClass(generateAdapter = true)
data class AssessmentRequest(
    val grade: String,
    val subject: String,
    val chapters: String,
    val topics: String,
    val slos: List<String>,
    val totalMarks: Int,
    val durationMinutes: Int,
    val language: String,
    val weekLabel: String
)

@JsonClass(generateAdapter = true)
data class AssessmentSection(
    val sectionTitle: String,
    val sectionMarks: Int,
    val questions: List<String>
)

@JsonClass(generateAdapter = true)
data class MarkingSchemeEntry(
    val criterion: String,
    val marks: Int,
    val sloRef: String,
    val answerSummary: String
)

@JsonClass(generateAdapter = true)
data class GeneratedAssessment(
    val title: String,
    val sections: List<AssessmentSection>,
    val practicalActivity: String,
    val markingScheme: List<MarkingSchemeEntry>,
    val sloMappingSummary: List<String>,
    val isPlaceholderAi: Boolean = true
)

enum class TeachingLevel(val label: String, val urduLabel: String) {
    PRIMARY("Primary (1-5)", "پرائمری (1 تا 5)"),
    ELEMENTARY("Elementary (6-8)", "ایلیمنٹری (6 تا 8)"),
    SECONDARY("Secondary (9-10)", "سیکنڈری (9 تا 10)")
}
