package com.example.maya.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val value: String,
    val approvedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val triggerAtMillis: Long,
    val completed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "command_logs")
data class CommandLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val inputText: String,
    val responseText: String,
    val category: String,
    val success: Boolean,
    val isPrivacyBlocked: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface MayaDao {
    // User-approved memories ONLY
    @Query("SELECT * FROM memories ORDER BY approvedAt DESC")
    fun observeMemories(): Flow<List<MemoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: MemoryEntity): Long

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteMemory(id: Long)

    @Query("DELETE FROM memories")
    suspend fun clearMemories()

    // Local reminders
    @Query("SELECT * FROM reminders ORDER BY completed ASC, triggerAtMillis ASC")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Query("UPDATE reminders SET completed = :completed WHERE id = :id")
    suspend fun setReminderCompleted(id: Long, completed: Boolean)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminder(id: Long)

    // Local command history log (never uploaded)
    @Query("SELECT * FROM command_logs ORDER BY timestamp DESC LIMIT 100")
    fun observeLogs(): Flow<List<CommandLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: CommandLogEntity): Long

    @Query("DELETE FROM command_logs")
    suspend fun clearLogs()
}

@Database(
    entities = [MemoryEntity::class, ReminderEntity::class, CommandLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MayaDatabase : RoomDatabase() {
    abstract fun mayaDao(): MayaDao

    companion object {
        @Volatile
        private var INSTANCE: MayaDatabase? = null

        fun getInstance(context: Context): MayaDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    MayaDatabase::class.java,
                    "maya_local_vault.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class MayaRepository(private val dao: MayaDao) {
    val memories: Flow<List<MemoryEntity>> = dao.observeMemories()
    val reminders: Flow<List<ReminderEntity>> = dao.observeReminders()
    val logs: Flow<List<CommandLogEntity>> = dao.observeLogs()

    suspend fun saveApprovedMemory(label: String, value: String): Long =
        dao.insertMemory(MemoryEntity(label = label, value = value))

    suspend fun deleteMemory(id: Long) = dao.deleteMemory(id)

    suspend fun clearMemories() = dao.clearMemories()

    suspend fun addReminder(title: String, triggerAtMillis: Long): Long =
        dao.insertReminder(ReminderEntity(title = title, triggerAtMillis = triggerAtMillis))

    suspend fun toggleReminder(id: Long, completed: Boolean) =
        dao.setReminderCompleted(id, completed)

    suspend fun deleteReminder(id: Long) = dao.deleteReminder(id)

    suspend fun logCommand(
        inputText: String,
        responseText: String,
        category: String,
        success: Boolean,
        isPrivacyBlocked: Boolean = false
    ) {
        dao.insertLog(
            CommandLogEntity(
                inputText = inputText,
                responseText = responseText,
                category = category,
                success = success,
                isPrivacyBlocked = isPrivacyBlocked
            )
        )
    }

    suspend fun clearLogs() = dao.clearLogs()
}
