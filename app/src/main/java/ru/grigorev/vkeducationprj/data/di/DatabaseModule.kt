package ru.grigorev.vkeducationprj.data.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import ru.grigorev.vkeducationprj.data.db.AppDetailsDao
import ru.grigorev.vkeducationprj.data.db.AppDetailsDatabase
import javax.inject.Singleton

// ДЗ 11, шаг 0: Hilt-модуль для Room (аналогично NetworkModule для Retrofit).
// БД — синглтон на весь жизненный цикл приложения: один файл SQLite,
// один пул соединений, все слои работают с одной и той же БД.
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDetailsDatabase(
        @ApplicationContext context: Context
    ): AppDetailsDatabase =
        Room.databaseBuilder(context, AppDetailsDatabase::class.java, "app_details.db")
            .build()

    // DAO синглтоном делать не обязательно: он лёгкий, создаётся из БД.
    @Provides
    fun provideAppDetailsDao(database: AppDetailsDatabase): AppDetailsDao =
        database.appDetailsDao()
}
