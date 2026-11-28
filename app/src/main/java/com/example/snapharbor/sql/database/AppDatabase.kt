package com.example.snapharbor.sql.database

import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.example.snapharbor.sql.dao.EventDao
import com.example.snapharbor.sql.entities.EventEntity
import com.example.snapharbor.sql.entities.EventFtsEntity

@Database(
    version = 1,
    entities = [
        EventEntity::class,
        EventFtsEntity::class,
    ]
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun eventDao(): EventDao
}
