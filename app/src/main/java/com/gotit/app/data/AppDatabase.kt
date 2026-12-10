package com.gotit.app.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import android.content.Context
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkSessionDao {

    @Query("SELECT * FROM work_sessions ORDER BY startAt DESC")
    fun observeAll(): Flow<List<WorkSession>>

    @Query("SELECT * FROM work_sessions WHERE status != 2 ORDER BY startAt DESC LIMIT 1")
    fun observeActive(): Flow<WorkSession?>

    @Query("SELECT * FROM work_sessions WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): WorkSession?

    @Query("SELECT * FROM work_sessions WHERE status != 2 ORDER BY startAt DESC LIMIT 1")
    suspend fun findActive(): WorkSession?

    @Insert
    suspend fun insert(session: WorkSession): Long

    @Update
    suspend fun update(session: WorkSession)

    @Query("DELETE FROM work_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM work_sessions")
    suspend fun deleteAll()
}

@Dao
interface PauseRecordDao {

    @Query("SELECT * FROM pause_records WHERE sessionId = :sessionId ORDER BY startAt ASC")
    fun observeFor(sessionId: Long): Flow<List<PauseRecord>>

    @Query("SELECT * FROM pause_records WHERE sessionId = :sessionId ORDER BY startAt ASC")
    suspend fun listFor(sessionId: Long): List<PauseRecord>

    @Insert
    suspend fun insert(record: PauseRecord): Long

    @Query("UPDATE pause_records SET endAt = :endAt WHERE sessionId = :sessionId AND endAt IS NULL")
    suspend fun closeOpen(sessionId: Long, endAt: Long)

    @Query("DELETE FROM pause_records WHERE sessionId = :sessionId")
    suspend fun deleteFor(sessionId: Long)

    @Query("DELETE FROM pause_records")
    suspend fun deleteAll()
}

@Database(
    entities = [WorkSession::class, PauseRecord::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun sessionDao(): WorkSessionDao
    abstract fun pauseDao(): PauseRecordDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "gotit.db"
            )
                .fallbackToDestructiveMigration()
                .build()
                .also { instance = it }
        }
    }
}
