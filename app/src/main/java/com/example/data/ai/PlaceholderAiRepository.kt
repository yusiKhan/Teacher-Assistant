package com.example.data.ai

import com.example.data.local.ChatMessageEntity
import com.example.data.model.AssessmentRequest
import com.example.data.model.AssessmentSection
import com.example.data.model.GeneratedAssessment
import com.example.data.model.GeneratedLessonPlan
import com.example.data.model.GeneratedQuiz
import com.example.data.model.GeneratedWorksheet
import com.example.data.model.LessonPlanRequest
import com.example.data.model.LessonStepActivity
import com.example.data.model.MarkingSchemeEntry
import com.example.data.model.QuizQuestionItem
import com.example.data.model.QuizRequest
import com.example.data.model.TeachingLevel
import com.example.data.model.WorksheetItem
import com.example.data.model.WorksheetRequest
import kotlinx.coroutines.delay
import kotlin.math.max

/**
 * Placeholder implementation used when Firebase AI Logic is not enabled.
 * Produces structured, clearly labeled sample teaching drafts for review.
 */
class PlaceholderAiRepository : AiRepository {
    override val isUsingPlaceholder: Boolean = true

    override suspend fun generateLessonPlan(request: LessonPlanRequest): Result<GeneratedLessonPlan> {
        delay(450)
        val isUrdu = request.language.equals("Urdu", ignoreCase = true) || request.language == "ur"
        val total = request.durationMinutes.coerceIn(20, 120)
        val warmUpMin = max(5, (total * 0.15).toInt())
        val explainMin = max(10, (total * 0.35).toInt())
        val guidedMin = max(8, (total * 0.25).toInt())
        val checkMin = max(5, total - warmUpMin - explainMin - guidedMin)

        val slos = if (request.selectedSlos.isNotEmpty()) {
            request.selectedSlos
        } else if (isUrdu) {
            listOf("[سیمپل] طلبہ ${request.topic} کے بنیادی تصورات کی وضاحت کر سکیں گے۔")
        } else {
            listOf("[Sample SLO] Students will explain key concepts of ${request.topic} and apply them to classroom examples.")
        }

        val plan = if (isUrdu) {
            GeneratedLessonPlan(
                lessonTitle = "[سیمپل مسودہ] ${request.topic} — ${request.subject}",
                grade = request.grade,
                subject = request.subject,
                topic = request.topic,
                learningObjectives = listOf(
                    request.learningObjectives.ifBlank { "${request.topic} کی بنیادی تعریف اور عملی مثالیں سمجھنا۔" },
                    "${request.grade} کے طلبہ میں تجزیاتی سوچ پیدا کرنا۔"
                ),
                relevantSlos = slos,
                requiredMaterials = request.resourcesAvailable
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .ifEmpty { listOf("وائٹ بورڈ، مارکر، درسی کتاب (${request.curriculum})، فلیش کارڈز") },
                previousKnowledge = "طلبہ سے روزمرہ زندگی کی مثالوں کے ذریعے سابقہ معلومات پر مختصر سوالات پوچھے جائیں گے۔",
                warmUpIntroduction = "دلچسپ سوال یا تصویر دکھا کر ${request.topic} کا تعارف کروائیں اور طلبہ کی توجہ مرکوز کریں۔",
                teachingMethodology = "مباحثہ، بصری نمائش (Demonstration) اور گروپ سرگرمی کا امتزاج۔",
                steps = listOf(
                    LessonStepActivity(
                        phaseTitle = "تعارف اور سابقہ واقفیت",
                        estimatedMinutes = warmUpMin,
                        teacherActivity = "استاد بورڈ پر عنوان لکھ کر دو بنیادی سوالات پوچھیں گے۔",
                        studentActivity = "طلبہ جوڑوں میں سوچ کر اپنے جوابات پیش کریں گے۔"
                    ),
                    LessonStepActivity(
                        phaseTitle = "تصور کی وضاحت",
                        estimatedMinutes = explainMin,
                        teacherActivity = "استاد ${request.chapter} کے حوالے سے ${request.topic} کے اہم نکات مثالوں کے ساتھ بیان کریں گے۔",
                        studentActivity = "طلبہ اہم نکات نوٹ کریں گے اور سوالات پوچھیں گے۔"
                    ),
                    LessonStepActivity(
                        phaseTitle = "رہنمائی کے ساتھ مشق",
                        estimatedMinutes = guidedMin,
                        teacherActivity = "استاد کلاس کو گروپس میں تقسیم کر کے عملی سرگرمی کروائیں گے (${request.abilityLevel} سطح کے مطابق)۔",
                        studentActivity = "طلبہ گروپ میں ورک شیٹ یا سرگرمی مکمل کریں گے۔"
                    ),
                    LessonStepActivity(
                        phaseTitle = "جائزہ اور اختتام",
                        estimatedMinutes = checkMin,
                        teacherActivity = "استاد مختصر زبانی جائزہ لے کر خلاصہ بیان کریں گے۔",
                        studentActivity = "طلبہ ایگزٹ ٹکٹ کے دو سوالات حل کریں گے۔"
                    )
                ),
                differentiatedStrategies = "کمزور طلبہ کے لیے تصویری کارڈز اور تیز رفتار طلبہ کے لیے اضافی تنقیدی سوال شامل کیا گیا ہے۔",
                assessmentQuestions = listOf(
                    "${request.topic} سے کیا مراد ہے؟",
                    "اپنی روزمرہ زندگی سے ${request.topic} کی دو مثالیں دیں۔"
                ),
                formativeAssessment = "دورانِ تدریس زبانی سوالات، تھمب چیک اور مختصر تحریری مشق۔",
                homework = "درسی کتاب کے متعلقہ باب (${request.chapter}) سے تین مختصر سوالات کاپی میں حل کر کے لائیں۔",
                lessonConclusion = "طلبہ کے ساتھ مل کر آج کے تمام اہم نکات کو دو منٹ میں دہرائیں۔",
                teacherReflection = "کیا تمام طلبہ (${request.studentCount ?: 35} طلبہ) نے مقررہ وقت میں سرگرمی مکمل کی؟ اگلے سبق کے لیے بہتری نوٹ کریں۔",
                totalMinutes = total,
                isPlaceholderAi = true,
                verificationNotice = "سیمپل AI مسودہ: لائیو Gemini کے لیے Firebase درکار ہے۔ استعمال سے پہلے نصاب سے تصدیق کریں۔"
            )
        } else {
            GeneratedLessonPlan(
                lessonTitle = "[Sample Draft] ${request.topic} — ${request.subject}",
                grade = request.grade,
                subject = request.subject,
                topic = request.topic,
                learningObjectives = listOf(
                    request.learningObjectives.ifBlank { "Define and explain core principles of ${request.topic} in ${request.subject}." },
                    "Apply understanding of ${request.topic} through guided classroom tasks."
                ),
                relevantSlos = slos,
                requiredMaterials = request.resourcesAvailable
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .ifEmpty { listOf("Whiteboard & markers", "Textbook (${request.curriculum})", "Chart paper / flashcards") },
                previousKnowledge = "Review prior chapter concepts from ${request.chapter.ifBlank { "previous unit" }} using 2 rapid diagnostic questions.",
                warmUpIntroduction = "Begin with a relatable everyday scenario from Pakistani classrooms to spark curiosity about ${request.topic}.",
                teachingMethodology = "Interactive Inquiry + Think-Pair-Share + Guided Practice tailored for ${request.abilityLevel} learners.",
                steps = listOf(
                    LessonStepActivity(
                        phaseTitle = "Warm-Up & Prior Knowledge Check",
                        estimatedMinutes = warmUpMin,
                        teacherActivity = "Display key visual/prompt on the board and ask two diagnostic questions.",
                        studentActivity = "Respond in pairs and share real-life observations."
                    ),
                    LessonStepActivity(
                        phaseTitle = "Direct Instruction & Concept Modeling",
                        estimatedMinutes = explainMin,
                        teacherActivity = "Present ${request.topic} step-by-step using board diagrams and textbook examples.",
                        studentActivity = "Take structured notes and ask clarifying questions."
                    ),
                    LessonStepActivity(
                        phaseTitle = "Guided Group Activity",
                        estimatedMinutes = guidedMin,
                        teacherActivity = "Facilitate small-group tasks (${request.studentCount ?: 35} students) and scaffold struggling pairs.",
                        studentActivity = "Collaborate to complete 3 guided practice prompts."
                    ),
                    LessonStepActivity(
                        phaseTitle = "Formative Check & Wrap-Up",
                        estimatedMinutes = checkMin,
                        teacherActivity = "Conduct exit-ticket check and summarize key takeaways.",
                        studentActivity = "Complete 2 quick check questions before dismissal."
                    )
                ),
                differentiatedStrategies = "Support: Provide bilingual vocabulary cue cards (EN/UR). Extension: Challenge advanced learners with a real-world application problem.",
                assessmentQuestions = listOf(
                    "State the main idea of ${request.topic} in your own words.",
                    "Give two practical examples related to ${request.topic}."
                ),
                formativeAssessment = "Cold-calling, thumbs-up comprehension check, and 2-question exit ticket.",
                homework = "Complete practice exercise from ${request.chapter.ifBlank { request.topic }} and prepare 1 question for tomorrow.",
                lessonConclusion = "Recap the 3 core takeaways and preview the next lesson in ${request.subject}.",
                teacherReflection = "Note which SLOs need reinforcement during the next warm-up session.",
                totalMinutes = total,
                isPlaceholderAi = true,
                verificationNotice = "Sample AI Draft (Firebase disabled). Verify alignment with official ${request.curriculum} textbooks before teaching."
            )
        }
        return Result.success(plan)
    }

