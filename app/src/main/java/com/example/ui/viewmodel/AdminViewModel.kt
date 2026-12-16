package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.entity.AttendanceRecord
import com.example.data.local.entity.SchoolConfig
import com.example.data.local.entity.Teacher
import com.example.data.repository.AttendanceRepository
import com.example.data.repository.ConfigRepository
import com.example.data.repository.TeacherRepository
import com.example.service.FirestoreSyncService
import com.example.service.GoogleSheetsSyncService
import com.example.service.SyncResult
import com.example.service.WhatsAppHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AdminUiState(
    val selectedFilterDate: String = AttendanceViewModel.getTodayDateStr(),
    val isBatchSyncing: Boolean = false,
    val selectedRecordForDetail: AttendanceRecord? = null,
    val selectedTeacherForQrBadge: Teacher? = null,
    val showAddTeacherDialog: Boolean = false,
    val message: String? = null
)

class AdminViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application, viewModelScope)
    private val attendanceRepo = AttendanceRepository(db.attendanceDao())
    private val teacherRepo = TeacherRepository(db.teacherDao())
    private val configRepo = ConfigRepository(db.configDao())

    private val syncService = GoogleSheetsSyncService()
    private val firestoreSyncService = FirestoreSyncService(application)

    val allRecords: StateFlow<List<AttendanceRecord>> = attendanceRepo.allRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTeachers: StateFlow<List<Teacher>> = teacherRepo.allTeachers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val schoolConfig: StateFlow<SchoolConfig?> = configRepo.configFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    fun selectRecordForDetail(record: AttendanceRecord?) {
        _uiState.value = _uiState.value.copy(selectedRecordForDetail = record)
    }

    fun selectTeacherForQrBadge(teacher: Teacher?) {
        _uiState.value = _uiState.value.copy(selectedTeacherForQrBadge = teacher)
    }

    fun showAddTeacherDialog(show: Boolean) {
        _uiState.value = _uiState.value.copy(showAddTeacherDialog = show)
    }

    fun dismissMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    fun addTeacher(name: String, nip: String, subject: String, phone: String, gender: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val id = "GURU-" + System.currentTimeMillis().toString().takeLast(4)
            val teacher = Teacher(
                id = id,
                name = name.trim(),
                nip = nip.trim(),
                subject = subject.trim(),
                phone = phone.trim(),
                gender = gender,
                qrCode = id
            )
            teacherRepo.insertTeacher(teacher)
            _uiState.value = _uiState.value.copy(
                showAddTeacherDialog = false,
                message = "Guru ${teacher.name} berhasil ditambahkan!"
            )
        }
    }

    fun deleteTeacher(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            teacherRepo.deleteTeacher(id)
            _uiState.value = _uiState.value.copy(message = "Data guru berhasil dihapus.")
        }
    }

    fun syncAllUnsynced() {
        val config = schoolConfig.value ?: SchoolConfig()
        if (config.gasWebhookUrl.isBlank()) {
            _uiState.value = _uiState.value.copy(message = "URL Webhook Google Apps Script belum diisi di Pengaturan!")
            return
        }

        _uiState.value = _uiState.value.copy(isBatchSyncing = true)
        viewModelScope.launch(Dispatchers.IO) {
            val unsynced = attendanceRepo.getUnsyncedRecords()
            var count = 0
            for (record in unsynced) {
                val res = syncService.syncAttendanceRecord(config.gasWebhookUrl, record)
                if (res is SyncResult.Success) {
                    attendanceRepo.markAsSynced(record.id)
                    count++
                }
            }
            _uiState.value = _uiState.value.copy(
                isBatchSyncing = false,
                message = "Sinkronisasi selesai! $count data berhasil diunggah ke Google Spreadsheet & Drive."
            )
        }
    }

    fun syncAllToFirestore(userId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val records = allRecords.value
            var successCount = 0
            for (r in records) {
                val res = firestoreSyncService.uploadAttendanceRecord(r, userId)
                if (res.isSuccess) successCount++
            }
            _uiState.value = _uiState.value.copy(
                message = "Berhasil mencadangkan $successCount data ke Firebase Firestore!"
            )
        }
    }

    fun syncSingleRecord(record: AttendanceRecord) {
        val config = schoolConfig.value ?: SchoolConfig()
        if (config.gasWebhookUrl.isBlank()) {
            _uiState.value = _uiState.value.copy(message = "URL Webhook Google Apps Script belum diisi di Pengaturan!")
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val res = syncService.syncAttendanceRecord(config.gasWebhookUrl, record)
            when (res) {
                is SyncResult.Success -> {
                    attendanceRepo.markAsSynced(record.id)
                    _uiState.value = _uiState.value.copy(
                        message = "Data absensi ${record.teacherName} berhasil disinkronkan ke Spreadsheet!"
                    )
                }
                is SyncResult.Error -> {
                    _uiState.value = _uiState.value.copy(message = res.message)
                }
            }
        }
    }

    fun deleteAttendanceRecord(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            attendanceRepo.deleteRecord(id)
            _uiState.value = _uiState.value.copy(
                selectedRecordForDetail = null,
                message = "Data absensi berhasil dihapus."
            )
        }
    }

    fun sendRecordToWhatsApp(record: AttendanceRecord) {
        val config = schoolConfig.value ?: SchoolConfig()
        val message = WhatsAppHelper.buildAttendanceMessage(record, config.schoolName)
        WhatsAppHelper.sendViaWhatsApp(getApplication(), config.adminWhatsApp, message)
    }

    fun buildSummaryText(records: List<AttendanceRecord>): String {
        val todayStr = AttendanceViewModel.getTodayDateStr()
        val todayRecords = records.filter { it.formattedDate == todayStr }
        val config = schoolConfig.value ?: SchoolConfig()

        return buildString {
            appendLine("📊 *REKAP ABSENSI HARIAN*")
            appendLine("*${config.schoolName}*")
            appendLine("📅 Tanggal: $todayStr")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("Total Data Absen: ${todayRecords.size}")
            appendLine("Absen Masuk: ${todayRecords.count { it.type == "MASUK" }}")
            appendLine("Absen Pulang: ${todayRecords.count { it.type == "PULANG" }}")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            todayRecords.forEachIndexed { i, r ->
                val typeIcon = if (r.type == "MASUK") "🟢" else "🔴"
                appendLine("${i + 1}. $typeIcon ${r.teacherName} (${r.formattedTime}) - ${r.statusAttendance}")
            }
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("_Dicatat otomatis via Sistem Absensi Guru SMP IT Al-Hidayah_")
        }
    }
}
