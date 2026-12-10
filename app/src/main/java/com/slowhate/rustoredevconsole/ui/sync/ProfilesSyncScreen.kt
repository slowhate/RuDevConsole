package com.slowhate.rustoredevconsole.ui.sync

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.slowhate.rustoredevconsole.data.storage.ApiProfile
import com.slowhate.rustoredevconsole.data.storage.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import myapps.sync.WifiSync
import org.json.JSONArray
import org.json.JSONObject

private fun buildProfilesJson(list: List<ApiProfile>, activeId: String?): String =
    JSONObject().apply {
        put("version", 1)
        put("profiles", JSONArray().apply {
            list.forEach { p ->
                put(JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("keyId", p.keyId)
                    .put("privateKey", p.privateKey))
            }
        })
        put("activeId", activeId ?: "")
    }.toString()

private suspend fun applyProfilesJson(json: String, store: SettingsStore): String =
    withContext(Dispatchers.IO) {
        val root = JSONObject(json)
        if (root.optInt("version", -1) != 1)
            throw IllegalArgumentException("Неподдерживаемая версия данных")

        val arr = root.getJSONArray("profiles")
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            ApiProfile(o.getString("id"), o.getString("name"), o.getString("keyId"), o.getString("privateKey"))
        }
        val activeId = root.optString("activeId").takeIf { it.isNotBlank() && list.any { p -> p.id == it } }
        store.replaceProfiles(list, activeId)
        "Перенесено профилей: ${list.size}"
    }

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun ProfilesSyncScreen(
    store: SettingsStore,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pinDraft by remember { mutableStateOf("") }
    var clientIp by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var serverActive by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { pinDraft = store.syncPin.first() }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    fun withLocalNetworkPermission(action: () -> Unit) {
        val granted = Build.VERSION.SDK_INT < 36 || ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_LOCAL_NETWORK
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) permissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        action()
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            }
            Text(
                "Перенести профили",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Text(
            "Оба устройства в одной Wi-Fi сети. На устройстве-источнике нажмите «Отдать профили», здесь введите его IP и тот же PIN — сохранённые профили полностью заменят текущие.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = pinDraft,
            onValueChange = { raw ->
                val filtered = raw.filter { it.isDigit() }.take(6)
                if (filtered != pinDraft) {
                    pinDraft = filtered
                    scope.launch { store.saveSyncPin(filtered) }
                }
            },
            label = { Text("PIN (4–6 цифр)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (!serverActive) {
            Button(
                onClick = withLocalNetworkPermission@{
                    if (pinDraft.isBlank()) { status = "Сначала задайте PIN"; return@withLocalNetworkPermission }
                    scope.launch {
                        val ip = WifiSync.localIp()
                        if (ip == null) { status = "Нет Wi-Fi подключения"; return@launch }
                        val (list, activeId) = store.profilesSnapshot()
                        val payload = buildProfilesJson(list, activeId)
                        serverActive = true
                        status = "Ждём подключение. Ваш IP: $ip"
                        try {
                            WifiSync.serve(pinDraft) { payload }
                        } catch (e: Exception) {
                            status = "Сервер остановлен: ${e.message}"
                        }
                        serverActive = false
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Отдать профили (ждать подключение)") }
        } else {
            OutlinedButton(
                onClick = {
                    WifiSync.stopServer()
                    serverActive = false
                    status = null
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Остановить ожидание") }
        }

        OutlinedTextField(
            value = clientIp,
            onValueChange = { clientIp = it },
            label = { Text("IP источника, например 192.168.1.42") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                val cleanIp = clientIp.trim().substringBefore(":")
                if (cleanIp.isBlank()) { status = "Введите IP источника"; return@Button }
                withLocalNetworkPermission {
                    scope.launch {
                        status = "Подключаемся к $cleanIp..."
                        WifiSync.fetch(cleanIp, pinDraft).fold(
                            onSuccess = { json -> status = applyProfilesJson(json, store) },
                            onFailure = { status = "Ошибка: ${it.message}" }
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Принять профили") }

        status?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}


