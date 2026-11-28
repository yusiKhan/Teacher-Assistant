package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.TeacherProfileEntity
import com.example.ui.components.DropdownSelectorField
import com.example.ui.navigation.PakistanEducationCatalog
import com.example.util.onGoogleSignInClicked
import com.example.util.rememberAppStrings

@Composable
fun AuthScreen(
    isUrdu: Boolean,
    onToggleLanguage: (String) -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val strings = rememberAppStrings(isUrdu)

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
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
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            FilledTonalButton(
                onClick = { onToggleLanguage(if (isUrdu) "en" else "ur") },
                modifier = Modifier.testTag("auth_language_toggle")
            ) {
                Text(if (isUrdu) "English" else "اردو")
            }
        }

        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column {
                Image(
                    painter = painterResource(R.drawable.img_onboarding_welcome),
                    contentDescription = strings.signInTitle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                    contentScale = ContentScale.Crop
                )
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.signInTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = strings.signInSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        ElevatedCard(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (isUrdu) "گوگل اکاؤنٹ سے سائن ان کریں" else "Sign in with your Google Account",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (isUrdu) {
                        "آپ کے اسباق، ورک شیٹس، کلاسز اور کوئز کلاؤڈ فائراسٹور میں محفوظ رہیں گے۔"
                    } else {
                        "Sync your Punjab/SNC lesson plans, worksheets, quizzes, and classrooms securely with Cloud Firestore & Gemini AI."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        isLoading = true
                        errorMessage = null
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Outlined.Login, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text(if (isUrdu) "گوگل کے ساتھ سائن ان کریں" else "Sign in with Google")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingWizardScreen(
    existingProfile: TeacherProfileEntity?,
    firebaseEmail: String,
    firebaseDisplayName: String,
    isUrdu: Boolean,
    onComplete: (TeacherProfileEntity) -> Unit
) {
    val strings = rememberAppStrings(isUrdu)
    var step by remember { mutableIntStateOf(0) }

    var fullName by remember { mutableStateOf(existingProfile?.fullName?.ifBlank { firebaseDisplayName } ?: firebaseDisplayName) }
    var email by remember { mutableStateOf(existingProfile?.email?.ifBlank { firebaseEmail } ?: firebaseEmail) }
    var photoUri by remember { mutableStateOf<Uri?>(existingProfile?.photoUri?.let(Uri::parse)) }
    var country by remember { mutableStateOf(existingProfile?.country ?: "Pakistan") }
    var province by remember { mutableStateOf(existingProfile?.province ?: "Punjab") }
    var district by remember { mutableStateOf(existingProfile?.district ?: "Lahore") }

    var schoolName by remember { mutableStateOf(existingProfile?.schoolName ?: "") }
    var schoolType by remember { mutableStateOf(existingProfile?.schoolType ?: "Government") }
    var designation by remember { mutableStateOf(existingProfile?.designation ?: "PST (Primary)") }
    var experienceYears by remember { mutableStateOf(existingProfile?.experienceYears ?: "") }
    var preferredLang by remember { mutableStateOf(existingProfile?.preferredLanguage ?: if (isUrdu) "ur" else "en") }

    var selectedGrades by remember {
        mutableStateOf(
            existingProfile?.gradesTaught?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet()
                ?: setOf("Grade 5")
        )
    }
    var selectedSubjects by remember {
        mutableStateOf(
            existingProfile?.subjectsTaught?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet()
                ?: setOf("General Science", "Mathematics")
        )
    }
    var curriculum by remember { mutableStateOf(existingProfile?.curriculum ?: "Punjab Curriculum / SNC") }
    var medium by remember { mutableStateOf(existingProfile?.mediumOfInstruction ?: "English & Urdu") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUri = uri
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = if (isUrdu) "استاد کی پروفائل مکمل کریں" else "Teacher Profile Setup",
            style = MaterialTheme.typography.headlineMedium
        )
        LinearProgressIndicator(
            progress = { (step + 1) / 3f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
        )
        Text(
            text = "Step ${step + 1} of 3",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary
        )

        when (step) {
            0 -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (photoUri != null) {
                            AsyncImage(
                                model = photoUri,
                                contentDescription = "Profile photo",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(Icons.Outlined.AddAPhoto, contentDescription = "Pick photo", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Column {
                        Text("Profile Photo (Optional)", style = MaterialTheme.typography.titleSmall)
                        Text("Tap to select via Android Photo Picker", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; validationError = null },
                    label = { Text(strings.fullName) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = country,
                    onValueChange = { country = it },
                    label = { Text("Country") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                DropdownSelectorField(
                    label = "Province / Region",
                    selectedValue = province,
                    options = PakistanEducationCatalog.provinces,
                    onSelected = { province = it }
                )
                OutlinedTextField(
                    value = district,
                    onValueChange = { district = it },
                    label = { Text("District / City") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }
            1 -> {
                OutlinedTextField(
                    value = schoolName,
                    onValueChange = { schoolName = it },
                    label = { Text("School Name (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                DropdownSelectorField(
                    label = "School Type",
                    selectedValue = schoolType,
                    options = PakistanEducationCatalog.schoolTypes,
                    onSelected = { schoolType = it }
                )
                DropdownSelectorField(
                    label = "Teaching Designation",
                    selectedValue = designation,
                    options = PakistanEducationCatalog.designations,
                    onSelected = { designation = it }
                )
                OutlinedTextField(
                    value = experienceYears,
                    onValueChange = { experienceYears = it },
                    label = { Text("Teaching Experience (Years, Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                DropdownSelectorField(
                    label = "Preferred App Language",
                    selectedValue = if (preferredLang == "ur") "Urdu (اردو)" else "English",
                    options = listOf("English", "Urdu (اردو)"),
                    onSelected = { preferredLang = if (it.startsWith("Urdu")) "ur" else "en" }
                )
            }
            2 -> {
                DropdownSelectorField(
                    label = "Primary Curriculum",
                    selectedValue = curriculum,
                    options = PakistanEducationCatalog.curricula,
                    onSelected = { curriculum = it }
                )
                DropdownSelectorField(
                    label = "Medium of Instruction",
                    selectedValue = medium,
                    options = listOf("English", "Urdu", "English & Urdu"),
                    onSelected = { medium = it }
                )
                Text("Grades Taught", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PakistanEducationCatalog.grades.forEach { g ->
                        FilterChip(
                            selected = g in selectedGrades,
                            onClick = {
                                selectedGrades = if (g in selectedGrades) selectedGrades - g else selectedGrades + g
                            },
                            label = { Text(g) }
                        )
                    }
                }
                Text("Subjects Taught", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PakistanEducationCatalog.subjects.forEach { s ->
                        FilterChip(
                            selected = s in selectedSubjects,
                            onClick = {
                                selectedSubjects = if (s in selectedSubjects) selectedSubjects - s else selectedSubjects + s
                            },
                            label = { Text(s) }
                        )
                    }
                }
            }
        }

        if (validationError != null) {
            Text(validationError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (step > 0) {
                OutlinedButton(
                    onClick = { step--; validationError = null },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Back") }
            }
            Button(
                onClick = {
                    if (step == 0 && fullName.isBlank()) {
                        validationError = "Full name is required."
                    } else if (step < 2) {
                        step++
                        validationError = null
                    } else if (selectedGrades.isEmpty() || selectedSubjects.isEmpty()) {
                        validationError = "Select at least one grade and one subject."
                    } else {
                        onComplete(
                            TeacherProfileEntity(
                                fullName = fullName.trim(),
                                email = email.ifBlank { "teacher@school.pk" },
                                photoUri = photoUri?.toString(),
                                country = country.trim(),
                                province = province,
                                district = district.trim(),
                                schoolName = schoolName.trim(),
                                schoolType = schoolType,
                                designation = designation,
                                preferredLanguage = preferredLang,
                                experienceYears = experienceYears.trim(),
                                gradesTaught = selectedGrades.joinToString(", "),
                                subjectsTaught = selectedSubjects.joinToString(", "),
                                curriculum = curriculum,
                                mediumOfInstruction = medium
                            )
                        )
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("onboarding_next_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (step < 2) "Next" else strings.saveAndContinue)
            }
        }
    }
}
