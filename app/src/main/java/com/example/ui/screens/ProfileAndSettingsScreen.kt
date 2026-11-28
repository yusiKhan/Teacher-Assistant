package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.data.local.AppPreferencesState
import com.example.data.local.TeacherProfileEntity
import com.example.ui.components.RewardedCreditsCard
import com.example.ui.components.TeacherTopBar
import com.example.ui.theme.AppThemeMode
import com.example.util.RewardedAdStatus
import com.example.util.rememberAppStrings
import com.example.util.signOutUser

@Composable
fun ProfileScreen(
    profile: TeacherProfileEntity?,
    prefs: AppPreferencesState,
    isUrdu: Boolean,
    onEditOnboarding: () -> Unit,
    onOpenClassrooms: () -> Unit,
    onOpenCurriculum: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInfo: (String) -> Unit,
    onSignOut: suspend () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val strings = rememberAppStrings(isUrdu)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ElevatedCard(shape = RoundedCornerShape(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (!profile?.photoUri.isNullOrBlank()) {
                        AsyncImage(
                            model = profile?.photoUri,
                            contentDescription = "Profile photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(32.dp))
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(profile?.fullName ?: "Educator", style = MaterialTheme.typography.titleLarge)
                    Text(profile?.email ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${profile?.designation ?: ""} • ${profile?.province ?: "Punjab"}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                }
                IconButton(onClick = onEditOnboarding) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit profile")
                }
            }
        }

        ProfileActionRow(Icons.Outlined.Groups, strings.classroomsTitle, "Manage classes, rolls & marks", onOpenClassrooms)
        ProfileActionRow(Icons.Outlined.AccountTree, strings.curriculumTitle, "Browse & import Punjab/SNC SLOs", onOpenCurriculum)
        ProfileActionRow(Icons.Outlined.WorkspacePremium, strings.subscriptionTitle, "Plan: ${profile?.subscriptionPlan ?: "FREE"}", onOpenSubscription)
        ProfileActionRow(Icons.Outlined.NotificationsActive, "Notifications & Reminders", "Daily lesson & weekly test reminders", onOpenNotifications)
        ProfileActionRow(Icons.Outlined.Settings, strings.settingsTitle, "Language (${prefs.appLanguage.uppercase()}), Theme (${prefs.themeMode.name})", onOpenSettings)
        ProfileActionRow(Icons.Outlined.PrivacyTip, "Privacy Policy", "How your teaching data is protected", { onOpenInfo("privacy") })
        ProfileActionRow(Icons.Outlined.Gavel, "Terms & Conditions", "Usage terms & curriculum disclaimer", { onOpenInfo("terms") })
        ProfileActionRow(Icons.Outlined.Info, "About Application", "AI Teacher Assistant: Lesson Plan", { onOpenInfo("about") })

        OutlinedButton(
            onClick = {
                signOutUser(
                    credentialManager = credentialManager,
                    scope = scope,
                    onBeforeSignOut = onSignOut
                )
            },
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
        ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (isUrdu) "لاگ آؤٹ" else "Sign Out")
        }
    }
}

@Composable
private fun ProfileActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    ElevatedCard(onClick = onClick, shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null)
        }
    }
}

@Composable
fun SubscriptionScreen(
    currentPlan: String,
    bonusCredits: Int,
    adStatus: RewardedAdStatus,
    adError: String?,
    isUrdu: Boolean,
    onWatchRewardedAd: () -> Unit,
    onReloadRewardedAd: () -> Unit,
    onBack: () -> Unit
) {
    val strings = rememberAppStrings(isUrdu)
    var infoMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(topBar = { TeacherTopBar(strings.subscriptionTitle, onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            RewardedCreditsCard(
                bonusCredits = bonusCredits,
                adStatus = adStatus,
                adError = adError,
                isUrdu = isUrdu,
                onWatchAd = onWatchRewardedAd,
                onRetryLoad = onReloadRewardedAd,
                buttonTestTag = "subscription_rewarded_ad_button"
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
            ) {
                Text(
                    text = "Current Plan: $currentPlan. Google Play Billing purchase verification requires Play Console product IDs and Cloud Functions backend verification before live charges can be processed.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }

            PlanComparisonCard(
                title = "Free Educator Plan",
                badge = if (currentPlan == "FREE") "Active" else "Starter",
                features = listOf(
                    "Core lesson plan, worksheet & quiz generation",
                    "Personal library & offline Room caching",
                    "Classroom & student record organizer",
                    "Bilingual English & Urdu RTL interface"
                ),
                ctaLabel = "Current Free Plan",
                enabled = false,
                onClick = {}
            )

            PlanComparisonCard(
                title = "Teacher Pro (Monthly / Annual)",
                badge = "Pro",
                features = listOf(
                    "Higher AI generation limits via Firebase AI Logic",
                    "Advanced differentiated lesson plans & weekly papers",
                    "Unlimited printable PDF exports",
                    "Full AI Assistant conversation history"
                ),
                ctaLabel = "Configure Play Billing",
                enabled = true,
                onClick = {
                    infoMessage = "Connect Google Play Billing Library & Cloud Functions purchase verification to activate Teacher Pro."
                }
            )

            PlanComparisonCard(
                title = "School Package",
                badge = "Institutional",
                features = listOf(
                    "Multiple teacher accounts & shared verified SLOs",
                    "School administrator analytics dashboard",
                    "Centralized Punjab/SNC curriculum management"
                ),
                ctaLabel = "Request School Setup",
                enabled = true,
                onClick = {
                    infoMessage = "School institutional billing requires Firebase Cloud Functions admin verification."
                }
            )

            if (infoMessage != null) {
                AlertDialog(
                    onDismissRequest = { infoMessage = null },
                    title = { Text("Billing Setup Required") },
                    text = { Text(infoMessage!!) },
                    confirmButton = { TextButton(onClick = { infoMessage = null }) { Text("OK") } }
                )
            }
        }
    }
}

@Composable
private fun PlanComparisonCard(
    title: String,
    badge: String,
    features: List<String>,
    ctaLabel: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    ElevatedCard(shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                AssistChip(onClick = {}, label = { Text(badge) })
            }
            features.forEach { feat ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                    Text(feat, style = MaterialTheme.typography.bodySmall)
                }
            }
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) { Text(ctaLabel) }
        }
    }
}

