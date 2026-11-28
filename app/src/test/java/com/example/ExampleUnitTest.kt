package com.example

import com.example.data.ai.PlaceholderAiRepository
import com.example.data.model.AssessmentRequest
import com.example.data.model.GeneratedAssessment
import com.example.data.model.GeneratedLessonPlan
import com.example.data.model.GeneratedQuiz
import com.example.data.model.GeneratedWorksheet
import com.example.data.model.LessonPlanRequest
import com.example.data.model.QuizRequest
import com.example.data.model.TeachingLevel
import com.example.data.model.WorksheetRequest
import com.example.util.RewardedAdManager
import com.example.util.getAppStrings
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val aiRepo = PlaceholderAiRepository()

    @Test
    fun rewarded_ad_unit_id_matches_configured_test_unit() {
        assertEquals("ca-app-pub-1551769103103459~8348908972", RewardedAdManager.ADMOB_APP_ID)
        assertEquals("ca-app-pub-1551769103103459/8985982037", RewardedAdManager.REWARDED_TEST_AD_UNIT_ID)
    }

    @Test
    fun bilingual_localization_strings_cover_english_and_urdu_with_disclaimer() {
        val en = getAppStrings(isUrdu = false)
        val ur = getAppStrings(isUrdu = true)
        assertEquals("Home", en.navHome)
        assertEquals("ہوم", ur.navHome)
        assertTrue(en.curriculumDisclaimer.contains("not officially approved", ignoreCase = true))
        assertTrue(ur.curriculumDisclaimer.contains("منظور شدہ نہیں"))
    }

    @Test
    fun moshi_roundtrips_lesson_plan_worksheet_quiz_and_assessment() = runBlocking {
        val lesson = aiRepo.generateLessonPlan(
            LessonPlanRequest(
                grade = "Grade 5",
                subject = "General Science",
                topic = "Respiratory System",
                curriculum = "Punjab Curriculum / SNC",
                chapter = "Human Body",
                durationMinutes = 40,
                language = "English",
                studentCount = 35,
                abilityLevel = "Mixed Ability",
                resourcesAvailable = "Whiteboard, Chart",
                learningObjectives = "Identify lungs and trachea",
                selectedSlos = listOf("SCI-5-01")
            )
        ).getOrThrow()
        val lessonJson = moshi.adapter(GeneratedLessonPlan::class.java).toJson(lesson)
        val decodedLesson = moshi.adapter(GeneratedLessonPlan::class.java).fromJson(lessonJson)
        assertNotNull(decodedLesson)
        assertEquals(lesson.lessonTitle, decodedLesson?.lessonTitle)
        assertTrue(decodedLesson!!.steps.isNotEmpty())

        val worksheet = aiRepo.generateWorksheet(
            WorksheetRequest(
                grade = "Grade 5",
                subject = "Mathematics",
                topic = "Fractions",
                chapter = "Unit 3",
                curriculum = "Punjab Curriculum / SNC",
                difficulty = "Standard",
                language = "Urdu",
                questionCount = 5,
                questionTypes = listOf("MCQs", "Short questions")
            )
        ).getOrThrow()
        val wsJson = moshi.adapter(GeneratedWorksheet::class.java).toJson(worksheet)
        assertEquals(5, moshi.adapter(GeneratedWorksheet::class.java).fromJson(wsJson)?.items?.size)

        val quiz = aiRepo.generateQuiz(
            QuizRequest(
                grade = "Grade 5",
                subject = "General Science",
                topic = "States of Matter",
                questionCount = 4,
                difficulty = "Standard",
                timeLimitMinutes = 10,
                language = "English"
            )
        ).getOrThrow()
        val quizJson = moshi.adapter(GeneratedQuiz::class.java).toJson(quiz)
        assertEquals(4, moshi.adapter(GeneratedQuiz::class.java).fromJson(quizJson)?.questions?.size)

        val assessment = aiRepo.generateAssessment(
            AssessmentRequest(
                grade = "Grade 5",
                subject = "General Science",
                chapters = "Unit 1-2",
                topics = "Living Things",
                slos = listOf("SCI-5-01"),
                totalMarks = 25,
                durationMinutes = 45,
                language = "English",
                weekLabel = "Week 4"
            )
        ).getOrThrow()
        val assessmentJson = moshi.adapter(GeneratedAssessment::class.java).toJson(assessment)
        assertNotNull(moshi.adapter(GeneratedAssessment::class.java).fromJson(assessmentJson))

        val assistantReply = aiRepo.sendAssistantMessage(
            level = TeachingLevel.PRIMARY,
            language = "ur",
            history = emptyList(),
            prompt = "نظم کا خلاصہ"
        ).getOrThrow()
        assertTrue(assistantReply.isNotBlank())
    }
}
