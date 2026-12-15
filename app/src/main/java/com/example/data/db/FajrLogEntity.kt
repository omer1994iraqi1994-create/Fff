package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class FajrStatus(val id: String, val arabicLabel: String) {
  ON_TIME("ON_TIME", "في وقتها"),
  QADA("QADA", "قضاءً"),
  MISSED("MISSED", "فاتت");

  companion object {
    fun fromId(id: String?): FajrStatus = entries.firstOrNull { it.id == id } ?: ON_TIME
  }
}

@Entity(tableName = "fajr_logs")
data class FajrLogEntity(
  @PrimaryKey val dateKey: String, // yyyy-MM-dd
  val status: String, // FajrStatus.id
  val prayedInMosque: Boolean,
  val fajrTimeText: String,
  val hijriDateText: String,
  val loggedAtMillis: Long,
  val note: String = "",
)
