package com.example.data.repository

import com.example.data.local.dao.ConfigDao
import com.example.data.local.entity.SchoolConfig
import kotlinx.coroutines.flow.Flow

class ConfigRepository(private val configDao: ConfigDao) {

    val configFlow: Flow<SchoolConfig?> = configDao.getConfigFlow()

    suspend fun getConfig(): SchoolConfig {
        return configDao.getConfig() ?: SchoolConfig().also {
            configDao.insertConfig(it)
        }
    }

    suspend fun updateConfig(config: SchoolConfig) {
        configDao.updateConfig(config)
    }
}
