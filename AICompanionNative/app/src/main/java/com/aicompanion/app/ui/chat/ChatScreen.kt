package com.aicompanion.app.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aicompanion.app.data.local.ConversationEntity
import com.aicompanion.app.data.local.MessageEntity
import com.aicompanion.app.data.repo.AppRepository
import com.aicompanion.app.ui.theme.LocalAppExtras
import com.aicompanion.app.util.QuickTemplates
import kotlinx.coroutines.launch

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    repo: AppRepository,
    onOpenSettings: () -> Unit,
    onOpenToolbox: () -> Unit
) {
    val vm: ChatViewModel = viewModel(factory = ChatViewModel.Factory(repo))
    val ui by vm.ui.collectAsState()
    val settings by vm.settings.collectAsState()
    val conversations by vm.conversations.collectAsState()
    val messages by vm.messages.collectAsState()
    val extras = LocalAppExtras.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val listState = rememberLazyListState()
    val keyboard = LocalSoftwareKeyboardController.current

    // 消息变化时自动滚动到底部
    LaunchedEffect(messages.size, ui.streamingText) {
        if (messages.isNotEmpty() || ui.streamingText.isNotEmpty()) {
            listState.animateScrollToItem((messages.size + if (ui.streamingText.isNotEmpty()) 1 else 0))
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ConversationDrawer(
                conversations = conversations,
                currentId = ui.currentConvId,
                companionName = settings.companionName,
                avatarEmoji = settings.avatarEmoji,
                onSelect = { vm.switchConversation(it); scope.launch { drawerState.close() } },
                onNew = { vm.newConversation(); scope.launch { drawerState.close() } },
                onDelete = { vm.deleteConversation(it) },
                onPin = { c, p -> vm.togglePin(c, p) },
                onOpenSettings = { onOpenSettings(); scope.launch { drawerState.close() } },
                onOpenToolbox = { onOpenToolbox(); scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(34.dp).clip(CircleShape).background(extras.glassActive),
                                contentAlignment = Alignment.Center
                            ) { Text(settings.avatarEmoji, fontSize = 16.sp) }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(settings.companionName, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (ui.isStreaming) "正在输入..." else "在线",
                                    fontSize = 12.sp,
                                    color = if (ui.isStreaming) extras.textMuted else extras.accentGreen
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "对话列表")
                        }
                    },
                    actions = {
                        IconButton(onClick = { vm.clearCurrentMessages() }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "清空对话")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.9f)
                    )
                )
            },
            bottomBar = {
                InputBar(
                    isStreaming = ui.isStreaming,
                    apiConfigured = settings.isApiConfigured,
                    onSend = { vm.sendMessage(it); keyboard?.hide() },
                    onStop = { vm.stopStreaming() }
                )
            }
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                // 错误提示
                ui.error?.let { err ->
                    Surface(
                        color = extras.accentWarm.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("⚠️ $err", fontSize = 12.sp, color = extras.accentWarm, modifier = Modifier.weight(1f))
                            TextButton(onClick = { vm.clearError() }) { Text("关闭", fontSize = 12.sp) }
                        }
                    }
                }

                if (messages.isEmpty() && !ui.isStreaming) {
                    WelcomeScreen(
                        companionName = settings.companionName,
                        avatarEmoji = settings.avatarEmoji,
                        apiConfigured = settings.isApiConfigured,
                        onSuggestion = {
                            if (settings.isApiConfigured) vm.sendMessage(it)
                            else onOpenSettings()
                        },
                        onOpenSettings = onOpenSettings
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        items(messages) { msg ->
                            MessageBubble(
                                message = msg,
                                companionName = settings.companionName,
                                avatarEmoji = settings.avatarEmoji,
                                showTimestamp = settings.showTimestamp,
                                isLast = msg.id == messages.lastOrNull { it.role == "assistant" }?.id,
                                onCopy = { copyToClipboard(context, it) },
                                onRegenerate = { vm.regenerate() }
                            )
                        }
                        // 流式输出预览
                        if (ui.isStreaming) {
                            item {
                                if (ui.streamingText.isEmpty()) {
                                    TypingIndicator(settings.avatarEmoji)
                                } else {
                                    // 临时气泡显示流式文本
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.Start
                                    ) {
                                        Box(
                                            modifier = Modifier.size(34.dp).clip(CircleShape).background(extras.glassActive),
                                            contentAlignment = Alignment.Center
                                        ) { Text(settings.avatarEmoji, fontSize = 16.sp) }
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp, 18.dp, 18.dp, 18.dp),
                                            color = extras.bubbleAI
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                                MarkdownContent(
                                                    ui.streamingText,
                                                    MaterialTheme.colorScheme.primary,
                                                    extras.textMuted,
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InputBar(
    isStreaming: Boolean,
    apiConfigured: Boolean,
    onSend: (String) -> Unit,
    onStop: () -> Unit
) {
    var text by remember { mutableStateOf("") }
    val extras = LocalAppExtras.current

    Surface(
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = extras.glass,
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("对 TA 说点什么...", fontSize = 15.sp, color = extras.textMuted) },
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = MaterialTheme.colorScheme.primary
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Send
                    ),
                    trailingIcon = if (text.isNotBlank() || isStreaming) {
                        {
                            if (isStreaming) {
                                IconButton(onClick = onStop) {
                                    Icon(Icons.Default.Stop, contentDescription = "停止", tint = extras.accentWarm)
                                }
                            } else {
                                IconButton(onClick = { onSend(text); text = "" }) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "发送", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    } else null
                )
            }
            if (!apiConfigured && text.isBlank()) {
                Spacer(Modifier.width(8.dp))
                Text("⚠️", fontSize = 18.sp)
            }
        }
    }
}

@Composable
private fun WelcomeScreen(
    companionName: String,
    avatarEmoji: String,
    apiConfigured: Boolean,
    onSuggestion: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val extras = LocalAppExtras.current
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(80.dp).clip(CircleShape).background(extras.glassActive),
            contentAlignment = Alignment.Center
        ) { Text(avatarEmoji, fontSize = 40.sp) }
        Spacer(Modifier.height(20.dp))
        Text("你好，我是你的$companionName", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            "无论是聊天解闷、倾诉心事，还是探讨问题，我都在这里陪你。" +
                    if (!apiConfigured) "先配置好 API，然后开始我们的对话吧～" else "开始我们的对话吧～",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 22.sp
        )
        Spacer(Modifier.height(28.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickTemplates.ALL.take(4).forEach { t ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extras.glass,
                    modifier = Modifier.fillMaxWidth().clickable { onSuggestion(t.text) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(t.icon, fontSize = 20.sp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(t.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(t.text, fontSize = 11.sp, color = extras.textMuted)
                        }
                    }
                }
            }
        }
        if (!apiConfigured) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onOpenSettings, shape = RoundedCornerShape(14.dp)) {
                Text("前往设置 API")
            }
        }
    }
}
