package com.example.data.repository

import com.example.data.local.dao.TeacherDao
import com.example.data.local.entity.Teacher
import kotlinx.coroutines.flow.Flow

class TeacherRepository(private val teacherDao: TeacherDao) {

    val activeTeachers: Flow<List<Teacher>> = teacherDao.getAllActiveTeachers()
    val allTeachers: Flow<List<Teacher>> = teacherDao.getAllTeachers()

    suspend fun getTeacherById(id: String): Teacher? = teacherDao.getTeacherById(id)

    suspend fun getTeacherByQrCode(qrCode: String): Teacher? = teacherDao.getTeacherByQrCode(qrCode)

    suspend fun insertTeacher(teacher: Teacher) = teacherDao.insertTeacher(teacher)

    suspend fun updateTeacher(teacher: Teacher) = teacherDao.updateTeacher(teacher)

    suspend fun deleteTeacher(id: String) = teacherDao.deleteTeacher(id)
}
