package com.slowhate.rustoredevconsole.data.storage

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.slowhate.rustoredevconsole.data.model.Application
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.dataStore by preferencesDataStore(name = "settings")

data class Credentials(val keyId: String, val privateKey: String)

data class ApiProfile(
    val id: String,
    val name: String,
    val keyId: String,
    val privateKey: String
)

class SettingsStore(private val context: Context) {

    private val storeKey = stringPreferencesKey("store_json")
    private val themeKey = stringPreferencesKey("theme")

    private val notifyKey = booleanPreferencesKey("notify_moderation")

    val notifyModeration: Flow<Boolean> = context.dataStore.data.map { it[notifyKey] ?: false }

    suspend fun saveNotifyModeration(value: Boolean) {
        context.dataStore.edit { it[notifyKey] = value }
    }

    val theme: Flow<String> = context.dataStore.data.map { it[themeKey] ?: "system" }

    suspend fun saveTheme(value: String) {
        context.dataStore.edit { it[themeKey] = value }
    }

    val profiles: Flow<List<ApiProfile>> = context.dataStore.data.map { prefs ->
        readState(prefs[storeKey]).first
    }

    val activeProfileId: Flow<String?> = context.dataStore.data.map { prefs ->
        readState(prefs[storeKey]).second
    }

    // Креды активного профиля — тот же интерфейс, что использовал RustoreClient
    val credentials: Flow<Credentials?> = context.dataStore.data.map { prefs ->
        val (list, activeId) = readState(prefs[storeKey])
        list.firstOrNull { it.id == activeId }?.let { Credentials(it.keyId, it.privateKey) }
    }

    private fun readState(json: String?): Pair<List<ApiProfile>, String?> {
        if (json.isNullOrBlank()) return emptyList<ApiProfile>() to null
        return try {
            val obj = JSONObject(json)
            val arr = obj.optJSONArray("profiles") ?: JSONArray()
            val list = (0 until arr.length()).map {
                val p = arr.getJSONObject(it)
                ApiProfile(
                    p.getString("id"),
                    p.getString("name"),
                    p.getString("keyId"),
                    p.getString("privateKey")
                )
            }
            list to obj.optString("activeId").takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            emptyList<ApiProfile>() to null
        }
    }

    private suspend fun writeProfiles(list: List<ApiProfile>, activeId: String?) {
        context.dataStore.edit { prefs ->
            val arr = JSONArray()
            list.forEach {
                arr.put(
                    JSONObject()
                        .put("id", it.id)
                        .put("name", it.name)
                        .put("keyId", it.keyId)
                        .put("privateKey", it.privateKey)
                )
            }
            prefs[storeKey] = JSONObject()
                .put("profiles", arr)
                .put("activeId", activeId ?: "")
                .toString()
        }
    }

    /** Совместимость с первым экраном входа: один профиль — обновить, иначе создать новый */
    /** Вход с первого экрана: один профиль — обновить, иначе создать с заданным именем */
    suspend fun save(name: String, keyId: String, privateKey: String) {
        val (list, activeId) = readState(context.dataStore.data.first()[storeKey])
        when {
            list.size == 1 -> writeProfiles(
                list.map {
                    it.copy(
                        name = if (name.isBlank()) it.name else name,
                        keyId = keyId,
                        privateKey = privateKey
                    )
                },
                activeId
            )
            list.isEmpty() -> {
                val id = UUID.randomUUID().toString()
                writeProfiles(
                    listOf(ApiProfile(id, name.ifBlank { "Профиль 1" }, keyId, privateKey)),
                    id
                )
            }
            else -> {
                val id = UUID.randomUUID().toString()
                writeProfiles(
                    list + ApiProfile(id, name.ifBlank { "Профиль ${list.size + 1}" }, keyId, privateKey),
                    activeId ?: id
                )
            }
        }
    }

