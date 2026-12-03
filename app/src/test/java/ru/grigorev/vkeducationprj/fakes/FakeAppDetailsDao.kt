package ru.grigorev.vkeducationprj.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.grigorev.vkeducationprj.data.db.AppDetailsDao
import ru.grigorev.vkeducationprj.data.db.AppDetailsEntity

// ДЗ 11: подмена DAO в юнит-тестах — без настоящей БД на JVM.
// Таблица app_details живёт в обычной Map внутри StateFlow:
// это имитирует поведение Room — Flow переиздаёт текущее значение
// после каждой записи, ровно как invalidation tracker в настоящей БД.
class FakeAppDetailsDao : AppDetailsDao {

    private val table = MutableStateFlow<Map<String, AppDetailsEntity>>(emptyMap())

    var insertCallCount = 0
        private set

    var updateWishlistCallCount = 0
        private set

    override fun getAppDetails(id: String): Flow<AppDetailsEntity?> =
        table.map { entities -> entities[id] }

    override suspend fun insertAppDetails(entity: AppDetailsEntity) {
        insertCallCount++
        table.update { entities -> entities + (entity.id to entity) }
    }

    override suspend fun updateWishlistStatus(id: String, isInWishlist: Boolean) {
        updateWishlistCallCount++
        table.update { entities ->
            entities[id]
                ?.let { entities + (id to it.copy(isInWishlist = isInWishlist)) }
                ?: entities // записи нет — как и настоящий UPDATE, ничего не меняем
        }
    }
}
