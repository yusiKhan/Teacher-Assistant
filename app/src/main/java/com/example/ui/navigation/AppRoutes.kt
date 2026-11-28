package com.example.ui.navigation

object AppRoutes {
    const val HOME = "home"
    const val PLANNER = "planner"
    const val LIBRARY = "library"
    const val PROFILE = "profile"

    const val LESSON_GENERATOR = "lesson_generator"
    const val LESSON_DETAIL = "lesson_detail/{id}"
    fun lessonDetail(id: String) = "lesson_detail/$id"

    const val WORKSHEET_GENERATOR = "worksheet_generator"
    const val WORKSHEET_DETAIL = "worksheet_detail/{id}"
    fun worksheetDetail(id: String) = "worksheet_detail/$id"

    const val QUIZ_GENERATOR = "quiz_generator"
    const val QUIZ_DETAIL = "quiz_detail/{id}"
    fun quizDetail(id: String) = "quiz_detail/$id"

    const val ASSESSMENT_GENERATOR = "assessment_generator"
    const val ASSESSMENT_DETAIL = "assessment_detail/{id}"
    fun assessmentDetail(id: String) = "assessment_detail/$id"

    const val AI_ASSISTANT = "ai_assistant"
    const val CLASSROOMS = "classrooms"
    const val CURRICULUM_ADMIN = "curriculum_admin"
    const val SUBSCRIPTION = "subscription"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"
    const val INFO_PAGE = "info/{page}"
    fun infoPage(page: String) = "info/$page"
}

object PakistanEducationCatalog {
    val provinces = listOf("Punjab", "Islamabad (ICT)", "Sindh", "Khyber Pakhtunkhwa", "Balochistan", "Gilgit-Baltistan", "AJK")
    val curricula = listOf("Punjab Curriculum / SNC", "Single National Curriculum (SNC)", "Oxford / Private", "Cambridge / O-Level", "Federal Board (FBISE)")
    val grades = listOf(
        "Grade 1", "Grade 2", "Grade 3", "Grade 4", "Grade 5",
        "Grade 6", "Grade 7", "Grade 8", "Grade 9", "Grade 10"
    )
    val subjects = listOf(
        "General Science", "Mathematics", "English", "Urdu", "Islamiyat",
        "Social Studies", "Pakistan Studies", "Computer Science", "Physics", "Chemistry", "Biology"
    )
    val schoolTypes = listOf("Government", "Private", "PEF / Partner School", "Madrassa / Community")
    val designations = listOf("PST (Primary)", "EST (Elementary)", "SST (Secondary)", "Subject Specialist", "Head Teacher / Principal")
    val languages = listOf("English", "Urdu")
    val difficulties = listOf("Easy / Foundational", "Standard / Grade-Level", "Challenging / HOTS")
    val abilityLevels = listOf("Mixed Ability", "Foundational Support", "Grade-Level", "Advanced / Gifted")
    val worksheetQuestionTypes = listOf(
        "MCQs", "Fill in the blanks", "True/False", "Short questions",
        "Long questions", "Matching columns", "Vocabulary exercises", "Critical thinking questions"
    )
}
