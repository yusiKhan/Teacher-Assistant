package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "teacher_profiles")
data class TeacherProfileEntity(
    @PrimaryKey val id: String = "primary_teacher",
    val fullName: String,
    val email: String,
    val photoUri: String? = null,
    val country: String = "Pakistan",
    val province: String = "Punjab",
    val district: String = "Lahore",
    val schoolName: String = "",
    val schoolType: String = "Government",
    val designation: String = "PST / EST",
    val preferredLanguage: String = "en",
    val experienceYears: String = "",
    val gradesTaught: String = "Grade 5",
    val subjectsTaught: String = "General Science, Mathematics",
    val curriculum: String = "Punjab Curriculum / SNC",
    val mediumOfInstruction: String = "English & Urdu",
    val subscriptionPlan: String = "FREE",
    val subscriptionStatus: String = "ACTIVE_LOCAL",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "lesson_plans")
data class LessonPlanEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val grade: String,
    val subject: String,
    val topic: String,
    val curriculum: String,
    val chapter: String,
    val durationMinutes: Int,
    val language: String,
    val studentCount: Int?,
    val abilityLevel: String,
    val resourcesAvailable: String,
    val learningObjectives: String,
    val slosText: String,
    val contentJson: String,
    val status: String = "READY", // READY, COMPLETED
    val isPlaceholderAi: Boolean = true,
    val classroomId: String? = null,
    val scheduledDay: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "worksheets")
data class WorksheetEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val grade: String,
    val subject: String,
    val topic: String,
    val chapter: String,
    val curriculum: String,
    val difficulty: String,
    val language: String,
    val questionCount: Int,
    val questionTypesCsv: String,
    val questionsJson: String,
    val answerKeyJson: String,
    val isPlaceholderAi: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quizzes")
data class QuizEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val grade: String,
    val subject: String,
    val topic: String,
    val difficulty: String,
    val language: String,
    val timeLimitMinutes: Int,
    val questionCount: Int,
    val questionsJson: String,
    val isPlaceholderAi: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quiz_attempts")
data class QuizAttemptEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val quizId: String,
    val quizTitle: String,
    val score: Int,
    val totalQuestions: Int,
    val correctCount: Int,
    val timeTakenSeconds: Int,
    val answersJson: String,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "assessments")
data class AssessmentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val grade: String,
    val subject: String,
    val chaptersCsv: String,
    val topicsCsv: String,
    val slosText: String,
    val totalMarks: Int,
    val durationMinutes: Int,
    val language: String,
    val weekLabel: String,
    val paperJson: String,
    val markingSchemeJson: String,
    val isPlaceholderAi: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "classrooms")
data class ClassroomEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val className: String,
    val grade: String,
    val subjectsCsv: String,
    val completedLessonsCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "students")
data class StudentRecordEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val classroomId: String,
    val studentName: String,
    val rollNumber: String,
    val grade: String,
    val latestAssessmentScore: Int = 0,
    val maxAssessmentScore: Int = 100,
    val remarks: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "planner_tasks")
data class PlannerTaskEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val dayOfWeek: String, // MON, TUE, WED, THU, FRI, SAT
    val title: String,
    val grade: String,
    val subject: String,
    val timeSlot: String,
    val linkedLessonId: String? = null,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val teachingLevel: String, // Primary, Elementary, Secondary
    val language: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val conversationId: String,
    val isFromTeacher: Boolean,
    val content: String,
    val isPlaceholderAi: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "curriculum_slos")
data class CurriculumSloEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val province: String,
    val board: String,
    val curriculumName: String,
    val academicYear: String,
    val grade: String,
    val subject: String,
    val chapter: String,
    val topic: String,
    val sloCode: String,
    val sloDescription: String,
    val referenceSource: String,
    val version: String,
    val isVerifiedImport: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
