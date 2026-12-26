package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val assetLabel: String,
    val timeframe: String,
    val direction: String,
    val probabilityPercent: Int,
    val trendLabelBn: String,
    val trendLabelEn: String,
    val summaryBn: String,
    val summaryEn: String,
    val reasonsJoinedBn: String,
    val reasonsJoinedEn: String,
    val zonesCount: Int,
    val patternsCount: Int,
    val zonesJson: String,
    val patternsJson: String,
    val timestampMillis: Long
)
