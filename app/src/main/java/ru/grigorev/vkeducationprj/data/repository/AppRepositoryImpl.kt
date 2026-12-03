package ru.grigorev.vkeducationprj.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import ru.grigorev.vkeducationprj.data.db.AppDetailsDao
import ru.grigorev.vkeducationprj.data.model.AppMapper
import ru.grigorev.vkeducationprj.data.network.CatalogApi
import ru.grigorev.vkeducationprj.domain.model.AppDetailsDomainModel
import ru.grigorev.vkeducationprj.domain.model.AppDomainModel
import ru.grigorev.vkeducationprj.domain.repository.AppRepository
import javax.inject.Inject

// Реализация репозитория. ViewModel знает только интерфейс AppRepository,
// а подставляет эту реализацию Hilt (см. di/AppModule.kt, bindAppRepository).
// CatalogApi приходит из di (data/di/NetworkModule.kt),
// AppDetailsDao — из DatabaseModule (data/di/DatabaseModule.kt, ДЗ 11).
class AppRepositoryImpl @Inject constructor(
    private val api: CatalogApi,
    private val mapper: AppMapper,
    private val appDetailsDao: AppDetailsDao
) : AppRepository {

    // Простой кэш каталога в памяти: список грузится с сервера один раз,
    // повторные вызовы (открытие карточки, витрина) берут данные из кэша.
    private var cachedApps: List<AppDomainModel>? = null

    override suspend fun getApps(): List<AppDomainModel> {
        cachedApps?.let { return it }
        val apps = api.getCatalog().map { mapper.map(it) }
        cachedApps = apps
        return apps
    }

    override suspend fun getAppById(id: String): AppDomainModel? {
        return getApps().find { it.id == id }
    }

    // Запрос GET /catalog/{id} реализован по заданию,
    // но в интерфейс пользователя пока не интегрирован.
    override suspend fun getAppDetails(id: String): AppDetailsDomainModel {
        return mapper.mapDetails(api.getAppDetails(id))
    }

    // ДЗ 9, задание 2: ПОСЛЕДОВАТЕЛЬНАЯ загрузка рейтингов.
    // Каждый следующий запрос стартует только после завершения предыдущего,
    // поэтому суммарное время = N * 1500 мс (N — число приложений).
    override suspend fun loadRatingsSequentially(ids: List<String>): Map<String, Float> {
        val ratings = mutableMapOf<String, Float>()
        for (id in ids) {
            ratings[id] = api.getRating(id)
        }
        return ratings
    }

    // ДЗ 9, задание 2: ПАРАЛЛЕЛЬНАЯ загрузка без ограничений.
    // Все запросы запускаются одновременно: для каждого id создаётся async-корутина,
    // awaitAll() дожидается всех результатов внутри coroutineScope.
    // Суммарное время ≈ самому медленному запросу (~1500 мс), независимо от N.
    override suspend fun loadRatingsInParallel(ids: List<String>): Map<String, Float> = coroutineScope {
        ids.map { id -> async { id to api.getRating(id) } }
            .awaitAll()
            .toMap()
    }

    // ДЗ 11, шаг 5: подписка на данные из БД.
    // DAO возвращает Flow<AppDetailsEntity?> (null — записи в БД пока нет),
    // поэтому после map убираем пустые значения через filterNotNull():
    // интерфейс обещает Flow<AppDetailsDomainModel> без null внутри.
    // Пока данных нет — Flow просто молчит, экран остаётся в Loading.
    override fun observeAppDetails(id: String): Flow<AppDetailsDomainModel> {
        return appDetailsDao.getAppDetails(id)
            .map { entity -> entity?.let { mapper.mapFromEntity(it) } }
            .filterNotNull()
    }

    // ДЗ 11, шаг 5: переключение wishlist-флага.
    // Схема из задания: сначала читаем текущее значение из БД (first() —
    // взять первое значение Flow и завершиться), затем пишем противоположное.
    // Если записи с таким id нет — делать нечего (нечего переключать).
    override suspend fun toggleWishlist(id: String) {
        val currentEntity = appDetailsDao.getAppDetails(id).first()
        currentEntity?.let {
            appDetailsDao.updateWishlistStatus(id, !it.isInWishlist)
        }
    }

    // ДЗ 11: разовая загрузка карточки с сервера (эндпоинт GET /catalog/{id},
    // реализованный ещё в ДЗ 8) с сохранением в БД.
    // ВАЖНО: перед записью читаем старую строку и переносим её isInWishlist —
    // иначе каждый refresh стирал бы отметку «в избранном».
    override suspend fun refreshAppDetails(id: String) {
        val dto = api.getAppDetails(id)
        val existing = appDetailsDao.getAppDetails(id).first()
        val entity = mapper.mapToEntity(mapper.mapDetails(dto))
            .copy(isInWishlist = existing?.isInWishlist ?: false)
        appDetailsDao.insertAppDetails(entity)
    }
}
