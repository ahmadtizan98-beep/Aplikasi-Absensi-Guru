package com.example.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PhotoStorageHelper {

    fun saveSelfieWithWatermark(
        context: Context,
        originalBitmap: Bitmap,
        teacherName: String,
        timestamp: Long,
        lat: Double,
        lng: Double,
        locationStatus: String
    ): Pair<String, String> {
        val watermarkedBitmap = addAttendanceWatermark(
            originalBitmap = originalBitmap,
            teacherName = teacherName,
            timestamp = timestamp,
            lat = lat,
            lng = lng,
            locationStatus = locationStatus
        )

        // 1. Save watermarked JPG to app storage
        val directory = File(context.filesDir, "attendance_selfies").apply {
            if (!exists()) mkdirs()
        }
        val fileName = "selfie_${System.currentTimeMillis()}.jpg"
        val file = File(directory, fileName)
        FileOutputStream(file).use { out ->
            watermarkedBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }

        // 2. Generate Base64 thumbnail string for Google Apps Script sync
        val scaledThumb = Bitmap.createScaledBitmap(watermarkedBitmap, 360, 360 * watermarkedBitmap.height / watermarkedBitmap.width, true)
        val baos = ByteArrayOutputStream()
        scaledThumb.compress(Bitmap.CompressFormat.JPEG, 70, baos)
        val base64String = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)

        return Pair(file.absolutePath, base64String)
    }

    private fun addAttendanceWatermark(
        originalBitmap: Bitmap,
        teacherName: String,
        timestamp: Long,
        lat: Double,
        lng: Double,
        locationStatus: String
    ): Bitmap {
        val mutableBitmap = originalBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutableBitmap)
        val width = canvas.width.toFloat()
        val height = canvas.height.toFloat()

        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale("id", "ID"))
        val dateStr = dateFormat.format(Date(timestamp))

        // Bottom banner background
        val bannerHeight = height * 0.18f
        val bannerPaint = Paint().apply {
            color = Color.parseColor("#B3000000") // Semi-transparent black
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, height - bannerHeight, width, height, bannerPaint)

        // Green indicator bar
        val barPaint = Paint().apply {
            color = Color.parseColor("#10B981") // Emerald accent
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, height - bannerHeight, width, height - bannerHeight + 6f, barPaint)

        // Text paints
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = bannerHeight * 0.22f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val bodyPaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            textSize = bannerHeight * 0.16f
            isAntiAlias = true
        }

        val tagPaint = Paint().apply {
            color = Color.parseColor("#FBBF24") // Amber gold
            textSize = bannerHeight * 0.15f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val leftPadding = width * 0.04f
        var currentY = height - bannerHeight + (bannerHeight * 0.28f)

        canvas.drawText("SMP IT AL-HIDAYAH MANCAK", leftPadding, currentY, titlePaint)
        currentY += bannerHeight * 0.22f

        canvas.drawText("$teacherName • $dateStr", leftPadding, currentY, bodyPaint)
        currentY += bannerHeight * 0.22f

        val locText = "GPS: ${String.format("%.4f, %.4f", lat, lng)} • $locationStatus"
        canvas.drawText(locText, leftPadding, currentY, tagPaint)

        return mutableBitmap
    }
}
