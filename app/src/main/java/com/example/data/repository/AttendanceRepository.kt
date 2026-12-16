package com.example.data.repository

import com.example.data.local.dao.AttendanceDao
import com.example.data.local.entity.AttendanceRecord
import kotlinx.coroutines.flow.Flow

class AttendanceRepository(private val attendanceDao: AttendanceDao) {

    val allRecords: Flow<List<AttendanceRecord>> = attendanceDao.getAllRecords()

    fun getRecordsByDate(dateStr: String): Flow<List<AttendanceRecord>> =
        attendanceDao.getRecordsByDate(dateStr)

    fun getRecordsByTeacher(teacherId: String): Flow<List<AttendanceRecord>> =
        attendanceDao.getRecordsByTeacher(teacherId)

    suspend fun getTodayRecord(teacherId: String, dateStr: String, type: String): AttendanceRecord? =
        attendanceDao.getTodayRecord(teacherId, dateStr, type)

    suspend fun insertRecord(record: AttendanceRecord): Long =
        attendanceDao.insertRecord(record)

    suspend fun markAsSynced(id: Long) =
        attendanceDao.markAsSynced(id)

    suspend fun markAsSentWhatsApp(id: Long) =
        attendanceDao.markAsSentWhatsApp(id)

    suspend fun getUnsyncedRecords(): List<AttendanceRecord> =
        attendanceDao.getUnsyncedRecords()

    suspend fun deleteRecord(id: Long) =
        attendanceDao.deleteRecord(id)

    suspend fun clearAll() =
        attendanceDao.clearAll()
}
