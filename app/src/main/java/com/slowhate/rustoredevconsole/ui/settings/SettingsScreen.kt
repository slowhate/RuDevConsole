package com.slowhate.rustoredevconsole.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withStyle

@Composable
fun SettingsScreen(
    onCheck: (name: String, keyId: String, privateKey: String) -> Unit,
    isChecking: Boolean,
    result: String?,
    onProfilesSync: () -> Unit = {}
) {
    var name by remember { mutableStateOf("") }
    var keyId by remember { mutableStateOf("") }
    var privateKey by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Вход в RuStore Dev Console", style = MaterialTheme.typography.headlineSmall)
        Text(
            buildAnnotatedString {
                append("Неофициальный клиент для управления кабинетами разработчика RuStore. Данные ключа можно взять в веб-консоли RuStore: Приложение ")
                withStyle(SpanStyle(baselineShift = BaselineShift(0.2f))) { append("→") }
                append(" API RuStore.")
            },
            style = MaterialTheme.typography.bodySmall
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Имя профиля") },
            placeholder = { Text("Например: Личный аккаунт") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = keyId,
            onValueChange = { keyId = it },
            label = { Text("keyId") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = privateKey,
            onValueChange = { privateKey = it },
            label = { Text("Приватный ключ") },
            minLines = 4,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { onCheck(name, keyId, privateKey) },
            enabled = !isChecking && keyId.isNotBlank() && privateKey.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isChecking) "Проверяю…" else "Сохранить и проверить")
        }
        result?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }
    }
}