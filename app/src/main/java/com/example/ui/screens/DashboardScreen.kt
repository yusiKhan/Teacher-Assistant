package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.*
import com.example.data.repository.DashboardStats
import com.example.ui.components.*
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ProfessionalBlue
import com.example.util.RewardedAdStatus
import com.example.util.rememberAppStrings
import java.util.Calendar

@Composable
fun DashboardScreen(
    profile: TeacherProfileEntity?,
    stats: DashboardStats,
    recentLessons: List<LessonPlanEntity>,
    recentWorksheets: List<WorksheetEntity>,
    recentQuizzes: List<QuizEntity>,
    plannerTasks: List<PlannerTaskEntity>,
    bonusCredits: Int,
    adStatus: RewardedAdStatus,
    adError: String?,
    isUrdu: Boolean,
    onOpenProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
    onCreateLesson: () -> Unit,
    onCreateWorksheet: () -> Unit,
    onCreateQuiz: () -> Unit,
    onCreateAssessment: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenClassrooms: () -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenLessonDetail: (String) -> Unit,
    onWatchRewardedAd: () -> Unit,
    onReloadRewardedAd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = rememberAppStrings(isUrdu)
    val greeting = remember(isUrdu) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> strings.greetingMorning
            hour < 17 -> strings.greetingAfternoon
            else -> strings.greetingEvening
        }
    }
    val teacherName = profile?.fullName?.ifBlank { "Teacher" } ?: "Teacher"

    val tips = remember(isUrdu) {
        if (isUrdu) {
            listOf(
                "سبق کے آغاز میں 3 منٹ کا ذہنی آمادگی سوال طلبہ کی توجہ فوراً مرکوز کرتا ہے۔",
                "ہر سبق میں کم از کم ایک مقامی روزمرہ مثال شامل کریں تاکہ تصور پختہ ہو۔",
                "سبق کے آخر میں 2 منٹ کا ایگزٹ ٹکٹ لے کر اگلے دن کی دہرائی طے کریں۔"
            )
        } else {
            listOf(
                "Start with a 3-minute Think-Pair-Share warm-up to activate prior knowledge across large classes.",
                "Pair key English science/math terms with simple Urdu explanations for deeper bilingual retention.",
                "Use a 2-question exit ticket at the end of class to spot misconceptions before the weekly assessment."
            )
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Hero Header Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_dashboard_hero),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        DeepNavy.copy(alpha = 0.90f),
                                        DeepNavy.copy(alpha = 0.55f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_teacher_emblem),
                                    contentDescription = strings.appTitle,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column {
                                    Text(
                                        text = strings.appTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White
                                    )
                                    Text(
                                        text = profile?.curriculum ?: "Punjab / SNC",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AccentTeal
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = onOpenNotifications,
                                    modifier = Modifier.testTag("dashboard_notifications_btn")
                                ) {
                                    Icon(Icons.Outlined.Notifications, contentDescription = "Notifications", tint = Color.White)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.18f))
                                        .clickable(onClick = onOpenProfile)
                                        .testTag("dashboard_profile_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!profile?.photoUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = profile?.photoUri,
                                            contentDescription = "Teacher profile",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Icon(Icons.Outlined.Person, contentDescription = "Profile", tint = Color.White)
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "$greeting, $teacherName",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${profile?.designation ?: "Educator"} • ${profile?.province ?: "Punjab"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFDBEAFE)
                            )
                        }
                    }
                }
            }
        }

        // Notice Banner
        item {
            FirebaseAiNoticeBanner(
                title = strings.aiNoticeTitle,
                body = strings.aiNoticeBody
            )
        }

        // A. Quick Actions (6 Actions)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.quickActions, style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = strings.createLessonPlan,
                        subtitle = "19-section plan",
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        tint = DeepNavy,
                        testTag = "qa_lesson_plan",
                        onClick = onCreateLesson,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = strings.generateWorksheet,
                        subtitle = "Printable + key",
                        icon = Icons.Outlined.Description,
                        tint = ProfessionalBlue,
                        testTag = "qa_worksheet",
                        onClick = onCreateWorksheet,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = strings.createQuiz,
                        subtitle = "Practice & score",
                        icon = Icons.Outlined.Quiz,
                        tint = AccentTeal,
                        testTag = "qa_quiz",
                        onClick = onCreateQuiz,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = strings.generateAssessment,
                        subtitle = "Weekly exam",
                        icon = Icons.AutoMirrored.Outlined.Assignment,
                        tint = Color(0xFF7C3AED),
                        testTag = "qa_assessment",
                        onClick = onCreateAssessment,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = strings.teachingActivity,
                        subtitle = "Classrooms & roster",
                        icon = Icons.Outlined.Groups,
                        tint = Color(0xFFD97706),
                        testTag = "qa_classrooms",
                        onClick = onOpenClassrooms,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = strings.aiAssistant,
                        subtitle = "EN/UR coach",
                        icon = Icons.Outlined.AutoAwesome,
                        tint = ProfessionalBlue,
                        testTag = "qa_assistant",
                        onClick = onOpenAssistant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // B. Teaching Overview (Live Room Stats)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.teachingOverview, style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatOverviewCard(
                        label = strings.totalLessonPlans,
                        count = stats.totalLessonPlans,
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        accentColor = DeepNavy,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenLibrary
                    )
                    StatOverviewCard(
                        label = strings.savedWorksheets,
                        count = stats.savedWorksheets,
                        icon = Icons.Outlined.Description,
                        accentColor = ProfessionalBlue,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenLibrary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatOverviewCard(
                        label = strings.createdQuizzes,
                        count = stats.createdQuizzes,
                        icon = Icons.Outlined.Quiz,
                        accentColor = AccentTeal,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenLibrary
                    )
                    StatOverviewCard(
                        label = strings.upcomingAssessments,
                        count = stats.upcomingAssessments,
                        icon = Icons.AutoMirrored.Outlined.Assignment,
                        accentColor = Color(0xFF7C3AED),
                        modifier = Modifier.weight(1f),
                        onClick = onOpenLibrary
                    )
                }
            }
        }

        // B2. Rewarded Ad Credits Card
        item {
            RewardedCreditsCard(
                bonusCredits = bonusCredits,
                adStatus = adStatus,
                adError = adError,
                isUrdu = isUrdu,
                onWatchAd = onWatchRewardedAd,
                onRetryLoad = onReloadRewardedAd,
                buttonTestTag = "watch_rewarded_ad_button"
            )
        }

        // C. Recent Activities
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.recentActivities, style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onOpenLibrary) { Text("View Library") }
            }
        }

        if (recentLessons.isEmpty() && recentWorksheets.isEmpty() && recentQuizzes.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.School,
                    title = strings.noItemsYet,
                    subtitle = "Create your first lesson plan, worksheet, or quiz to see live teaching activity here.",
                    actionLabel = strings.createLessonPlan,
                    onAction = onCreateLesson
                )
            }
        } else {
            items(recentLessons.take(3), key = { "lesson_${it.id}" }) { lesson ->
                ElevatedCard(
                    onClick = { onOpenLessonDetail(lesson.id) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = lesson.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${lesson.grade} • ${lesson.subject} • ${lesson.durationMinutes} min",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AssistChip(
                            onClick = { onOpenLessonDetail(lesson.id) },
                            label = { Text(lesson.status) }
                        )
                    }
                }
            }
        }

        // D. Weekly Teaching Planner Preview
        item {
            Card(
                onClick = onOpenPlanner,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.weeklyPlanner, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Mon – Sat (${plannerTasks.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (plannerTasks.isEmpty()) {
                        Text(
                            text = "Schedule Monday to Saturday lessons and assessment tasks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        plannerTasks.take(3).forEach { task ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Badge(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(task.dayOfWeek, modifier = Modifier.padding(horizontal = 4.dp))
                                }
                                Text(
                                    text = "${task.title} (${task.grade})",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // E. Quick Tips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.quickTips, style = MaterialTheme.typography.titleMedium)
                tips.forEach { tip ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Outlined.Lightbulb,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(tip, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
