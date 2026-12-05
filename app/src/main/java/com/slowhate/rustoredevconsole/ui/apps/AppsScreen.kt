package com.slowhate.rustoredevconsole.ui.apps

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.slowhate.rustoredevconsole.data.model.Application
import androidx.compose.foundation.clickable
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import com.slowhate.rustoredevconsole.ui.common.statusLabel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton

@Composable
fun AppsScreen(
    loading: Boolean,
    error: String?,
    apps: List<Application>,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onAppClick: (Application) -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Мои приложения", style = MaterialTheme.typography.headlineSmall)
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Настройки")
            }
        }

        when {
            loading -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            error != null -> Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(error, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onRetry) { Text("Повторить") }
            }

            apps.isEmpty() -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Пока пусто. Создайте приложение в веб-консоли RuStore,\n" +
                            "и оно появится здесь.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(apps) { app ->
                    Card(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onAppClick(app) }
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                app.appName ?: "Без названия",
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (!app.packageName.isNullOrBlank()) {
                                Text(app.packageName, style = MaterialTheme.typography.bodySmall)
                            }
                            app.appStatus?.let { status ->
                                AssistChip(
                                    onClick = { },
                                    label = { Text(statusLabel(status)) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = when (status) {
                                            "ACTIVE", "PUBLISHED" -> MaterialTheme.colorScheme.primaryContainer
                                            "TAKEN_FOR_MODERATION", "MODERATION", "AUTO_CHECK", "READY_FOR_PUBLICATION" ->
                                                MaterialTheme.colorScheme.tertiaryContainer
                                            "REJECTED_BY_MODERATOR", "REJECTED_BY_SECURITY", "AUTO_CHECK_FAILED" ->
                                                MaterialTheme.colorScheme.errorContainer
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


