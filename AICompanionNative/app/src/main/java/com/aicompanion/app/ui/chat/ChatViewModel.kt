package com.aicompanion.app.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aicompanion.app.data.local.ConversationEntity
import com.aicompanion.app.data.local.MessageEntity
import com.aicompanion.app.data.prefs.AppSettings
import com.aicompanion.app.data.repo.AppRepository
import com.aicompanion.app.net.StreamEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChatUiState(
    val currentConvId: String? = null,
    val isStreaming: Boolean = false,
    val streamingText: String = "",
    val streamingThinking: String = "",
    val error: String? = null,
    val apiConfigured: Boolean = true
)

class ChatViewModel(
    private val repo: AppRepository
) : ViewModel() {

    private val _ui = MutableStateFlow(ChatUiState())
    val ui: StateFlow<ChatUiState> = _ui.asStateFlow()

    val settings: StateFlow<AppSettings> = repo.settings.stateIn(
        viewModelScope, SharingStarted.Eagerly, AppSettings()
    )

    val conversations: StateFlow<List<ConversationEntity>> = repo.observeConversations()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** 当前对话的消息 (依赖 currentConvId) */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val messages: StateFlow<List<MessageEntity>> = _ui.flatMapLatest { state ->
        state.currentConvId?.let { repo.observeMessages(it) } ?: flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private var streamJob: Job? = null

    init {
        // 初始化时若没有对话，自动创建一个
        viewModelScope.launch {
            if (conversations.value.isEmpty()) {
                newConversation()
            } else {
                _ui.value = _ui.value.copy(currentConvId = conversations.value.first().id)
            }
        }
        // 同步 API 是否已配置
        viewModelScope.launch {
            settings.collect { s ->
                _ui.value = _ui.value.copy(apiConfigured = s.isApiConfigured)
            }
        }
    }

    fun newConversation() {
        viewModelScope.launch {
            val id = repo.createConversation()
            _ui.value = _ui.value.copy(currentConvId = id, error = null)
        }
    }

    fun switchConversation(id: String) {
        if (_ui.value.isStreaming) return
        _ui.value = _ui.value.copy(currentConvId = id, error = null)
    }

    fun deleteConversation(id: String) {
        viewModelScope.launch {
            repo.deleteConversation(id)
            val remaining = conversations.value
            if (_ui.value.currentConvId == id) {
                _ui.value = _ui.value.copy(
                    currentConvId = remaining.firstOrNull()?.id ?: repo.createConversation()
                )
            }
        }
    }

    fun togglePin(id: String, pinned: Boolean) {
        viewModelScope.launch { repo.setPinned(id, pinned) }
    }

    fun clearCurrentMessages() {
        val convId = _ui.value.currentConvId ?: return
        viewModelScope.launch { repo.clearConversationMessages(convId) }
    }

    fun sendMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _ui.value.isStreaming) return
        val s = settings.value
        if (!s.isApiConfigured) {
            _ui.value = _ui.value.copy(error = "请先在设置中配置 API")
            return
        }
        val convId = _ui.value.currentConvId ?: run {
            viewModelScope.launch {
                val id = repo.createConversation()
                _ui.value = _ui.value.copy(currentConvId = id)
                doSend(id, trimmed, s)
            }
            return
        }
        doSend(convId, trimmed, s)
    }

    private fun doSend(convId: String, text: String, s: AppSettings) {
        streamJob = viewModelScope.launch {
            val filtered = repo.filterContent(text, s.contentFilterEnabled)
            repo.addUserMessage(convId, filtered)

            _ui.value = _ui.value.copy(isStreaming = true, streamingText = "", streamingThinking = "", error = null)

            try {
                val apiMessages = repo.buildApiMessages(convId, s)
                // 注意：刚刚 add 的 user 消息已经在 apiMessages 里
                var full = ""
                var think = ""
                var usagePrompt = 0L
                var usageCompletion = 0L
                var usageTotal = 0L
                var hadUsage = false

                repo.streamChat(s, apiMessages).collect { ev ->
                    when (ev) {
                        is StreamEvent.Delta -> {
                            full += ev.text
                            _ui.value = _ui.value.copy(streamingText = full)
                        }
                        is StreamEvent.Thinking -> {
                            think += ev.text
                            _ui.value = _ui.value.copy(streamingThinking = think)
                        }
                        is StreamEvent.Usage -> {
                            usagePrompt = ev.prompt; usageCompletion = ev.completion; usageTotal = ev.total
                            hadUsage = true
                        }
                        is StreamEvent.Error -> {
                            _ui.value = _ui.value.copy(error = ev.message, isStreaming = false)
                            if (full.isNotEmpty()) {
                                repo.addAssistantMessage(convId, repo.filterContent(full, s.contentFilterEnabled), think.ifEmpty { null })
                            } else {
                                repo.addAssistantMessage(convId, "抱歉，出了一些问题：\n\n```\n${ev.message}\n```")
                            }
                            return@collect
                        }
                        StreamEvent.Done -> {
                            if (full.isNotEmpty()) {
                                repo.addAssistantMessage(convId, repo.filterContent(full, s.contentFilterEnabled), think.ifEmpty { null })
                            }
                            if (hadUsage) {
                                // 累加 token 用量
                                val conv = repo.conversationDao.getById(convId)
                                if (conv != null) {
                                    repo.updateTokenUsage(
                                        convId,
                                        conv.promptTokens + usagePrompt,
                                        conv.completionTokens + usageCompletion,
                                        conv.totalTokens + usageTotal
                                    )
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                _ui.value = _ui.value.copy(error = e.message ?: "请求失败")
            } finally {
                _ui.value = _ui.value.copy(isStreaming = false, streamingText = "", streamingThinking = "")
            }
        }
    }

    fun stopStreaming() {
        streamJob?.cancel()
        streamJob = null
        _ui.value = _ui.value.copy(isStreaming = false, streamingText = "", streamingThinking = "")
    }

    /** 重新生成最后一条 AI 回复 */
    fun regenerate() {
        if (_ui.value.isStreaming) return
        val convId = _ui.value.currentConvId ?: return
        val msgs = messages.value
        if (msgs.isEmpty()) return
        // 找到最后一条 assistant 消息并删除
        val lastAssistantIdx = msgs.indexOfLast { it.role == "assistant" }
        if (lastAssistantIdx < 0) return
        val toRemove = msgs[lastAssistantIdx]
        viewModelScope.launch {
            repo.deleteMessage(toRemove.id)
            // 重新发送 (此时最后一条应该是 user)
            val lastUser = msgs.lastOrNull { it.role == "user" }
            if (lastUser != null) {
                val s = settings.value
                if (s.isApiConfigured) {
                    _ui.value = _ui.value.copy(isStreaming = true, streamingText = "", streamingThinking = "", error = null)
                    streamJob = viewModelScope.launch {
                        try {
                            val apiMessages = repo.buildApiMessages(convId, s)
                            var full = ""; var think = ""
                            repo.streamChat(s, apiMessages).collect { ev ->
                                when (ev) {
                                    is StreamEvent.Delta -> { full += ev.text; _ui.value = _ui.value.copy(streamingText = full) }
                                    is StreamEvent.Thinking -> { think += ev.text; _ui.value = _ui.value.copy(streamingThinking = think) }
                                    is StreamEvent.Error -> { _ui.value = _ui.value.copy(error = ev.message, isStreaming = false); return@collect }
                                    StreamEvent.Done -> { if (full.isNotEmpty()) repo.addAssistantMessage(convId, full, think.ifEmpty { null }) }
                                    is StreamEvent.Usage -> {}
                                }
                            }
                        } catch (e: Exception) {
                            _ui.value = _ui.value.copy(error = e.message ?: "请求失败")
                        } finally {
                            _ui.value = _ui.value.copy(isStreaming = false, streamingText = "", streamingThinking = "")
                        }
                    }
                }
            }
        }
    }

    fun clearError() { _ui.value = _ui.value.copy(error = null) }

    class Factory(private val repo: AppRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ChatViewModel(repo) as T
    }
}
