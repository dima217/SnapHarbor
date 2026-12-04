package com.example.snapharbor.sql.database

import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.example.snapharbor.sql.dao.EventDao
import com.example.snapharbor.sql.dao.UploadQueueDao
import com.example.snapharbor.sql.entities.EventEntity
import com.example.snapharbor.sql.entities.EventFtsEntity
import com.example.snapharbor.sql.entities.UploadQueueEntity

@Database(
    version = 2,
    entities = [
        EventEntity::class,
        EventFtsEntity::class,
        UploadQueueEntity::class,
    ]
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun eventDao(): EventDao

    abstract fun uploadQueueDao(): UploadQueueDao
}
