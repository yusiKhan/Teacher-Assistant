package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.local.CurriculumSloEntity
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.TeacherTopBar
import com.example.ui.components.VerificationBadge
import com.example.ui.navigation.PakistanEducationCatalog
import com.example.util.rememberAppStrings

@Composable
fun CurriculumAdminScreen(
    slos: List<CurriculumSloEntity>,
    isUrdu: Boolean,
    onBack: () -> Unit,
    onImportFile: (Uri) -> Unit,
    onAddSlo: (province: String, board: String, curriculum: String, grade: String, subject: String, chapter: String, topic: String, code: String, desc: String) -> Unit,
    onDeleteSlo: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = rememberAppStrings(isUrdu)
    var showAddDialog by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportFile(uri)
    }

    Scaffold(
        topBar = {
            TeacherTopBar(
                title = strings.curriculumTitle,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { filePicker.launch(arrayOf("application/json", "text/csv", "text/comma-separated-values", "*/*")) }) {
                        Icon(Icons.Outlined.UploadFile, contentDescription = "Import CSV or JSON")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Outlined.Add, null) },
                text = { Text("Add SLO") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            ) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Import-Ready Curriculum & SLO Repository", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Official Punjab/SNC SLOs are never fabricated. Tap the upload icon to import verified CSV or JSON curriculum datasets, or add your own verified SLO records.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(slos, key = { it.id }) { slo ->
                    ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VerificationBadge(
                                    isVerifiedOfficial = slo.isVerifiedImport,
                                    label = if (slo.isVerifiedImport) "Imported • ${slo.sloCode}" else "Template • ${slo.sloCode}"
                                )
                                IconButton(onClick = { onDeleteSlo(slo.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete SLO")
                                }
                            }
                            Text("${slo.grade} • ${slo.subject} — ${slo.topic}", style = MaterialTheme.typography.titleSmall)
                            Text(slo.sloDescription, style = MaterialTheme.typography.bodyMedium)
                            Text("${slo.province} • ${slo.curriculumName} • ${slo.referenceSource} (${slo.version})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var province by remember { mutableStateOf("Punjab") }
        var board by remember { mutableStateOf("PCTB") }
        var curriculum by remember { mutableStateOf("Punjab Curriculum / SNC") }
        var grade by remember { mutableStateOf("Grade 5") }
        var subject by remember { mutableStateOf("General Science") }
        var chapter by remember { mutableStateOf("") }
        var topic by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Curriculum SLO") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownSelectorField("Province", province, PakistanEducationCatalog.provinces, { province = it })
                    DropdownSelectorField("Grade", grade, PakistanEducationCatalog.grades, { grade = it })
                    DropdownSelectorField("Subject", subject, PakistanEducationCatalog.subjects, { subject = it })
                    OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text("Chapter") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("SLO Code (e.g., SCI-5-01)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("SLO Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (code.isNotBlank() && desc.isNotBlank()) {
                        onAddSlo(province, board, curriculum, grade, subject, chapter, topic, code, desc)
                        showAddDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}
