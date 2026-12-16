package com.example.ui.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.Teacher
import com.example.service.WhatsAppHelper
import com.example.ui.components.QrBadgeDialog
import com.example.ui.components.RecordDetailDialog
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AttendanceViewModel

@Composable
fun AdminScreen(
    viewModel: AdminViewModel,
    modifier: Modifier = Modifier
) {
    val records by viewModel.allRecords.collectAsState()
    val teachers by viewModel.allTeachers.collectAsState()
    val config by viewModel.schoolConfig.collectAsState()
    val state by viewModel.uiState.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Rekap Harian, 1: Kelola Guru
    var showSchoolQrDialog by remember { mutableStateOf(false) }

    val todayStr = AttendanceViewModel.getTodayDateStr()
    val todayRecords = remember(records, todayStr) {
        records.filter { it.formattedDate == todayStr }
    }

    // Detail dialog
    state.selectedRecordForDetail?.let { record ->
        RecordDetailDialog(
            record = record,
            onDismiss = { viewModel.selectRecordForDetail(null) },
            onSendWhatsApp = { viewModel.sendRecordToWhatsApp(record) },
            onSyncSpreadsheet = { viewModel.syncSingleRecord(record) },
            onDelete = { viewModel.deleteAttendanceRecord(record.id) }
        )
    }

    // Teacher QR Badge Dialog
    state.selectedTeacherForQrBadge?.let { teacher ->
        QrBadgeDialog(
            title = "ID Card QR Guru",
            subtitle = teacher.name,
            token = teacher.qrCode,
            infoLabel = "NIP: ${teacher.nip} • ${teacher.subject}",
            onDismiss = { viewModel.selectTeacherForQrBadge(null) }
        )
    }

    // School Attendance QR Dialog
    if (showSchoolQrDialog) {
        QrBadgeDialog(
            title = "Barcode Absen Sekolah",
            subtitle = config?.schoolName ?: "SMP IT Al-Hidayah Mancak",
            token = config?.dailyAttendanceToken ?: "SMPIT-ALHIDAYAH-MANCAK-ABSEN",
            infoLabel = "Tampilkan di meja resepsionis / gerbang sekolah",
            onDismiss = { showSchoolQrDialog = false }
        )
    }

    // Add Teacher Dialog
    if (state.showAddTeacherDialog) {
        AddTeacherDialog(
            onDismiss = { viewModel.showAddTeacherDialog(false) },
            onSave = { name, nip, subject, phone, gender ->
                viewModel.addTeacher(name, nip, subject, phone, gender)
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Title & Header
        Text(
            text = "Panel Pengelolaan Admin",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF064E3B)
        )
        Text(
            text = "Monitoring kehadiran & sinkronisasi data sekolah",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF64748B)
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Quick Stats Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val clockInCount = todayRecords.count { it.type == "MASUK" }
            val onTimeCount = todayRecords.count { it.type == "MASUK" && it.statusAttendance.contains("TEPAT") }
            val lateCount = todayRecords.count { it.type == "MASUK" && it.statusAttendance.contains("TERLAMBAT") }

            StatPill(
                title = "Total Guru",
                value = "${teachers.size}",
                color = Color(0xFF064E3B),
                bg = Color(0xFFD1FAE5),
                modifier = Modifier.weight(1f)
            )
            StatPill(
                title = "Hadir Hari Ini",
                value = "$clockInCount",
                color = Color(0xFF059669),
                bg = Color(0xFFDEF7EC),
                modifier = Modifier.weight(1f)
            )
            StatPill(
                title = "Tepat Waktu",
                value = "$onTimeCount",
                color = Color(0xFF0F766E),
                bg = Color(0xFFCCFBF1),
                modifier = Modifier.weight(1f)
            )
            StatPill(
                title = "Terlambat",
                value = "$lateCount",
                color = Color(0xFFD97706),
                bg = Color(0xFFFEF3C7),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Action Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { viewModel.syncAllUnsynced() },
                enabled = !state.isBatchSyncing,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF064E3B)),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (state.isBatchSyncing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                } else {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sinkron Sheets", fontSize = 12.sp)
                }
            }

            OutlinedButton(
                onClick = {
                    val summary = viewModel.buildSummaryText(records)
                    val cfg = config ?: com.example.data.local.entity.SchoolConfig()
                    WhatsAppHelper.sendViaWhatsApp(viewModel.getApplication(), cfg.adminWhatsApp, summary)
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFF25D366))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Kirim WA", fontSize = 12.sp)
            }

            IconButton(
                onClick = {
                    val uid = com.google.firebase.Firebase.auth.currentUser?.uid ?: "admin_local"
                    viewModel.syncAllToFirestore(uid)
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFD1FAE5))
            ) {
                Icon(Icons.Default.CloudUpload, contentDescription = "Cadangkan Cloud", tint = Color(0xFF064E3B))
            }

            IconButton(
                onClick = { showSchoolQrDialog = true },
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF1F5F9))
            ) {
                Icon(Icons.Default.QrCode, contentDescription = "QR Sekolah", tint = Color(0xFF064E3B))
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Tabs: Rekap Harian vs Kelola Guru
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = Color(0xFF064E3B)
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Rekap Hari Ini (${todayRecords.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Daftar Guru (${teachers.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (selectedTab == 0) {
            // Rekap Hari Ini List
            if (todayRecords.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada guru yang absen hari ini ($todayStr)",
                        color = Color(0xFF64748B),
                        fontSize = 13.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(todayRecords, key = { it.id }) { record ->
                        TodayRecordItem(
                            record = record,
                            onClick = { viewModel.selectRecordForDetail(record) }
                        )
                    }
                }
            }
        } else {
            // Kelola Guru List
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Data Guru & Tenaga Pengajar",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF334155)
                    )

                    Button(
                        onClick = { viewModel.showAddTeacherDialog(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF064E3B)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tambah Guru", fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(teachers, key = { it.id }) { teacher ->
                        TeacherItemCard(
                            teacher = teacher,
                            onShowQr = { viewModel.selectTeacherForQrBadge(teacher) },
                            onDelete = { viewModel.deleteTeacher(teacher.id) }
                        )
                    }
                }
            }
        }

        // Feedback toast
        state.message?.let { msg ->
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFD1FAE5),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(msg, fontSize = 12.sp, color = Color(0xFF064E3B), modifier = Modifier.weight(1f))
                    IconButton(onClick = { viewModel.dismissMessage() }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Tutup", tint = Color(0xFF064E3B))
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(
    title: String,
    value: String,
    color: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = color)
            Text(title, fontSize = 9.sp, fontWeight = FontWeight.Medium, color = color.copy(alpha = 0.85f))
        }
    }
}

