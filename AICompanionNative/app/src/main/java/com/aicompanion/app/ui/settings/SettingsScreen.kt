package com.aicompanion.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aicompanion.app.data.prefs.AppSettings
import com.aicompanion.app.data.repo.AppRepository
import com.aicompanion.app.net.OpenAIClient
import com.aicompanion.app.ui.theme.LocalAppExtras
import com.aicompanion.app.util.ApiProviders
import com.aicompanion.app.util.AvatarEmojis
import com.aicompanion.app.util.PromptPresets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    repo: AppRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val settings by repo.settings.collectAsState(initial = AppSettings())
    val extras = LocalAppExtras.current
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("角色", "API", "外观", "关于")

    // 本地编辑态
    var s by remember { mutableStateOf(settings) }
    LaunchedEffect(settings) { s = settings }

    // 各字段
    var apiUrl by remember(s) { mutableStateOf(s.apiUrl) }
    var apiKey by remember(s) { mutableStateOf(s.apiKey) }
    var model by remember(s) { mutableStateOf(s.model) }
    var maxTokens by remember(s) { mutableStateOf(s.maxTokens.toString()) }
    var companionName by remember(s) { mutableStateOf(s.companionName) }
    var avatarEmoji by remember(s) { mutableStateOf(s.avatarEmoji) }
    var systemPrompt by remember(s) { mutableStateOf(s.systemPrompt) }
    var temperature by remember(s) { mutableFloatStateOf(s.temperature) }
    var memoryCount by remember(s) { mutableStateOf(s.memoryCount.toString()) }
    var thinkingMode by remember(s) { mutableStateOf(s.thinkingMode) }
    var theme by remember(s) { mutableStateOf(s.theme) }
    var fontScale by remember(s) { mutableIntStateOf(s.fontScale) }
    var showTimestamp by remember(s) { mutableStateOf(s.showTimestamp) }
    var hideApiKey by remember(s) { mutableStateOf(s.hideApiKey) }
    var contentFilter by remember(s) { mutableStateOf(s.contentFilterEnabled) }
    var showKey by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }

    fun saveAll() {
        scope.launch {
            repo.update { current ->
                current.copy(
                    apiUrl = apiUrl.trim(), apiKey = apiKey.trim(), model = model.trim(),
                    maxTokens = maxTokens.toIntOrNull() ?: 2048,
                    companionName = companionName.trim().ifEmpty { "AI" },
                    avatarEmoji = avatarEmoji, systemPrompt = systemPrompt,
                    temperature = temperature,
                    memoryCount = memoryCount.toIntOrNull() ?: 20,
                    thinkingMode = thinkingMode, theme = theme, fontScale = fontScale,
                    showTimestamp = showTimestamp, hideApiKey = hideApiKey,
                    contentFilterEnabled = contentFilter
                )
            }
            onBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("⚙️ 设置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    TextButton(onClick = ::saveAll) { Text("保存", fontWeight = FontWeight.SemiBold) }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // 标签栏
            ScrollableTabRow(
                selectedTabIndex = tab,
                edgePadding = 12.dp,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                tabs.forEachIndexed { i, t ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t, fontSize = 13.sp) })
                }
            }

            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (tab) {
                    0 -> { // 角色
                        Text("角色头像", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(64.dp).clip(CircleShape).background(extras.glassActive),
                                contentAlignment = Alignment.Center
                            ) { Text(avatarEmoji, fontSize = 30.sp) }
                            Spacer(Modifier.width(16.dp))
                            Text("点击下方 Emoji 选择", fontSize = 12.sp, color = extras.textMuted)
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(8),
                            modifier = Modifier.height(180.dp)
                        ) {
                            items(AvatarEmojis.ALL) { e ->
                                Box(
                                    modifier = Modifier
                                        .padding(4.dp).aspectRatio(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (e == avatarEmoji) extras.glassActive else extras.glass)
                                        .clickable { avatarEmoji = e },
                                    contentAlignment = Alignment.Center
                                ) { Text(e, fontSize = 18.sp) }
                            }
                        }

                        OutlinedTextField(
                            value = companionName, onValueChange = { companionName = it },
                            label = { Text("角色名称") }, singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = systemPrompt, onValueChange = { systemPrompt = it },
                            label = { Text("角色设定 (System Prompt)") },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp),
                            minLines = 3
                        )
                        Text("预设", fontSize = 12.sp, color = extras.textMuted)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PromptPresets.ALL.forEach { (label, prompt) ->
                                OutlinedButton(
                                    onClick = { systemPrompt = prompt },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                                ) { Text(label, fontSize = 12.sp) }
                            }
                        }
                        Text("温度: ${"%.1f".format(temperature)}", fontSize = 13.sp)
                        Slider(value = temperature, onValueChange = { temperature = it }, valueRange = 0f..2f, steps = 19)
                        OutlinedTextField(
                            value = memoryCount, onValueChange = { memoryCount = it },
                            label = { Text("AI 记忆条数") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("深度思考模式", fontSize = 14.sp)
                                Text("开启后 AI 会先思考再回复（需模型支持）", fontSize = 11.sp, color = extras.textMuted)
                            }
                            Switch(checked = thinkingMode, onCheckedChange = { thinkingMode = it })
                        }
                    }
                    1 -> { // API
                        Text("API 服务商", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ApiProviders.ALL.forEach { p ->
                                OutlinedButton(
                                    onClick = { apiUrl = p.url; model = p.model },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                                ) { Text("${p.emoji} ${p.name}", fontSize = 12.sp) }
                            }
                        }
                        OutlinedTextField(
                            value = apiUrl, onValueChange = { apiUrl = it },
                            label = { Text("Base URL *") }, singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = apiKey, onValueChange = { apiKey = it },
                            label = { Text("API Key *") }, singleLine = true,
                            visualTransformation = if (hideApiKey && !showKey) PasswordVisualTransformation() else VisualTransformation.None,
                            trailingIcon = {
                                TextButton(onClick = { showKey = !showKey }) {
                                    Text(if (showKey) "隐藏" else "显示", fontSize = 12.sp)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = model, onValueChange = { model = it },
                            label = { Text("模型名称 *") }, singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = maxTokens, onValueChange = { maxTokens = it },
                            label = { Text("最大 Token 数") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (apiUrl.isNotBlank() && apiKey.isNotBlank() && model.isNotBlank()) {
                                    testing = true; testResult = null
                                    scope.launch {
                                        val r = withContext(Dispatchers.IO) {
                                            OpenAIClient().testConnection(apiUrl.trim(), apiKey.trim(), model.trim())
                                        }
                                        testing = false
                                        testResult = r.message
                                    }
                                } else testResult = "请先填写 Base URL、API Key 和模型名称"
                            },
                            enabled = !testing,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text(if (testing) "测试中..." else "🔌 测试连接") }
                        testResult?.let {
                            Surface(
                                color = extras.glass,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(it, fontSize = 12.5.sp, modifier = Modifier.padding(12.dp))
                            }
                        }
                    }
                    2 -> { // 外观
                        Text("主题模式", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("dark" to "🌙 深色", "light" to "☀️ 浅色", "auto" to "🔄 跟随系统").forEach { (v, label) ->
                                FilterChip(
                                    selected = theme == v,
                                    onClick = { theme = v },
                                    label = { Text(label, fontSize = 12.sp) }
                                )
                            }
                        }
                        Text("字体大小: $fontScale%", fontSize = 13.sp)
                        Slider(value = fontScale.toFloat(), onValueChange = { fontScale = it.toInt() }, valueRange = 85f..130f, steps = 8)
                        SettingToggle("显示时间戳", "在消息旁显示发送时间", showTimestamp) { showTimestamp = it }
                        SettingToggle("隐藏 API Key", "在设置中遮盖密钥显示", hideApiKey) { hideApiKey = it }
                        SettingToggle("内容过滤", "过滤敏感词（替换为 ***）", contentFilter) { contentFilter = it }
                    }
                    3 -> { // 关于
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("💬", fontSize = 44.sp)
                            Text("v1.0.0", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("AI Companion (Native)", fontSize = 12.sp, color = extras.textMuted)
                        }
                        Spacer(Modifier.height(20.dp))
                        AboutSection("🔒 安全特性", listOf(
                            "所有数据仅存储在本地设备",
                            "DataStore 加密保存 API Key",
                            "应用锁 PIN 码保护",
                            "内容过滤敏感词屏蔽"
                        ))
                        AboutSection("🛠️ 技术栈", listOf(
                            "Kotlin + Jetpack Compose",
                            "Material 3 Design",
                            "Room 数据库 + DataStore",
                            "OpenAI 兼容 API + SSE 流式",
                            "OkHttp 网络层"
                        ))
                        AboutSection("⚠️ 免责声明", listOf(
                            "本应用为 AI 虚拟伴侣工具，AI 生成内容仅供参考，不构成专业建议。请勿将 AI 视为真实的人际关系替代品。如遇心理危机，请寻求专业帮助。"
                        ))
                    }
                }
                Spacer(Modifier.height(40.dp))
            }
        }
    }
}

@Composable
private fun SettingToggle(title: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp)
            Text(desc, fontSize = 11.sp, color = LocalAppExtras.current.textMuted)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun AboutSection(title: String, items: List<String>) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        items.forEach {
            Text("· $it", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 20.sp)
        }
    }
}
