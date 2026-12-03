package ru.grigorev.vkeducationprj.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

// Единая точка входа в БД. Room генерирует реализацию через KSP
// (плагин ksp уже подключён в проекте со времён ДЗ 7 — Hilt).
@Database(
    entities = [AppDetailsEntity::class],
    version = 1,
    // Схему не экспортируем: для учебного проекта миграции не требуются.
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDetailsDatabase : RoomDatabase() {

    abstract fun appDetailsDao(): AppDetailsDao
}
