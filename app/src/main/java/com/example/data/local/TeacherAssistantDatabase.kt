package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TeacherProfileEntity::class,
        LessonPlanEntity::class,
        WorksheetEntity::class,
        QuizEntity::class,
        QuizAttemptEntity::class,
        AssessmentEntity::class,
        ClassroomEntity::class,
        StudentRecordEntity::class,
        PlannerTaskEntity::class,
        ConversationEntity::class,
        ChatMessageEntity::class,
        CurriculumSloEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TeacherAssistantDatabase : RoomDatabase() {
    abstract fun teacherProfileDao(): TeacherProfileDao
    abstract fun lessonPlanDao(): LessonPlanDao
    abstract fun worksheetDao(): WorksheetDao
    abstract fun quizDao(): QuizDao
    abstract fun assessmentDao(): AssessmentDao
    abstract fun classroomDao(): ClassroomDao
    abstract fun plannerDao(): PlannerDao
    abstract fun assistantDao(): AssistantDao
    abstract fun curriculumDao(): CurriculumDao

    companion object {
        @Volatile
        private var INSTANCE: TeacherAssistantDatabase? = null

        fun getInstance(context: Context): TeacherAssistantDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TeacherAssistantDatabase::class.java,
                    "ai_teacher_assistant.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
