package com.aicompanion.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations ORDER BY pinned DESC, updatedAt DESC")
    fun observeAll(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id")
    suspend fun getById(id: String): ConversationEntity?

    @Query("SELECT * FROM conversations WHERE id = :id")
    fun observeById(id: String): Flow<ConversationEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(conv: ConversationEntity)

    @Update
    suspend fun update(conv: ConversationEntity)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE conversations SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean)

    @Query("UPDATE conversations SET title = :title, updatedAt = :ts WHERE id = :id")
    suspend fun updateTitle(id: String, title: String, ts: Long)

    @Query("UPDATE conversations SET promptTokens = :p, completionTokens = :c, totalTokens = :t WHERE id = :id")
    suspend fun updateTokens(id: String, p: Long, c: Long, t: Long)

    @Query("DELETE FROM conversations")
    suspend fun deleteAll()
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE convId = :convId ORDER BY ts ASC")
    fun observeByConv(convId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE convId = :convId ORDER BY ts ASC")
    suspend fun getByConv(convId: String): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE convId = :convId ORDER BY ts ASC LIMIT :limit")
    suspend fun getRecentByConv(convId: String, limit: Int): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(msg: MessageEntity): Long

    @Update
    suspend fun update(msg: MessageEntity)

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM messages WHERE convId = :convId")
    suspend fun deleteByConv(convId: String)

    @Query("DELETE FROM messages WHERE convId = :convId AND id <= :upToId")
    suspend fun deleteUpTo(convId: String, upToId: Long)

    @Query("SELECT COUNT(*) FROM messages")
    suspend fun countAll(): Int
}

@Dao
interface CompanionDao {
    @Query("SELECT * FROM companions ORDER BY name ASC")
    fun observeAll(): Flow<List<CompanionEntity>>

    @Query("SELECT * FROM companions WHERE id = :id")
    suspend fun getById(id: String): CompanionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(c: CompanionEntity)

    @Delete
    suspend fun delete(c: CompanionEntity)

    @Query("DELETE FROM companions WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface MoodDao {
    @Query("SELECT * FROM moods ORDER BY ts DESC")
    fun observeAll(): Flow<List<MoodEntity>>

    @Query("SELECT * FROM moods ORDER BY ts DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<MoodEntity>

    @Insert
    suspend fun insert(m: MoodEntity): Long

    @Query("DELETE FROM moods WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM moods")
    suspend fun countAll(): Int

    @Query("SELECT AVG(value) FROM moods")
    suspend fun avgValue(): Float?
}
