package com.example.service

import com.example.data.local.entity.AttendanceRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed class SyncResult {
    data class Success(val driveUrl: String?, val message: String) : SyncResult()
    data class Error(val message: String) : SyncResult()
}

class GoogleSheetsSyncService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun syncAttendanceRecord(
        webhookUrl: String,
        record: AttendanceRecord
    ): SyncResult = withContext(Dispatchers.IO) {
        if (webhookUrl.isBlank()) {
            return@withContext SyncResult.Error("URL Webhook Google Apps Script belum diisi di Pengaturan.")
        }

        try {
            val json = JSONObject().apply {
                put("action", "record_attendance")
                put("recordId", record.id)
                put("teacherId", record.teacherId)
                put("teacherName", record.teacherName)
                put("teacherNip", record.teacherNip)
                put("type", record.type)
                put("timestamp", record.timestamp)
                put("date", record.formattedDate)
                put("time", record.formattedTime)
                put("latitude", record.latitude)
                put("longitude", record.longitude)
                put("distanceMeters", record.distanceMeters)
                put("locationStatus", record.locationStatus)
                put("statusAttendance", record.statusAttendance)
                put("barcodeToken", record.barcodeToken)
                put("notes", record.notes)
                // Base64 photo for automatic Google Drive upload
                put("photoBase64", record.photoBase64Thumbnail)
                put("schoolName", "SMP IT Al-Hidayah Mancak")
            }

            val requestBody = json.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url(webhookUrl)
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (response.isSuccessful) {
                val driveUrl = try {
                    val resJson = JSONObject(responseBody)
                    resJson.optString("driveUrl", null)
                } catch (e: Exception) {
                    null
                }
                SyncResult.Success(driveUrl, "Berhasil disinkronkan ke Spreadsheet & Google Drive!")
            } else {
                SyncResult.Error("Gagal sinkron (HTTP ${response.code}): $responseBody")
            }
        } catch (e: Exception) {
            SyncResult.Error("Gagal menghubungi Google Apps Script: ${e.localizedMessage ?: "Koneksi bermasalah"}")
        }
    }

    companion object {
        const val SAMPLE_APPS_SCRIPT_CODE = """/**
 * Google Apps Script untuk Absensi SMP IT Al-Hidayah Mancak
 * Cara Pasang:
 * 1. Buka https://script.google.com
 * 2. Buat Project Baru, hapus kode lama, paste kode ini.
 * 3. Klik Deploy -> New Deployment -> Select Type: Web App
 * 4. Execute as: Me, Who has access: Anyone
 * 5. Klik Deploy, salin URL Web App dan tempel di Menu Pengaturan aplikasi ini!
 */

function doPost(e) {
  try {
    var data = JSON.parse(e.postData.contents);
    var ss = SpreadsheetApp.getActiveSpreadsheet();
    var sheet = ss.getSheetByName("Absensi");
    if (!sheet) {
      sheet = ss.insertSheet("Absensi");
      sheet.appendRow([
        "Waktu Input", "Nama Guru", "NIP", "Tipe", "Tanggal", "Jam", 
        "Status", "Jarak (m)", "Status Lokasi", "Koordinat GPS", 
        "Barcode", "Catatan", "Link Foto Drive"
      ]);
      sheet.getRange(1, 1, 1, 13).setFontWeight("bold").setBackground("#064E3B").setFontColor("#FFFFFF");
    }

    var driveUrl = "-";
    if (data.photoBase64 && data.photoBase64.length > 50) {
      try {
        var folderName = "Absensi SMP IT Al-Hidayah";
        var folders = DriveApp.getFoldersByName(folderName);
        var folder = folders.hasNext() ? folders.next() : DriveApp.createFolder(folderName);
        
        var decoded = Utilities.base64Decode(data.photoBase64);
        var blob = Utilities.newBlob(decoded, "image/jpeg", data.teacherName + "_" + data.type + "_" + data.time.replace(/:/g, "-") + ".jpg");
        var file = folder.createFile(blob);
        file.setSharing(DriveApp.Access.ANYONE_WITH_LINK, DriveApp.Permission.VIEW);
        driveUrl = file.getUrl();
      } catch (err) {
        driveUrl = "Error upload foto: " + err.toString();
      }
    }

    sheet.appendRow([
      new Date(),
      data.teacherName,
      "'" + data.teacherNip,
      data.type,
      data.date,
      data.time,
      data.statusAttendance,
      Math.round(data.distanceMeters || 0),
      data.locationStatus,
      (data.latitude || 0) + ", " + (data.longitude || 0),
      data.barcodeToken || "-",
      data.notes || "-",
      driveUrl
    ]);

    return ContentService.createTextOutput(JSON.stringify({
      status: "success",
      driveUrl: driveUrl,
      row: sheet.getLastRow()
    })).setMimeType(ContentService.MimeType.JSON);

  } catch (error) {
    return ContentService.createTextOutput(JSON.stringify({
      status: "error",
      message: error.toString()
    })).setMimeType(ContentService.MimeType.JSON);
  }
}
"""
    }
}