@Composable
private fun TodayRecordItem(
    record: com.example.data.local.entity.AttendanceRecord,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(record.teacherName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(
                    text = "${record.type} • ${record.formattedTime} • ${record.statusAttendance}",
                    fontSize = 11.sp,
                    color = Color(0xFF64748B)
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (record.isSyncedSpreadsheet) Color(0xFFD1FAE5) else Color(0xFFFEF3C7)
            ) {
                Text(
                    text = if (record.isSyncedSpreadsheet) "Sheets OK" else "Pending",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (record.isSyncedSpreadsheet) Color(0xFF064E3B) else Color(0xFFD97706),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun TeacherItemCard(
    teacher: Teacher,
    onShowQr: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFFD1FAE5),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF064E3B), modifier = Modifier.size(20.dp))
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(teacher.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("NIP: ${teacher.nip} • ${teacher.subject}", fontSize = 11.sp, color = Color(0xFF64748B))
                Text("WA: ${teacher.phone}", fontSize = 10.sp, color = Color(0xFF94A3B8))
            }

            IconButton(onClick = onShowQr, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.QrCode, contentDescription = "ID QR", tint = Color(0xFF064E3B), modifier = Modifier.size(20.dp))
            }

            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun AddTeacherDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, nip: String, subject: String, phone: String, gender: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var nip by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("L") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Data Guru Baru", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Lengkap & Gelar") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nip,
                    onValueChange = { nip = it },
                    label = { Text("NIP / NUPTK") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Mata Pelajaran / Jabatan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Nomor WhatsApp (cth: 08123456789)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name, nip, subject, phone, gender)
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
