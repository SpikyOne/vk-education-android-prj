package ru.grigorev.vkeducationprj.domain.model

// Доменная модель подробной информации о приложении.
// С ДЗ 11 она же — модель карточки, которая приезжает из БД через Flow.
data class AppDetailsDomainModel(
    val id: String,
    val name: String,
    val developer: String?,
    val category: String?,
    val ageRating: Int?,
    val size: Double?,
    val iconUrl: String?,
    val screenshotUrlList: List<String>,
    val description: String?,
    // ДЗ 11, шаг 1: флаг «в списке понравившихся».
    // По умолчанию false — маппер из DTO (с сервера) заполнит его значением по умолчанию,
    // маппер из Entity (из БД) возьмёт настоящее сохранённое значение.
    val isInWishlist: Boolean = false
)