    suspend fun addProfile(name: String, keyId: String, privateKey: String) {
        val (list, _) = readState(context.dataStore.data.first()[storeKey])
        val id = UUID.randomUUID().toString()
        writeProfiles(
            list + ApiProfile(id, name.ifBlank { "Профиль ${list.size + 1}" }, keyId, privateKey),
            id // новый профиль сразу становится активным — его и проверим
        )
    }

    suspend fun updateProfile(id: String, name: String, newKeyId: String, newPrivateKey: String) {
        val (list, activeId) = readState(context.dataStore.data.first()[storeKey])
        writeProfiles(list.map {
            if (it.id == id) it.copy(
                name = if (name.isBlank()) it.name else name,
                keyId = if (newKeyId.isBlank()) it.keyId else newKeyId,
                privateKey = if (newPrivateKey.isBlank()) it.privateKey else newPrivateKey
            ) else it
        }, activeId)
    }

    suspend fun deleteProfile(id: String) {
        val (list, activeId) = readState(context.dataStore.data.first()[storeKey])
        val remaining = list.filterNot { it.id == id }
        writeProfiles(
            remaining,
            when {
                activeId != id -> activeId
                remaining.isNotEmpty() -> remaining.first().id
                else -> null
            }
        )
    }

    suspend fun setActiveProfile(id: String) {
        val (list, _) = readState(context.dataStore.data.first()[storeKey])
        if (list.any { it.id == id }) writeProfiles(list, id)
    }

    suspend fun clear() {
        context.dataStore.edit { it.remove(storeKey) }
    }

    private val appsCacheKey = stringPreferencesKey("apps_cache")

    /** Кэш последнего успешного списка приложений — для офлайн-режима */
    suspend fun saveAppsCache(apps: List<Application>) {
        val arr = JSONArray()
        apps.forEach { a ->
            val o = JSONObject()
            o.put("appId", a.appId)
            o.put("appName", a.appName ?: "")
            o.put("packageName", a.packageName ?: "")
            o.put("appStatus", a.appStatus ?: "")
            o.put("companyName", a.companyName ?: "")
            arr.put(o)
        }
        context.dataStore.edit { it[appsCacheKey] = arr.toString() }
    }

    suspend fun loadAppsCache(): List<Application> {
        val raw = context.dataStore.data.first()[appsCacheKey] ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                Application(
                    appId = o.optLong("appId"),
                    appName = o.optString("appName").ifEmpty { null },
                    packageName = o.optString("packageName").ifEmpty { null },
                    appStatus = o.optString("appStatus").ifEmpty { null },
                    companyName = o.optString("companyName").ifEmpty { null }
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    private val statusSnapshotKey = stringPreferencesKey("status_snapshot")

    suspend fun saveStatusSnapshot(snapshot: Map<String, String>) {
        context.dataStore.edit { prefs ->
            prefs[statusSnapshotKey] = snapshot.entries.joinToString("|") { "${it.key}=${it.value}" }
        }
    }

    suspend fun loadStatusSnapshot(): Map<String, String> {
        val raw = context.dataStore.data.first()[statusSnapshotKey] ?: return emptyMap()
        return raw.split("|").mapNotNull { s ->
            val i = s.indexOf('=')
            if (i > 0) s.substring(0, i) to s.substring(i + 1) else null
        }.toMap()
    }
    private val syncPinKey = stringPreferencesKey("sync_pin")

    val syncPin: Flow<String> = context.dataStore.data.map { it[syncPinKey] ?: "" }

    suspend fun saveSyncPin(value: String) {
        context.dataStore.edit { it[syncPinKey] = value.filter { c -> c.isDigit() }.take(6) }
    }

    /** Снимок профилей для синхронизации: список + активный id */
    suspend fun profilesSnapshot(): Pair<List<ApiProfile>, String?> =
        readState(context.dataStore.data.first()[storeKey])

    /** Полная замена профилей пришедшими (та же семантика, что в календарях) */
    suspend fun replaceProfiles(list: List<ApiProfile>, activeId: String?) =
        writeProfiles(list, activeId)

}
