package com.example.service

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.entity.AttendanceRecord
import com.example.data.local.entity.SchoolConfig
import com.example.data.remote.model.FirestoreAttendanceRecord
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class FirestoreSyncService(private val context: Context) {

    private val firestore: FirebaseFirestore by lazy {
        val databaseId = try {
            context.getString(R.string.firestore_database_id)
        } catch (e: Exception) {
            "ai-studio-android-absensig-954873f4-7e66-4d1b-9c0e-b9339713b97a"
        }
        FirebaseFirestore.getInstance(databaseId)
    }

    suspend fun uploadAttendanceRecord(record: AttendanceRecord, userId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val docId = if (record.id > 0) "REC_${record.id}_${record.timestamp}" else "REC_${record.timestamp}"
            val docRef = firestore.collection("attendance_records").document(docId)

            val payload = hashMapOf<String, Any>(
                "userId" to userId,
                "teacherId" to record.teacherId,
                "teacherName" to record.teacherName,
                "teacherNip" to record.teacherNip,
                "type" to record.type,
                "formattedDate" to record.formattedDate,
                "formattedTime" to record.formattedTime,
                "latitude" to record.latitude,
                "longitude" to record.longitude,
                "distanceMeters" to record.distanceMeters,
                "isWithinRadius" to record.isWithinRadius,
                "locationStatus" to record.locationStatus,
                "locationAddress" to record.locationAddress,
                "barcodeToken" to record.barcodeToken,
                "statusAttendance" to record.statusAttendance,
                "notes" to record.notes,
                "photoBase64Thumbnail" to record.photoBase64Thumbnail.take(10000), // compact preview
                "createdAt" to FieldValue.serverTimestamp()
            )

            docRef.set(payload, SetOptions.merge()).await()
            Result.success(docId)
        } catch (e: Exception) {
            Log.e("FirestoreSync", "Error uploading attendance to Firestore: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun backupSchoolConfig(config: SchoolConfig): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val docRef = firestore.collection("school_config").document("main")
            val payload = hashMapOf<String, Any>(
                "schoolName" to config.schoolName,
                "schoolAddress" to config.schoolAddress,
                "targetLatitude" to config.targetLatitude,
                "targetLongitude" to config.targetLongitude,
                "radiusMeters" to config.radiusMeters,
                "workStartHour" to config.workStartHour,
                "workStartMinute" to config.workStartMinute,
                "lateToleranceMinutes" to config.lateToleranceMinutes,
                "workEndHour" to config.workEndHour,
                "workEndMinute" to config.workEndMinute,
                "adminWhatsApp" to config.adminWhatsApp,
                "gasWebhookUrl" to config.gasWebhookUrl,
                "dailyAttendanceToken" to config.dailyAttendanceToken,
                "requireBarcode" to config.requireBarcode
            )
            docRef.set(payload, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreSync", "Error saving school config to Firestore: ${e.message}", e)
            Result.failure(e)
        }
    }
}
