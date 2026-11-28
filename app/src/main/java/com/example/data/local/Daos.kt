package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TeacherProfileDao {
    @Query("SELECT * FROM teacher_profiles LIMIT 1")
    fun observeProfile(): Flow<TeacherProfileEntity?>

    @Query("SELECT * FROM teacher_profiles LIMIT 1")
    suspend fun getProfileOnce(): TeacherProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: TeacherProfileEntity)

    @Query("DELETE FROM teacher_profiles")
    suspend fun deleteAllProfiles()
}

@Dao
interface LessonPlanDao {
    @Query("SELECT * FROM lesson_plans ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<LessonPlanEntity>>

    @Query("SELECT * FROM lesson_plans WHERE id = :id")
    suspend fun getById(id: String): LessonPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: LessonPlanEntity)

    @Query("DELETE FROM lesson_plans WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE lesson_plans SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM lesson_plans")
    suspend fun clearAll()
}

@Dao
interface WorksheetDao {
    @Query("SELECT * FROM worksheets ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<WorksheetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: WorksheetEntity)

    @Query("DELETE FROM worksheets WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM worksheets")
    suspend fun clearAll()
}

@Dao
interface QuizDao {
    @Query("SELECT * FROM quizzes ORDER BY createdAt DESC")
    fun observeAllQuizzes(): Flow<List<QuizEntity>>

    @Query("SELECT * FROM quiz_attempts ORDER BY completedAt DESC")
    fun observeAllAttempts(): Flow<List<QuizAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuiz(quiz: QuizEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: QuizAttemptEntity)

    @Query("DELETE FROM quizzes WHERE id = :id")
    suspend fun deleteQuizById(id: String)

    @Query("DELETE FROM quizzes")
    suspend fun clearQuizzes()
}

@Dao
interface AssessmentDao {
    @Query("SELECT * FROM assessments ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<AssessmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AssessmentEntity)

    @Query("DELETE FROM assessments WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM assessments")
    suspend fun clearAll()
}

@Dao
interface ClassroomDao {
    @Query("SELECT * FROM classrooms ORDER BY createdAt DESC")
    fun observeClassrooms(): Flow<List<ClassroomEntity>>

    @Query("SELECT * FROM students WHERE classroomId = :classroomId ORDER BY rollNumber ASC")
    fun observeStudentsForClass(classroomId: String): Flow<List<StudentRecordEntity>>

    @Query("SELECT * FROM students ORDER BY createdAt DESC")
    fun observeAllStudents(): Flow<List<StudentRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClassroom(classroom: ClassroomEntity)

    @Query("SELECT * FROM classrooms WHERE id = :id")
    suspend fun getClassroomById(id: String): ClassroomEntity?

    @Query("SELECT * FROM students WHERE id = :id")
    suspend fun getStudentById(id: String): StudentRecordEntity?

    @Query("UPDATE classrooms SET completedLessonsCount = completedLessonsCount + 1 WHERE id = :classroomId")
    suspend fun incrementCompletedLessons(classroomId: String)

    @Query("DELETE FROM classrooms WHERE id = :id")
    suspend fun deleteClassroom(id: String)

    @Query("DELETE FROM classrooms")
    suspend fun clearClassrooms()

    @Query("DELETE FROM students")
    suspend fun clearStudents()

    @Query("DELETE FROM students WHERE classroomId = :classroomId")
    suspend fun deleteStudentsByClassroom(classroomId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudent(student: StudentRecordEntity)

    @Query("DELETE FROM students WHERE id = :id")
    suspend fun deleteStudent(id: String)
}

@Dao
interface PlannerDao {
    @Query("SELECT * FROM planner_tasks ORDER BY createdAt ASC")
    fun observeTasks(): Flow<List<PlannerTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: PlannerTaskEntity)

    @Update
    suspend fun updateTask(task: PlannerTaskEntity)

    @Query("DELETE FROM planner_tasks WHERE id = :id")
    suspend fun deleteTask(id: String)

    @Query("DELETE FROM planner_tasks")
    suspend fun clearAll()
}

@Dao
interface AssistantDao {
    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    fun observeConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    fun observeMessages(conversationId: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(conversation: ConversationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesForConversation(conversationId: String)

    @Query("DELETE FROM chat_messages")
    suspend fun clearAllMessages()

    @Query("DELETE FROM conversations WHERE id = :conversationId")
    suspend fun deleteConversation(conversationId: String)

    @Query("DELETE FROM conversations")
    suspend fun clearAllConversations()
}

@Dao
interface CurriculumDao {
    @Query("SELECT * FROM curriculum_slos ORDER BY grade ASC, subject ASC, chapter ASC")
    fun observeAllSlos(): Flow<List<CurriculumSloEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlos(items: List<CurriculumSloEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlo(item: CurriculumSloEntity)

    @Query("DELETE FROM curriculum_slos WHERE id = :id")
    suspend fun deleteSlo(id: String)

    @Query("DELETE FROM curriculum_slos")
    suspend fun clearAll()

    @Query("SELECT COUNT(*) FROM curriculum_slos")
    suspend fun count(): Int
}
