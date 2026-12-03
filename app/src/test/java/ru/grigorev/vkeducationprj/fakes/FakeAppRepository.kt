package ru.grigorev.vkeducationprj.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOf
import ru.grigorev.vkeducationprj.domain.model.AppDetailsDomainModel
import ru.grigorev.vkeducationprj.domain.model.AppDomainModel
import ru.grigorev.vkeducationprj.domain.repository.AppRepository

// Подмена репозитория для тестов юзкейсов: считает вызовы
// и запоминает, с какими аргументами его вызвали.
class FakeAppRepository(
    private val apps: List<AppDomainModel> = emptyList(),
    private val ratings: Map<String, Float> = emptyMap()
) : AppRepository {

    var getAppsCallCount = 0
        private set

    var lastSequentialIds: List<String>? = null
        private set

    var lastParallelIds: List<String>? = null
        private set

    override suspend fun getApps(): List<AppDomainModel> {
        getAppsCallCount++
        return apps
    }

    override suspend fun getAppById(id: String): AppDomainModel? =
        apps.find { it.id == id }

    override suspend fun getAppDetails(id: String): AppDetailsDomainModel =
        throw NotImplementedError("getAppDetails не используется в тестах юзкейсов")

    override suspend fun loadRatingsSequentially(ids: List<String>): Map<String, Float> {
        lastSequentialIds = ids
        return ratings
    }

    override suspend fun loadRatingsInParallel(ids: List<String>): Map<String, Float> {
        lastParallelIds = ids
        return ratings
    }

    // --- ДЗ 11: новые методы интерфейса — для тестов юзкейсов карточки и wishlist ---

    // Что Flow отдаст подписчику. По умолчанию null — тогда поток молчит.
    var observedDetails: AppDetailsDomainModel? = null

    var toggleWishlistCallCount = 0
        private set

    var lastToggledId: String? = null
        private set

    var refreshDetailsCallCount = 0
        private set

    var lastRefreshedId: String? = null
        private set

    override fun observeAppDetails(id: String): Flow<AppDetailsDomainModel> =
        flowOf(observedDetails).filterNotNull()

    override suspend fun toggleWishlist(id: String) {
        toggleWishlistCallCount++
        lastToggledId = id
    }

    override suspend fun refreshAppDetails(id: String) {
        refreshDetailsCallCount++
        lastRefreshedId = id
    }
}
