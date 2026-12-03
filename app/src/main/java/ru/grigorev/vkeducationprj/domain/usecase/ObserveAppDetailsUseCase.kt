package ru.grigorev.vkeducationprj.domain.usecase

import kotlinx.coroutines.flow.Flow
import ru.grigorev.vkeducationprj.domain.model.AppDetailsDomainModel
import ru.grigorev.vkeducationprj.domain.repository.AppRepository
import javax.inject.Inject

// ДЗ 11, шаг 4/6: юзкейс-обёртка над подпиской на карточку из репозитория.
// Возвращает Flow: каждое изменение строки в БД станет новым значением потока.
class ObserveAppDetailsUseCase @Inject constructor(
    private val repository: AppRepository
) {
    operator fun invoke(id: String): Flow<AppDetailsDomainModel> =
        repository.observeAppDetails(id)
}
