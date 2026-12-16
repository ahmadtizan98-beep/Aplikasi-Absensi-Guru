package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "attendance_records")
data class AttendanceRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val teacherId: String,
    val teacherName: String,
    val teacherNip: String,
    val type: String, // "MASUK" or "PULANG"
    val timestamp: Long = System.currentTimeMillis(),
    val formattedDate: String, // e.g., "16 Des 2026"
    val formattedTime: String, // e.g., "07:15 WIB"
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Double,
    val isWithinRadius: Boolean,
    val locationStatus: String, // "VALID (DI SEKOLAH)", "DI LUAR AREA", "OFFLINE GPS"
    val locationAddress: String,
    val photoFilePath: String,
    val photoBase64Thumbnail: String,
    val barcodeToken: String = "",
    val statusAttendance: String, // "HADIR TEPAT WAKTU", "TERLAMBAT", "PULANG TEPAT", "PULANG AWAL"
    val notes: String = "",
    val isSyncedSpreadsheet: Boolean = false,
    val spreadsheetRow: Int = 0,
    val isSentWhatsApp: Boolean = false
)
