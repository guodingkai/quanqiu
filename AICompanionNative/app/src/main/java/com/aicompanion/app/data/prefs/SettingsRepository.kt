package com.aicompanion.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ai_companion_prefs")

/** 应用设置 (对应 index.html 的 settings 对象) */
data class AppSettings(
    // API
    val apiUrl: String = "",
    val apiKey: String = "",
    val model: String = "",
    val maxTokens: Int = 2048,
    // 角色
    val companionName: String = "AI",
    val avatarType: String = "emoji",
    val avatarEmoji: String = "🌸",
    val avatarImage: String = "",
    val systemPrompt: String = "你是一个温暖、善解人意的 AI 陪伴伙伴。请用亲切自然的语气与用户交流，关心用户的感受，给予积极的回应和支持。回复要简洁有温度，避免过于机械。",
    val temperature: Float = 0.8f,
    val memoryCount: Int = 20,
    val thinkingMode: Boolean = false,
    // 外观
    val theme: String = "dark",   // "dark" / "light" / "auto"
    val fontScale: Int = 100,
    val showTimestamp: Boolean = true,
    val hideApiKey: Boolean = true,
    val contentFilterEnabled: Boolean = false,
    // 隐私
    val appLockEnabled: Boolean = false,
    val appPin: String = ""
) {
    val isApiConfigured: Boolean get() = apiUrl.isNotBlank() && apiKey.isNotBlank() && model.isNotBlank()
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val API_URL = stringPreferencesKey("api_url")
        val API_KEY = stringPreferencesKey("api_key")
        val MODEL = stringPreferencesKey("model")
        val MAX_TOKENS = intPreferencesKey("max_tokens")
        val COMPANION_NAME = stringPreferencesKey("companion_name")
        val AVATAR_TYPE = stringPreferencesKey("avatar_type")
        val AVATAR_EMOJI = stringPreferencesKey("avatar_emoji")
        val AVATAR_IMAGE = stringPreferencesKey("avatar_image")
        val SYSTEM_PROMPT = stringPreferencesKey("system_prompt")
        val TEMPERATURE = floatPreferencesKey("temperature")
        val MEMORY_COUNT = intPreferencesKey("memory_count")
        val THINKING_MODE = booleanPreferencesKey("thinking_mode")
        val THEME = stringPreferencesKey("theme")
        val FONT_SCALE = intPreferencesKey("font_scale")
        val SHOW_TIMESTAMP = booleanPreferencesKey("show_timestamp")
        val HIDE_API_KEY = booleanPreferencesKey("hide_api_key")
        val CONTENT_FILTER = booleanPreferencesKey("content_filter")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_PIN = stringPreferencesKey("app_pin")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            apiUrl = p[Keys.API_URL] ?: "",
            apiKey = p[Keys.API_KEY] ?: "",
            model = p[Keys.MODEL] ?: "",
            maxTokens = p[Keys.MAX_TOKENS] ?: 2048,
            companionName = p[Keys.COMPANION_NAME] ?: "AI",
            avatarType = p[Keys.AVATAR_TYPE] ?: "emoji",
            avatarEmoji = p[Keys.AVATAR_EMOJI] ?: "🌸",
            avatarImage = p[Keys.AVATAR_IMAGE] ?: "",
            systemPrompt = p[Keys.SYSTEM_PROMPT] ?: AppSettings().systemPrompt,
            temperature = p[Keys.TEMPERATURE] ?: 0.8f,
            memoryCount = p[Keys.MEMORY_COUNT] ?: 20,
            thinkingMode = p[Keys.THINKING_MODE] ?: false,
            theme = p[Keys.THEME] ?: "dark",
            fontScale = p[Keys.FONT_SCALE] ?: 100,
            showTimestamp = p[Keys.SHOW_TIMESTAMP] ?: true,
            hideApiKey = p[Keys.HIDE_API_KEY] ?: true,
            contentFilterEnabled = p[Keys.CONTENT_FILTER] ?: false,
            appLockEnabled = p[Keys.APP_LOCK_ENABLED] ?: false,
            appPin = p[Keys.APP_PIN] ?: ""
        )
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { p ->
            val current = AppSettings(
                apiUrl = p[Keys.API_URL] ?: "",
                apiKey = p[Keys.API_KEY] ?: "",
                model = p[Keys.MODEL] ?: "",
                maxTokens = p[Keys.MAX_TOKENS] ?: 2048,
                companionName = p[Keys.COMPANION_NAME] ?: "AI",
                avatarType = p[Keys.AVATAR_TYPE] ?: "emoji",
                avatarEmoji = p[Keys.AVATAR_EMOJI] ?: "🌸",
                avatarImage = p[Keys.AVATAR_IMAGE] ?: "",
                systemPrompt = p[Keys.SYSTEM_PROMPT] ?: AppSettings().systemPrompt,
                temperature = p[Keys.TEMPERATURE] ?: 0.8f,
                memoryCount = p[Keys.MEMORY_COUNT] ?: 20,
                thinkingMode = p[Keys.THINKING_MODE] ?: false,
                theme = p[Keys.THEME] ?: "dark",
                fontScale = p[Keys.FONT_SCALE] ?: 100,
                showTimestamp = p[Keys.SHOW_TIMESTAMP] ?: true,
                hideApiKey = p[Keys.HIDE_API_KEY] ?: true,
                contentFilterEnabled = p[Keys.CONTENT_FILTER] ?: false,
                appLockEnabled = p[Keys.APP_LOCK_ENABLED] ?: false,
                appPin = p[Keys.APP_PIN] ?: ""
            )
            val next = transform(current)
            p[Keys.API_URL] = next.apiUrl
            p[Keys.API_KEY] = next.apiKey
            p[Keys.MODEL] = next.model
            p[Keys.MAX_TOKENS] = next.maxTokens
            p[Keys.COMPANION_NAME] = next.companionName
            p[Keys.AVATAR_TYPE] = next.avatarType
            p[Keys.AVATAR_EMOJI] = next.avatarEmoji
            p[Keys.AVATAR_IMAGE] = next.avatarImage
            p[Keys.SYSTEM_PROMPT] = next.systemPrompt
            p[Keys.TEMPERATURE] = next.temperature
            p[Keys.MEMORY_COUNT] = next.memoryCount
            p[Keys.THINKING_MODE] = next.thinkingMode
            p[Keys.THEME] = next.theme
            p[Keys.FONT_SCALE] = next.fontScale
            p[Keys.SHOW_TIMESTAMP] = next.showTimestamp
            p[Keys.HIDE_API_KEY] = next.hideApiKey
            p[Keys.CONTENT_FILTER] = next.contentFilterEnabled
            p[Keys.APP_LOCK_ENABLED] = next.appLockEnabled
            p[Keys.APP_PIN] = next.appPin
        }
    }
}
