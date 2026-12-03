package ru.grigorev.vkeducationprj.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

// ДЗ 11, шаг 3: DAO для таблицы app_details.
// Room сам генерирует реализацию этого интерфейса на этапе компиляции (KSP).
@Dao
interface AppDetailsDao {

    // Подписка на карточку приложения. Возвращаем Flow: Room переиздаёт его
    // при КАЖДОМ изменении таблицы app_details (invalidation tracker),
    // поэтому UI обновляется автоматически без ручного refresh.
    // Nullable: если записи с таким id в БД пока нет — приедет null.
    @Query("SELECT * FROM app_details WHERE id = :id")
    fun getAppDetails(id: String): Flow<AppDetailsEntity?>

    // Полная запись карточки (загруженной с сервера).
    // REPLACE: если строка уже есть — она перезаписывается целиком.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppDetails(entity: AppDetailsEntity)

    // ДЗ 11, шаг 3: точечное обновление только wishlist-флага.
    // Запрос из текста задания: остальные поля строки не трогаем.
    @Query("UPDATE app_details SET isInWishlist = :isInWishlist WHERE id = :id")
    suspend fun updateWishlistStatus(id: String, isInWishlist: Boolean)
}
