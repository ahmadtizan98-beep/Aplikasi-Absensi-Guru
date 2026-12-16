package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.AttendanceDao
import com.example.data.local.dao.ConfigDao
import com.example.data.local.dao.TeacherDao
import com.example.data.local.entity.AttendanceRecord
import com.example.data.local.entity.SchoolConfig
import com.example.data.local.entity.Teacher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [AttendanceRecord::class, Teacher::class, SchoolConfig::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun attendanceDao(): AttendanceDao
    abstract fun teacherDao(): TeacherDao
    abstract fun configDao(): ConfigDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val DEFAULT_TEACHERS = listOf(
            Teacher("GURU-001", "H. Ahmad Subarkah, S.Pd.I", "197805122005011002", "Kepala Sekolah / PAI", "6285712345671", "L", "GURU-001"),
            Teacher("GURU-002", "Siti Fatimah, M.Pd", "198203152008012004", "Wakasek Kurikulum / B. Indo", "6285712345672", "P", "GURU-002"),
            Teacher("GURU-003", "Muhammad Ridwan, S.Pd", "198607202010011008", "Matematika", "6285712345673", "L", "GURU-003"),
            Teacher("GURU-004", "Nurul Aini, S.Si", "199004182015022001", "IPA Terpadu", "6285712345674", "P", "GURU-004"),
            Teacher("GURU-005", "Dedi Supriadi, S.Kom", "199109092019031005", "Informatika / Operator", "6285712345675", "L", "GURU-005"),
            Teacher("GURU-006", "Ratna Dewi, S.Pd", "198811252014022003", "Bahasa Inggris", "6285712345676", "P", "GURU-006"),
            Teacher("GURU-007", "Ust. Syihabuddin, Lc", "198501102012011007", "Tahfidz Al-Qur'an & PAI", "6285712345677", "L", "GURU-007"),
            Teacher("GURU-008", "Agus Setiawan, S.Pd", "199302142020011002", "PJOK / Kesiswaan", "6285712345678", "L", "GURU-008")
        )

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "absensi_alhidayah.db"
                ).addCallback(AppDatabaseCallback(scope))
                 .build()
                INSTANCE = instance
                instance
            }
        }

        private class AppDatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        populateInitialData(database)
                    }
                }
            }

            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        // Check if config exists, if not create default
                        if (database.configDao().getConfig() == null) {
                            database.configDao().insertConfig(SchoolConfig())
                        }
                    }
                }
            }
        }

        suspend fun populateInitialData(database: AppDatabase) {
            database.configDao().insertConfig(SchoolConfig())
            database.teacherDao().insertTeachers(DEFAULT_TEACHERS)
        }
    }
}
