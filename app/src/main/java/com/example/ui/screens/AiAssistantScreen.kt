package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ConversationEntity
import com.example.data.model.TeachingLevel
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FirebaseAiNoticeBanner
import com.example.ui.components.TeacherTopBar
import com.example.ui.viewmodel.GenerationUiState
import com.example.util.rememberAppStrings
import kotlinx.coroutines.flow.Flow

@Composable
fun AiAssistantScreen(
    conversations: List<ConversationEntity>,
    observeMessages: (String) -> Flow<List<ChatMessageEntity>>,
    generationState: GenerationUiState,
    isUrdu: Boolean,
    onBack: () -> Unit,
    onCreateConversation: (TeachingLevel, String, (String) -> Unit) -> Unit,
    onSendMessage: (String, TeachingLevel, String, List<ChatMessageEntity>, String) -> Unit,
    onDeleteConversation: (String) -> Unit
) {
    val strings = rememberAppStrings(isUrdu)
    var activeConversationId by remember(conversations) {
        mutableStateOf(conversations.firstOrNull()?.id)
    }
    var selectedLevel by remember { mutableStateOf(TeachingLevel.PRIMARY) }
    var responseLanguage by remember { mutableStateOf(if (isUrdu) "ur" else "en") }
    var promptText by remember { mutableStateOf("") }
    var showHistorySheet by remember { mutableStateOf(false) }

    val messages by remember(activeConversationId) {
        activeConversationId?.let(observeMessages) ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val quickPrompts = remember(responseLanguage) {
        if (responseLanguage == "ur") {
            listOf(
                "اس تصور کو سادہ اردو میں مثال کے ساتھ سمجھائیں",
                "طلبہ کی دلچسپی کے لیے 5 منٹ کی سرگرمی تجویز کریں",
                "والدین کے لیے حاضری اور کارکردگی کا پیغام لکھیں",
                "انگریزی سے اردو میں تعلیمی نوٹس ترجمہ کریں"
            )
        } else {
            listOf(
                "Explain Photosynthesis in simple language for Grade 5",
                "Suggest a 5-minute engagement activity for a large class",
                "Translate a science summary from English to Urdu",
                "Draft a polite parent message about weekly test prep"
            )
        }
    }

    Scaffold(
        topBar = {
            TeacherTopBar(
                title = strings.aiAssistant,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showHistorySheet = true }) {
                        Icon(Icons.Outlined.History, contentDescription = "Conversation history")
                    }
                    IconButton(onClick = {
                        onCreateConversation(selectedLevel, responseLanguage) { newId ->
                            activeConversationId = newId
                        }
                    }) {
                        Icon(Icons.Outlined.AddComment, contentDescription = "New conversation")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FirebaseAiNoticeBanner(title = strings.aiNoticeTitle, body = strings.aiNoticeBody)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(TeachingLevel.entries) { level ->
                        FilterChip(
                            selected = selectedLevel == level,
                            onClick = { selectedLevel = level },
                            label = { Text(if (responseLanguage == "ur") level.urduLabel else level.label) }
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = { responseLanguage = if (responseLanguage == "ur") "en" else "ur" },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(if (responseLanguage == "ur") "اردو" else "EN")
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickPrompts) { qp ->
                    AssistChip(
                        onClick = { promptText = qp },
                        label = { Text(qp, maxLines = 1) }
                    )
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (messages.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.AutoAwesome,
                        title = if (responseLanguage == "ur") "اپنے تدریسی معاون سے پوچھیں" else "Ask your Teaching Assistant",
                        subtitle = "Get concept explanations, EN↔UR translations, classroom management ideas, differentiated activities, and parent drafts."
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (msg.isFromTeacher) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (msg.isFromTeacher) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    tonalElevation = if (msg.isFromTeacher) 0.dp else 2.dp,
                                    modifier = Modifier.widthIn(max = 310.dp)
                                ) {
                                    Text(
                                        text = msg.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (msg.isFromTeacher) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (generationState is GenerationUiState.Loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    placeholder = { Text(if (responseLanguage == "ur") "یہاں سوال لکھیں..." else "Ask a teaching question...") },
                    modifier = Modifier.weight(1f).testTag("assistant_prompt_input"),
                    shape = RoundedCornerShape(16.dp),
                    maxLines = 3
                )
                FilledIconButton(
                    onClick = {
                        val trimmed = promptText.trim()
                        if (trimmed.isNotEmpty()) {
                            promptText = ""
                            val currentId = activeConversationId
                            if (currentId == null) {
                                onCreateConversation(selectedLevel, responseLanguage) { newId ->
                                    activeConversationId = newId
                                    onSendMessage(newId, selectedLevel, responseLanguage, emptyList(), trimmed)
                                }
                            } else {
                                onSendMessage(currentId, selectedLevel, responseLanguage, messages, trimmed)
                            }
                        }
                    },
                    modifier = Modifier.size(52.dp).testTag("assistant_send_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                }
            }
        }
    }

    if (showHistorySheet) {
        AlertDialog(
            onDismissRequest = { showHistorySheet = false },
            title = { Text("Saved Conversations") },
            text = {
                if (conversations.isEmpty()) {
                    Text("No conversations yet.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        conversations.forEach { conv ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(
                                    onClick = {
                                        activeConversationId = conv.id
                                        showHistorySheet = false
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text(conv.title) }
                                IconButton(onClick = {
                                    onDeleteConversation(conv.id)
                                    if (activeConversationId == conv.id) activeConversationId = null
                                }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete chat")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistorySheet = false }) { Text("Close") }
            }
        )
    }
}
