package com.slowhate.rustoredevconsole.ui.reviews

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.slowhate.rustoredevconsole.data.model.Review
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState

@Composable
fun ReviewsScreen(
    appName: String,
    loading: Boolean,
    error: String?,
    reviews: List<Review>,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onAnswer: (commentId: Long, text: String) -> Unit,
    answering: Boolean,
    answerError: String?
) {
    var answeringId by remember { mutableStateOf<Long?>(null) }
    var answerText by remember { mutableStateOf("") }
    var filterRating by remember { mutableStateOf<Int?>(null) }
    var onlyUnanswered by remember { mutableStateOf(false) }

    val shownReviews = reviews.filter { r ->
        (filterRating == null || r.appRating == filterRating) &&
                (!onlyUnanswered || r.devResponses.isNullOrEmpty())
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.offset(x = (-12).dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
            }
            Text(
                "Отзывы: $appName",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.offset(x = (-4).dp)
            )
        }

        if (reviews.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterRating == null && !onlyUnanswered,
                    onClick = {
                        filterRating = null
                        onlyUnanswered = false
                    },
                    label = { Text("Все") }
                )
                FilterChip(
                    selected = onlyUnanswered,
                    onClick = { onlyUnanswered = !onlyUnanswered },
                    label = { Text("Без ответа") }
                )
                listOf(5, 4, 3, 2, 1).forEach { r ->
                    FilterChip(
                        selected = filterRating == r && !onlyUnanswered,
                        onClick = {
                            filterRating = if (filterRating == r) null else r
                            onlyUnanswered = false
                        },
                        label = { Text("$r ★") }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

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
            reviews.isEmpty() -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Отзывов пока нет.\nОни появятся, когда приложение выйдет в RuStore.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            shownReviews.isEmpty() -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Нет отзывов по выбранному фильтру.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(shownReviews) { r ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    r.userName ?: "Аноним",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    "★".repeat(r.appRating ?: 0) + "☆".repeat(5 - (r.appRating ?: 0))
                                )
                            }
                            r.commentDate?.let {
                                Text(it.take(16), style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(r.commentText ?: "")
                            if (r.edited == true) {
                                Text(
                                    "Отредактирован пользователем",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if ((r.likeCounter ?: 0) > 0 || (r.dislikeCounter ?: 0) > 0) {
                                Text(
                                    "👍 ${r.likeCounter ?: 0}  👎 ${r.dislikeCounter ?: 0}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            // Существующие ответы разработчика
                            r.devResponses?.filter { !it.text.isNullOrBlank() }?.forEach { dr ->
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(8.dp)) {
                                        Text(
                                            "Ваш ответ:",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                        Text(dr.text ?: "")
                                    }
                                }
                            }

                            if (r.devResponses.isNullOrEmpty()) {
                                TextButton(onClick = {
                                    answeringId = r.commentId
                                    answerText = ""
                                }) { Text("Ответить") }
                            }
                        }
                    }
                }
            }
        }
    }

    // Диалог ответа
    answeringId?.let { id ->
        AlertDialog(
            onDismissRequest = { if (!answering) answeringId = null },
            title = { Text("Ответ на отзыв") },
            text = {
                Column {
                    OutlinedTextField(
                        value = answerText,
                        onValueChange = { if (it.length <= 500) answerText = it },
                        label = { Text("Ответ (до 500 символов)") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("${answerText.length}/500", style = MaterialTheme.typography.bodySmall)
                    answerError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAnswer(id, answerText)
                        answeringId = null
                    },
                    enabled = !answering && answerText.isNotBlank()
                ) { Text("Отправить") }
            },
            dismissButton = {
                TextButton(onClick = { answeringId = null }) { Text("Отмена") }
            }
        )
    }
}

