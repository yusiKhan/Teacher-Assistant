package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.AppPreferencesState
import com.example.data.local.PreferencesManager
import com.example.ui.navigation.AppRoutes
import com.example.ui.screens.*
import com.example.ui.theme.AiTeacherTheme
import com.example.ui.viewmodel.GenerationUiState
import com.example.ui.viewmodel.MainViewModel
import com.example.util.RewardedAdManager
import com.example.util.attemptAutoSignIn
import com.example.util.authStateFlow
import com.example.util.configureAppCheck
import com.example.util.findActivity
import com.example.util.rememberAppStrings
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must install Firebase App Check BEFORE any Firebase AI Logic / Firestore calls
        configureAppCheck(this, intent)
        RewardedAdManager.initializeAndLoad(applicationContext)
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val prefsManager = remember { PreferencesManager(context.applicationContext) }
            val prefs by prefsManager.preferencesFlow.collectAsStateWithLifecycle(initialValue = AppPreferencesState())
            val isUrdu = prefs.appLanguage == "ur"

            val currentUser by Firebase.auth.authStateFlow()
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            val credentialManager = remember { CredentialManager.create(context) }
            var autoSignInResolved by remember { mutableStateOf(Firebase.auth.currentUser != null) }

            LaunchedEffect(Unit) {
                if (Firebase.auth.currentUser == null) {
                    attemptAutoSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = { autoSignInResolved = true },
                        onUnauthenticated = { autoSignInResolved = true },
                        scope = scope
                    )
                } else {
                    autoSignInResolved = true
                }
            }

            AiTeacherTheme(themeMode = prefs.themeMode, isUrdu = isUrdu) {
                val user = currentUser
                if (user == null) {
                    if (!autoSignInResolved) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        AuthScreen(
                            isUrdu = isUrdu,
                            onToggleLanguage = { lang ->
                                scope.launch { prefsManager.setLanguage(lang) }
                            },
                            onAuthSuccess = {}
                        )
                    }
                } else {
                    key(user.uid) {
                        val viewModel: MainViewModel = viewModel(
                            key = user.uid,
                            factory = MainViewModel.Factory(context.applicationContext)
                        )
                        AuthenticatedApp(
                            user = user,
                            viewModel = viewModel
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedApp(
    user: FirebaseUser,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val lessonPlans by viewModel.lessonPlans.collectAsStateWithLifecycle()
    val worksheets by viewModel.worksheets.collectAsStateWithLifecycle()
    val quizzes by viewModel.quizzes.collectAsStateWithLifecycle()
    val quizAttempts by viewModel.quizAttempts.collectAsStateWithLifecycle()
    val assessments by viewModel.assessments.collectAsStateWithLifecycle()
    val classrooms by viewModel.classrooms.collectAsStateWithLifecycle()
    val allStudents by viewModel.allStudents.collectAsStateWithLifecycle()
    val plannerTasks by viewModel.plannerTasks.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val curriculumSlos by viewModel.curriculumSlos.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val isInitialSyncing by viewModel.isInitialSyncing.collectAsStateWithLifecycle()
    val adStatus by RewardedAdManager.adStatus.collectAsStateWithLifecycle()
    val adError by RewardedAdManager.lastError.collectAsStateWithLifecycle()

    val isUrdu = prefs.appLanguage == "ur"
    val strings = rememberAppStrings(isUrdu)

    fun launchRewardedAd() {
        val activity = context.findActivity()
        if (activity == null) {
            viewModel.showStatusMessage("Unable to open ad from current context.")
            return
        }
        RewardedAdManager.showRewardedAd(
            activity = activity,
            onRewardEarned = { amount -> viewModel.grantRewardCredits(amount, isUrdu, showBanner = false) },
            onRewardBanner = { amount -> viewModel.notifyRewardUnlocked(amount, isUrdu) },
            onStatusMessage = { msg -> viewModel.showStatusMessage(msg) }
        )
    }

    var editingOnboarding by remember { mutableStateOf(false) }
    var showCreateSheet by remember { mutableStateOf(false) }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    LaunchedEffect(generationState) {
        if (generationState is GenerationUiState.Error) {
            snackbarHostState.showSnackbar((generationState as GenerationUiState.Error).message)
        }
    }

    if (isInitialSyncing && !prefs.onboardingCompleted && profile == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator()
                Text(
                    text = if (isUrdu) "پروفائل لوڈ ہو رہی ہے..." else "Syncing teacher workspace...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    val needsOnboarding = (!prefs.onboardingCompleted && profile == null) || editingOnboarding
    if (needsOnboarding) {
        if (editingOnboarding) {
            BackHandler { editingOnboarding = false }
        }
        OnboardingWizardScreen(
            existingProfile = profile,
            firebaseEmail = user.email.orEmpty(),
            firebaseDisplayName = user.displayName.orEmpty(),
            isUrdu = isUrdu,
            onComplete = { saved ->
                viewModel.saveProfile(saved.copy(id = user.uid), markOnboardingDone = true)
                editingOnboarding = false
            }
        )
        return
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val topLevelRoutes = setOf(AppRoutes.HOME, AppRoutes.PLANNER, AppRoutes.LIBRARY, AppRoutes.PROFILE)
    val showNavigationChrome = currentRoute in topLevelRoutes

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(AppRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showNavigationChrome && !useNavRail) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = currentRoute == AppRoutes.HOME,
                            onClick = { navigateTopLevel(AppRoutes.HOME) },
                            icon = { Icon(Icons.Filled.Home, contentDescription = strings.navHome) },
                            label = { Text(strings.navHome) },
                            modifier = Modifier.testTag("nav_home")
                        )
                        NavigationBarItem(
                            selected = currentRoute == AppRoutes.PLANNER,
                            onClick = { navigateTopLevel(AppRoutes.PLANNER) },
                            icon = { Icon(Icons.Filled.CalendarMonth, contentDescription = strings.navPlanner) },
                            label = { Text(strings.navPlanner) },
                            modifier = Modifier.testTag("nav_planner")
                        )
                        NavigationBarItem(
                            selected = showCreateSheet,
                            onClick = { showCreateSheet = true },
                            icon = { Icon(Icons.Filled.AddCircle, contentDescription = strings.navCreate) },
                            label = { Text(strings.navCreate) },
                            modifier = Modifier.testTag("nav_create")
                        )
                        NavigationBarItem(
                            selected = currentRoute == AppRoutes.LIBRARY,
                            onClick = { navigateTopLevel(AppRoutes.LIBRARY) },
                            icon = { Icon(Icons.Filled.FolderCopy, contentDescription = strings.navLibrary) },
                            label = { Text(strings.navLibrary) },
                            modifier = Modifier.testTag("nav_library")
                        )
                        NavigationBarItem(
                            selected = currentRoute == AppRoutes.PROFILE,
                            onClick = { navigateTopLevel(AppRoutes.PROFILE) },
                            icon = { Icon(Icons.Filled.Person, contentDescription = strings.navProfile) },
                            label = { Text(strings.navProfile) },
                            modifier = Modifier.testTag("nav_profile")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showNavigationChrome && useNavRail) {
                    NavigationRail {
                        NavigationRailItem(
                            selected = currentRoute == AppRoutes.HOME,
                            onClick = { navigateTopLevel(AppRoutes.HOME) },
                            icon = { Icon(Icons.Filled.Home, contentDescription = strings.navHome) },
                            label = { Text(strings.navHome) }
                        )
                        NavigationRailItem(
                            selected = currentRoute == AppRoutes.PLANNER,
                            onClick = { navigateTopLevel(AppRoutes.PLANNER) },
                            icon = { Icon(Icons.Filled.CalendarMonth, contentDescription = strings.navPlanner) },
                            label = { Text(strings.navPlanner) }
                        )
                        NavigationRailItem(
                            selected = showCreateSheet,
                            onClick = { showCreateSheet = true },
                            icon = { Icon(Icons.Filled.AddCircle, contentDescription = strings.navCreate) },
                            label = { Text(strings.navCreate) }
                        )
                        NavigationRailItem(
                            selected = currentRoute == AppRoutes.LIBRARY,
                            onClick = { navigateTopLevel(AppRoutes.LIBRARY) },
                            icon = { Icon(Icons.Filled.FolderCopy, contentDescription = strings.navLibrary) },
                            label = { Text(strings.navLibrary) }
                        )
                        NavigationRailItem(
                            selected = currentRoute == AppRoutes.PROFILE,
                            onClick = { navigateTopLevel(AppRoutes.PROFILE) },
                            icon = { Icon(Icons.Filled.Person, contentDescription = strings.navProfile) },
                            label = { Text(strings.navProfile) }
                        )
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = AppRoutes.HOME,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                    ) {
                        composable(AppRoutes.HOME) {
                            DashboardScreen(
                                profile = profile,
                                stats = stats,
                                recentLessons = lessonPlans,
                                recentWorksheets = worksheets,
                                recentQuizzes = quizzes,
                                plannerTasks = plannerTasks,
                                bonusCredits = prefs.bonusCredits,
                                adStatus = adStatus,
                                adError = adError,
                                isUrdu = isUrdu,
                                onOpenProfile = { navigateTopLevel(AppRoutes.PROFILE) },
                                onOpenNotifications = { navController.navigate(AppRoutes.NOTIFICATIONS) },
                                onCreateLesson = { navController.navigate(AppRoutes.LESSON_GENERATOR) },
                                onCreateWorksheet = { navController.navigate(AppRoutes.WORKSHEET_GENERATOR) },
                                onCreateQuiz = { navController.navigate(AppRoutes.QUIZ_GENERATOR) },
                                onCreateAssessment = { navController.navigate(AppRoutes.ASSESSMENT_GENERATOR) },
                                onOpenAssistant = { navController.navigate(AppRoutes.AI_ASSISTANT) },
                                onOpenClassrooms = { navController.navigate(AppRoutes.CLASSROOMS) },
                                onOpenPlanner = { navigateTopLevel(AppRoutes.PLANNER) },
                                onOpenLibrary = { navigateTopLevel(AppRoutes.LIBRARY) },
                                onOpenLessonDetail = { id -> navController.navigate(AppRoutes.lessonDetail(id)) },
                                onWatchRewardedAd = { launchRewardedAd() },
                                onReloadRewardedAd = { RewardedAdManager.loadRewardedAd(context.applicationContext) }
                            )
                        }

                        composable(AppRoutes.PLANNER) {
                            PlannerScreen(
                                tasks = plannerTasks,
                                isUrdu = isUrdu,
                                onAddTask = { day, title, grade, subject, timeSlot ->
                                    viewModel.addPlannerTask(day, title, grade, subject, timeSlot)
                                },
                                onToggleTask = { viewModel.togglePlannerTask(it) },
                                onDeleteTask = { viewModel.deletePlannerTask(it) }
                            )
                        }

                        composable(AppRoutes.LIBRARY) {
                            LibraryScreen(
                                lessons = lessonPlans,
                                worksheets = worksheets,
                                quizzes = quizzes,
                                assessments = assessments,
                                conversations = conversations,
                                isUrdu = isUrdu,
                                onOpenLesson = { navController.navigate(AppRoutes.lessonDetail(it)) },
                                onOpenWorksheet = { navController.navigate(AppRoutes.worksheetDetail(it)) },
                                onOpenQuiz = { navController.navigate(AppRoutes.quizDetail(it)) },
                                onOpenAssessment = { navController.navigate(AppRoutes.assessmentDetail(it)) },
                                onOpenAssistant = { navController.navigate(AppRoutes.AI_ASSISTANT) },
                                onDeleteLesson = { viewModel.deleteLessonPlan(it) },
                                onDeleteWorksheet = { viewModel.deleteWorksheet(it) },
                                onDeleteQuiz = { viewModel.deleteQuiz(it) },
                                onDeleteAssessment = { viewModel.deleteAssessment(it) }
                            )
                        }

                        composable(AppRoutes.PROFILE) {
                            ProfileScreen(
                                profile = profile,
                                prefs = prefs,
                                isUrdu = isUrdu,
                                onEditOnboarding = { editingOnboarding = true },
                                onOpenClassrooms = { navController.navigate(AppRoutes.CLASSROOMS) },
                                onOpenCurriculum = { navController.navigate(AppRoutes.CURRICULUM_ADMIN) },
                                onOpenSubscription = { navController.navigate(AppRoutes.SUBSCRIPTION) },
                                onOpenNotifications = { navController.navigate(AppRoutes.NOTIFICATIONS) },
                                onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) },
                                onOpenInfo = { page -> navController.navigate(AppRoutes.infoPage(page)) },
                                onSignOut = { viewModel.prepareSignOutCleanup() }
                            )
                        }

                        composable(AppRoutes.LESSON_GENERATOR) {
                            LessonPlanGeneratorScreen(
                                availableSlos = curriculumSlos,
                                generationState = generationState,
                                isUrdu = isUrdu,
                                onBack = {
                                    viewModel.clearGenerationState()
                                    navController.popBackStack()
                                },
                                onGenerate = { viewModel.generateLessonPlan(it) },
                                onCreatedNavigate = { id ->
                                    navController.navigate(AppRoutes.lessonDetail(id)) {
                                        popUpTo(AppRoutes.LESSON_GENERATOR) { inclusive = true }
                                    }
                                },
                                onClearState = { viewModel.clearGenerationState() }
                            )
                        }

                        composable(
                            route = AppRoutes.LESSON_DETAIL,
                            arguments = listOf(navArgument("id") { type = NavType.StringType })
                        ) { entry ->
                            val id = entry.arguments?.getString("id").orEmpty()
                            val entity = lessonPlans.firstOrNull { it.id == id }
                            val parsed = remember(entity?.contentJson) {
                                entity?.contentJson?.let { viewModel.repository.parseLessonContent(it) }
                            }
                            LessonPlanDetailScreen(
                                entity = entity,
                                parsed = parsed,
                                isUrdu = isUrdu,
                                onBack = { navController.popBackStack() },
                                onSaveEdit = { e, updated -> viewModel.updateLessonPlan(e, updated) },
                                onDuplicate = { viewModel.duplicateLessonPlan(it) },
                                onToggleCompleted = { viewModel.toggleLessonCompleted(it) },
                                onDelete = {
                                    viewModel.deleteLessonPlan(it)
                                    navController.popBackStack()
                                },
                                onExportPdf = { title, meta, isUrduDoc, sections ->
                                    viewModel.exportAndSharePdf(context, "lesson_plan", title, meta, isUrduDoc, sections)
                                }
                            )
                        }

                        composable(AppRoutes.WORKSHEET_GENERATOR) {
                            WorksheetGeneratorScreen(
                                generationState = generationState,
                                isUrdu = isUrdu,
                                onBack = {
                                    viewModel.clearGenerationState()
                                    navController.popBackStack()
                                },
                                onGenerate = { viewModel.generateWorksheet(it) },
                                onCreatedNavigate = { id ->
                                    navController.navigate(AppRoutes.worksheetDetail(id)) {
                                        popUpTo(AppRoutes.WORKSHEET_GENERATOR) { inclusive = true }
                                    }
                                },
                                onClearState = { viewModel.clearGenerationState() }
                            )
                        }

                        composable(
                            route = AppRoutes.WORKSHEET_DETAIL,
                            arguments = listOf(navArgument("id") { type = NavType.StringType })
                        ) { entry ->
                            val id = entry.arguments?.getString("id").orEmpty()
                            val entity = worksheets.firstOrNull { it.id == id }
                            val parsed = remember(entity?.questionsJson) {
                                entity?.questionsJson?.let { viewModel.repository.parseWorksheet(it) }
                            }
                            WorksheetDetailScreen(
                                entity = entity,
                                parsed = parsed,
                                isUrdu = isUrdu,
                                onBack = { navController.popBackStack() },
                                onUpdate = { e, updated -> viewModel.updateWorksheet(e, updated) },
                                onDuplicate = { viewModel.duplicateWorksheet(it) },
                                onDelete = {
                                    viewModel.deleteWorksheet(it)
                                    navController.popBackStack()
                                },
                                onExportPdf = { title, meta, isUrduDoc, sections ->
                                    viewModel.exportAndSharePdf(context, "worksheet", title, meta, isUrduDoc, sections)
                                }
                            )
                        }

                        composable(AppRoutes.QUIZ_GENERATOR) {
                            QuizGeneratorScreen(
                                generationState = generationState,
                                isUrdu = isUrdu,
                                onBack = {
                                    viewModel.clearGenerationState()
                                    navController.popBackStack()
                                },
                                onGenerate = { viewModel.generateQuiz(it) },
                                onCreatedNavigate = { id ->
                                    navController.navigate(AppRoutes.quizDetail(id)) {
                                        popUpTo(AppRoutes.QUIZ_GENERATOR) { inclusive = true }
                                    }
                                },
                                onClearState = { viewModel.clearGenerationState() }
                            )
                        }

                        composable(
                            route = AppRoutes.QUIZ_DETAIL,
                            arguments = listOf(navArgument("id") { type = NavType.StringType })
                        ) { entry ->
                            val id = entry.arguments?.getString("id").orEmpty()
                            val entity = quizzes.firstOrNull { it.id == id }
                            val parsed = remember(entity?.questionsJson) {
                                entity?.questionsJson?.let { viewModel.repository.parseQuiz(it) }
                            }
                            QuizDetailScreen(
                                quiz = entity,
                                parsed = parsed,
                                attempts = quizAttempts,
                                isUrdu = isUrdu,
                                onBack = { navController.popBackStack() },
                                onRecordAttempt = { q, correct, total, secs, summary ->
                                    viewModel.recordQuizAttempt(q, correct, total, secs, summary)
                                },
                                onDeleteQuiz = {
                                    viewModel.deleteQuiz(it)
                                    navController.popBackStack()
                                },
                                onExportPdf = { title, meta, isUrduDoc, sections ->
                                    viewModel.exportAndSharePdf(context, "quiz", title, meta, isUrduDoc, sections)
                                }
                            )
                        }

                        composable(AppRoutes.ASSESSMENT_GENERATOR) {
                            AssessmentGeneratorScreen(
                                availableSlos = curriculumSlos,
                                generationState = generationState,
                                isUrdu = isUrdu,
                                onBack = {
                                    viewModel.clearGenerationState()
                                    navController.popBackStack()
                                },
                                onGenerate = { viewModel.generateAssessment(it) },
                                onCreatedNavigate = { id ->
                                    navController.navigate(AppRoutes.assessmentDetail(id)) {
                                        popUpTo(AppRoutes.ASSESSMENT_GENERATOR) { inclusive = true }
                                    }
                                },
                                onClearState = { viewModel.clearGenerationState() }
                            )
                        }

                        composable(
                            route = AppRoutes.ASSESSMENT_DETAIL,
                            arguments = listOf(navArgument("id") { type = NavType.StringType })
                        ) { entry ->
                            val id = entry.arguments?.getString("id").orEmpty()
                            val entity = assessments.firstOrNull { it.id == id }
                            val parsed = remember(entity?.paperJson) {
                                entity?.paperJson?.let { viewModel.repository.parseAssessment(it) }
                            }
                            AssessmentDetailScreen(
                                entity = entity,
                                parsed = parsed,
                                isUrdu = isUrdu,
                                onBack = { navController.popBackStack() },
                                onDelete = {
                                    viewModel.deleteAssessment(it)
                                    navController.popBackStack()
                                },
                                onExportPdf = { title, meta, isUrduDoc, sections ->
                                    viewModel.exportAndSharePdf(context, "assessment", title, meta, isUrduDoc, sections)
                                }
                            )
                        }

                        composable(AppRoutes.AI_ASSISTANT) {
                            AiAssistantScreen(
                                conversations = conversations,
                                observeMessages = { viewModel.observeMessages(it) },
                                generationState = generationState,
                                isUrdu = isUrdu,
                                onBack = { navController.popBackStack() },
                                onCreateConversation = { level, lang, onCreated ->
                                    viewModel.startNewConversation(level, lang, onCreated)
                                },
                                onSendMessage = { convId, level, lang, history, prompt ->
                                    viewModel.sendAssistantMessage(convId, level, lang, history, prompt)
                                },
                                onDeleteConversation = { viewModel.deleteConversation(it) }
                            )
                        }

                        composable(AppRoutes.CLASSROOMS) {
                            ClassroomManagementScreen(
                                classrooms = classrooms,
                                allStudents = allStudents,
                                isUrdu = isUrdu,
                                onBack = { navController.popBackStack() },
                                onSaveClassroom = { name, grade, subjects ->
                                    viewModel.saveClassroom(name, grade, subjects)
                                },
                                onIncrementCompletedLessons = { viewModel.markClassLessonCompleted(it) },
                                onDeleteClassroom = { viewModel.deleteClassroom(it) },
                                onSaveStudent = { classId, name, roll, grade, score, remarks ->
                                    viewModel.saveStudent(classId, name, roll, grade, score, remarks)
                                },
                                onDeleteStudent = { viewModel.deleteStudent(it) }
                            )
                        }

                        composable(AppRoutes.CURRICULUM_ADMIN) {
                            CurriculumAdminScreen(
                                slos = curriculumSlos,
                                isUrdu = isUrdu,
                                onBack = { navController.popBackStack() },
                                onImportFile = { uri -> viewModel.importCurriculumFile(context, uri) },
                                onAddSlo = { prov, board, curr, grade, subj, chap, topic, code, desc ->
                                    viewModel.addCustomSlo(prov, board, curr, grade, subj, chap, topic, code, desc)
                                },
                                onDeleteSlo = { viewModel.deleteCurriculumSlo(it) }
                            )
                        }

                        composable(AppRoutes.SUBSCRIPTION) {
                            SubscriptionScreen(
                                currentPlan = profile?.subscriptionPlan ?: "FREE",
                                bonusCredits = prefs.bonusCredits,
                                adStatus = adStatus,
                                adError = adError,
                                isUrdu = isUrdu,
                                onWatchRewardedAd = { launchRewardedAd() },
                                onReloadRewardedAd = { RewardedAdManager.loadRewardedAd(context.applicationContext) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppRoutes.NOTIFICATIONS) {
                            NotificationsScreen(
                                prefs = prefs,
                                onBack = { navController.popBackStack() },
                                onSaveReminders = { daily, weekly ->
                                    viewModel.updateReminders(context, daily, weekly)
                                }
                            )
                        }

                        composable(AppRoutes.SETTINGS) {
                            SettingsScreen(
                                prefs = prefs,
                                isUrdu = isUrdu,
                                onBack = { navController.popBackStack() },
                                onLanguageChange = { viewModel.setLanguage(it) },
                                onThemeChange = { viewModel.setThemeMode(it) },
                                onDeleteLocalData = { viewModel.deleteLocalAccount() }
                            )
                        }

                        composable(
                            route = AppRoutes.INFO_PAGE,
                            arguments = listOf(navArgument("page") { type = NavType.StringType })
                        ) { entry ->
                            StaticInfoScreen(
                                page = entry.arguments?.getString("page") ?: "about",
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        ModalBottomSheet(onDismissRequest = { showCreateSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isUrdu) "نیا تدریسی مواد تیار کریں" else "Create Teaching Material",
                    style = MaterialTheme.typography.titleLarge
                )
                CreateMenuOption(
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    title = strings.createLessonPlan,
                    subtitle = "SLO-aligned daily lesson plan with Urdu/English support",
                    onClick = {
                        showCreateSheet = false
                        navController.navigate(AppRoutes.LESSON_GENERATOR)
                    }
                )
                CreateMenuOption(
                    icon = Icons.AutoMirrored.Outlined.Assignment,
                    title = strings.generateWorksheet,
                    subtitle = "Printable student worksheet & teacher answer key",
                    onClick = {
                        showCreateSheet = false
                        navController.navigate(AppRoutes.WORKSHEET_GENERATOR)
                    }
                )
                CreateMenuOption(
                    icon = Icons.Outlined.Quiz,
                    title = strings.createQuiz,
                    subtitle = "Interactive MCQ quiz with practice timer & key",
                    onClick = {
                        showCreateSheet = false
                        navController.navigate(AppRoutes.QUIZ_GENERATOR)
                    }
                )
                CreateMenuOption(
                    icon = Icons.Outlined.FactCheck,
                    title = strings.generateAssessment,
                    subtitle = "Weekly exam paper with marks & SLO rubric",
                    onClick = {
                        showCreateSheet = false
                        navController.navigate(AppRoutes.ASSESSMENT_GENERATOR)
                    }
                )
                CreateMenuOption(
                    icon = Icons.Outlined.AutoAwesome,
                    title = strings.aiAssistant,
                    subtitle = "Bilingual Gemini AI teaching & translation assistant",
                    onClick = {
                        showCreateSheet = false
                        navController.navigate(AppRoutes.AI_ASSISTANT)
                    }
                )
            }
        }
    }
}

@Composable
private fun CreateMenuOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    ElevatedCard(onClick = onClick, shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.secondary)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null)
        }
    }
}
