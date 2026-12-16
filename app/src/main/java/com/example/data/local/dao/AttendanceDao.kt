package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.AttendanceRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance_records ORDER BY timestamp DESC")
    fun getAllRecords(): Flow<List<AttendanceRecord>>

    @Query("SELECT * FROM attendance_records WHERE formattedDate = :dateStr ORDER BY timestamp DESC")
    fun getRecordsByDate(dateStr: String): Flow<List<AttendanceRecord>>

    @Query("SELECT * FROM attendance_records WHERE teacherId = :teacherId ORDER BY timestamp DESC")
    fun getRecordsByTeacher(teacherId: String): Flow<List<AttendanceRecord>>

    @Query("SELECT * FROM attendance_records WHERE teacherId = :teacherId AND formattedDate = :dateStr AND type = :type LIMIT 1")
    suspend fun getTodayRecord(teacherId: String, dateStr: String, type: String): AttendanceRecord?

    @Query("SELECT * FROM attendance_records WHERE isSyncedSpreadsheet = 0 ORDER BY timestamp ASC")
    suspend fun getUnsyncedRecords(): List<AttendanceRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: AttendanceRecord): Long

    @Update
    suspend fun updateRecord(record: AttendanceRecord)

    @Query("UPDATE attendance_records SET isSyncedSpreadsheet = 1 WHERE id = :id")
    suspend fun markAsSynced(id: Long)

    @Query("UPDATE attendance_records SET isSentWhatsApp = 1 WHERE id = :id")
    suspend fun markAsSentWhatsApp(id: Long)

    @Query("DELETE FROM attendance_records WHERE id = :id")
    suspend fun deleteRecord(id: Long)

    @Query("DELETE FROM attendance_records")
    suspend fun clearAll()
}
