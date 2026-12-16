package com.example.ui.screens.attendance

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.AttendanceRecord
import com.example.data.local.entity.SchoolConfig
import com.example.data.local.entity.Teacher
import com.example.ui.components.CameraSelfieCapture
import com.example.ui.components.QrScannerDialog
import com.example.ui.viewmodel.AttendanceUiState
import com.example.ui.viewmodel.AttendanceViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
    viewModel: AttendanceViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val config by viewModel.schoolConfig.collectAsState()
    val scrollState = rememberScrollState()

    var showTeacherDropdown by remember { mutableStateOf(false) }

    // Full screen camera selfie overlay
    if (state.showCamera) {
        CameraSelfieCapture(
            onPhotoCaptured = { bitmap ->
                viewModel.onSelfieCaptured(bitmap)
            },
            onDismiss = {
                viewModel.closeCamera()
            }
        )
        return
    }

    // QR scanner overlay
    if (state.showQrScanner) {
        QrScannerDialog(
            expectedToken = config?.dailyAttendanceToken ?: "SMPIT-ALHIDAYAH-MANCAK-ABSEN",
            onQrScanned = { token ->
                viewModel.onQrScanned(token)
            },
            onDismiss = {
                viewModel.closeQrScanner()
            }
        )
    }

    // Submission Success Dialog with direct WhatsApp share
    state.lastSubmissionSuccess?.let { record ->
        AttendanceSuccessDialog(
            record = record,
            onDismiss = { viewModel.dismissSuccessDialog() },
            onSendWhatsApp = {
                viewModel.sendAttendanceToWhatsApp(record)
                viewModel.dismissSuccessDialog()
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // School Header Banner
        SchoolHeaderCard(config = config)

        Spacer(modifier = Modifier.height(14.dp))

        // Teacher Profile Selector Card
        TeacherSelectorCard(
            selectedTeacher = state.selectedTeacher,
            teachersList = state.teachersList,
            expanded = showTeacherDropdown,
            onExpandChange = { showTeacherDropdown = it },
            onTeacherSelected = {
                viewModel.selectTeacher(it)
                showTeacherDropdown = false
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Today's Status Card (Clock in & Clock out badges)
        TodayStatusCard(
            clockIn = state.todayClockInRecord,
            clockOut = state.todayClockOutRecord
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Live GPS Geofence Card
        GpsLocationCard(
            state = state,
            config = config,
            onRefreshLocation = { viewModel.startLocationMonitoring() }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Barcode / QR Code Attendance Section
        BarcodeVerificationCard(
            scannedToken = state.scannedBarcode,
            isVerified = state.isBarcodeVerified,
            requireBarcode = config?.requireBarcode ?: false,
            onScanClicked = { viewModel.openQrScanner() }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Camera Selfie Section
        SelfieCaptureCard(
            selfieBitmap = state.capturedSelfieBitmap,
            onCaptureClicked = { viewModel.openCamera() },
            onRetakeClicked = { viewModel.clearSelfie() }
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Clock In & Clock Out Action Buttons
        AttendanceActionButtons(
            isSubmitting = state.isSubmitting,
            isLocationReady = state.locationInfo != null,
            hasSelfie = state.capturedSelfieBitmap != null,
            onClockIn = {
                viewModel.submitAttendance("MASUK") {}
            },
            onClockOut = {
                viewModel.submitAttendance("PULANG") {}
            }
        )

        // Feedback notification snackbar/card
        state.feedbackMessage?.let { msg ->
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFEF3C7),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF59E0B)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = msg,
                        fontSize = 12.sp,
                        color = Color(0xFF92400E),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { viewModel.dismissFeedback() },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color(0xFF92400E))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun SchoolHeaderCard(config: SchoolConfig?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF064E3B), Color(0xFF0A5C36))
                    )
                )
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.18f),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.School,
                            contentDescription = null,
                            tint = Color(0xFFFDE68A),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Text(
                        text = config?.schoolName ?: "SMP IT Al-Hidayah Mancak",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 17.sp
                    )
                    Text(
                        text = "Sistem Absensi Selfie Wajah & GPS Valid",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD1FAE5),
                        fontSize = 12.sp
                    )
                    Text(
                        text = "${AttendanceViewModel.getTodayDateStr()} • Real-Time",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFDE68A),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun TeacherSelectorCard(
    selectedTeacher: Teacher?,
    teachersList: List<Teacher>,
    expanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    onTeacherSelected: (Teacher) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "PILIH PROFIL GURU",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF064E3B)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF1F5F9),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onExpandChange(true) }
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFD1FAE5),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        tint = Color(0xFF064E3B),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = selectedTeacher?.name ?: "Pilih Guru",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = "NIP: ${selectedTeacher?.nip ?: "-"} • ${selectedTeacher?.subject ?: ""}",
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }

                        Icon(
                            Icons.Default.ExpandMore,
                            contentDescription = "Pilih",
                            tint = Color(0xFF64748B)
                        )
                    }
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { onExpandChange(false) },
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    teachersList.forEach { teacher ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(teacher.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        "NIP: ${teacher.nip} • ${teacher.subject}",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                            },
                            onClick = { onTeacherSelected(teacher) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayStatusCard(
    clockIn: AttendanceRecord?,
    clockOut: AttendanceRecord?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Clock in card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (clockIn != null) Color(0xFFD1FAE5) else Color(0xFFF1F5F9),
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Login,
                        contentDescription = null,
                        tint = if (clockIn != null) Color(0xFF064E3B) else Color(0xFF64748B),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Absen Masuk",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (clockIn != null) Color(0xFF064E3B) else Color(0xFF64748B)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = clockIn?.formattedTime ?: "Belum Absen",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (clockIn != null) Color(0xFF064E3B) else Color(0xFF94A3B8)
                )
                if (clockIn != null) {
                    Text(
                        text = clockIn.statusAttendance,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (clockIn.statusAttendance.contains("TEPAT")) Color(0xFF059669) else Color(0xFFD97706)
                    )
                }
            }
        }

        // Clock out card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (clockOut != null) Color(0xFFFEF3C7) else Color(0xFFF1F5F9),
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Logout,
                        contentDescription = null,
                        tint = if (clockOut != null) Color(0xFFD97706) else Color(0xFF64748B),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Absen Pulang",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (clockOut != null) Color(0xFFD97706) else Color(0xFF64748B)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = clockOut?.formattedTime ?: "Belum Absen",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (clockOut != null) Color(0xFFD97706) else Color(0xFF94A3B8)
                )
                if (clockOut != null) {
                    Text(
                        text = clockOut.statusAttendance,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFB45309)
                    )
                }
            }
        }
    }
}

