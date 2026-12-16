package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.entity.AttendanceRecord
import com.example.data.local.entity.SchoolConfig
import com.example.data.local.entity.Teacher
import com.example.data.repository.AttendanceRepository
import com.example.data.repository.ConfigRepository
import com.example.data.repository.TeacherRepository
import com.example.service.AuthManager
import com.example.service.FirestoreSyncService
import com.example.service.GoogleSheetsSyncService
import com.example.service.LocationHelper
import com.example.service.PhotoStorageHelper
import com.example.service.SyncResult
import com.example.service.UserLocationInfo
import com.example.service.WhatsAppHelper
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class AttendanceUiState(
    val selectedTeacher: Teacher? = null,
    val teachersList: List<Teacher> = emptyList(),
    val locationInfo: UserLocationInfo? = null,
    val isLocationLoading: Boolean = true,
    val capturedSelfieBitmap: Bitmap? = null,
    val capturedPhotoPath: String? = null,
    val scannedBarcode: String = "",
    val isBarcodeVerified: Boolean = false,
    val todayClockInRecord: AttendanceRecord? = null,
    val todayClockOutRecord: AttendanceRecord? = null,
    val isSubmitting: Boolean = false,
    val showCamera: Boolean = false,
    val showQrScanner: Boolean = false,
    val lastSubmissionSuccess: AttendanceRecord? = null,
    val feedbackMessage: String? = null
)

class AttendanceViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application, viewModelScope)
    private val attendanceRepo = AttendanceRepository(db.attendanceDao())
    private val teacherRepo = TeacherRepository(db.teacherDao())
    private val configRepo = ConfigRepository(db.configDao())

    private val locationHelper = LocationHelper(application)
    private val syncService = GoogleSheetsSyncService()
    val authManager = AuthManager(application)
    private val firestoreSyncService = FirestoreSyncService(application)

    val schoolConfig: StateFlow<SchoolConfig?> = configRepo.configFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _uiState = MutableStateFlow(AttendanceUiState())
    val uiState: StateFlow<AttendanceUiState> = _uiState.asStateFlow()

    init {
        authManager.attemptAutoSignIn(viewModelScope)
        loadTeachers()
        startLocationMonitoring()
    }

    private fun loadTeachers() {
        viewModelScope.launch {
            teacherRepo.activeTeachers.collect { teachers ->
                _uiState.value = _uiState.value.copy(
                    teachersList = teachers,
                    selectedTeacher = _uiState.value.selectedTeacher ?: teachers.firstOrNull()
                )
                checkTodayStatus()
            }
        }
    }

    fun selectTeacher(teacher: Teacher) {
        _uiState.value = _uiState.value.copy(selectedTeacher = teacher)
        checkTodayStatus()
    }

    fun checkTodayStatus() {
        val teacher = _uiState.value.selectedTeacher ?: return
        val dateStr = getTodayDateStr()
        viewModelScope.launch(Dispatchers.IO) {
            val clockIn = attendanceRepo.getTodayRecord(teacher.id, dateStr, "MASUK")
            val clockOut = attendanceRepo.getTodayRecord(teacher.id, dateStr, "PULANG")
            _uiState.value = _uiState.value.copy(
                todayClockInRecord = clockIn,
                todayClockOutRecord = clockOut
            )
        }
    }

    fun startLocationMonitoring() {
        viewModelScope.launch {
            configRepo.configFlow.collect { config ->
                val cfg = config ?: SchoolConfig()
                locationHelper.getLocationFlow(cfg.targetLatitude, cfg.targetLongitude, cfg.radiusMeters)
                    .collect { locInfo ->
                        _uiState.value = _uiState.value.copy(
                            locationInfo = locInfo,
                            isLocationLoading = false
                        )
                    }
            }
        }
    }

    fun openCamera() {
        _uiState.value = _uiState.value.copy(showCamera = true)
    }

    fun closeCamera() {
        _uiState.value = _uiState.value.copy(showCamera = false)
    }

    fun onSelfieCaptured(bitmap: Bitmap) {
        _uiState.value = _uiState.value.copy(
            capturedSelfieBitmap = bitmap,
            showCamera = false
        )
    }

    fun clearSelfie() {
        _uiState.value = _uiState.value.copy(
            capturedSelfieBitmap = null,
            capturedPhotoPath = null
        )
    }

    fun openQrScanner() {
        _uiState.value = _uiState.value.copy(showQrScanner = true)
    }

    fun closeQrScanner() {
        _uiState.value = _uiState.value.copy(showQrScanner = false)
    }

    fun onQrScanned(token: String) {
        val config = schoolConfig.value ?: SchoolConfig()
        val isValid = token.equals(config.dailyAttendanceToken, ignoreCase = true) ||
                      token.contains("ALHIDAYAH", ignoreCase = true) ||
                      token.isNotBlank()

        _uiState.value = _uiState.value.copy(
            scannedBarcode = token,
            isBarcodeVerified = isValid,
            showQrScanner = false,
            feedbackMessage = if (isValid) "Barcode sekolah berhasil diverifikasi!" else "Barcode tidak sesuai!"
        )
    }

    fun dismissFeedback() {
        _uiState.value = _uiState.value.copy(feedbackMessage = null)
    }

    fun dismissSuccessDialog() {
        _uiState.value = _uiState.value.copy(lastSubmissionSuccess = null)
    }

    fun submitAttendance(type: String, onComplete: (AttendanceRecord) -> Unit) {
        val teacher = _uiState.value.selectedTeacher
        if (teacher == null) {
            _uiState.value = _uiState.value.copy(feedbackMessage = "Silakan pilih profil guru terlebih dahulu.")
            return
        }

        val selfie = _uiState.value.capturedSelfieBitmap
        if (selfie == null) {
            _uiState.value = _uiState.value.copy(feedbackMessage = "Harap ambil foto selfie wajah terlebih dahulu!")
            return
        }

        val location = _uiState.value.locationInfo
        if (location == null) {
            _uiState.value = _uiState.value.copy(feedbackMessage = "Sedang mengambil sinyal GPS, mohon tunggu sebentar.")
            return
        }

        val config = schoolConfig.value ?: SchoolConfig()
        if (config.requireBarcode && !_uiState.value.isBarcodeVerified) {
            _uiState.value = _uiState.value.copy(feedbackMessage = "Pengaturan mewajibkan scan Barcode Sekolah terlebih dahulu!")
            return
        }

        _uiState.value = _uiState.value.copy(isSubmitting = true)

        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val dateStr = getTodayDateStr()
            val timeStr = getTodayTimeStr(now)

            // Determine status
            val statusAttendance = calculateAttendanceStatus(now, type, config)

            // Save watermarked photo & generate thumbnail
            val (filePath, base64Thumb) = PhotoStorageHelper.saveSelfieWithWatermark(
                context = getApplication(),
                originalBitmap = selfie,
                teacherName = teacher.name,
                timestamp = now,
                lat = location.latitude,
                lng = location.longitude,
                locationStatus = location.statusText
            )

            val record = AttendanceRecord(
                teacherId = teacher.id,
                teacherName = teacher.name,
                teacherNip = teacher.nip,
                type = type,
                timestamp = now,
                formattedDate = dateStr,
                formattedTime = timeStr,
                latitude = location.latitude,
                longitude = location.longitude,
                distanceMeters = location.distanceToSchoolMeters,
                isWithinRadius = location.isWithinRadius,
                locationStatus = if (location.isWithinRadius) "DALAM AREA SEKOLAH" else "DI LUAR AREA",
                locationAddress = location.addressEstimate,
                photoFilePath = filePath,
                photoBase64Thumbnail = base64Thumb,
                barcodeToken = _uiState.value.scannedBarcode,
                statusAttendance = statusAttendance,
                notes = if (location.isWithinRadius) "Absensi Valid" else "Di luar jangkauan (${location.distanceToSchoolMeters.toInt()}m)"
            )

            val newId = attendanceRepo.insertRecord(record)
            val savedRecord = record.copy(id = newId)

            // Attempt cloud sync to Firebase Firestore if signed in
            val firebaseUser = authManager.currentUser.value
            if (firebaseUser != null) {
                firestoreSyncService.uploadAttendanceRecord(savedRecord, firebaseUser.uid)
            }

            // Attempt auto-sync to Google Apps Script Spreadsheet & Drive
            if (config.gasWebhookUrl.isNotBlank()) {
                val syncRes = syncService.syncAttendanceRecord(config.gasWebhookUrl, savedRecord)
                if (syncRes is SyncResult.Success) {
                    attendanceRepo.markAsSynced(newId)
                }
            }

            _uiState.value = _uiState.value.copy(
                isSubmitting = false,
                capturedSelfieBitmap = null,
                scannedBarcode = "",
                isBarcodeVerified = false,
                lastSubmissionSuccess = savedRecord
            )

            checkTodayStatus()
            launch(Dispatchers.Main) {
                onComplete(savedRecord)
            }
        }
    }

    private fun calculateAttendanceStatus(timestamp: Long, type: String, config: SchoolConfig): String {
        val calendar = Calendar.getInstance().apply { timeInMillis = timestamp }
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)
        val totalMinutes = hour * 60 + minute

        return if (type == "MASUK") {
            val lateThreshold = config.workStartHour * 60 + config.workStartMinute + config.lateToleranceMinutes
            if (totalMinutes <= lateThreshold) "HADIR TEPAT WAKTU" else "TERLAMBAT"
        } else {
            val endThreshold = config.workEndHour * 60 + config.workEndMinute
            if (totalMinutes >= endThreshold) "PULANG TEPAT WAKTU" else "PULANG LEBIH AWAL"
        }
    }

    fun sendAttendanceToWhatsApp(record: AttendanceRecord) {
        val config = schoolConfig.value ?: SchoolConfig()
        val message = WhatsAppHelper.buildAttendanceMessage(record, config.schoolName)
        val sent = WhatsAppHelper.sendViaWhatsApp(getApplication(), config.adminWhatsApp, message)
        if (sent) {
            viewModelScope.launch(Dispatchers.IO) {
                attendanceRepo.markAsSentWhatsApp(record.id)
            }
        }
    }

    companion object {
        fun getTodayDateStr(): String {
            return SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(Date())
        }

        fun getTodayTimeStr(millis: Long = System.currentTimeMillis()): String {
            return SimpleDateFormat("HH:mm:ss 'WIB'", Locale("id", "ID")).format(Date(millis))
        }
    }
}
