package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [FajrLogEntity::class], version = 1, exportSchema = false)
abstract class FajrDatabase : RoomDatabase() {
  abstract fun fajrLogDao(): FajrLogDao

  companion object {
    @Volatile private var INSTANCE: FajrDatabase? = null

    fun getInstance(context: Context): FajrDatabase =
      INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                FajrDatabase::class.java,
                "rafiq_alfajr.db",
              )
              .build()
              .also { INSTANCE = it }
        }
  }
}
