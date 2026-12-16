package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.entity.AttendanceRecord
import com.example.service.QrCodeHelper
import com.example.service.WhatsAppHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected non-blank app_name", appName.isNotBlank())
        assertEquals("Absensi Guru", appName)

        val schoolName = context.getString(R.string.school_name)
        assertEquals("SMP IT Al-Hidayah Mancak", schoolName)
    }

    @Test
    fun `qr code generation and decoding`() {
        val testToken = "SMPIT-ALHIDAYAH-TEST-123"
        val bitmap = QrCodeHelper.generateQrBitmap(testToken, 256, 256)
        assertNotNull("Bitmap should be generated", bitmap)

        val decoded = QrCodeHelper.decodeQrFromBitmap(bitmap!!)
        assertEquals("Decoded QR must match original token", testToken, decoded)
    }

    @Test
    fun `whatsapp message builder format`() {
        val record = AttendanceRecord(
            id = 1,
            teacherId = "GURU-001",
            teacherName = "H. Ahmad Subarkah, S.Pd.I",
            teacherNip = "197805122005011002",
            type = "MASUK",
            timestamp = System.currentTimeMillis(),
            formattedDate = "16 Des 2026",
            formattedTime = "07:10:00 WIB",
            latitude = -6.1770,
            longitude = 106.0028,
            distanceMeters = 35.0,
            isWithinRadius = true,
            locationStatus = "DALAM AREA SEKOLAH",
            locationAddress = "SMP IT Al-Hidayah",
            photoFilePath = "",
            photoBase64Thumbnail = "",
            barcodeToken = "TOKEN-123",
            statusAttendance = "HADIR TEPAT WAKTU"
        )

        val message = WhatsAppHelper.buildAttendanceMessage(record, "SMP IT Al-Hidayah Mancak")
        assertTrue(message.contains("SMP IT Al-Hidayah Mancak"))
        assertTrue(message.contains("H. Ahmad Subarkah, S.Pd.I"))
        assertTrue(message.contains("HADIR TEPAT WAKTU"))
        assertTrue(message.contains("TOKEN-123"))
    }
}
