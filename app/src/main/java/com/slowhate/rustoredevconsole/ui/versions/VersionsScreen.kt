package com.slowhate.rustoredevconsole.ui.versions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.slowhate.rustoredevconsole.data.model.Version
import com.slowhate.rustoredevconsole.data.model.VersionDetail
import com.slowhate.rustoredevconsole.ui.common.statusLabel
import androidx.compose.material.icons.automirrored.filled.ArrowBack


@Composable
fun VersionsScreen(
    appName: String,
    packageName: String,
    loading: Boolean,
    error: String?,
    versions: List<Version>,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onOpenReviews: () -> Unit,
    onSubmitForModeration: (Version, String) -> Unit,
    onPublish: (Version) -> Unit,
    onDeleteDraft: (Version) -> Unit,
    busy: Boolean,
    actionError: String?,
    ratingValue: Double?,
    ratingCount: Int?,
    onStartUpload: () -> Unit,
    uploading: Boolean,
    uploadStatus: String?,
    onOpenDetail: (Long) -> Unit,
    onCloseDetail: () -> Unit,
    detail: VersionDetail?,
    detailLoading: Boolean,
    detailError: String?,
    refreshIn: Int,
    timerActive: Boolean
) {
    var confirmSubmit by remember { mutableStateOf<Version?>(null) }
    var confirmPublish by remember { mutableStateOf<Version?>(null) }
    var confirmDelete by remember { mutableStateOf<Version?>(null) }
    var publishType by remember { mutableStateOf("INSTANTLY") }
    var openDetailId by remember { mutableStateOf<Long?>(null) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.offset(x = (-12).dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(appName, style = MaterialTheme.typography.headlineSmall)
                Text(packageName, style = MaterialTheme.typography.bodySmall)
                ratingValue?.let { rv ->
                    Text(
                        "★ $rv" + (ratingCount?.let { " · $it оценок" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Button(onClick = onOpenReviews) { Text("Отзывы") }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onStartUpload,
            enabled = !uploading && !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (uploading) "Загружаю сборку…" else "Загрузить сборку")
        }

        uploadStatus?.let {
            Spacer(Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(it, modifier = Modifier.padding(12.dp))
            }
        }

        actionError?.let {
            Spacer(Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (timerActive) {
            Spacer(Modifier.height(4.dp))
            Text(
                "Версия на модерации — статус обновится через $refreshIn с",
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(12.dp))

        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            error != null -> Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(error, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onRetry) { Text("Повторить") }
            }
            versions.isEmpty() -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("Версий пока нет. Загрузите APK в веб-консоли\nили кнопкой «Загрузить сборку» выше.")
            }
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(versions) { v ->
                    Card(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                v.versionId?.let {
                                    openDetailId = it
                                    onOpenDetail(it)
                                }
                            }
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                "${v.versionName ?: "?"} (code ${v.versionCode ?: "?"})",
                                style = MaterialTheme.typography.titleMedium
                            )
                            v.versionStatus?.let { status ->
                                AssistChip(
                                    onClick = { },
                                    label = { Text(statusLabel(status)) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = when (status) {
                                            "ACTIVE" -> MaterialTheme.colorScheme.primaryContainer
                                            "TAKEN_FOR_MODERATION", "MODERATION", "AUTO_CHECK",
                                            "READY_FOR_PUBLICATION" ->
                                                MaterialTheme.colorScheme.tertiaryContainer
                                            "REJECTED_BY_MODERATOR", "REJECTED_BY_SECURITY",
                                            "AUTO_CHECK_FAILED" ->
                                                MaterialTheme.colorScheme.errorContainer
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    )
                                )
                            }

                            if (v.versionId != null) {
                                when (v.versionStatus) {
                                    "DRAFT" -> {
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    publishType = "INSTANTLY"
                                                    confirmSubmit = v
                                                },
                                                enabled = !busy,
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Отправить на модерацию") }
                                            OutlinedButton(
                                                onClick = { confirmDelete = v },
                                                enabled = !busy
                                            ) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Удалить черновик"
                                                )
                                            }
                                        }
                                    }
                                    "READY_FOR_PUBLICATION" -> {
                                        Spacer(Modifier.height(8.dp))
                                        Button(
                                            onClick = { confirmPublish = v },
                                            enabled = !busy,
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text("Опубликовать") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    confirmSubmit?.let { draft ->
        AlertDialog(
            onDismissRequest = { if (!busy) confirmSubmit = null },
            title = { Text("Отправить на модерацию?") },
            text = {
                Column {
                    Text(
                        "Версия ${draft.versionName ?: "?"} (code ${draft.versionCode ?: "?"}) " +
                                "уйдёт на проверку."
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Публикация после модерации:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = publishType == "INSTANTLY",
                            onClick = { publishType = "INSTANTLY" },
                            label = { Text("Авто") }
                        )
                        FilterChip(
                            selected = publishType == "MANUAL",
                            onClick = { publishType = "MANUAL" },
                            label = { Text("Вручную") }
                        )
                    }
                    Text(
                        if (publishType == "INSTANTLY")
                            "Опубликуется автоматически в течение часа после модерации."
                        else
                            "После модерации статус станет «Готова к публикации» — опубликуете кнопкой «Опубликовать».",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSubmitForModeration(draft, publishType)
                        confirmSubmit = null
                    },
                    enabled = !busy
                ) { Text("Отправить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmSubmit = null }) { Text("Отмена") }
            }
        )
    }

    confirmPublish?.let { draft ->
        AlertDialog(
            onDismissRequest = { if (!busy) confirmPublish = null },
            title = { Text("Опубликовать?") },
            text = {
                Text(
                    "Версия ${draft.versionName ?: "?"} (code ${draft.versionCode ?: "?"}) " +
                            "станет доступна пользователям RuStore."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onPublish(draft)
                        confirmPublish = null
                    },
                    enabled = !busy
                ) { Text("Опубликовать") }
            },
            dismissButton = {
                TextButton(onClick = { confirmPublish = null }) { Text("Отмена") }
            }
        )
    }

    confirmDelete?.let { draft ->
        AlertDialog(
            onDismissRequest = { if (!busy) confirmDelete = null },
            title = { Text("Удалить черновик?") },
            text = {
                Text(
                    "Черновик ${draft.versionName ?: "?"} (code ${draft.versionCode ?: "?"}) " +
                            "будет удалён безвозвратно — придётся создавать его заново."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDraft(draft)
                        confirmDelete = null
                    },
                    enabled = !busy
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text("Отмена") }
            }
        )
    }

    if (openDetailId != null) {
        val listVersion = versions.firstOrNull { it.versionId == openDetailId }
        AlertDialog(
            onDismissRequest = {
                openDetailId = null
                onCloseDetail()
            },
            title = { Text("Детали версии") },
            text = {
                when {
                    detailLoading -> Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) { CircularProgressIndicator(Modifier.size(24.dp)) }
                    detailError != null -> Text(detailError, color = MaterialTheme.colorScheme.error)
                    detail != null -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "${detail.versionName ?: listVersion?.versionName ?: "?"} " +
                                    "(code ${detail.versionCode ?: listVersion?.versionCode ?: "?"})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Статус: ${detail.versionStatus?.let { statusLabel(it) }
                                ?: listVersion?.versionStatus?.let { statusLabel(it) } ?: "?"}"
                        )
                        detail.publishType?.let {
                            val pt = when (it) {
                                "INSTANTLY" -> "Автоматическая"
                                "MANUAL" -> "Вручную"
                                "DELAYED" -> "Отложенная"
                                else -> it
                            }
                            Text("Публикация: $pt")
                        }
                        // Причина отклонения — критично для REJECTED-статусов
                        detail.statusComment?.takeIf { it.isNotBlank() }?.let {
                            Text("Причина статуса:", style = MaterialTheme.typography.labelMedium)
                            Text(it)
                        }
                        detail.whatsNew?.takeIf { it.isNotBlank() }?.let {
                            Text("Что нового:", style = MaterialTheme.typography.labelMedium)
                            Text(it)
                        }
                        detail.ageLegal?.let { Text("Возраст: $it") }
                        detail.categories?.takeIf { it.isNotEmpty() }?.let {
                            Text("Категории: ${it.joinToString(", ")}")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    openDetailId = null
                    onCloseDetail()
                }) { Text("Закрыть") }
            }
        )
    }
}