    override suspend fun generateWorksheet(request: WorksheetRequest): Result<GeneratedWorksheet> {
        delay(400)
        val isUrdu = request.language.equals("Urdu", ignoreCase = true) || request.language == "ur"
        val types = request.questionTypes.ifEmpty { listOf("MCQs", "Fill in the blanks", "Short questions") }
        val count = request.questionCount.coerceIn(3, 20)

        val items = (1..count).map { index ->
            val qType = types[(index - 1) % types.size]
            if (isUrdu) {
                when {
                    qType.contains("MCQ", true) || qType.contains("کثیر", true) -> WorksheetItem(
                        number = index,
                        questionType = qType,
                        prompt = "[سیمپل] ${request.topic} کے بارے میں درست بیان کون سا ہے؟ (سوال $index)",
                        options = listOf("الف) بنیادی تعریف درست ہے", "ب) صرف جزوی تصور", "ج) غیر متعلقہ مثال", "د) ان میں سے کوئی نہیں"),
                        answer = "الف) بنیادی تعریف درست ہے",
                        marks = 1
                    )
                    qType.contains("True", true) || qType.contains("غلط", true) -> WorksheetItem(
                        number = index,
                        questionType = qType,
                        prompt = "[سیمپل] ${request.topic} کا تعلق ${request.subject} کے باب ${request.chapter} سے ہے۔ (درست / غلط)",
                        options = listOf("درست", "غلط"),
                        answer = "درست",
                        marks = 1
                    )
                    else -> WorksheetItem(
                        number = index,
                        questionType = qType,
                        prompt = "[سیمپل] ${request.topic} کی وضاحت ایک مثال کے ساتھ کریں۔ (مشق $index)",
                        answer = "طلبہ ${request.topic} کی درست تعریف اور کم از کم ایک واضح مثال لکھیں۔",
                        marks = 2
                    )
                }
            } else {
                when {
                    qType.contains("MCQ", true) -> WorksheetItem(
                        number = index,
                        questionType = qType,
                        prompt = "[Sample] Which statement best describes ${request.topic} in ${request.subject}? (Q$index)",
                        options = listOf(
                            "A) Core principle demonstrated in ${request.chapter.ifBlank { request.topic }}",
                            "B) Unrelated observation",
                            "C) Incomplete assumption",
                            "D) None of the above"
                        ),
                        answer = "A) Core principle demonstrated in ${request.chapter.ifBlank { request.topic }}",
                        marks = 1
                    )
                    qType.contains("Fill", true) -> WorksheetItem(
                        number = index,
                        questionType = qType,
                        prompt = "[Sample] Complete the sentence: In ${request.topic}, the primary concept studied is __________.",
                        answer = request.topic,
                        marks = 1
                    )
                    qType.contains("True", true) -> WorksheetItem(
                        number = index,
                        questionType = qType,
                        prompt = "[Sample] True or False: ${request.topic} is a foundational concept in ${request.grade} ${request.subject}.",
                        options = listOf("True", "False"),
                        answer = "True",
                        marks = 1
                    )
                    qType.contains("Match", true) -> WorksheetItem(
                        number = index,
                        questionType = qType,
                        prompt = "[Sample] Match Column A terms from ${request.topic} with Column B definitions:",
                        matchingPairs = listOf("1. Key Term -> Core Definition", "2. Example -> Practical Use"),
                        answer = "1 -> Core Definition; 2 -> Practical Use",
                        marks = 2
                    )
                    else -> WorksheetItem(
                        number = index,
                        questionType = qType,
                        prompt = "[Sample] Explain one key aspect of ${request.topic} (${request.difficulty} level) with an example.",
                        answer = "Award marks for accurate definition of ${request.topic} and one relevant example.",
                        marks = if (qType.contains("Long", true) || qType.contains("Critical", true)) 4 else 2
                    )
                }
            }
        }

        val worksheet = GeneratedWorksheet(
            title = if (isUrdu) "[سیمپل ورک شیٹ] ${request.topic} — ${request.grade}" else "[Sample Worksheet] ${request.topic} — ${request.grade}",
            instructions = if (isUrdu) {
                "ہدایات: تمام سوالات غور سے پڑھیں اور صاف خط میں جواب لکھیں۔ (نوٹ: یہ سیمپل مواد ہے، Firebase AI Logic فعال کر کے لائیو مواد حاصل کریں۔)"
            } else {
                "Instructions: Read each question carefully. Sample placeholder worksheet (${request.difficulty}) — review before printing."
            },
            items = items,
            isPlaceholderAi = true
        )
        return Result.success(worksheet)
    }

