package com.aicompanion.app.data.repo

import android.content.Context
import com.aicompanion.app.data.local.AppDatabase
import com.aicompanion.app.data.local.CompanionDao
import com.aicompanion.app.data.local.CompanionEntity
import com.aicompanion.app.data.local.ConversationDao
import com.aicompanion.app.data.local.ConversationEntity
import com.aicompanion.app.data.local.MessageDao
import com.aicompanion.app.data.local.MessageEntity
import com.aicompanion.app.data.local.MoodDao
import com.aicompanion.app.data.local.MoodEntity
import com.aicompanion.app.data.prefs.AppSettings
import com.aicompanion.app.data.prefs.SettingsRepository
import com.aicompanion.app.net.ChatMessage
import com.aicompanion.app.net.ChatRequest
import com.aicompanion.app.net.OpenAIClient
import com.aicompanion.app.net.StreamEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * 应用统一数据仓库，封装数据库 + 设置 + 网络。
 * 通过 [create] 用 applicationContext 初始化。
 */
class AppRepository(
    val settingsRepo: SettingsRepository,
    val conversationDao: ConversationDao,
    val messageDao: MessageDao,
    val companionDao: CompanionDao,
    val moodDao: MoodDao,
    val apiClient: OpenAIClient
) {
    val settings: Flow<AppSettings> get() = settingsRepo.settings

    /** 原子更新设置 (转发到 SettingsRepository) */
    suspend fun update(transform: (AppSettings) -> AppSettings) = settingsRepo.update(transform)

    // ===== 对话 =====
    fun observeConversations(): Flow<List<ConversationEntity>> = conversationDao.observeAll()
    fun observeMessages(convId: String): Flow<List<MessageEntity>> = messageDao.observeByConv(convId)

    suspend fun createConversation(): String {
        val id = "conv_${System.currentTimeMillis()}"
        val now = System.currentTimeMillis()
        conversationDao.upsert(ConversationEntity(id, "新对话", now, now))
        return id
    }

    suspend fun deleteConversation(id: String) {
        messageDao.deleteByConv(id)
        conversationDao.deleteById(id)
    }

    suspend fun setPinned(id: String, pinned: Boolean) = conversationDao.setPinned(id, pinned)

    suspend fun clearConversationMessages(id: String) {
        messageDao.deleteByConv(id)
        conversationDao.updateTitle(id, "新对话", System.currentTimeMillis())
    }

    suspend fun addUserMessage(convId: String, content: String, imageBase64: String? = null): Long {
        val now = System.currentTimeMillis()
        val msg = messageDao.insert(MessageEntity(
            convId = convId, role = "user", content = content, ts = now, imageBase64 = imageBase64
        ))
        // 若是第一条消息，用内容前 22 字作为标题
        val msgs = messageDao.getByConv(convId)
        if (msgs.size == 1) {
            val title = content.take(22) + if (content.length > 22) "…" else ""
            conversationDao.updateTitle(convId, title, now)
        } else {
            conversationDao.updateTitle(convId, conversationDao.getById(convId)?.title ?: "新对话", now)
        }
        return msg
    }

    suspend fun addAssistantMessage(convId: String, content: String, thinking: String? = null): Long {
        return messageDao.insert(MessageEntity(
            convId = convId, role = "assistant", content = content, ts = System.currentTimeMillis(),
            thinking = thinking
        ))
    }

    suspend fun updateMessage(msg: MessageEntity) = messageDao.update(msg)
    suspend fun deleteMessage(id: Long) = messageDao.deleteById(id)

    suspend fun truncateAfter(convId: String, upToId: Long) = messageDao.deleteUpTo(convId, upToId)

    suspend fun updateTokenUsage(convId: String, prompt: Long, completion: Long, total: Long) {
        conversationDao.updateTokens(convId, prompt, completion, total)
    }

    suspend fun getRecentMessages(convId: String, limit: Int): List<MessageEntity> =
        messageDao.getRecentByConv(convId, limit)

    /** 拼装发送给 API 的消息列表 (system + 最近 N 条) */
    suspend fun buildApiMessages(convId: String, settings: AppSettings): List<ChatMessage> {
        val result = mutableListOf<ChatMessage>()
        if (settings.systemPrompt.isNotBlank()) {
            result.add(ChatMessage("system", settings.systemPrompt))
        }
        val recent = getRecentMessages(convId, settings.memoryCount)
        recent.forEach { m ->
            // 注意：图片消息发送为 [图片] 文本占位 (简化处理，多模态不在本次范围)
            val text = if (m.imageBase64 != null) "[图片] ${m.content}" else m.content
            result.add(ChatMessage(m.role, text))
        }
        return result
    }

    /** 发起流式请求 */
    fun streamChat(settings: AppSettings, messages: List<ChatMessage>): Flow<StreamEvent> {
        if (!settings.isApiConfigured) return flowOf(StreamEvent.Error("API 未配置"))
        val req = ChatRequest(
            model = settings.model,
            messages = messages,
            temperature = settings.temperature,
            maxTokens = settings.maxTokens,
            stream = true,
            thinking = if (settings.thinkingMode) com.aicompanion.app.net.ThinkingConfig() else null
        )
        return apiClient.streamChat(settings.apiUrl, settings.apiKey, req)
    }

    // ===== 角色档案 =====
    fun observeCompanions(): Flow<List<CompanionEntity>> = companionDao.observeAll()
    suspend fun upsertCompanion(c: CompanionEntity) = companionDao.upsert(c)
    suspend fun deleteCompanion(id: String) = companionDao.deleteById(id)

    // ===== 心情 =====
    fun observeMoods(): Flow<List<MoodEntity>> = moodDao.observeAll()
    suspend fun addMood(value: Int, note: String) = moodDao.insert(MoodEntity(value = value, note = note, ts = System.currentTimeMillis()))
    suspend fun deleteMood(id: Long) = moodDao.deleteById(id)

    // ===== 统计 =====
    suspend fun stats(): Stats {
        val convs = conversationDao.observeAll().let { it } // 不阻塞，仅占位
        return Stats()
    }

    data class Stats(
        val totalConversations: Int = 0,
        val totalMessages: Int = 0,
        val totalTokens: Long = 0
    )

    // ===== 敏感词过滤 (对应 index.html 的 filterContent) =====
    private val sensitiveWords = listOf(
        "密码", "身份证", "银行卡", "信用卡", "验证码", "社保号",
        "cvv", "pin码", "支付密码", "私钥", "助记词", "钱包地址", "转账", "汇款"
    )

    fun filterContent(text: String, enabled: Boolean): String {
        if (!enabled || text.isEmpty()) return text
        var r = text
        sensitiveWords.forEach { w ->
            r = Regex(w, RegexOption.IGNORE_CASE).replace(r, "***")
        }
        return r
    }

    companion object {
        @Volatile private var INSTANCE: AppRepository? = null
        fun get(context: Context): AppRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: run {
                    val db = AppDatabase.get(context)
                    AppRepository(
                        settingsRepo = SettingsRepository(context),
                        conversationDao = db.conversationDao(),
                        messageDao = db.messageDao(),
                        companionDao = db.companionDao(),
                        moodDao = db.moodDao(),
                        apiClient = OpenAIClient()
                    ).also { INSTANCE = it }
                }
            }
        }
    }
}
