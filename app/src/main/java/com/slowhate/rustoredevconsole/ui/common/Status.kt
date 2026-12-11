package com.slowhate.rustoredevconsole.ui.common

fun statusLabel(status: String): String = when (status) {
    "PUBLISHED" -> "Опубликована"
    "ACTIVE" -> "Активная версия"
    "PARTIAL_ACTIVE" -> "Частично опубликована"
    "READY_FOR_PUBLICATION" -> "Одобрено, готово к публикации"
    "PREVIOUS_ACTIVE" -> "Предыдущая версия"
    "TAKEN_FOR_MODERATION", "MODERATION" -> "На модерации"
    "AUTO_CHECK" -> "Автопроверка"
    "AUTO_CHECK_FAILED" -> "Не прошло автопроверку"
    "REJECTED_BY_MODERATOR" -> "Отклонено модератором"
    "REJECTED_BY_SECURITY" -> "Отклонено службой ИБ"
    "NOT_PUBLISHED" -> "Не опубликовано"
    "DRAFT" -> "Черновик"
    "DELETED_DRAFT" -> "Черновик удалён"
    "ARCHIVED" -> "В архиве"
    else -> status
}