    override suspend fun generateQuiz(request: QuizRequest): Result<GeneratedQuiz> {
        delay(380)
        val isUrdu = request.language.equals("Urdu", ignoreCase = true) || request.language == "ur"
        val count = request.questionCount.coerceIn(3, 15)
        val questions = (1..count).map { idx ->
            val multi = idx % 4 == 0
            if (isUrdu) {
                QuizQuestionItem(
                    number = idx,
                    question = "[سیمپل سوال $idx] ${request.topic} (${request.grade} ${request.subject}) کے حوالے سے درست جواب منتخب کریں:",
                    options = listOf(
                        "بنیادی تصور اور اصول",
                        "عملی مثال سے مطابقت",
                        "غلط مفروضہ",
                        "غیر متعلقہ جملہ"
                    ),
                    correctIndices = if (multi) listOf(0, 1) else listOf(0),
                    allowMultiple = multi,
                    explanation = "یہ سوال ${request.topic} کی بنیادی فہم جانچنے کے لیے سیمپل کے طور پر تیار کیا گیا ہے۔"
                )
            } else {
                QuizQuestionItem(
                    number = idx,
                    question = if (multi) {
                        "[Sample Q$idx — Select all that apply] Which statements accurately apply to ${request.topic}?"
                    } else {
                        "[Sample Q$idx] Which option best explains a key concept in ${request.topic} (${request.difficulty})?"
                    },
                    options = listOf(
                        "Direct principle of ${request.topic}",
                        "Classroom application in ${request.subject}",
                        "Unrelated distraction choice",
                        "Contradictory statement"
                    ),
                    correctIndices = if (multi) listOf(0, 1) else listOf(0),
                    allowMultiple = multi,
                    explanation = "Sample explanation: Option A reflects the core idea of ${request.topic} for ${request.grade}."
                )
            }
        }
        return Result.success(
            GeneratedQuiz(
                title = if (isUrdu) "[سیمپل کوئز] ${request.topic}" else "[Sample Quiz] ${request.topic}",
                questions = questions,
                isPlaceholderAi = true
            )
        )
    }