@Composable
fun NotificationsScreen(
    prefs: AppPreferencesState,
    onBack: () -> Unit,
    onSaveReminders: (daily: Boolean, weekly: Boolean) -> Unit
) {
    val context = LocalContext.current
    var dailyEnabled by remember(prefs) { mutableStateOf(prefs.dailyReminderEnabled) }
    var weeklyEnabled by remember(prefs) { mutableStateOf(prefs.weeklyReminderEnabled) }
    var permissionMessage by remember { mutableStateOf<String?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSaveReminders(dailyEnabled, weeklyEnabled)
        } else {
            permissionMessage = "Notification permission denied. Enable it in Android Settings to receive reminders."
        }
    }

    fun applyReminders(nextDaily: Boolean, nextWeekly: Boolean) {
        dailyEnabled = nextDaily
        weeklyEnabled = nextWeekly
        if ((nextDaily || nextWeekly) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        onSaveReminders(nextDaily, nextWeekly)
    }

    Scaffold(topBar = { TeacherTopBar("Notifications & Reminders", onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Daily Lesson Prep Reminder", style = MaterialTheme.typography.titleSmall)
                        Text("Evening reminder at 7:00 PM to review tomorrow's lesson.", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = dailyEnabled, onCheckedChange = { applyReminders(it, weeklyEnabled) })
                }
            }
            ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Weekly Assessment Reminder", style = MaterialTheme.typography.titleSmall)
                        Text("Thursday reminder to prepare weekly tests & marking schemes.", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = weeklyEnabled, onCheckedChange = { applyReminders(dailyEnabled, it) })
                }
            }
            if (permissionMessage != null) {
                Text(permissionMessage!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun SettingsScreen(
    prefs: AppPreferencesState,
    isUrdu: Boolean,
    onBack: () -> Unit,
    onLanguageChange: (String) -> Unit,
    onThemeChange: (AppThemeMode) -> Unit,
    onDeleteLocalData: () -> Unit
) {
    val strings = rememberAppStrings(isUrdu)
    var confirmDelete by remember { mutableStateOf(false) }

    Scaffold(topBar = { TeacherTopBar(strings.settingsTitle, onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = prefs.appLanguage != "ur",
                    onClick = { onLanguageChange("en") },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text("English (LTR)") }
                SegmentedButton(
                    selected = prefs.appLanguage == "ur",
                    onClick = { onLanguageChange("ur") },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text("اردو (RTL)") }
            }

            Text(strings.themeLabel, style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                AppThemeMode.entries.forEachIndexed { idx, mode ->
                    SegmentedButton(
                        selected = prefs.themeMode == mode,
                        onClick = { onThemeChange(mode) },
                        shape = SegmentedButtonDefaults.itemShape(idx, AppThemeMode.entries.size)
                    ) { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { confirmDelete = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Clear Local Cache & Reset Profile")
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Reset Local Data?") },
            text = { Text("This removes locally cached lessons, classes, and profile preferences on this device.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteLocalData()
                    confirmDelete = false
                }) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun StaticInfoScreen(page: String, onBack: () -> Unit) {
    val (title, body) = when (page) {
        "privacy" -> "Privacy Policy" to "AI Teacher Assistant stores your profile, lesson plans, worksheets, quizzes, and classroom records privately under your authenticated Google account in Cloud Firestore and locally in encrypted app storage. Student records store only essential academic fields (name, roll number, grade, and scores) and are accessible only to your authenticated account."
        "terms" -> "Terms & Conditions" to "AI-generated lesson plans, worksheets, quizzes, and assessments are produced using Gemini via Firebase AI Logic as teacher preparation aids. They are not officially approved by any provincial textbook board unless verified by the teacher against official Punjab Curriculum / SNC textbooks and SLOs."
        else -> "About AI Teacher Assistant" to "AI Teacher Assistant: Lesson Plan is built natively for teachers in Pakistan supporting Punjab Curriculum, Single National Curriculum (SNC), Student Learning Outcomes (SLOs), bilingual English & Urdu RTL workflows, printable A4 PDF exports, and offline Room caching."
    }

    Scaffold(topBar = { TeacherTopBar(title, onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                Text(body, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(18.dp))
            }
        }
    }
}
