package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GeminiAiRepository
import com.example.data.local.*
import com.example.data.model.*
import com.example.data.remote.FirestoreProvider
import com.example.data.remote.FirestoreSyncGateway
import com.example.data.repository.DashboardStats
import com.example.data.repository.TeacherRepository
import com.example.ui.theme.AppThemeMode
import com.example.util.PdfExportManager
import com.example.util.PdfSectionBlock
import com.example.util.ReminderScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data object Loading : GenerationUiState
    data class Created(val id: String, val message: String) : GenerationUiState
    data class Error(val message: String) : GenerationUiState
}

class MainViewModel(
    val repository: TeacherRepository
) : ViewModel() {

    val preferences: StateFlow<AppPreferencesState> = repository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferencesState())

    val profile: StateFlow<TeacherProfileEntity?> = repository.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val dashboardStats: StateFlow<DashboardStats> = repository.dashboardStatsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    val lessonPlans: StateFlow<List<LessonPlanEntity>> = repository.lessonPlansFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val worksheets: StateFlow<List<WorksheetEntity>> = repository.worksheetsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quizzes: StateFlow<List<QuizEntity>> = repository.quizzesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quizAttempts: StateFlow<List<QuizAttemptEntity>> = repository.quizAttemptsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val assessments: StateFlow<List<AssessmentEntity>> = repository.assessmentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val classrooms: StateFlow<List<ClassroomEntity>> = repository.classroomsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStudents: StateFlow<List<StudentRecordEntity>> = repository.allStudentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val plannerTasks: StateFlow<List<PlannerTaskEntity>> = repository.plannerTasksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val conversations: StateFlow<List<ConversationEntity>> = repository.conversationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val curriculumSlos: StateFlow<List<CurriculumSloEntity>> = repository.curriculumSlosFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _generationState = MutableStateFlow<GenerationUiState>(GenerationUiState.Idle)
    val generationState: StateFlow<GenerationUiState> = _generationState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isInitialSyncing = MutableStateFlow(true)
    val isInitialSyncing: StateFlow<Boolean> = _isInitialSyncing.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                repository.ensureStarterCurriculumStructure()
                repository.syncFromFirestoreOnSignIn()
            } finally {
                _isInitialSyncing.value = false
            }
        }
    }

    fun clearGenerationState() {
        _generationState.value = GenerationUiState.Idle
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun showStatusMessage(message: String) {
        _statusBanner.value = message
    }

    fun grantRewardCredits(amount: Int, isUrdu: Boolean, showBanner: Boolean = true) {
        viewModelScope.launch {
            repository.prefs.addBonusCredits(amount)
            if (showBanner) {
                notifyRewardUnlocked(amount, isUrdu)
            }
        }
    }

    fun notifyRewardUnlocked(amount: Int, isUrdu: Boolean) {
        _statusBanner.value = if (isUrdu) {
            "+$amount اضافی اے آئی کریڈٹس شامل کر دیے گئے!"
        } else {
            "+$amount Bonus AI Credits unlocked!"
        }
    }

    fun saveProfile(profileEntity: TeacherProfileEntity, markOnboardingDone: Boolean = true) {
        viewModelScope.launch {
            val uid = Firebase.auth.currentUser?.uid ?: profileEntity.id
            val result = repository.saveTeacherProfile(profileEntity.copy(id = uid), markOnboardingDone)
            _statusBanner.value = if (result.isSuccess) {
                "Teacher profile saved to cloud & local cache."
            } else {
                "Saved locally. Cloud sync error: ${result.exceptionOrNull()?.localizedMessage}"
            }
        }
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch {
            repository.prefs.setLanguage(lang)
            profile.value?.let {
                repository.saveTeacherProfile(it.copy(preferredLanguage = lang), markOnboardingDone = true)
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { repository.prefs.setThemeMode(mode) }
    }

    fun updateReminders(context: Context, daily: Boolean, weekly: Boolean, hour: Int = 19, minute: Int = 0) {
        viewModelScope.launch {
            repository.prefs.setDailyReminder(daily, hour, minute)
            repository.prefs.setWeeklyReminder(weekly)
            ReminderScheduler.scheduleDailyReminder(context, daily, hour, minute)
            ReminderScheduler.scheduleWeeklyReminder(context, weekly)
            _statusBanner.value = "Notification preferences updated."
        }
    }

    fun generateLessonPlan(request: LessonPlanRequest) {
        viewModelScope.launch {
            _generationState.value = GenerationUiState.Loading
            try {
                val result = repository.generateAndSaveLessonPlan(request)
                result.onSuccess { saved ->
                    _generationState.value = GenerationUiState.Created(saved.id, "Lesson plan generated and saved.")
                }.onFailure { err ->
                    _generationState.value = GenerationUiState.Error(err.localizedMessage ?: "Failed to generate lesson plan.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _generationState.value = GenerationUiState.Error(e.localizedMessage ?: "Unexpected error.")
            }
        }
    }

    fun updateLessonPlan(entity: LessonPlanEntity, updated: GeneratedLessonPlan) {
        viewModelScope.launch {
            repository.updateLessonPlan(entity, updated)
            _statusBanner.value = "Lesson plan updated."
        }
    }

    fun duplicateLessonPlan(entity: LessonPlanEntity) {
        viewModelScope.launch {
            repository.duplicateLessonPlan(entity)
            _statusBanner.value = "Lesson plan duplicated."
        }
    }

    fun toggleLessonCompleted(entity: LessonPlanEntity) {
        viewModelScope.launch {
            repository.toggleLessonCompleted(entity)
        }
    }

    fun deleteLessonPlan(id: String) {
        viewModelScope.launch {
            repository.deleteLessonPlan(id)
            _statusBanner.value = "Lesson plan deleted."
        }
    }

    fun generateWorksheet(request: WorksheetRequest) {
        viewModelScope.launch {
            _generationState.value = GenerationUiState.Loading
            repository.generateAndSaveWorksheet(request)
                .onSuccess { saved ->
                    _generationState.value = GenerationUiState.Created(saved.id, "Worksheet generated and saved.")
                }
                .onFailure { err ->
                    _generationState.value = GenerationUiState.Error(err.localizedMessage ?: "Worksheet generation failed.")
                }
        }
    }

    fun updateWorksheet(entity: WorksheetEntity, updated: GeneratedWorksheet) {
        viewModelScope.launch {
            repository.updateWorksheet(entity, updated)
            _statusBanner.value = "Worksheet changes saved."
        }
    }

    fun duplicateWorksheet(entity: WorksheetEntity) {
        viewModelScope.launch {
            repository.duplicateWorksheet(entity)
            _statusBanner.value = "Worksheet duplicated."
        }
    }

    fun deleteWorksheet(id: String) {
        viewModelScope.launch {
            repository.deleteWorksheet(id)
            _statusBanner.value = "Worksheet deleted."
        }
    }

    fun generateQuiz(request: QuizRequest) {
        viewModelScope.launch {
            _generationState.value = GenerationUiState.Loading
            repository.generateAndSaveQuiz(request)
                .onSuccess { saved ->
                    _generationState.value = GenerationUiState.Created(saved.id, "Quiz generated and saved.")
                }
                .onFailure { err ->
                    _generationState.value = GenerationUiState.Error(err.localizedMessage ?: "Quiz generation failed.")
                }
        }
    }

    fun recordQuizAttempt(quiz: QuizEntity, correctCount: Int, totalQuestions: Int, timeTakenSeconds: Int, answersSummary: String) {
        viewModelScope.launch {
            val scorePercent = if (totalQuestions > 0) (correctCount * 100) / totalQuestions else 0
            repository.saveQuizAttempt(
                QuizAttemptEntity(
                    quizId = quiz.id,
                    quizTitle = quiz.title,
                    score = scorePercent,
                    totalQuestions = totalQuestions,
                    correctCount = correctCount,
                    timeTakenSeconds = timeTakenSeconds,
                    answersJson = answersSummary
                )
            )
            _statusBanner.value = "Quiz attempt saved ($scorePercent%)."
        }
    }

    fun deleteQuiz(id: String) {
        viewModelScope.launch {
            repository.deleteQuiz(id)
            _statusBanner.value = "Quiz deleted."
        }
    }

    fun generateAssessment(request: AssessmentRequest) {
        viewModelScope.launch {
            _generationState.value = GenerationUiState.Loading
            repository.generateAndSaveAssessment(request)
                .onSuccess { saved ->
                    _generationState.value = GenerationUiState.Created(saved.id, "Weekly assessment generated and saved.")
                }
                .onFailure { err ->
                    _generationState.value = GenerationUiState.Error(err.localizedMessage ?: "Assessment generation failed.")
                }
        }
    }

    fun deleteAssessment(id: String) {
        viewModelScope.launch {
            repository.deleteAssessment(id)
            _statusBanner.value = "Assessment deleted."
        }
    }

    // Classrooms & Students
    fun saveClassroom(className: String, grade: String, subjectsCsv: String) {
        viewModelScope.launch {
            repository.saveClassroom(ClassroomEntity(className = className.trim(), grade = grade, subjectsCsv = subjectsCsv))
            _statusBanner.value = "Class saved."
        }
    }

    fun markClassLessonCompleted(classroomId: String) {
        viewModelScope.launch { repository.incrementCompletedLessons(classroomId) }
    }

    fun deleteClassroom(id: String) {
        viewModelScope.launch { repository.deleteClassroom(id) }
    }

    fun saveStudent(classroomId: String, name: String, rollNo: String, grade: String, score: Int, remarks: String) {
        viewModelScope.launch {
            repository.saveStudent(
                StudentRecordEntity(
                    classroomId = classroomId,
                    studentName = name.trim(),
                    rollNumber = rollNo.trim(),
                    grade = grade,
                    latestAssessmentScore = score.coerceIn(0, 100),
                    remarks = remarks.trim()
                )
            )
            _statusBanner.value = "Student record saved."
        }
    }

    fun deleteStudent(id: String) {
        viewModelScope.launch { repository.deleteStudent(id) }
    }

    // Planner
    fun addPlannerTask(day: String, title: String, grade: String, subject: String, timeSlot: String) {
        viewModelScope.launch {
            repository.savePlannerTask(
                PlannerTaskEntity(
                    dayOfWeek = day,
                    title = title.trim(),
                    grade = grade,
                    subject = subject,
                    timeSlot = timeSlot.ifBlank { "09:00 AM" }
                )
            )
        }
    }

    fun togglePlannerTask(task: PlannerTaskEntity) {
        viewModelScope.launch { repository.togglePlannerTask(task) }
    }

    fun deletePlannerTask(id: String) {
        viewModelScope.launch { repository.deletePlannerTask(id) }
    }

    // AI Assistant
    fun observeMessages(conversationId: String): Flow<List<ChatMessageEntity>> =
        repository.observeMessages(conversationId)

    fun startNewConversation(level: TeachingLevel, language: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val title = if (language == "ur") "نئی تدریسی گفتگو (${level.urduLabel})" else "Teaching Chat (${level.label})"
            val created = repository.createConversation(title, level, language)
            onCreated(created.id)
        }
    }

    fun sendAssistantMessage(conversationId: String, level: TeachingLevel, language: String, history: List<ChatMessageEntity>, prompt: String) {
        viewModelScope.launch {
            _generationState.value = GenerationUiState.Loading
            repository.sendAssistantTurn(conversationId, level, language, history, prompt)
                .onSuccess { _generationState.value = GenerationUiState.Idle }
                .onFailure { err -> _generationState.value = GenerationUiState.Error(err.localizedMessage ?: "Assistant failed.") }
        }
    }

    fun deleteConversation(id: String) {
        viewModelScope.launch { repository.deleteConversation(id) }
    }

    // Curriculum & SLOs
    fun addCustomSlo(
        province: String,
        board: String,
        curriculum: String,
        grade: String,
        subject: String,
        chapter: String,
        topic: String,
        sloCode: String,
        description: String
    ) {
        viewModelScope.launch {
            repository.saveCurriculumSlo(
                CurriculumSloEntity(
                    province = province,
                    board = board,
                    curriculumName = curriculum,
                    academicYear = "2026-27",
                    grade = grade,
                    subject = subject,
                    chapter = chapter,
                    topic = topic,
                    sloCode = sloCode,
                    sloDescription = description,
                    referenceSource = "Teacher/Admin Entry",
                    version = "Local-v1",
                    isVerifiedImport = true
                )
            )
            _statusBanner.value = "Curriculum SLO added."
        }
    }

    fun importCurriculumFile(context: Context, uri: Uri) {
        viewModelScope.launch {
            repository.importCurriculumFromUri(context, uri)
                .onSuccess { count -> _statusBanner.value = "Imported $count curriculum SLO records." }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Import failed." }
        }
    }

    fun deleteCurriculumSlo(id: String) {
        viewModelScope.launch { repository.deleteCurriculumSlo(id) }
    }

    // PDF Export
    fun exportAndSharePdf(
        context: Context,
        prefix: String,
        title: String,
        metaLine: String,
        isUrdu: Boolean,
        sections: List<PdfSectionBlock>
    ) {
        val teacherName = profile.value?.fullName ?: "Educator"
        PdfExportManager.exportStructuredPdf(
            context = context,
            fileNamePrefix = prefix,
            documentTitle = title,
            metaLine = metaLine,
            teacherName = teacherName,
            isUrdu = isUrdu,
            sections = sections
        ).onSuccess { file ->
            PdfExportManager.sharePdfFile(context, file, title)
        }.onFailure { err ->
            _statusBanner.value = "PDF export failed: ${err.localizedMessage}"
        }
    }

    suspend fun prepareSignOutCleanup() {
        repository.logout()
    }

    fun deleteLocalAccount() {
        viewModelScope.launch { repository.deleteAccountLocally() }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appContext = context.applicationContext
            val roomDb = TeacherAssistantDatabase.getInstance(appContext)
            val prefs = PreferencesManager(appContext)
            val aiRepo = GeminiAiRepository()
            val firestoreGateway = FirestoreSyncGateway(FirestoreProvider.getDatabase(appContext))
            val repo = TeacherRepository(roomDb, prefs, aiRepo, firestoreGateway)
            return MainViewModel(repo) as T
        }
    }
}
