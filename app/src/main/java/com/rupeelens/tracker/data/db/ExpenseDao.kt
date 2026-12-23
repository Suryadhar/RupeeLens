package com.rupeelens.tracker.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(expenses: List<ExpenseEntity>): List<Long>

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("SELECT * FROM expenses ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE monthKey = :monthKey ORDER BY timestampMillis DESC")
    fun observeByMonth(monthKey: String): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE timestampMillis >= :sinceMillis ORDER BY timestampMillis DESC")
    fun observeSince(sinceMillis: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE monthKey = :monthKey ORDER BY timestampMillis DESC")
    suspend fun getByMonth(monthKey: String): List<ExpenseEntity>

    @Query("SELECT * FROM expenses ORDER BY timestampMillis DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<ExpenseEntity>

    @Query("SELECT * FROM expenses ORDER BY timestampMillis DESC")
    suspend fun getAll(): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ExpenseEntity?

    @Query("SELECT COUNT(*) FROM expenses")
    suspend fun countAll(): Int

    @Query("SELECT COUNT(*) FROM expenses WHERE channel = 'DEMO'")
    suspend fun countDemo(): Int

    @Query("DELETE FROM expenses WHERE channel = 'DEMO'")
    suspend fun deleteDemo(): Int

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()

    @Insert
    suspend fun insertSyncLog(log: SyncLogEntity)

    @Query("SELECT * FROM sync_logs ORDER BY timestampMillis DESC LIMIT 10")
    fun observeRecentSyncLogs(): Flow<List<SyncLogEntity>>

    @Query("SELECT * FROM sync_logs WHERE channel = :channel ORDER BY timestampMillis DESC LIMIT 1")
    suspend fun getLatestSyncLog(channel: String): SyncLogEntity?
}
