const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_teacher_1";
const BOB_UID = "bob_teacher_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated access is denied across all user and curriculum collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("lessonPlans").get());
  await assertFails(unauthDb.collection("curricula").get());
});

test("User profile enforces FREE plan on create, prevents subscription escalation, and isolates cross-user reads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Reject self-assigned TEACHER_PRO on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Ayesha Khan",
      email: "ayesha@school.pk",
      preferredLanguage: "en",
      curriculum: "Punjab Curriculum / SNC",
      subscriptionPlan: "TEACHER_PRO",
      subscriptionStatus: "ACTIVE_PRO",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid FREE profile creation succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Ayesha Khan",
      email: "ayesha@school.pk",
      preferredLanguage: "en",
      curriculum: "Punjab Curriculum / SNC",
      subscriptionPlan: "FREE",
      subscriptionStatus: "ACTIVE_FREE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid profile update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      schoolName: "Govt Girls High School",
      preferredLanguage: "ur",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot escalate subscriptionPlan on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscriptionPlan: "TEACHER_PRO",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot read or modify Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ fullName: "Hijacked", updatedAt: now }));
});

test("Lesson plans, worksheets, quizzes, and assessments enforce owner isolation and schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Create lesson plan
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("lessonPlans").doc("lp_1").set({
      userId: ALICE_UID,
      title: "Human Body Systems",
      grade: "Grade 5",
      subject: "General Science",
      topic: "Respiratory System",
      curriculum: "Punjab Curriculum / SNC",
      durationMinutes: 40,
      language: "English",
      contentJson: "{\"lessonTitle\":\"Human Body Systems\"}",
      status: "READY",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject extra @DocumentId 'id' field or future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("lessonPlans").doc("lp_bad").set({
      id: "lp_bad",
      userId: ALICE_UID,
      title: "Invalid",
      grade: "Grade 5",
      subject: "General Science",
      topic: "Topic",
      curriculum: "Punjab Curriculum / SNC",
      durationMinutes: 40,
      language: "English",
      contentJson: "{}",
      status: "READY",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update to COMPLETED succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("lessonPlans").doc("lp_1").update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // List own lessonPlans succeeds; Bob's list & get fail
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("lessonPlans").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("lessonPlans").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("lessonPlans").doc("lp_1").get());

  // Worksheet create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("worksheets").doc("ws_1").set({
      userId: ALICE_UID,
      title: "Fractions Worksheet",
      grade: "Grade 5",
      subject: "Mathematics",
      topic: "Unlike Fractions",
      difficulty: "Standard",
      language: "English",
      questionCount: 5,
      questionsJson: "{}",
      answerKeyJson: "1. 3/4",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Quiz & Attempt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quizzes").doc("qz_1").set({
      userId: ALICE_UID,
      title: "Science Quiz",
      grade: "Grade 5",
      subject: "General Science",
      topic: "Matter",
      difficulty: "Standard",
      language: "English",
      timeLimitMinutes: 10,
      questionCount: 5,
      questionsJson: "{}",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quizAttempts").doc("att_1").set({
      userId: ALICE_UID,
      quizId: "qz_1",
      quizTitle: "Science Quiz",
      score: 80,
      totalQuestions: 5,
      correctCount: 4,
      timeTakenSeconds: 95,
      answersJson: "{}",
      completedAt: now,
    })
  );

  // Assessment
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("assessments").doc("as_1").set({
      userId: ALICE_UID,
      title: "Week 4 Assessment",
      grade: "Grade 5",
      subject: "General Science",
      totalMarks: 25,
      durationMinutes: 45,
      language: "English",
      weekLabel: "Week 4",
      paperJson: "{}",
      markingSchemeJson: "Section A: 10",
      createdAt: now,
    })
  );
});

test("Classrooms, students, planner tasks, and assistant conversations enforce parent existence & owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Orphaned student without parent classroom fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("classrooms").doc("cls_missing").collection("students").doc("st_1").set({
      userId: ALICE_UID,
      classroomId: "cls_missing",
      studentName: "Bilal Ahmed",
      rollNumber: "101",
      grade: "Grade 5",
      latestAssessmentScore: 85,
      maxAssessmentScore: 100,
      createdAt: now,
    })
  );

  // Create classroom then student
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("classrooms").doc("cls_1").set({
      userId: ALICE_UID,
      className: "Grade 5 - Rose",
      grade: "Grade 5",
      subjectsCsv: "General Science, Math",
      completedLessonsCount: 0,
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("classrooms").doc("cls_1").collection("students").doc("st_1").set({
      userId: ALICE_UID,
      classroomId: "cls_1",
      studentName: "Bilal Ahmed",
      rollNumber: "101",
      grade: "Grade 5",
      latestAssessmentScore: 85,
      maxAssessmentScore: 100,
      createdAt: now,
    })
  );

  // Bob cannot read Alice's student PII
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("classrooms").doc("cls_1").collection("students").get()
  );

  // Planner & Conversations
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("plannerTasks").doc("pt_1").set({
      userId: ALICE_UID,
      dayOfWeek: "MON",
      title: "Teach Photosynthesis",
      grade: "Grade 5",
      subject: "General Science",
      timeSlot: "09:00 AM",
      completed: false,
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").set({
      userId: ALICE_UID,
      title: "Teaching Chat",
      teachingLevel: "PRIMARY",
      language: "en",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").collection("messages").doc("m_1").set({
      userId: ALICE_UID,
      conversationId: "conv_1",
      fromTeacher: true,
      content: "Explain fractions simply",
      createdAt: now,
    })
  );
});

test("Official /curricula is read-only to regular teachers and writable only by admins", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(
    aliceDb.collection("curricula").doc("slo_1").set({
      province: "Punjab",
      sloCode: "SCI-5-01",
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("curricula").get());
});
