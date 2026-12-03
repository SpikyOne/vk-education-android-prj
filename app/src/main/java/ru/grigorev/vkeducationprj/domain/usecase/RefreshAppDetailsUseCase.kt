package ru.grigorev.vkeducationprj.domain.usecase

import ru.grigorev.vkeducationprj.domain.repository.AppRepository
import javax.inject.Inject

// ДЗ 11: юзкейс разового обновления карточки — загрузка с сервера
// с последующей записью в БД. Стейт ViewModel при успехе НЕ трогает:
// экран узнает о новых данных сам, через Flow из БД (шаг 7 задания).
class RefreshAppDetailsUseCase @Inject constructor(
    private val repository: AppRepository
) {
    suspend operator fun invoke(id: String) = repository.refreshAppDetails(id)
}
