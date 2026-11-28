package com.example.data.remote

import android.util.Log
import com.example.data.local.*
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val TAG = "FirestoreSync"

class FirestoreSyncGateway(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun DocumentSnapshot.tsMillis(field: String): Long =
        getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: System.currentTimeMillis()

    fun observeProfile(uid: String): Flow<TeacherProfileEntity?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { doc ->
                    if (!doc.exists()) null
                    else TeacherProfileEntity(
                        id = uid,
                        fullName = doc.getString("fullName").orEmpty(),
                        email = doc.getString("email").orEmpty(),
                        photoUri = doc.getString("photoUri"),
                        country = doc.getString("country") ?: "Pakistan",
                        province = doc.getString("province") ?: "Punjab",
                        district = doc.getString("district") ?: "Lahore",
                        schoolName = doc.getString("schoolName").orEmpty(),
                        schoolType = doc.getString("schoolType") ?: "Government",
                        designation = doc.getString("designation") ?: "PST (Primary)",
                        preferredLanguage = doc.getString("preferredLanguage") ?: "en",
                        experienceYears = doc.getString("experienceYears").orEmpty(),
                        gradesTaught = doc.getString("gradesTaught") ?: "Grade 5",
                        subjectsTaught = doc.getString("subjectsTaught") ?: "General Science",
                        curriculum = doc.getString("curriculum") ?: "Punjab Curriculum / SNC",
                        mediumOfInstruction = doc.getString("mediumOfInstruction") ?: "English & Urdu",
                        subscriptionPlan = doc.getString("subscriptionPlan") ?: "FREE",
                        subscriptionStatus = doc.getString("subscriptionStatus") ?: "ACTIVE_FREE",
                        createdAt = doc.tsMillis("createdAt"),
                        updatedAt = doc.tsMillis("updatedAt")
                    )
                }
                .catch { err -> handleFlowError(err, OperationType.GET, path, uid) }
        )
    }

    suspend fun upsertProfile(profile: TeacherProfileEntity): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val activeUid = requireUserId()
            val docRef = db.collection("users").document(activeUid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to activeUid,
                    "fullName" to profile.fullName.take(120),
                    "email" to profile.email.take(160),
                    "photoUri" to profile.photoUri?.take(500),
                    "country" to profile.country.take(80),
                    "province" to profile.province.take(80),
                    "district" to profile.district.take(80),
                    "schoolName" to profile.schoolName.take(150),
                    "schoolType" to profile.schoolType.take(80),
                    "designation" to profile.designation.take(80),
                    "preferredLanguage" to (if (profile.preferredLanguage == "ur") "ur" else "en"),
                    "experienceYears" to profile.experienceYears.take(20),
                    "gradesTaught" to profile.gradesTaught.take(300),
                    "subjectsTaught" to profile.subjectsTaught.take(400),
                    "curriculum" to profile.curriculum.take(120),
                    "mediumOfInstruction" to profile.mediumOfInstruction.take(60),
                    "subscriptionPlan" to "FREE",
                    "subscriptionStatus" to "ACTIVE_FREE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "fullName" to profile.fullName.take(120),
                    "email" to profile.email.take(160),
                    "photoUri" to profile.photoUri?.take(500),
                    "country" to profile.country.take(80),
                    "province" to profile.province.take(80),
                    "district" to profile.district.take(80),
                    "schoolName" to profile.schoolName.take(150),
                    "schoolType" to profile.schoolType.take(80),
                    "designation" to profile.designation.take(80),
                    "preferredLanguage" to (if (profile.preferredLanguage == "ur") "ur" else "en"),
                    "experienceYears" to profile.experienceYears.take(20),
                    "gradesTaught" to profile.gradesTaught.take(300),
                    "subjectsTaught" to profile.subjectsTaught.take(400),
                    "curriculum" to profile.curriculum.take(120),
                    "mediumOfInstruction" to profile.mediumOfInstruction.take(60),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeLessonPlans(uid: String): Flow<List<LessonPlanEntity>> = flow {
        val path = "users/$uid/lessonPlans"
        emitAll(
            db.collection("users").document(uid).collection("lessonPlans")
                .snapshots()
                .map { snap ->
                    snap.documents.map { d ->
                        LessonPlanEntity(
                            id = d.id,
                            title = d.getString("title").orEmpty(),
                            grade = d.getString("grade").orEmpty(),
                            subject = d.getString("subject").orEmpty(),
                            topic = d.getString("topic").orEmpty(),
                            curriculum = d.getString("curriculum").orEmpty(),
                            chapter = d.getString("chapter").orEmpty(),
                            durationMinutes = (d.getLong("durationMinutes") ?: 40L).toInt(),
                            language = d.getString("language") ?: "English",
                            studentCount = d.getLong("studentCount")?.toInt(),
                            abilityLevel = d.getString("abilityLevel") ?: "Mixed Ability",
                            resourcesAvailable = d.getString("resourcesAvailable").orEmpty(),
                            learningObjectives = d.getString("learningObjectives").orEmpty(),
                            slosText = d.getString("slosText").orEmpty(),
                            contentJson = d.getString("contentJson").orEmpty(),
                            status = d.getString("status") ?: "READY",
                            isPlaceholderAi = d.getBoolean("placeholderAi") ?: false,
                            createdAt = d.tsMillis("createdAt"),
                            updatedAt = d.tsMillis("updatedAt")
                        )
                    }
                }
                .catch { err -> handleFlowError(err, OperationType.LIST, path, uid) }
        )
    }

    suspend fun saveLessonPlan(item: LessonPlanEntity, isUpdate: Boolean = false): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/lessonPlans/${item.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("lessonPlans").document(item.id)
            if (isUpdate) {
                ref.update(
                    mapOf(
                        "title" to item.title.take(240),
                        "contentJson" to item.contentJson.take(50000),
                        "status" to item.status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to item.title.take(240),
                    "grade" to item.grade.take(40),
                    "subject" to item.subject.take(80),
                    "topic" to item.topic.take(200),
                    "curriculum" to item.curriculum.take(120),
                    "chapter" to item.chapter.take(200),
                    "durationMinutes" to item.durationMinutes.coerceIn(5, 300),
                    "language" to item.language.take(30),
                    "studentCount" to item.studentCount?.coerceIn(1, 500),
                    "abilityLevel" to item.abilityLevel.take(80),
                    "resourcesAvailable" to item.resourcesAvailable.take(500),
                    "learningObjectives" to item.learningObjectives.take(2000),
                    "slosText" to item.slosText.take(3000),
                    "contentJson" to item.contentJson.take(50000),
                    "status" to item.status,
                    "placeholderAi" to item.isPlaceholderAi,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isUpdate) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserSubdoc(collection: String, docId: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$collection/$docId"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection(collection).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveWorksheet(item: WorksheetEntity, isUpdate: Boolean = false): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/worksheets/${item.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("worksheets").document(item.id)
            if (isUpdate) {
                ref.update(
                    mapOf(
                        "title" to item.title.take(240),
                        "questionsJson" to item.questionsJson.take(50000),
                        "answerKeyJson" to item.answerKeyJson.take(20000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to item.title.take(240),
                    "grade" to item.grade.take(40),
                    "subject" to item.subject.take(80),
                    "topic" to item.topic.take(200),
                    "chapter" to item.chapter.take(200),
                    "curriculum" to item.curriculum.take(120),
                    "difficulty" to item.difficulty.take(60),
                    "language" to item.language.take(30),
                    "questionCount" to item.questionCount.coerceIn(1, 50),
                    "questionTypesCsv" to item.questionTypesCsv.take(400),
                    "questionsJson" to item.questionsJson.take(50000),
                    "answerKeyJson" to item.answerKeyJson.take(20000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isUpdate) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveQuiz(item: QuizEntity): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quizzes/${item.id}"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("quizzes").document(item.id).set(
                mapOf(
                    "userId" to uid,
                    "title" to item.title.take(240),
                    "grade" to item.grade.take(40),
                    "subject" to item.subject.take(80),
                    "topic" to item.topic.take(200),
                    "difficulty" to item.difficulty.take(60),
                    "language" to item.language.take(30),
                    "timeLimitMinutes" to item.timeLimitMinutes.coerceIn(1, 180),
                    "questionCount" to item.questionCount.coerceIn(1, 50),
                    "questionsJson" to item.questionsJson.take(50000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveQuizAttempt(item: QuizAttemptEntity): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quizAttempts/${item.id}"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("quizAttempts").document(item.id).set(
                mapOf(
                    "userId" to uid,
                    "quizId" to item.quizId,
                    "quizTitle" to item.quizTitle.take(240),
                    "score" to item.score.coerceIn(0, 100),
                    "totalQuestions" to item.totalQuestions.coerceIn(1, 50),
                    "correctCount" to item.correctCount.coerceIn(0, item.totalQuestions),
                    "timeTakenSeconds" to item.timeTakenSeconds.coerceIn(0, 86400),
                    "answersJson" to item.answersJson.take(10000),
                    "completedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAssessment(item: AssessmentEntity): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/assessments/${item.id}"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("assessments").document(item.id).set(
                mapOf(
                    "userId" to uid,
                    "title" to item.title.take(240),
                    "grade" to item.grade.take(40),
                    "subject" to item.subject.take(80),
                    "chaptersCsv" to item.chaptersCsv.take(400),
                    "topicsCsv" to item.topicsCsv.take(400),
                    "slosText" to item.slosText.take(3000),
                    "totalMarks" to item.totalMarks.coerceIn(5, 200),
                    "durationMinutes" to item.durationMinutes.coerceIn(5, 300),
                    "language" to item.language.take(30),
                    "weekLabel" to item.weekLabel.take(80),
                    "paperJson" to item.paperJson.take(50000),
                    "markingSchemeJson" to item.markingSchemeJson.take(20000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveClassroom(item: ClassroomEntity): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/classrooms/${item.id}"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("classrooms").document(item.id).set(
                mapOf(
                    "userId" to uid,
                    "className" to item.className.take(100),
                    "grade" to item.grade.take(40),
                    "subjectsCsv" to item.subjectsCsv.take(400),
                    "completedLessonsCount" to item.completedLessonsCount.coerceIn(0, 5000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStudent(item: StudentRecordEntity): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/classrooms/${item.classroomId}/students/${item.id}"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("classrooms").document(item.classroomId)
                .collection("students").document(item.id).set(
                    mapOf(
                        "userId" to uid,
                        "classroomId" to item.classroomId,
                        "studentName" to item.studentName.take(120),
                        "rollNumber" to item.rollNumber.take(40),
                        "grade" to item.grade.take(40),
                        "latestAssessmentScore" to item.latestAssessmentScore.coerceIn(0, 100),
                        "maxAssessmentScore" to item.maxAssessmentScore.coerceIn(1, 1000),
                        "remarks" to item.remarks.take(400),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun savePlannerTask(item: PlannerTaskEntity, isUpdate: Boolean = false): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/plannerTasks/${item.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("plannerTasks").document(item.id)
            if (isUpdate) {
                ref.update(
                    mapOf(
                        "completed" to item.isCompleted,
                        "title" to item.title.take(200),
                        "timeSlot" to item.timeSlot.take(40)
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "dayOfWeek" to item.dayOfWeek,
                        "title" to item.title.take(200),
                        "grade" to item.grade.take(40),
                        "subject" to item.subject.take(80),
                        "timeSlot" to item.timeSlot.take(40),
                        "completed" to item.isCompleted,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isUpdate) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveConversation(conv: ConversationEntity): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/${conv.id}"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("conversations").document(conv.id).set(
                mapOf(
                    "userId" to uid,
                    "title" to conv.title.take(160),
                    "teachingLevel" to conv.teachingLevel,
                    "language" to (if (conv.language == "ur") "ur" else "en"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveChatMessage(msg: ChatMessageEntity): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/${msg.conversationId}/messages/${msg.id}"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("conversations").document(msg.conversationId)
                .collection("messages").document(msg.id).set(
                    mapOf(
                        "userId" to uid,
                        "conversationId" to msg.conversationId,
                        "fromTeacher" to msg.isFromTeacher,
                        "content" to msg.content.take(20000),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCurriculumSlo(item: CurriculumSloEntity): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/curriculumSlos/${item.id}"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("curriculumSlos").document(item.id).set(
                mapOf(
                    "userId" to uid,
                    "province" to item.province.take(80),
                    "board" to item.board.take(80),
                    "curriculumName" to item.curriculumName.take(120),
                    "academicYear" to item.academicYear.take(40),
                    "grade" to item.grade.take(40),
                    "subject" to item.subject.take(80),
                    "chapter" to item.chapter.take(200),
                    "topic" to item.topic.take(200),
                    "sloCode" to item.sloCode.take(60),
                    "sloDescription" to item.sloDescription.take(1000),
                    "referenceSource" to item.referenceSource.take(200),
                    "version" to item.version.take(40),
                    "verifiedImport" to item.isVerifiedImport,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateClassroomCompletedLessons(classroomId: String, nextCount: Int): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/classrooms/$classroomId"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("classrooms").document(classroomId)
                .update("completedLessonsCount", nextCount.coerceIn(0, 5000))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudentDoc(classroomId: String, studentId: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/classrooms/$classroomId/students/$studentId"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("classrooms").document(classroomId)
                .collection("students").document(studentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun pullUserCollectionsIntoRoom(room: TeacherAssistantDatabase) {
        val uid = auth.currentUser?.uid ?: return
        val userRef = db.collection("users").document(uid)
        try {
            val userDoc = userRef.get().await()
            if (userDoc.exists()) {
                room.teacherProfileDao().upsertProfile(
                    TeacherProfileEntity(
                        id = uid,
                        fullName = userDoc.getString("fullName").orEmpty(),
                        email = userDoc.getString("email").orEmpty(),
                        photoUri = userDoc.getString("photoUri"),
                        country = userDoc.getString("country") ?: "Pakistan",
                        province = userDoc.getString("province") ?: "Punjab",
                        district = userDoc.getString("district") ?: "Lahore",
                        schoolName = userDoc.getString("schoolName").orEmpty(),
                        schoolType = userDoc.getString("schoolType") ?: "Government",
                        designation = userDoc.getString("designation") ?: "PST (Primary)",
                        preferredLanguage = userDoc.getString("preferredLanguage") ?: "en",
                        experienceYears = userDoc.getString("experienceYears").orEmpty(),
                        gradesTaught = userDoc.getString("gradesTaught") ?: "Grade 5",
                        subjectsTaught = userDoc.getString("subjectsTaught") ?: "General Science",
                        curriculum = userDoc.getString("curriculum") ?: "Punjab Curriculum / SNC",
                        mediumOfInstruction = userDoc.getString("mediumOfInstruction") ?: "English & Urdu",
                        subscriptionPlan = userDoc.getString("subscriptionPlan") ?: "FREE",
                        subscriptionStatus = userDoc.getString("subscriptionStatus") ?: "ACTIVE_FREE",
                        createdAt = userDoc.tsMillis("createdAt"),
                        updatedAt = userDoc.tsMillis("updatedAt")
                    )
                )
            }

            userRef.collection("lessonPlans").get().await().documents.forEach { d ->
                room.lessonPlanDao().upsert(
                    LessonPlanEntity(
                        id = d.id,
                        title = d.getString("title").orEmpty(),
                        grade = d.getString("grade").orEmpty(),
                        subject = d.getString("subject").orEmpty(),
                        topic = d.getString("topic").orEmpty(),
                        curriculum = d.getString("curriculum").orEmpty(),
                        chapter = d.getString("chapter").orEmpty(),
                        durationMinutes = (d.getLong("durationMinutes") ?: 40L).toInt(),
                        language = d.getString("language") ?: "English",
                        studentCount = d.getLong("studentCount")?.toInt(),
                        abilityLevel = d.getString("abilityLevel") ?: "Mixed Ability",
                        resourcesAvailable = d.getString("resourcesAvailable").orEmpty(),
                        learningObjectives = d.getString("learningObjectives").orEmpty(),
                        slosText = d.getString("slosText").orEmpty(),
                        contentJson = d.getString("contentJson").orEmpty(),
                        status = d.getString("status") ?: "READY",
                        isPlaceholderAi = d.getBoolean("placeholderAi") ?: false,
                        createdAt = d.tsMillis("createdAt"),
                        updatedAt = d.tsMillis("updatedAt")
                    )
                )
            }

            userRef.collection("worksheets").get().await().documents.forEach { d ->
                room.worksheetDao().upsert(
                    WorksheetEntity(
                        id = d.id,
                        title = d.getString("title").orEmpty(),
                        grade = d.getString("grade").orEmpty(),
                        subject = d.getString("subject").orEmpty(),
                        topic = d.getString("topic").orEmpty(),
                        chapter = d.getString("chapter").orEmpty(),
                        curriculum = d.getString("curriculum").orEmpty(),
                        difficulty = d.getString("difficulty") ?: "Standard / Grade-Level",
                        language = d.getString("language") ?: "English",
                        questionCount = (d.getLong("questionCount") ?: 5L).toInt(),
                        questionTypesCsv = d.getString("questionTypesCsv").orEmpty(),
                        questionsJson = d.getString("questionsJson").orEmpty(),
                        answerKeyJson = d.getString("answerKeyJson").orEmpty(),
                        createdAt = d.tsMillis("createdAt"),
                        updatedAt = d.tsMillis("updatedAt")
                    )
                )
            }

            userRef.collection("quizzes").get().await().documents.forEach { d ->
                room.quizDao().insertQuiz(
                    QuizEntity(
                        id = d.id,
                        title = d.getString("title").orEmpty(),
                        grade = d.getString("grade").orEmpty(),
                        subject = d.getString("subject").orEmpty(),
                        topic = d.getString("topic").orEmpty(),
                        difficulty = d.getString("difficulty") ?: "Standard / Grade-Level",
                        language = d.getString("language") ?: "English",
                        timeLimitMinutes = (d.getLong("timeLimitMinutes") ?: 10L).toInt(),
                        questionCount = (d.getLong("questionCount") ?: 5L).toInt(),
                        questionsJson = d.getString("questionsJson").orEmpty(),
                        createdAt = d.tsMillis("createdAt")
                    )
                )
            }

            userRef.collection("quizAttempts").get().await().documents.forEach { d ->
                room.quizDao().insertAttempt(
                    QuizAttemptEntity(
                        id = d.id,
                        quizId = d.getString("quizId").orEmpty(),
                        quizTitle = d.getString("quizTitle").orEmpty(),
                        score = (d.getLong("score") ?: 0L).toInt(),
                        totalQuestions = (d.getLong("totalQuestions") ?: 1L).toInt(),
                        correctCount = (d.getLong("correctCount") ?: 0L).toInt(),
                        timeTakenSeconds = (d.getLong("timeTakenSeconds") ?: 0L).toInt(),
                        answersJson = d.getString("answersJson").orEmpty(),
                        completedAt = d.tsMillis("completedAt")
                    )
                )
            }

            userRef.collection("assessments").get().await().documents.forEach { d ->
                room.assessmentDao().upsert(
                    AssessmentEntity(
                        id = d.id,
                        title = d.getString("title").orEmpty(),
                        grade = d.getString("grade").orEmpty(),
                        subject = d.getString("subject").orEmpty(),
                        chaptersCsv = d.getString("chaptersCsv").orEmpty(),
                        topicsCsv = d.getString("topicsCsv").orEmpty(),
                        slosText = d.getString("slosText").orEmpty(),
                        totalMarks = (d.getLong("totalMarks") ?: 25L).toInt(),
                        durationMinutes = (d.getLong("durationMinutes") ?: 45L).toInt(),
                        language = d.getString("language") ?: "English",
                        weekLabel = d.getString("weekLabel").orEmpty(),
                        paperJson = d.getString("paperJson").orEmpty(),
                        markingSchemeJson = d.getString("markingSchemeJson").orEmpty(),
                        createdAt = d.tsMillis("createdAt")
                    )
                )
            }

            val clsDocs = userRef.collection("classrooms").get().await().documents
            clsDocs.forEach { d ->
                room.classroomDao().upsertClassroom(
                    ClassroomEntity(
                        id = d.id,
                        className = d.getString("className").orEmpty(),
                        grade = d.getString("grade").orEmpty(),
                        subjectsCsv = d.getString("subjectsCsv").orEmpty(),
                        completedLessonsCount = (d.getLong("completedLessonsCount") ?: 0L).toInt(),
                        createdAt = d.tsMillis("createdAt")
                    )
                )
                userRef.collection("classrooms").document(d.id).collection("students").get().await().documents.forEach { s ->
                    room.classroomDao().upsertStudent(
                        StudentRecordEntity(
                            id = s.id,
                            classroomId = s.getString("classroomId") ?: d.id,
                            studentName = s.getString("studentName").orEmpty(),
                            rollNumber = s.getString("rollNumber").orEmpty(),
                            grade = s.getString("grade").orEmpty(),
                            latestAssessmentScore = (s.getLong("latestAssessmentScore") ?: 0L).toInt(),
                            maxAssessmentScore = (s.getLong("maxAssessmentScore") ?: 100L).toInt(),
                            remarks = s.getString("remarks").orEmpty(),
                            createdAt = s.tsMillis("createdAt")
                        )
                    )
                }
            }

            userRef.collection("plannerTasks").get().await().documents.forEach { d ->
                room.plannerDao().upsertTask(
                    PlannerTaskEntity(
                        id = d.id,
                        dayOfWeek = d.getString("dayOfWeek") ?: "MON",
                        title = d.getString("title").orEmpty(),
                        grade = d.getString("grade").orEmpty(),
                        subject = d.getString("subject").orEmpty(),
                        timeSlot = d.getString("timeSlot") ?: "09:00 AM",
                        isCompleted = d.getBoolean("completed") ?: false,
                        createdAt = d.tsMillis("createdAt")
                    )
                )
            }

            userRef.collection("conversations").get().await().documents.forEach { d ->
                room.assistantDao().upsertConversation(
                    ConversationEntity(
                        id = d.id,
                        title = d.getString("title").orEmpty(),
                        teachingLevel = d.getString("teachingLevel") ?: "PRIMARY",
                        language = d.getString("language") ?: "en",
                        createdAt = d.tsMillis("createdAt"),
                        updatedAt = d.tsMillis("updatedAt")
                    )
                )
                userRef.collection("conversations").document(d.id).collection("messages").get().await().documents.forEach { m ->
                    room.assistantDao().insertMessage(
                        ChatMessageEntity(
                            id = m.id,
                            conversationId = m.getString("conversationId") ?: d.id,
                            isFromTeacher = m.getBoolean("fromTeacher") ?: true,
                            content = m.getString("content").orEmpty(),
                            timestamp = m.tsMillis("createdAt")
                        )
                    )
                }
            }

            userRef.collection("curriculumSlos").get().await().documents.forEach { d ->
                room.curriculumDao().upsertSlo(
                    CurriculumSloEntity(
                        id = d.id,
                        province = d.getString("province") ?: "Punjab",
                        board = d.getString("board") ?: "PCTB",
                        curriculumName = d.getString("curriculumName") ?: "Punjab Curriculum / SNC",
                        academicYear = d.getString("academicYear") ?: "2026-27",
                        grade = d.getString("grade").orEmpty(),
                        subject = d.getString("subject").orEmpty(),
                        chapter = d.getString("chapter").orEmpty(),
                        topic = d.getString("topic").orEmpty(),
                        sloCode = d.getString("sloCode").orEmpty(),
                        sloDescription = d.getString("sloDescription").orEmpty(),
                        referenceSource = d.getString("referenceSource").orEmpty(),
                        version = d.getString("version").orEmpty(),
                        isVerifiedImport = d.getBoolean("verifiedImport") ?: true,
                        createdAt = d.tsMillis("createdAt")
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Initial Firestore sync skipped or partial: ${e.message}")
        }
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, uid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }
}
