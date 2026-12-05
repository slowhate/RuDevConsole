package com.slowhate.rustoredevconsole.data

import com.slowhate.rustoredevconsole.data.model.Application
import com.slowhate.rustoredevconsole.data.model.Review
import com.slowhate.rustoredevconsole.data.model.Version
import com.slowhate.rustoredevconsole.data.model.VersionDetail

object DemoData {
    val apps = listOf(
        Application(
            appId = 1L,
            appName = "Cycle",
            packageName = "com.slowhate.cycle",
            appStatus = "ACTIVE",
            companyName = "Demo Company"
        ),
        Application(
            appId = 2L,
            appName = "Заметки Плюс",
            packageName = "com.demo.notes",
            appStatus = "ACTIVE",
            companyName = "Demo Company"
        ),
        Application(
            appId = 3L,
            appName = "Погода Демо",
            packageName = "com.demo.weather",
            appStatus = "DRAFT",
            companyName = "Demo Company"
        )
    )

    val versions = listOf(
        Version(
            versionId = 11L,
            versionName = "1.2.0",
            versionCode = 12L,
            versionStatus = "TAKEN_FOR_MODERATION"
        ),
        Version(
            versionId = 10L,
            versionName = "1.1.0",
            versionCode = 11L,
            versionStatus = "ACTIVE"
        ),
        Version(
            versionId = 9L,
            versionName = "1.0.0",
            versionCode = 10L,
            versionStatus = "REJECTED_BY_MODERATOR"
        )
    )

    val detail = VersionDetail(
        versionId = 9L,
        versionName = "1.0.0",
        versionCode = 10L,
        versionStatus = "REJECTED_BY_MODERATOR",
        statusComment = "Скриншоты не соответствуют функционалу приложения. Загрузите актуальные скриншоты.",
        publishType = "MANUAL",
        whatsNew = "Первая публичная версия: управление версиями и отзывами.",
        shortDescription = "Короткое описание приложения",
        fullDescription = "Полное описание приложения",
        ageLegal = "3+",
        categories = listOf("Инструменты")
    )
    val reviews = listOf(
        Review(
            commentId = 101L,
            userName = "Алексей",
            appRating = 5,
            commentStatus = "PUBLISHED",
            commentDate = "2026-11-28",
            commentText = "Наконец можно управлять версиями с телефона, спасибо!",
            likeCounter = 3,
            dislikeCounter = 0,
            appVersionName = "1.1.0",
            edited = false,
            devResponses = emptyList()
        ),
        Review(
            commentId = 102L,
            userName = "Мария",
            appRating = 3,
            commentStatus = "PUBLISHED",
            commentDate = "2026-11-30",
            commentText = "Работает стабильно, но не хватает фильтра отзывов.",
            likeCounter = 1,
            dislikeCounter = 0,
            appVersionName = "1.1.0",
            edited = false,
            devResponses = emptyList()
        )
    )

    const val ratingValue = 4.7
    const val ratingCount = 128
}


