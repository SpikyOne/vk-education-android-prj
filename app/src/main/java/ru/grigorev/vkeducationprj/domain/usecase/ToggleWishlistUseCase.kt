package ru.grigorev.vkeducationprj.domain.usecase

import ru.grigorev.vkeducationprj.domain.repository.AppRepository
import javax.inject.Inject

// ДЗ 11, шаг 4/6/8: юзкейс переключения флага «в списке понравившихся».
// Меняет значение в БД на противоположное; на экран новое состояние
// приедет автоматически через Flow из observeAppDetails().
class ToggleWishlistUseCase @Inject constructor(
    private val repository: AppRepository
) {
    suspend operator fun invoke(id: String) = repository.toggleWishlist(id)
}
