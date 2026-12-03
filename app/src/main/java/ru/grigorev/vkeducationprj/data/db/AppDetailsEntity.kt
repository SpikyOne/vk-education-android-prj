package ru.grigorev.vkeducationprj.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

// Таблица БД с подробной информацией о приложении (ДЗ 11).
// В проекте БД раньше не было — она появляется в этом задании,
// поэтому Entity создаётся сразу с полем isInWishlist (шаг 1 задания).
//
// Имя таблицы app_details выбрано не случайно: SQL-запрос из задания
// ("UPDATE app_details SET isInWishlist = ...") ссылается именно на неё.
@Entity(tableName = "app_details")
data class AppDetailsEntity(
    // Первичный ключ — UUID приложения в виде строки (тот же id, что и на сервере).
    @PrimaryKey val id: String,
    val name: String,
    val developer: String?,
    val category: String?,
    val ageRating: Int?,
    val size: Double?,
    val iconUrl: String?,
    // Список URL скриншотов. Room не умеет хранить List<String>,
    // поэтому он превращается в строку конвертером (см. Converters.kt).
    val screenshotUrlList: List<String>,
    val description: String?,
    // ДЗ 11, шаг 1: новое поле — отметка «в списке понравившихся».
    // По умолчанию false: только что загруженное с сервера приложение
    // ещё не добавлено в wishlist.
    val isInWishlist: Boolean = false
)
