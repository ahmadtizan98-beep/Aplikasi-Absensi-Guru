package com.example.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.local.entity.AttendanceRecord
import java.net.URLEncoder
import kotlin.math.roundToInt

object WhatsAppHelper {

    fun buildAttendanceMessage(record: AttendanceRecord, schoolName: String): String {
        val typeBadge = if (record.type == "MASUK") "🟢 ABSEN MASUK" else "🔴 ABSEN PULANG"
        val mapLink = "https://maps.google.com/?q=${record.latitude},${record.longitude}"

        return buildString {
            appendLine("📋 *BUKTI ABSENSI RESMI*")
            appendLine("*$schoolName*")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("📌 *Jenis:* $typeBadge")
            appendLine("👤 *Nama Guru:* ${record.teacherName}")
            appendLine("🔢 *NIP:* ${record.teacherNip}")
            appendLine("📅 *Tanggal:* ${record.formattedDate}")
            appendLine("⏰ *Waktu:* ${record.formattedTime}")
            appendLine("🎯 *Status Kehadiran:* ${record.statusAttendance}")
            appendLine("📍 *Verifikasi Lokasi:* ${record.locationStatus}")
            appendLine("📏 *Jarak ke Titik Sekolah:* ${record.distanceMeters.roundToInt()} meter")
            appendLine("🗺️ *Peta Lokasi:* $mapLink")
            if (record.barcodeToken.isNotBlank()) {
                appendLine("🔲 *Kode Barcode:* ${record.barcodeToken} (Terverifikasi)")
            }
            if (record.notes.isNotBlank()) {
                appendLine("📝 *Catatan Tambahan:* ${record.notes}")
            }
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("✅ _Data tervalidasi via Selfie Wajah & Koordinat GPS otomatis._")
        }
    }

    fun sendViaWhatsApp(
        context: Context,
        phoneNumber: String,
        message: String
    ): Boolean {
        // Clean phone number (e.g., 08xxx -> 628xxx)
        var cleanPhone = phoneNumber.replace(Regex("[^0-9]"), "")
        if (cleanPhone.startsWith("0")) {
            cleanPhone = "62" + cleanPhone.substring(1)
        }

        val encodedMessage = try {
            URLEncoder.encode(message, "UTF-8")
        } catch (e: Exception) {
            message
        }

        // Try direct WhatsApp URL intent
        val uri = if (cleanPhone.isNotBlank()) {
            Uri.parse("https://api.whatsapp.com/send?phone=$cleanPhone&text=$encodedMessage")
        } else {
            Uri.parse("https://api.whatsapp.com/send?text=$encodedMessage")
        }

        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            // Fallback to generic share intent if WhatsApp is not directly resolvable
            try {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(Intent.createChooser(shareIntent, "Kirim Bukti Absensi"))
                true
            } catch (ex: Exception) {
                false
            }
        }
    }
}
