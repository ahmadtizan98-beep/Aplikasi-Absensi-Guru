package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.SchoolConfig
import kotlinx.coroutines.flow.Flow

@Dao
interface ConfigDao {
    @Query("SELECT * FROM school_config WHERE id = 1 LIMIT 1")
    fun getConfigFlow(): Flow<SchoolConfig?>

    @Query("SELECT * FROM school_config WHERE id = 1 LIMIT 1")
    suspend fun getConfig(): SchoolConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfig(config: SchoolConfig)

    @Update
    suspend fun updateConfig(config: SchoolConfig)
}
