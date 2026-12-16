package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "teachers")
data class Teacher(
    @PrimaryKey
    val id: String, // e.g., "GURU-001"
    val name: String,
    val nip: String,
    val subject: String, // Mata Pelajaran / Jabatan
    val phone: String, // Nomor WhatsApp
    val gender: String = "L", // "L" or "P"
    val qrCode: String = id,
    val isActive: Boolean = true
)
