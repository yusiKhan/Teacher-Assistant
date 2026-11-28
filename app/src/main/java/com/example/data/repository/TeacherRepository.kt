package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.ai.AiRepository
import com.example.data.local.*
import com.example.data.model.*
import com.example.data.remote.FirestoreSyncGateway
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.UUID

data class DashboardStats(
    val totalLessonPlans: Int = 0,
    val completedLessons: Int = 0,
    val savedWorksheets: Int = 0,
    val createdQuizzes: Int = 0,
    val upcomingAssessments: Int = 0
)

class TeacherRepository(
    private val db: TeacherAssistantDatabase,
    val prefs: PreferencesManager,
    val aiRepository: AiRepository,
    private val firestoreGateway: FirestoreSyncGateway
) {
    val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val lessonAdapter = moshi.adapter(GeneratedLessonPlan::class.java)
    private val worksheetAdapter = moshi.adapter(GeneratedWorksheet::class.java)
    private val quizAdapter = moshi.adapter(GeneratedQuiz::class.java)
    private val assessmentAdapter = moshi.adapter(GeneratedAssessment::class.java)

    val preferencesFlow: Flow<AppPreferencesState> = prefs.preferencesFlow
    val profileFlow: Flow<TeacherProfileEntity?> = db.teacherProfileDao().observeProfile()
    val lessonPlansFlow: Flow<List<LessonPlanEntity>> = db.lessonPlanDao().observeAll()
    val worksheetsFlow: Flow<List<WorksheetEntity>> = db.worksheetDao().observeAll()
    val quizzesFlow: Flow<List<QuizEntity>> = db.quizDao().observeAllQuizzes()
    val quizAttemptsFlow: Flow<List<QuizAttemptEntity>> = db.quizDao().observeAllAttempts()
    val assessmentsFlow: Flow<List<AssessmentEntity>> = db.assessmentDao().observeAll()
    val classroomsFlow: Flow<List<ClassroomEntity>> = db.classroomDao().observeClassrooms()
    val allStudentsFlow: Flow<List<StudentRecordEntity>> = db.classroomDao().observeAllStudents()
    val plannerTasksFlow: Flow<List<PlannerTaskEntity>> = db.plannerDao().observeTasks()
    val conversationsFlow: Flow<List<ConversationEntity>> = db.assistantDao().observeConversations()
    val curriculumSlosFlow: Flow<List<CurriculumSloEntity>> = db.curriculumDao().observeAllSlos()

    val dashboardStatsFlow: Flow<DashboardStats> = combine(
        lessonPlansFlow,
        worksheetsFlow,
        quizzesFlow,
        assessmentsFlow
    ) { lessons, worksheets, quizzes, assessments ->
        DashboardStats(
            totalLessonPlans = lessons.size,
            completedLessons = lessons.count { it.status == "COMPLETED" },
            savedWorksheets = worksheets.size,
            createdQuizzes = quizzes.size,
            upcomingAssessments = assessments.size
        )
    }

    suspend fun syncFromFirestoreOnSignIn() {
        firestoreGateway.pullUserCollectionsIntoRoom(db)
        val profile = db.teacherProfileDao().getProfileOnce()
        if (profile != null && profile.fullName.isNotBlank()) {
            prefs.setOnboardingCompleted(true)
            prefs.setLanguage(profile.preferredLanguage)
        }
    }

    fun observeStudentsForClass(classroomId: String): Flow<List<StudentRecordEntity>> =
        db.classroomDao().observeStudentsForClass(classroomId)

    fun observeMessages(conversationId: String): Flow<List<ChatMessageEntity>> =
        db.assistantDao().observeMessages(conversationId)

    suspend fun saveTeacherProfile(profile: TeacherProfileEntity, markOnboardingDone: Boolean = true): Result<Unit> {
        db.teacherProfileDao().upsertProfile(profile.copy(updatedAt = System.currentTimeMillis()))
        prefs.setLanguage(profile.preferredLanguage)
        if (markOnboardingDone) {
            prefs.setOnboardingCompleted(true)
        }
        return firestoreGateway.upsertProfile(profile)
    }

    suspend fun ensureStarterCurriculumStructure() {
        if (db.curriculumDao().count() > 0) return
        val starter = listOf(
            CurriculumSloEntity(
                province = "Punjab",
                board = "PCTB / Punjab",
                curriculumName = "Punjab Curriculum / SNC",
                academicYear = "2026-27",
                grade = "Grade 5",
                subject = "General Science",
                chapter = "Human Body",
                topic = "Human Body Systems",
                sloCode = "SAMPLE-SCI-5-01",
                sloDescription = "[Sample Template — Import Verified PCTB/SNC JSON/CSV] Identify major organs of the human respiratory and circulatory systems.",
                referenceSource = "Unverified Template (Import Official File)",
                version = "Template-v1",
                isVerifiedImport = false
            ),
            CurriculumSloEntity(
                province = "Punjab",
                board = "PCTB / Punjab",
                curriculumName = "Punjab Curriculum / SNC",
                academicYear = "2026-27",
                grade = "Grade 5",
                subject = "Mathematics",
                chapter = "Fractions & Decimals",
                topic = "Adding Unlike Fractions",
                sloCode = "SAMPLE-MATH-5-02",
                sloDescription = "[Sample Template — Import Verified PCTB/SNC JSON/CSV] Add and subtract fractions with different denominators using LCM.",
                referenceSource = "Unverified Template (Import Official File)",
                version = "Template-v1",
                isVerifiedImport = false
            ),
            CurriculumSloEntity(
                province = "Punjab",
                board = "PCTB / Punjab",
                curriculumName = "Single National Curriculum (SNC)",
                academicYear = "2026-27",
                grade = "Grade 4",
                subject = "Urdu",
                chapter = "حمد و نعت",
                topic = "نظم کا مرکزی خیال",
                sloCode = "SAMPLE-UR-4-01",
                sloDescription = "[نمونہ ٹیمپلیٹ — تصدیق شدہ نصاب امپورٹ کریں] طلبہ نظم پڑھ کر مرکزی خیال اپنے الفاظ میں بیان کر سکیں۔",
                referenceSource = "Unverified Template (Import Official File)",
                version = "Template-v1",
                isVerifiedImport = false
            )
        )
        db.curriculumDao().insertSlos(starter)
    }

    suspend fun generateAndSaveLessonPlan(request: LessonPlanRequest): Result<LessonPlanEntity> {
        val aiResult = aiRepository.generateLessonPlan(request)
        return aiResult.map { generated ->
            val entity = LessonPlanEntity(
                title = generated.lessonTitle,
                grade = request.grade,
                subject = request.subject,
                topic = request.topic,
                curriculum = request.curriculum,
                chapter = request.chapter,
                durationMinutes = request.durationMinutes,
                language = request.language,
                studentCount = request.studentCount,
                abilityLevel = request.abilityLevel,
                resourcesAvailable = request.resourcesAvailable,
                learningObjectives = request.learningObjectives,
                slosText = request.selectedSlos.joinToString("\n"),
                contentJson = lessonAdapter.toJson(generated),
                status = "READY",
                isPlaceholderAi = generated.isPlaceholderAi
            )
            db.lessonPlanDao().upsert(entity)
            firestoreGateway.saveLessonPlan(entity, isUpdate = false)
            entity
        }
    }

    suspend fun updateLessonPlan(entity: LessonPlanEntity, updatedContent: GeneratedLessonPlan) {
        val updated = entity.copy(
            title = updatedContent.lessonTitle,
            contentJson = lessonAdapter.toJson(updatedContent),
            updatedAt = System.currentTimeMillis()
        )
        db.lessonPlanDao().upsert(updated)
        firestoreGateway.saveLessonPlan(updated, isUpdate = true)
    }

    suspend fun duplicateLessonPlan(entity: LessonPlanEntity) {
        val copy = entity.copy(
            id = UUID.randomUUID().toString(),
            title = "${entity.title} (Copy)",
            status = "READY",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        db.lessonPlanDao().upsert(copy)
        firestoreGateway.saveLessonPlan(copy, isUpdate = false)
    }

    suspend fun toggleLessonCompleted(entity: LessonPlanEntity) {
        val next = if (entity.status == "COMPLETED") "READY" else "COMPLETED"
        db.lessonPlanDao().updateStatus(entity.id, next)
        firestoreGateway.saveLessonPlan(entity.copy(status = next), isUpdate = true)
    }

    suspend fun deleteLessonPlan(id: String) {
        db.lessonPlanDao().deleteById(id)
        firestoreGateway.deleteUserSubdoc("lessonPlans", id)
    }

    fun parseLessonContent(json: String): GeneratedLessonPlan? =
        runCatching { lessonAdapter.fromJson(json) }.getOrNull()

    suspend fun generateAndSaveWorksheet(request: WorksheetRequest): Result<WorksheetEntity> {
        return aiRepository.generateWorksheet(request).map { generated ->
            val entity = WorksheetEntity(
                title = generated.title,
                grade = request.grade,
                subject = request.subject,
                topic = request.topic,
                chapter = request.chapter,
                curriculum = request.curriculum,
                difficulty = request.difficulty,
                language = request.language,
                questionCount = generated.items.size,
                questionTypesCsv = request.questionTypes.joinToString(", "),
                questionsJson = worksheetAdapter.toJson(generated),
                answerKeyJson = generated.items.joinToString("\n") { "${it.number}. ${it.answer}" },
                isPlaceholderAi = generated.isPlaceholderAi
            )
            db.worksheetDao().upsert(entity)
            firestoreGateway.saveWorksheet(entity, isUpdate = false)
            entity
        }
    }

    suspend fun updateWorksheet(entity: WorksheetEntity, updated: GeneratedWorksheet) {
        val next = entity.copy(
            title = updated.title,
            questionsJson = worksheetAdapter.toJson(updated),
            answerKeyJson = updated.items.joinToString("\n") { "${it.number}. ${it.answer}" },
            updatedAt = System.currentTimeMillis()
        )
        db.worksheetDao().upsert(next)
        firestoreGateway.saveWorksheet(next, isUpdate = true)
    }

    suspend fun duplicateWorksheet(entity: WorksheetEntity) {
        val copy = entity.copy(
            id = UUID.randomUUID().toString(),
            title = "${entity.title} (Copy)",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        db.worksheetDao().upsert(copy)
        firestoreGateway.saveWorksheet(copy, isUpdate = false)
    }

    suspend fun deleteWorksheet(id: String) {
        db.worksheetDao().deleteById(id)
        firestoreGateway.deleteUserSubdoc("worksheets", id)
    }

    fun parseWorksheet(json: String): GeneratedWorksheet? =
        runCatching { worksheetAdapter.fromJson(json) }.getOrNull()

    suspend fun generateAndSaveQuiz(request: QuizRequest): Result<QuizEntity> {
        return aiRepository.generateQuiz(request).map { generated ->
            val entity = QuizEntity(
                title = generated.title,
                grade = request.grade,
                subject = request.subject,
                topic = request.topic,
                difficulty = request.difficulty,
                language = request.language,
                timeLimitMinutes = request.timeLimitMinutes,
                questionCount = generated.questions.size,
                questionsJson = quizAdapter.toJson(generated),
                isPlaceholderAi = generated.isPlaceholderAi
            )
            db.quizDao().insertQuiz(entity)
            firestoreGateway.saveQuiz(entity)
            entity
        }
    }

    suspend fun saveQuizAttempt(attempt: QuizAttemptEntity) {
        db.quizDao().insertAttempt(attempt)
        firestoreGateway.saveQuizAttempt(attempt)
    }

    suspend fun deleteQuiz(id: String) {
        db.quizDao().deleteQuizById(id)
        firestoreGateway.deleteUserSubdoc("quizzes", id)
    }

    fun parseQuiz(json: String): GeneratedQuiz? =
        runCatching { quizAdapter.fromJson(json) }.getOrNull()

    suspend fun generateAndSaveAssessment(request: AssessmentRequest): Result<AssessmentEntity> {
        return aiRepository.generateAssessment(request).map { generated ->
            val entity = AssessmentEntity(
                title = generated.title,
                grade = request.grade,
                subject = request.subject,
                chaptersCsv = request.chapters,
                topicsCsv = request.topics,
                slosText = request.slos.joinToString("\n"),
                totalMarks = request.totalMarks,
                durationMinutes = request.durationMinutes,
                language = request.language,
                weekLabel = request.weekLabel,
                paperJson = assessmentAdapter.toJson(generated),
                markingSchemeJson = generated.markingScheme.joinToString("\n") { "${it.criterion}: ${it.marks} marks (${it.sloRef})" },
                isPlaceholderAi = generated.isPlaceholderAi
            )
            db.assessmentDao().upsert(entity)
            firestoreGateway.saveAssessment(entity)
            entity
        }
    }

    suspend fun deleteAssessment(id: String) {
        db.assessmentDao().deleteById(id)
        firestoreGateway.deleteUserSubdoc("assessments", id)
    }

    fun parseAssessment(json: String): GeneratedAssessment? =
        runCatching { assessmentAdapter.fromJson(json) }.getOrNull()

    // Classrooms & Students
    suspend fun saveClassroom(classroom: ClassroomEntity) {
        db.classroomDao().upsertClassroom(classroom)
        firestoreGateway.saveClassroom(classroom)
    }

    suspend fun deleteClassroom(id: String) {
        db.classroomDao().deleteStudentsByClassroom(id)
        db.classroomDao().deleteClassroom(id)
        firestoreGateway.deleteUserSubdoc("classrooms", id)
    }

    suspend fun incrementCompletedLessons(classroomId: String) {
        db.classroomDao().incrementCompletedLessons(classroomId)
        val updated = db.classroomDao().getClassroomById(classroomId)
        if (updated != null) {
            firestoreGateway.updateClassroomCompletedLessons(classroomId, updated.completedLessonsCount)
        }
    }

    suspend fun saveStudent(student: StudentRecordEntity) {
        db.classroomDao().upsertStudent(student)
        firestoreGateway.saveStudent(student)
    }

    suspend fun deleteStudent(id: String) {
        val student = db.classroomDao().getStudentById(id)
        db.classroomDao().deleteStudent(id)
        if (student != null) {
            firestoreGateway.deleteStudentDoc(student.classroomId, id)
        }
    }

    // Planner
    suspend fun savePlannerTask(task: PlannerTaskEntity) {
        db.plannerDao().upsertTask(task)
        firestoreGateway.savePlannerTask(task, isUpdate = false)
    }

    suspend fun togglePlannerTask(task: PlannerTaskEntity) {
        val next = task.copy(isCompleted = !task.isCompleted)
        db.plannerDao().updateTask(next)
        firestoreGateway.savePlannerTask(next, isUpdate = true)
    }

    suspend fun deletePlannerTask(id: String) {
        db.plannerDao().deleteTask(id)
        firestoreGateway.deleteUserSubdoc("plannerTasks", id)
    }

    // AI Assistant
    suspend fun createConversation(title: String, level: TeachingLevel, language: String): ConversationEntity {
        val conv = ConversationEntity(title = title, teachingLevel = level.name, language = language)
        db.assistantDao().upsertConversation(conv)
        firestoreGateway.saveConversation(conv)
        return conv
    }

    suspend fun sendAssistantTurn(
        conversationId: String,
        level: TeachingLevel,
        language: String,
        history: List<ChatMessageEntity>,
        prompt: String
    ): Result<ChatMessageEntity> {
        val userMsg = ChatMessageEntity(
            conversationId = conversationId,
            isFromTeacher = true,
            content = prompt,
            isPlaceholderAi = false
        )
        db.assistantDao().insertMessage(userMsg)
        firestoreGateway.saveChatMessage(userMsg)
        return aiRepository.sendAssistantMessage(level, language, history + userMsg, prompt).map { reply ->
            val aiMsg = ChatMessageEntity(
                conversationId = conversationId,
                isFromTeacher = false,
                content = reply,
                isPlaceholderAi = aiRepository.isUsingPlaceholder
            )
            db.assistantDao().insertMessage(aiMsg)
            firestoreGateway.saveChatMessage(aiMsg)
            aiMsg
        }
    }

    suspend fun deleteConversation(conversationId: String) {
        db.assistantDao().deleteMessagesForConversation(conversationId)
        db.assistantDao().deleteConversation(conversationId)
        firestoreGateway.deleteUserSubdoc("conversations", conversationId)
    }

    // Curriculum & SLO import
    suspend fun saveCurriculumSlo(item: CurriculumSloEntity) {
        db.curriculumDao().upsertSlo(item)
        firestoreGateway.saveCurriculumSlo(item)
    }

    suspend fun deleteCurriculumSlo(id: String) {
        db.curriculumDao().deleteSlo(id)
        firestoreGateway.deleteUserSubdoc("curriculumSlos", id)
    }

    suspend fun importCurriculumFromUri(context: Context, uri: Uri): Result<Int> {
        return runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream)).readText()
            } ?: error("Unable to open selected file.")

            val trimmed = text.trim()
            val imported = mutableListOf<CurriculumSloEntity>()

            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                for (i in 0 until arr.length()) {
                    imported.add(parseJsonSlo(arr.getJSONObject(i)))
                }
            } else if (trimmed.startsWith("{")) {
                val obj = JSONObject(trimmed)
                val arr = obj.optJSONArray("slos") ?: obj.optJSONArray("items") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    imported.add(parseJsonSlo(arr.getJSONObject(i)))
                }
            } else {
                val lines = trimmed.lines().filter { it.isNotBlank() }
                val startIndex = if (lines.firstOrNull()?.contains("sloCode", ignoreCase = true) == true) 1 else 0
                for (i in startIndex until lines.size) {
                    val cols = lines[i].split(",").map { it.trim().removeSurrounding("\"") }
                    if (cols.size >= 10) {
                        imported.add(
                            CurriculumSloEntity(
                                province = cols.getOrElse(0) { "Punjab" },
                                board = cols.getOrElse(1) { "PCTB" },
                                curriculumName = cols.getOrElse(2) { "Punjab Curriculum / SNC" },
                                academicYear = cols.getOrElse(3) { "2026-27" },
                                grade = cols.getOrElse(4) { "Grade 5" },
                                subject = cols.getOrElse(5) { "General Science" },
                                chapter = cols.getOrElse(6) { "" },
                                topic = cols.getOrElse(7) { "" },
                                sloCode = cols.getOrElse(8) { "SLO-$i" },
                                sloDescription = cols.getOrElse(9) { "" },
                                referenceSource = cols.getOrElse(10) { "Teacher/Admin CSV Import" },
                                version = cols.getOrElse(11) { "v1" },
                                isVerifiedImport = true
                            )
                        )
                    }
                }
            }

            require(imported.isNotEmpty()) { "No valid SLO rows found in file." }
            db.curriculumDao().insertSlos(imported)
            imported.forEach { firestoreGateway.saveCurriculumSlo(it) }
            imported.size
        }
    }

    private fun parseJsonSlo(obj: JSONObject): CurriculumSloEntity = CurriculumSloEntity(
        province = obj.optString("province", "Punjab"),
        board = obj.optString("board", "PCTB"),
        curriculumName = obj.optString("curriculumName", "Punjab Curriculum / SNC"),
        academicYear = obj.optString("academicYear", "2026-27"),
        grade = obj.optString("grade", "Grade 5"),
        subject = obj.optString("subject", "General Science"),
        chapter = obj.optString("chapter", ""),
        topic = obj.optString("topic", ""),
        sloCode = obj.optString("sloCode", "SLO"),
        sloDescription = obj.optString("sloDescription", ""),
        referenceSource = obj.optString("referenceSource", "Admin JSON Import"),
        version = obj.optString("version", "v1"),
        isVerifiedImport = true
    )

    suspend fun clearLocalUserCache() {
        db.teacherProfileDao().deleteAllProfiles()
        db.lessonPlanDao().clearAll()
        db.worksheetDao().clearAll()
        db.quizDao().clearQuizzes()
        db.assessmentDao().clearAll()
        db.classroomDao().clearStudents()
        db.classroomDao().clearClassrooms()
        db.plannerDao().clearAll()
        db.assistantDao().clearAllMessages()
        db.assistantDao().clearAllConversations()
    }

    suspend fun logout() {
        clearLocalUserCache()
        prefs.clearSession()
    }

    suspend fun deleteAccountLocally() {
        clearLocalUserCache()
        prefs.resetAll()
    }
}