@Composable
private fun GpsLocationCard(
    state: AttendanceUiState,
    config: SchoolConfig?,
    onRefreshLocation: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = Color(0xFF064E3B),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "DETEKSI LOKASI GPS (ANTI-TITIP ABSEN)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF064E3B)
                    )
                }

                IconButton(
                    onClick = onRefreshLocation,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "Refresh GPS",
                        tint = Color(0xFF064E3B),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val loc = state.locationInfo
            if (loc == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Menghubungkan ke satelit GPS...",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                }
            } else {
                // Status pill
                val isMock = loc.isMockLocation
                val isWithin = loc.isWithinRadius
                val badgeColor = when {
                    isMock -> Color(0xFFDC2626)
                    isWithin -> Color(0xFF059669)
                    else -> Color(0xFFD97706)
                }
                val badgeBg = when {
                    isMock -> Color(0xFFFEE2E2)
                    isWithin -> Color(0xFFD1FAE5)
                    else -> Color(0xFFFEF3C7)
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = badgeBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (isWithin) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = loc.statusText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Jarak: ${loc.distanceToSchoolMeters.roundToInt()}m (Radius maks: ${config?.radiusMeters ?: 150}m)",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                    Text(
                        text = "Akurasi: ±${loc.accuracy.roundToInt()}m",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                }

                Text(
                    text = "Koordinat: ${String.format("%.5f, %.5f", loc.latitude, loc.longitude)}",
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8)
                )
            }
        }
    }
}

