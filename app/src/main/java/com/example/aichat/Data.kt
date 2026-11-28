package com.example.aichat

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.room.*

@Entity(tableName = "messages")
data class Msg(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chatId: Long,
    val text: String,
    val isUser: Boolean,
    val time: Long = System.currentTimeMillis()
)

data class ChatSummary(val chatId: Long, val title: String, val time: Long)

@Dao
interface ChatDao {
    @Insert suspend fun insert(m: Msg)

    @Query("SELECT * FROM messages WHERE chatId = :id ORDER BY id")
    fun messages(id: Long): LiveData<List<Msg>>

    @Query("SELECT * FROM messages WHERE chatId = :id ORDER BY id")
    suspend fun history(id: Long): List<Msg>

    @Query("SELECT chatId, MIN(time) AS time, (SELECT text FROM messages m2 WHERE m2.chatId = m.chatId ORDER BY id LIMIT 1) AS title FROM messages m GROUP BY chatId ORDER BY chatId DESC")
    fun chats(): LiveData<List<ChatSummary>>

    @Query("DELETE FROM messages WHERE chatId = :id") suspend fun deleteChat(id: Long)
    @Query("DELETE FROM messages") suspend fun clearAll()
}

@Database(entities = [Msg::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): ChatDao

    companion object {
        @Volatile private var inst: AppDb? = null
        fun get(c: Context): AppDb = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(c.applicationContext, AppDb::class.java, "chat.db").build().also { inst = it }
        }
    }
}
