package com.example.data.remote.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreAttendanceRecord(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val teacherNip: String = "",
    val type: String = "MASUK",
    val formattedDate: String = "",
    val formattedTime: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val distanceMeters: Double = 0.0,
    val isWithinRadius: Boolean = true,
    val locationStatus: String = "DALAM AREA SEKOLAH",
    val locationAddress: String = "",
    val photoBase64Thumbnail: String = "",
    val barcodeToken: String = "",
    val statusAttendance: String = "HADIR TEPAT WAKTU",
    val notes: String = "",
    @ServerTimestamp
    val createdAt: Timestamp? = null
)
