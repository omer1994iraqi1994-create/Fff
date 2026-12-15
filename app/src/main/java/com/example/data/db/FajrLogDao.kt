package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FajrLogDao {
  @Query("SELECT * FROM fajr_logs ORDER BY dateKey DESC")
  fun observeAllLogs(): Flow<List<FajrLogEntity>>

  @Query("SELECT * FROM fajr_logs WHERE dateKey = :dateKey LIMIT 1")
  fun observeLogForDate(dateKey: String): Flow<FajrLogEntity?>

  @Query("SELECT * FROM fajr_logs WHERE dateKey = :dateKey LIMIT 1")
  suspend fun getLogForDate(dateKey: String): FajrLogEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLog(log: FajrLogEntity)

  @Query("DELETE FROM fajr_logs WHERE dateKey = :dateKey")
  suspend fun deleteByDate(dateKey: String)
}
