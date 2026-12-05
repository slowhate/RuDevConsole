package com.slowhate.rustoredevconsole.ui.appsettings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class ProfileUi(val id: String, val name: String, val isActive: Boolean)

@Composable
fun AppSettingsScreen(
    theme: String,
    onThemeChange: (String) -> Unit,
    profiles: List<ProfileUi>,
    busy: Boolean,
    status: String?,
    onAddProfile: (name: String, keyId: String, privateKey: String) -> Unit,
    onUpdateProfile: (id: String, name: String, keyId: String, privateKey: String) -> Unit,
    onDeleteProfile: (id: String) -> Unit,
    onSelectProfile: (id: String) -> Unit,
    onBack: () -> Unit,
    onDonate: () -> Unit,
    onPrivacyPolicy: () -> Unit,
    notifyModeration: Boolean,
    onNotifyModerationChange: (Boolean) -> Unit,
    ) {
    var showForm by remember { mutableStateOf(false) }
    var editId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var keyId by remember { mutableStateOf("") }
    var privateKey by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.offset(x = (-12).dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
            }
            Text(
                "Настройки приложения",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.offset(x = (-4).dp)
            )
        }

        Text("Тема", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "system" to "Системная",
                "light" to "Светлая",
                "dark" to "Тёмная"
            ).forEach { (value, label) ->
                FilterChip(
                    selected = theme == value,
                    onClick = { onThemeChange(value) },
                    label = { Text(label) }
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Уведомления",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            SettingSwitchRow("Статусы модерации", notifyModeration, onNotifyModerationChange)
            Text(
                text = "Сообщим, когда статус версии изменится — например, пройдёт модерацию.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider()
        Text("Профили доступа", style = MaterialTheme.typography.titleMedium)

        if (profiles.isEmpty()) {
            Text("Профилей пока нет.", style = MaterialTheme.typography.bodySmall)
        } else {
            profiles.forEach { p ->
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { if (!busy) onSelectProfile(p.id) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = p.isActive,
                            onClick = { if (!busy) onSelectProfile(p.id) }
                        )
                        Text(p.name, Modifier.weight(1f))
                        IconButton(onClick = {
                            editId = p.id
                            name = p.name // имя не секрет — подставим, ключи нет
                            keyId = ""
                            privateKey = ""
                            showForm = true
                        }) { Icon(Icons.Default.Edit, contentDescription = "Изменить") }
                        IconButton(onClick = { deleteId = p.id }) {
                            Icon(Icons.Default.Delete, contentDescription = "Удалить")
                        }
                    }
                }
            }
        }

        if (!showForm) {
            Button(
                onClick = {
                    editId = null
                    name = ""; keyId = ""; privateKey = ""
                    showForm = true
                },
                enabled = !busy
            ) { Text("Добавить профиль") }
        } else {
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        if (editId == null) "Новый профиль" else "Изменить профиль",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Имя профиля") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = keyId,
                        onValueChange = { keyId = it },
                        label = { Text(if (editId == null) "keyId" else "keyId (пусто — не менять)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = privateKey,
                        onValueChange = { privateKey = it },
                        label = { Text(if (editId == null) "Приватный ключ" else "Приватный ключ (пусто — не менять)") },
                        minLines = 4,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (editId == null) onAddProfile(name, keyId, privateKey)
                                else onUpdateProfile(editId!!, name, keyId, privateKey)
                                showForm = false
                            },
                            enabled = !busy && name.isNotBlank() &&
                                    (editId != null || (keyId.isNotBlank() && privateKey.isNotBlank()))
                        ) { Text("Сохранить") }
                        TextButton(onClick = { showForm = false }) { Text("Отмена") }
                    }
                }
            }
        }

        status?.let {
            Text(
                it,
                color = if (it.startsWith("✓")) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.error
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Поддержать автора",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Если приложение помогает вам — можно сказать спасибо небольшим переводом. Откроется страница доната в браузере.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onDonate, modifier = Modifier.fillMaxWidth()) {
                Text("☕ Поддержать")
            }
        }
        TextButton(onClick = onPrivacyPolicy, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Политика конфиденциальности",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

    }

    deleteId?.let { id ->
        AlertDialog(
            onDismissRequest = { deleteId = null },
            title = { Text("Удалить профиль?") },
            text = { Text("Ключ потребуется ввести заново, восстановить его нельзя.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteProfile(id)
                    deleteId = null
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { deleteId = null }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