    override suspend fun generateAssessment(request: AssessmentRequest): Result<GeneratedAssessment> {
        delay(420)
        val isUrdu = request.language.equals("Urdu", ignoreCase = true) || request.language == "ur"
        val total = request.totalMarks.coerceIn(10, 100)
        val mcqMarks = (total * 0.3).toInt().coerceAtLeast(3)
        val shortMarks = (total * 0.4).toInt().coerceAtLeast(4)
        val longMarks = (total - mcqMarks - shortMarks).coerceAtLeast(3)

        val slos = request.slos.ifEmpty {
            listOf("SLO-1: Conceptual recall of ${request.topics}", "SLO-2: Applied reasoning in ${request.subject}")
        }

        val assessment = if (isUrdu) {
            GeneratedAssessment(
                title = "[سیمپل ہفتہ وار جائزہ] ${request.weekLabel} — ${request.subject} (${request.grade})",
                sections = listOf(
                    AssessmentSection(
                        sectionTitle = "حصہ اول: معروضی سوالات (MCQs)",
                        sectionMarks = mcqMarks,
                        questions = listOf(
                            "1. ${request.topics} کا بنیادی تصور کون سا ہے؟ (الف / ب / ج / د)",
                            "2. باب ${request.chapters} میں بیان کردہ اہم اصول کی نشاندہی کریں۔"
                        )
                    ),
                    AssessmentSection(
                        sectionTitle = "حصہ دوم: مختصر سوالات",
                        sectionMarks = shortMarks,
                        questions = listOf(
                            "1. ${request.topics} کی مختصر تعریف کریں۔",
                            "2. دو عملی مثالیں تحریر کریں۔"
                        )
                    ),
                    AssessmentSection(
                        sectionTitle = "حصہ سوم: تفصیلی سوالات",
                        sectionMarks = longMarks,
                        questions = listOf(
                            "1. ${request.chapters} کے اہم نکات مثالوں کے ساتھ تفصیل سے بیان کریں۔"
                        )
                    )
                ),
                practicalActivity = "عملی سرگرمی: طلبہ گروپ میں ${request.topics} پر مبنی ایک چارٹ یا ماڈل پیش کریں۔",
                markingScheme = listOf(
                    MarkingSchemeEntry("حصہ اول معروضی", mcqMarks, slos.first(), "ہر درست جواب پر 1 نمبر"),
                    MarkingSchemeEntry("مختصر سوالات", shortMarks, slos.last(), "درست تعریف اور مثال پر مکمل نمبر"),
                    MarkingSchemeEntry("تفصیلی سوال", longMarks, slos.first(), "نکات، وضاحت اور نتیجہ کے مطابق نمبر")
                ),
                sloMappingSummary = slos,
                isPlaceholderAi = true
            )
        } else {
            GeneratedAssessment(
                title = "[Sample Weekly Assessment] ${request.weekLabel} — ${request.subject} (${request.grade})",
                sections = listOf(
                    AssessmentSection(
                        sectionTitle = "Section A: Multiple Choice Questions",
                        sectionMarks = mcqMarks,
                        questions = listOf(
                            "1. Identify the core principle covered under ${request.topics}.",
                            "2. Which concept from ${request.chapters} applies directly to everyday problem-solving?"
                        )
                    ),
                    AssessmentSection(
                        sectionTitle = "Section B: Short Response Questions",
                        sectionMarks = shortMarks,
                        questions = listOf(
                            "1. Define ${request.topics} briefly with one example.",
                            "2. Compare two key ideas from ${request.chapters}."
                        )
                    ),
                    AssessmentSection(
                        sectionTitle = "Section C: Extended / Long Questions",
                        sectionMarks = longMarks,
                        questions = listOf(
                            "1. Explain ${request.topics} in detail and illustrate how it connects to ${request.subject} SLOs."
                        )
                    )
                ),
                practicalActivity = "Practical Task: Students demonstrate ${request.topics} using a labeled classroom diagram or mini experiment.",
                markingScheme = listOf(
                    MarkingSchemeEntry("Section A (Objective)", mcqMarks, slos.first(), "1 mark per correct MCQ response"),
                    MarkingSchemeEntry("Section B (Short Answers)", shortMarks, slos.last(), "1 mark for definition + 1 mark for example"),
                    MarkingSchemeEntry("Section C (Extended)", longMarks, slos.first(), "Concept accuracy (50%), clarity & examples (50%)")
                ),
                sloMappingSummary = slos,
                isPlaceholderAi = true
            )
        }
        return Result.success(assessment)
    }

