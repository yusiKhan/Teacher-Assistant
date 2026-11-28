package com.example.data.ai

import android.util.Log
import com.example.data.local.ChatMessageEntity
import com.example.data.model.*
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAiRepo"
private const val AI_TIMEOUT_MS = 60_000L

class GeminiAiRepository : AiRepository {
    override val isUsingPlaceholder: Boolean = false

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val lessonAdapter = moshi.adapter(GeneratedLessonPlan::class.java)
    private val worksheetAdapter = moshi.adapter(GeneratedWorksheet::class.java)
    private val quizAdapter = moshi.adapter(GeneratedQuiz::class.java)
    private val assessmentAdapter = moshi.adapter(GeneratedAssessment::class.java)

    private val lessonPlanSchema = Schema.obj(
        properties = mapOf(
            "lessonTitle" to Schema.string("Clear lesson title"),
            "grade" to Schema.string("Grade level"),
            "subject" to Schema.string("Subject name"),
            "topic" to Schema.string("Topic name"),
            "learningObjectives" to Schema.array(Schema.string(), "List of learning objectives"),
            "relevantSlos" to Schema.array(Schema.string(), "Relevant Student Learning Outcomes"),
            "requiredMaterials" to Schema.array(Schema.string(), "Teaching materials needed"),
            "previousKnowledge" to Schema.string("Prior knowledge check"),
            "warmUpIntroduction" to Schema.string("Engaging warm-up activity"),
            "teachingMethodology" to Schema.string("Teaching pedagogy and strategy"),
            "steps" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "phaseTitle" to Schema.string(),
                        "estimatedMinutes" to Schema.integer(),
                        "teacherActivity" to Schema.string(),
                        "studentActivity" to Schema.string()
                    )
                ),
                "Step-by-step classroom phases matching total duration"
            ),
            "differentiatedStrategies" to Schema.string("Support for struggling and advanced learners"),
            "assessmentQuestions" to Schema.array(Schema.string(), "Oral or written check questions"),
            "formativeAssessment" to Schema.string("Formative check method"),
            "homework" to Schema.string("Homework assignment"),
            "lessonConclusion" to Schema.string("Lesson wrap-up"),
            "teacherReflection" to Schema.string("Post-lesson reflection prompt"),
            "totalMinutes" to Schema.integer("Total lesson duration in minutes"),
            "verificationNotice" to Schema.string("Curriculum review notice")
        )
    )

    private val worksheetSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(),
            "instructions" to Schema.string(),
            "items" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "number" to Schema.integer(),
                        "questionType" to Schema.string(),
                        "prompt" to Schema.string(),
                        "options" to Schema.array(Schema.string()),
                        "matchingPairs" to Schema.array(Schema.string()),
                        "answer" to Schema.string(),
                        "marks" to Schema.integer()
                    ),
                    optionalProperties = listOf("options", "matchingPairs")
                )
            )
        )
    )

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(),
            "questions" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "number" to Schema.integer(),
                        "question" to Schema.string(),
                        "options" to Schema.array(Schema.string()),
                        "correctIndices" to Schema.array(Schema.integer()),
                        "allowMultiple" to Schema.boolean(),
                        "explanation" to Schema.string()
                    )
                )
            )
        )
    )

    private val assessmentSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(),
            "sections" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "sectionTitle" to Schema.string(),
                        "sectionMarks" to Schema.integer(),
                        "questions" to Schema.array(Schema.string())
                    )
                )
            ),
            "practicalActivity" to Schema.string(),
            "markingScheme" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "criterion" to Schema.string(),
                        "marks" to Schema.integer(),
                        "sloRef" to Schema.string(),
                        "answerSummary" to Schema.string()
                    )
                )
            ),
            "sloMappingSummary" to Schema.array(Schema.string())
        )
    )

    private val lessonModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = lessonPlanSchema
            }
        )
    }

    private val worksheetModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = worksheetSchema
            }
        )
    }

    private val quizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
            }
        )
    }

    private val assessmentModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = assessmentSchema
            }
        )
    }

    private val assistantModel by lazy {
        Firebase.ai.generativeModel(modelName = "gemini-3.8-flash")
    }

    override suspend fun generateLessonPlan(request: LessonPlanRequest): Result<GeneratedLessonPlan> {
        return runAiCall("lesson plan") {
            val prompt = """
                You are an expert Pakistani school educator specializing in ${request.curriculum}.
                Generate a complete, practical classroom lesson plan in ${request.language}.
                Grade: ${request.grade}
                Subject: ${request.subject}
                Chapter: ${request.chapter}
                Topic: ${request.topic}
                Duration: ${request.durationMinutes} minutes (ensure step minutes add up to ${request.durationMinutes})
                Students: ${request.studentCount ?: 35}, Ability Level: ${request.abilityLevel}
                Available Resources: ${request.resourcesAvailable}
                Learning Objectives: ${request.learningObjectives}
                SLOs: ${request.selectedSlos.joinToString("; ").ifBlank { "Align appropriately with ${request.grade} ${request.subject}" }}
                IMPORTANT: Do NOT claim official government approval; set verificationNotice to remind the teacher to verify against their official textbook and SLOs.
            """.trimIndent()

            val response = withTimeout(AI_TIMEOUT_MS) { lessonModel.generateContent(prompt) }
            val json = response.text ?: error("Gemini returned an empty lesson plan response.")
            val parsed = lessonAdapter.fromJson(json) ?: error("Unable to parse lesson plan JSON.")
            parsed.copy(isPlaceholderAi = false)
        }
    }

    override suspend fun generateWorksheet(request: WorksheetRequest): Result<GeneratedWorksheet> {
        return runAiCall("worksheet") {
            val prompt = """
                Create an age-appropriate classroom worksheet in ${request.language} for ${request.curriculum}.
                Grade: ${request.grade}, Subject: ${request.subject}, Chapter: ${request.chapter}, Topic: ${request.topic}
                Difficulty: ${request.difficulty}, Number of questions: ${request.questionCount}
                Include these question types: ${request.questionTypes.joinToString(", ")}.
                Provide accurate answers for every item.
            """.trimIndent()

            val response = withTimeout(AI_TIMEOUT_MS) { worksheetModel.generateContent(prompt) }
            val json = response.text ?: error("Gemini returned an empty worksheet response.")
            val parsed = worksheetAdapter.fromJson(json) ?: error("Unable to parse worksheet JSON.")
            parsed.copy(isPlaceholderAi = false)
        }
    }

    override suspend fun generateQuiz(request: QuizRequest): Result<GeneratedQuiz> {
        return runAiCall("quiz") {
            val prompt = """
                Create an interactive MCQ quiz in ${request.language}.
                Grade: ${request.grade}, Subject: ${request.subject}, Topic: ${request.topic}
                Difficulty: ${request.difficulty}, Number of questions: ${request.questionCount}, Time Limit: ${request.timeLimitMinutes} minutes.
                Each question should have 4 options and 0-based correctIndices (allowMultiple = true only when multiple options are correct).
            """.trimIndent()

            val response = withTimeout(AI_TIMEOUT_MS) { quizModel.generateContent(prompt) }
            val json = response.text ?: error("Gemini returned an empty quiz response.")
            val parsed = quizAdapter.fromJson(json) ?: error("Unable to parse quiz JSON.")
            parsed.copy(isPlaceholderAi = false)
        }
    }

    override suspend fun generateAssessment(request: AssessmentRequest): Result<GeneratedAssessment> {
        return runAiCall("assessment") {
            val prompt = """
                Create a printable weekly examination paper in ${request.language} aligned with Pakistan school standards.
                Week: ${request.weekLabel}, Grade: ${request.grade}, Subject: ${request.subject}
                Chapters: ${request.chapters}, Topics: ${request.topics}
                SLOs: ${request.slos.joinToString("; ")}
                Total Marks: ${request.totalMarks}, Duration: ${request.durationMinutes} minutes.
                Include MCQs, Short Questions, Long Questions, a Practical Activity, complete Marking Scheme summing to ${request.totalMarks}, and SLO Mapping.
            """.trimIndent()

            val response = withTimeout(AI_TIMEOUT_MS) { assessmentModel.generateContent(prompt) }
            val json = response.text ?: error("Gemini returned an empty assessment response.")
            val parsed = assessmentAdapter.fromJson(json) ?: error("Unable to parse assessment JSON.")
            parsed.copy(isPlaceholderAi = false)
        }
    }

    override suspend fun sendAssistantMessage(
        level: TeachingLevel,
        language: String,
        history: List<ChatMessageEntity>,
        prompt: String
    ): Result<String> {
        return runAiCall("assistant chat") {
            val langName = if (language.equals("ur", true) || language.equals("Urdu", true)) "Urdu" else "English"
            val systemContext = """
                You are an expert AI Teaching Assistant for Pakistani school teachers (${level.label}).
                Respond clearly in $langName (or bilingual English/Urdu when translating).
                Help with concept explanations, classroom engagement, differentiated instruction, parent drafts, and teaching notes.
                Remind teachers to verify curriculum alignment when appropriate.
            """.trimIndent()

            val chatHistory = listOf(
                content("user") { text(systemContext) },
                content("model") { text("Understood. I am ready to assist with ${level.label} teaching in $langName.") }
            ) + history.takeLast(12).map { msg ->
                content(if (msg.isFromTeacher) "user" else "model") { text(msg.content) }
            }

            val chat = assistantModel.startChat(history = chatHistory)
            val response = withTimeout(AI_TIMEOUT_MS) { chat.sendMessage(prompt) }
            response.text?.takeIf { it.isNotBlank() } ?: error("Assistant returned an empty response.")
        }
    }

    override suspend fun translateContent(content: String, targetLanguage: String): Result<String> {
        return runAiCall("translation") {
            val response = withTimeout(AI_TIMEOUT_MS) {
                assistantModel.generateContent("Translate the following educational text accurately into $targetLanguage:\n\n$content")
            }
            response.text?.takeIf { it.isNotBlank() } ?: error("Empty translation response.")
        }
    }

    private inline fun <T> runAiCall(label: String, block: () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini $label timed out", e)
            Result.failure(Exception("AI $label generation timed out after 60 seconds. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini $label failed", e)
            Result.failure(Exception(e.localizedMessage ?: "AI $label generation failed."))
        }
    }
}