@Composable
private fun BarcodeVerificationCard(
    scannedToken: String,
    isVerified: Boolean,
    requireBarcode: Boolean,
    onScanClicked: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        tint = Color(0xFF064E3B),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (requireBarcode) "BARCODE ABSEN (WAJIB)" else "BARCODE ABSEN (OPSIONAL)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF064E3B)
                    )
                }

                if (isVerified) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFD1FAE5)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF064E3B), modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Terverifikasi", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF064E3B))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isVerified) {
                Text(
                    text = "Token: $scannedToken",
                    fontSize = 12.sp,
                    color = Color(0xFF0F172A),
                    fontWeight = FontWeight.Medium
                )
            } else {
                OutlinedButton(
                    onClick = onScanClicked,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Scan Barcode / QR Sekolah")
                }
            }
        }
    }
}

@Composable
private fun SelfieCaptureCard(
    selfieBitmap: Bitmap?,
    onCaptureClicked: () -> Unit,
    onRetakeClicked: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "FOTO SELFIE WAJAH (SYARAT MUTLAK)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF064E3B)
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (selfieBitmap != null) {
                // Photo preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = selfieBitmap.asImageBitmap(),
                        contentDescription = "Hasil Foto Selfie",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.6f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        IconButton(
                            onClick = onRetakeClicked,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Foto Ulang", tint = Color.White)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF059669),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Selfie Siap Diverifikasi",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onRetakeClicked,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ambil Ulang Foto Selfie")
                }
            } else {
                // Empty state call-to-action
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF8FAFC),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFCBD5E1)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCaptureClicked() }
                        .padding(vertical = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFD1FAE5),
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    tint = Color(0xFF064E3B),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Buka Kamera Depan & Ambil Selfie",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFF0F172A)
                        )

                        Text(
                            text = "Wajah asli guru diperlukan sebagai bukti valid kehadiran",
                            fontSize = 11.sp,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendanceActionButtons(
    isSubmitting: Boolean,
    isLocationReady: Boolean,
    hasSelfie: Boolean,
    onClockIn: () -> Unit,
    onClockOut: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onClockIn,
            enabled = !isSubmitting,
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .testTag("btn_clock_in"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF064E3B)
            )
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Absen Masuk", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }

        Button(
            onClick = onClockOut,
            enabled = !isSubmitting,
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .testTag("btn_clock_out"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFB45309)
            )
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Absen Pulang", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun AttendanceSuccessDialog(
    record: AttendanceRecord,
    onDismiss: () -> Unit,
    onSendWhatsApp: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF059669),
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Absensi Berhasil!",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF064E3B)
                )
            }
        },
        text = {
            Column {
                Text(
                    text = "Alhamdulillah, data absensi Anda telah dicatat:",
                    fontSize = 13.sp,
                    color = Color(0xFF334155)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF1F5F9),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Guru: ${record.teacherName}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Tipe: ${record.type} (${record.statusAttendance})", fontSize = 12.sp)
                        Text("Waktu: ${record.formattedDate} ${record.formattedTime}", fontSize = 12.sp)
                        Text("Jarak: ${record.distanceMeters.roundToInt()}m (${record.locationStatus})", fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Data langsung tersimpan di HP dan otomatis dikirim ke Google Spreadsheet jika terhubung internet.",
                    fontSize = 11.sp,
                    color = Color(0xFF64748B)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onSendWhatsApp,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Kirim ke WhatsApp")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Selesai")
            }
        }
    )
}
