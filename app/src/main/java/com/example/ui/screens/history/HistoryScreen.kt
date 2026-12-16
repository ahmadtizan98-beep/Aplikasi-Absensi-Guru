package com.example.ui.screens.history

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.entity.AttendanceRecord
import com.example.ui.components.RecordDetailDialog
import com.example.ui.viewmodel.AdminViewModel
import java.io.File
import kotlin.math.roundToInt

@Composable
fun HistoryScreen(
    viewModel: AdminViewModel,
    modifier: Modifier = Modifier
) {
    val records by viewModel.allRecords.collectAsState()
    val adminState by viewModel.uiState.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterType by remember { mutableStateOf("SEMUA") } // "SEMUA", "MASUK", "PULANG"

    // Detail dialog
    adminState.selectedRecordForDetail?.let { record ->
        RecordDetailDialog(
            record = record,
            onDismiss = { viewModel.selectRecordForDetail(null) },
            onSendWhatsApp = { viewModel.sendRecordToWhatsApp(record) },
            onSyncSpreadsheet = { viewModel.syncSingleRecord(record) },
            onDelete = { viewModel.deleteAttendanceRecord(record.id) }
        )
    }

    val filteredRecords = remember(records, searchQuery, selectedFilterType) {
        records.filter { r ->
            val matchesQuery = searchQuery.isBlank() ||
                    r.teacherName.contains(searchQuery, ignoreCase = true) ||
                    r.teacherNip.contains(searchQuery, ignoreCase = true) ||
                    r.formattedDate.contains(searchQuery, ignoreCase = true)
            val matchesType = selectedFilterType == "SEMUA" || r.type == selectedFilterType
            matchesQuery && matchesType
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Riwayat Absensi",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF064E3B)
                )
                Text(
                    text = "Total ${records.size} catatan absensi tersimpan",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF64748B)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Cari nama guru, NIP, atau tanggal...", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF064E3B)) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Filter chips (Semua, Masuk, Pulang)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("SEMUA", "MASUK", "PULANG").forEach { type ->
                val isSelected = selectedFilterType == type
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) Color(0xFF064E3B) else Color(0xFFF1F5F9),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { selectedFilterType = type }
                ) {
                    Text(
                        text = when (type) {
                            "SEMUA" -> "Semua (${records.size})"
                            "MASUK" -> "Absen Masuk (${records.count { it.type == "MASUK" }})"
                            else -> "Absen Pulang (${records.count { it.type == "PULANG" }})"
                        },
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.White else Color(0xFF475569),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (filteredRecords.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFF1F5F9),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.History, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(32.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Belum ada riwayat absensi",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF334155),
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Data akan muncul setelah guru melakukan selfie absen",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredRecords, key = { it.id }) { record ->
                    HistoryRecordCard(
                        record = record,
                        onClick = { viewModel.selectRecordForDetail(record) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryRecordCard(
    record: AttendanceRecord,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFE2E8F0)),
                contentAlignment = Alignment.Center
            ) {
                val localFile = File(record.photoFilePath)
                if (localFile.exists()) {
                    AsyncImage(
                        model = localFile,
                        contentDescription = "Foto Selfie",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else if (record.photoBase64Thumbnail.isNotBlank()) {
                    val bitmap = remember(record.photoBase64Thumbnail) {
                        try {
                            val decoded = Base64.decode(record.photoBase64Thumbnail, Base64.DEFAULT)
                            BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
                        } catch (e: Exception) {
                            null
                        }
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Foto Selfie",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(Icons.Default.History, contentDescription = null, tint = Color.Gray)
                    }
                } else {
                    Icon(Icons.Default.History, contentDescription = null, tint = Color.Gray)
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = record.teacherName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF0F172A)
                    )

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (record.type == "MASUK") Color(0xFFD1FAE5) else Color(0xFFFEF3C7)
                    ) {
                        Text(
                            text = record.type,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (record.type == "MASUK") Color(0xFF064E3B) else Color(0xFFB45309),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "${record.formattedDate} • ${record.formattedTime}",
                    fontSize = 11.sp,
                    color = Color(0xFF64748B)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Status attendance pill
                    Text(
                        text = record.statusAttendance,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (record.statusAttendance.contains("TEPAT")) Color(0xFF059669) else Color(0xFFD97706)
                    )

                    Text(text = "•", fontSize = 10.sp, color = Color.Gray)

                    // Distance & status
                    Text(
                        text = "${record.distanceMeters.roundToInt()}m (${if (record.isWithinRadius) "Sekolah" else "Luar"})",
                        fontSize = 10.sp,
                        color = if (record.isWithinRadius) Color(0xFF059669) else Color(0xFFDC2626)
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    // Sync icon
                    Icon(
                        if (record.isSyncedSpreadsheet) Icons.Default.CloudDone else Icons.Default.CloudUpload,
                        contentDescription = null,
                        tint = if (record.isSyncedSpreadsheet) Color(0xFF059669) else Color(0xFFF59E0B),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
