package ru.grigorev.vkeducationprj.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.grigorev.vkeducationprj.domain.model.AppDetailsDomainModel
import ru.grigorev.vkeducationprj.domain.model.AppDomainModel

interface AppRepository {
    suspend fun getApps(): List<AppDomainModel>
    suspend fun getAppById(id: String): AppDomainModel?
    suspend fun getAppDetails(id: String): AppDetailsDomainModel

    // ДЗ 9: два способа загрузки рейтингов — для сравнения времени выполнения.
    // Возвращают Map: id приложения -> его рейтинг.
    suspend fun loadRatingsSequentially(ids: List<String>): Map<String, Float>
    suspend fun loadRatingsInParallel(ids: List<String>): Map<String, Float>

    // ДЗ 11, шаг 4: подписка на данные карточки из репозитория (из БД).
    // Room переиздаёт Flow при каждом изменении строки — UI живёт сам,
    // без ручных перезагрузок.
    fun observeAppDetails(id: String): Flow<AppDetailsDomainModel>

    // ДЗ 11, шаг 4: переключить флаг «в списке понравившихся» на противоположный.
    suspend fun toggleWishlist(id: String)

    // ДЗ 11: разово загрузить карточку с сервера и сохранить её в БД.
    // БД — источник истины: экран читает её через observeAppDetails().
    suspend fun refreshAppDetails(id: String)
}
