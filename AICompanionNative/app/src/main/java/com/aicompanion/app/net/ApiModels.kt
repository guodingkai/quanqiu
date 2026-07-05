package com.aicompanion.app.net

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

// ===== Request =====
@Serializable
data class ChatRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val temperature: Float,
    @SerialName("max_tokens") val maxTokens: Int,
    val stream: Boolean = true,
    val thinking: ThinkingConfig? = null
)

@Serializable
data class ThinkingConfig(
    val type: String = "enabled"
)

@Serializable
data class ChatMessage(
    val role: String,
    val content: String
)

// ===== SSE Response chunks =====
@Serializable
data class ChatStreamChunk(
    val choices: List<Choice> = emptyList(),
    val usage: Usage? = null
)

@Serializable
data class Choice(
    val delta: Delta? = null,
    @SerialName("finish_reason") val finishReason: String? = null
)

@Serializable
data class Delta(
    val content: String? = null,
    @SerialName("reasoning_content") val reasoningContent: String? = null,
    val thinking: String? = null
)

@Serializable
data class Usage(
    @SerialName("prompt_tokens") val promptTokens: Long = 0,
    @SerialName("completion_tokens") val completionTokens: Long = 0,
    @SerialName("total_tokens") val totalTokens: Long = 0
)
