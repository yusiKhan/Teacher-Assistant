package com.example.data.ai

import com.example.data.local.ChatMessageEntity
import com.example.data.model.AssessmentRequest
import com.example.data.model.GeneratedAssessment
import com.example.data.model.GeneratedLessonPlan
import com.example.data.model.GeneratedQuiz
import com.example.data.model.GeneratedWorksheet
import com.example.data.model.LessonPlanRequest
import com.example.data.model.QuizRequest
import com.example.data.model.TeachingLevel
import com.example.data.model.WorksheetRequest

/**
 * Abstraction for all AI generation features.
 * Routed through a single interface so Firebase AI Logic (Gemini) can be plugged in
 * once Firebase is enabled, while currently backed by clearly labeled placeholder responses.
 */
interface AiRepository {
    val isUsingPlaceholder: Boolean

    suspend fun generateLessonPlan(request: LessonPlanRequest): Result<GeneratedLessonPlan>

    suspend fun generateWorksheet(request: WorksheetRequest): Result<GeneratedWorksheet>

    suspend fun generateQuiz(request: QuizRequest): Result<GeneratedQuiz>

    suspend fun generateAssessment(request: AssessmentRequest): Result<GeneratedAssessment>

    suspend fun sendAssistantMessage(
        level: TeachingLevel,
        language: String,
        history: List<ChatMessageEntity>,
        prompt: String
    ): Result<String>

    suspend fun translateContent(
        content: String,
        targetLanguage: String
    ): Result<String>
}
