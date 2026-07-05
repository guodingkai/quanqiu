package com.aicompanion.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** 对话 */
@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val pinned: Boolean = false,
    val promptTokens: Long = 0,
    val completionTokens: Long = 0,
    val totalTokens: Long = 0
)

/** 消息 */
@Entity(
    tableName = "messages",
    indices = [Index("convId")],
    foreignKeys = []
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val convId: String,
    val role: String,        // "user" / "assistant" / "system"
    val content: String,
    val ts: Long,
    val thinking: String? = null,
    val quote: String? = null,
    val imageBase64: String? = null
)

/** 角色档案 (多角色管理) */
@Entity(tableName = "companions")
data class CompanionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val avatarType: String,     // "emoji" / "image"
    val avatarEmoji: String,
    val avatarImage: String = "",
    val systemPrompt: String,
    val temperature: Float = 0.8f
)

/** 心情记录 */
@Entity(tableName = "moods")
data class MoodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val value: Int,       // 1..5
    val note: String,
    val ts: Long
)
