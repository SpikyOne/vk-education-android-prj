package ru.grigorev.vkeducationprj.data.db

import androidx.room.TypeConverter

// Конвертер типов для Room: List<String> нельзя сохранить в SQLite напрямую.
// Превращаем список URL в одну строку с переводом строки в качестве разделителя.
// Это безопасно: внутри URL перевод строки встретиться не может,
// так что split("\n") всегда восстановит исходный список.
class Converters {

    @TypeConverter
    fun fromUrlList(urls: List<String>): String = urls.joinToString("\n")

    @TypeConverter
    fun toUrlList(value: String): List<String> =
        if (value.isEmpty()) emptyList() else value.split("\n")
}
