package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "school_config")
data class SchoolConfig(
    @PrimaryKey
    val id: Int = 1,
    val schoolName: String = "SMP IT Al-Hidayah Mancak",
    val schoolAddress: String = "Jl. Raya Mancak - Anyer, Kec. Mancak, Kab. Serang, Banten",
    val targetLatitude: Double = -6.1770,
    val targetLongitude: Double = 106.0028,
    val radiusMeters: Int = 150,
    val workStartHour: Int = 7,
    val workStartMinute: Int = 0,
    val lateToleranceMinutes: Int = 15,
    val workEndHour: Int = 14,
    val workEndMinute: Int = 0,
    val gasWebhookUrl: String = "",
    val adminWhatsApp: String = "6285712345678",
    val requireBarcode: Boolean = false,
    val dailyAttendanceToken: String = "SMPIT-ALHIDAYAH-MANCAK-ABSEN"
)
