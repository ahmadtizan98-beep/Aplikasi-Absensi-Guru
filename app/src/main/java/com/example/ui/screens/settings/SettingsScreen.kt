package com.example.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.SchoolConfig
import com.example.service.GoogleSheetsSyncService
import com.example.service.LocationHelper
import com.example.ui.viewmodel.AttendanceViewModel
import com.example.ui.viewmodel.SettingsViewModel
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    attendanceViewModel: AttendanceViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val config by viewModel.config.collectAsState()
    val state by viewModel.uiState.collectAsState()
    val attendanceState by attendanceViewModel.uiState.collectAsState()

    val currentConfig = config ?: SchoolConfig()

    var schoolName by remember(currentConfig) { mutableStateOf(currentConfig.schoolName) }
    var schoolAddress by remember(currentConfig) { mutableStateOf(currentConfig.schoolAddress) }
    var targetLat by remember(currentConfig) { mutableStateOf(currentConfig.targetLatitude.toString()) }
    var targetLng by remember(currentConfig) { mutableStateOf(currentConfig.targetLongitude.toString()) }
    var radiusMeters by remember(currentConfig) { mutableFloatStateOf(currentConfig.radiusMeters.toFloat()) }
    var webhookUrl by remember(currentConfig) { mutableStateOf(currentConfig.gasWebhookUrl) }
    var adminWa by remember(currentConfig) { mutableStateOf(currentConfig.adminWhatsApp) }
    var dailyToken by remember(currentConfig) { mutableStateOf(currentConfig.dailyAttendanceToken) }
    var requireBarcode by remember(currentConfig) { mutableStateOf(currentConfig.requireBarcode) }

    var workStartHour by remember(currentConfig) { mutableStateOf(currentConfig.workStartHour.toString()) }
    var workStartMinute by remember(currentConfig) { mutableStateOf(currentConfig.workStartMinute.toString()) }
    var lateTolerance by remember(currentConfig) { mutableStateOf(currentConfig.lateToleranceMinutes.toString()) }
    var workEndHour by remember(currentConfig) { mutableStateOf(currentConfig.workEndHour.toString()) }
    var workEndMinute by remember(currentConfig) { mutableStateOf(currentConfig.workEndMinute.toString()) }

    var showScriptGuideDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    // Script guide dialog
    if (showScriptGuideDialog) {
        GoogleAppsScriptGuideDialog(
            onDismiss = { showScriptGuideDialog = false },
            onCopyScript = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Google Apps Script", GoogleSheetsSyncService.SAMPLE_APPS_SCRIPT_CODE)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(context, "Kode script berhasil disalin ke clipboard!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Pengaturan Sistem Absensi",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF064E3B)
        )
        Text(
            text = "Konfigurasi koordinat sekolah, geofence, integrasi Spreadsheet & WhatsApp",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF64748B)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Section 1: Profil Sekolah
        SettingSectionCard(title = "Profil Sekolah", icon = Icons.Default.School) {
            OutlinedTextField(
                value = schoolName,
                onValueChange = { schoolName = it },
                label = { Text("Nama Sekolah / Instansi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = schoolAddress,
                onValueChange = { schoolAddress = it },
                label = { Text("Alamat Sekolah") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Section 2: Koordinat & Geofence GPS
        SettingSectionCard(title = "Koordinat Lokasi & Geofence (Anti Titip Absen)", icon = Icons.Default.LocationOn) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = targetLat,
                    onValueChange = { targetLat = it },
                    label = { Text("Latitude") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = targetLng,
                    onValueChange = { targetLng = it },
                    label = { Text("Longitude") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Use Current GPS Button
            OutlinedButton(
                onClick = {
                    val loc = attendanceState.locationInfo
                    if (loc != null) {
                        targetLat = loc.latitude.toString()
                        targetLng = loc.longitude.toString()
                        Toast.makeText(context, "Koordinat berhasil diset dari lokasi GPS saat ini!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Sedang menunggu sinyal GPS...", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFF064E3B))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Set Dari Lokasi Saya Saat Ini (Kalibrasi)", fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Radius Slider
            Text(
                text = "Batas Radius Lokasi: ${radiusMeters.roundToInt()} meter",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF334155)
            )
            Slider(
                value = radiusMeters,
                onValueChange = { radiusMeters = it },
                valueRange = 50f..1000f,
                steps = 18,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Guru harus berada di dalam radius ini agar status lokasi dinyatakan 'Dalam Area'.",
                fontSize = 11.sp,
                color = Color(0xFF64748B)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Section 3: Jam Kerja & Keterlambatan
        SettingSectionCard(title = "Jam Kerja & Batas Terlambat", icon = Icons.Default.AccessTime) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = workStartHour,
                    onValueChange = { workStartHour = it },
                    label = { Text("Jam Masuk") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = lateTolerance,
                    onValueChange = { lateTolerance = it },
                    label = { Text("Toleransi (Menit)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = workEndHour,
                    onValueChange = { workEndHour = it },
                    label = { Text("Jam Pulang") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = "Contoh: Masuk jam $workStartHour:00 WIB, lewat $lateTolerance menit dinyatakan Terlambat.",
                fontSize = 11.sp,
                color = Color(0xFF64748B),
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Section 4: Integrasi Google Spreadsheet & Google Drive
        SettingSectionCard(title = "Integrasi Google Spreadsheet & Drive", icon = Icons.Default.Cloud) {
            OutlinedTextField(
                value = webhookUrl,
                onValueChange = { webhookUrl = it },
                label = { Text("URL Webhook Google Apps Script") },
                placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.testWebhookUrl(webhookUrl) },
                    enabled = !state.isTestingWebhook,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (state.isTestingWebhook) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp))
                    } else {
                        Text("Uji Koneksi", fontSize = 12.sp)
                    }
                }

                Button(
                    onClick = { showScriptGuideDialog = true },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.HelpOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Salin Script Gratis", fontSize = 12.sp)
                }
            }

            state.testWebhookMessage?.let { msg ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = msg,
                    fontSize = 11.sp,
                    color = if (msg.contains("Berhasil")) Color(0xFF059669) else Color(0xFFDC2626)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Section 5: Status Firebase Cloud Firestore
        SettingSectionCard(title = "Database Cloud Firebase (asia-southeast1)", icon = Icons.Default.Cloud) {
            val dbId = try {
                context.getString(com.example.R.string.firestore_database_id)
            } catch (e: Exception) {
                "ai-studio-android-absensig-954873f4-7e66-4d1b-9c0e-b9339713b97a"
            }
            Text(
                text = "Database ID: $dbId",
                fontSize = 12.sp,
                color = Color(0xFF064E3B),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Region: asia-southeast1 • Zero-Trust Rules Aktif",
                fontSize = 11.sp,
                color = Color(0xFF64748B)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Cadangan cloud realtime aktif untuk absensi guru & data sekolah.",
                fontSize = 11.sp,
                color = Color(0xFF059669)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Section 6: Kontak WhatsApp Admin & Barcode Settings
        SettingSectionCard(title = "WhatsApp Admin & Barcode Sekolah", icon = Icons.Default.Phone) {
            OutlinedTextField(
                value = adminWa,
                onValueChange = { adminWa = it },
                label = { Text("Nomor WhatsApp Operator/Admin") },
                placeholder = { Text("cth: 08123456789 atau 628123456789") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = dailyToken,
                onValueChange = { dailyToken = it },
                label = { Text("Kode Token Barcode Sekolah") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Wajibkan Scan Barcode",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Guru harus scan barcode di sekolah sebelum tombol absen aktif",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                }

                Switch(
                    checked = requireBarcode,
                    onCheckedChange = { requireBarcode = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF064E3B))
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Save Button
        Button(
            onClick = {
                val updated = currentConfig.copy(
                    schoolName = schoolName.trim(),
                    schoolAddress = schoolAddress.trim(),
                    targetLatitude = targetLat.toDoubleOrNull() ?: currentConfig.targetLatitude,
                    targetLongitude = targetLng.toDoubleOrNull() ?: currentConfig.targetLongitude,
                    radiusMeters = radiusMeters.roundToInt(),
                    gasWebhookUrl = webhookUrl.trim(),
                    adminWhatsApp = adminWa.trim(),
                    dailyAttendanceToken = dailyToken.trim(),
                    requireBarcode = requireBarcode,
                    workStartHour = workStartHour.toIntOrNull() ?: currentConfig.workStartHour,
                    lateToleranceMinutes = lateTolerance.toIntOrNull() ?: currentConfig.lateToleranceMinutes,
                    workEndHour = workEndHour.toIntOrNull() ?: currentConfig.workEndHour
                )
                viewModel.updateConfig(updated)
                Toast.makeText(context, "Pengaturan berhasil disimpan!", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("btn_save_settings"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF064E3B))
        ) {
            Icon(Icons.Default.Save, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Simpan Seluruh Pengaturan", fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun SettingSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = Color(0xFF064E3B), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color(0xFF064E3B)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun GoogleAppsScriptGuideDialog(
    onDismiss: () -> Unit,
    onCopyScript: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Cloud, contentDescription = null, tint = Color(0xFF064E3B))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cara Pasang Google Sheets & Drive", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = "Gratis 100% tanpa sewa server/hosting! Ikuti langkah mudah ini:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF0F172A)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("1. Buka https://script.google.com di browser laptop/HP.", fontSize = 12.sp)
                Text("2. Klik 'New Project' (Project Baru).", fontSize = 12.sp)
                Text("3. Hapus kode bawaan, lalu klik tombol 'Salin Kode Script' di bawah dan tempel (paste).", fontSize = 12.sp)
                Text("4. Klik Deploy -> New Deployment.", fontSize = 12.sp)
                Text("5. Pilih jenis: 'Web App'.", fontSize = 12.sp)
                Text("6. Set 'Execute as: Me' dan 'Who has access: Anyone'.", fontSize = 12.sp)
                Text("7. Klik Deploy, salin URL Web App yang muncul, lalu tempel di kolom URL Webhook aplikasi ini!", fontSize = 12.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Foto selfie akan otomatis dibuatkan folder di Google Drive, dan rincian jam, koordinat, NIP otomatis masuk baris Spreadsheet!",
                    fontSize = 11.sp,
                    color = Color(0xFF059669),
                    fontWeight = FontWeight.Medium
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onCopyScript,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF064E3B))
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Salin Kode Script")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}