    override suspend fun sendAssistantMessage(
        level: TeachingLevel,
        language: String,
        history: List<ChatMessageEntity>,
        prompt: String
    ): Result<String> {
        delay(350)
        val isUrdu = language.equals("Urdu", ignoreCase = true) || language == "ur"
        val cleanPrompt = prompt.trim()
        val response = if (isUrdu) {
            """
            [سیمپل AI معاون — ${level.urduLabel}]
            نوٹ: لائیو Gemini جوابات کے لیے Firebase AI Logic فعال کرنا ضروری ہے۔ فی الحال یہ ایک سیمپل تعلیمی تجویز ہے:

            آپ کے سوال "$cleanPrompt" کے لیے تدریسی تجاویز:
            1. سادہ وضاحت: سبق کا آغاز روزمرہ زندگی کی ایک مانوس مثال سے کریں تاکہ ${level.urduLabel} کے طلبہ فوراً جڑ سکیں۔
            2. کلاس روم سرگرمی: طلبہ کو 3 منٹ کی جوڑی دار سرگرمی (Think-Pair-Share) دیں۔
            3. جائزہ: سبق کے آخر میں دو مختصر سوالات کے ذریعے فہم کی جانچ کریں۔
            """.trimIndent()
        } else {
            """
            [Sample AI Assistant — ${level.label}]
            Note: Live Gemini responses require Firebase AI Logic. Below is a structured sample teaching response:

            For your prompt "$cleanPrompt":
            • Simple Explanation (${level.label}): Break the concept into 2 bite-sized ideas anchored in everyday Pakistani classroom examples.
            • Classroom Engagement Activity: Run a 5-minute Think-Pair-Share or quick mini-whiteboard check so every learner participates.
            • Differentiated Support: Provide bilingual (English/Urdu) key terms for emerging readers and an extension question for fast finishers.
            """.trimIndent()
        }
        return Result.success(response)
    }

    override suspend fun translateContent(content: String, targetLanguage: String): Result<String> {
        delay(250)
        return if (targetLanguage.equals("Urdu", true) || targetLanguage == "ur") {
            Result.success("[سیمپل اردو ترجمہ — Firebase AI Logic فعال کرنے پر مکمل ترجمہ دستیاب ہوگا]\n\nموضوع: $content")
        } else {
            Result.success("[Sample English Translation — Enable Firebase AI Logic for full live translation]\n\nContent: $content")
        }
    }
}
