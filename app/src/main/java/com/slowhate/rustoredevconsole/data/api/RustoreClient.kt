package com.slowhate.rustoredevconsole.data.api

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.slowhate.rustoredevconsole.data.auth.RustoreAuth
import com.slowhate.rustoredevconsole.data.model.AnswerRequest
import com.slowhate.rustoredevconsole.data.model.Application
import com.slowhate.rustoredevconsole.data.model.AuthRequest
import com.slowhate.rustoredevconsole.data.model.DraftRequest
import com.slowhate.rustoredevconsole.data.model.PublishSettingsRequest
import com.slowhate.rustoredevconsole.data.model.RatingBody
import com.slowhate.rustoredevconsole.data.model.Review
import com.slowhate.rustoredevconsole.data.model.Version
import com.slowhate.rustoredevconsole.data.model.VersionDetail
import com.slowhate.rustoredevconsole.data.storage.SettingsStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.logging.HttpLoggingInterceptor
import okio.BufferedSink
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.atomic.AtomicReference
import okio.source

class RustoreClient(private val context: Context) {

    private val settings = SettingsStore(context)
    private val token = AtomicReference<String?>(null)

    private val authInterceptor = Interceptor { chain ->
        val request = chain.request()

        if (request.url.encodedPath.contains("public/auth")) {
            return@Interceptor chain.proceed(request)
        }

        val t = token.get() ?: runBlocking { refreshToken() }
        if (t == null) return@Interceptor chain.proceed(request)

        val response = chain.proceed(
            request.newBuilder().header("Public-Token", t).build()
        )
        if (response.code == 401 || response.code == 403) {
            token.set(null)
            response.close()
            val fresh = runBlocking { refreshToken() }
            if (fresh != null) {
                return@Interceptor chain.proceed(
                    request.newBuilder().header("Public-Token", fresh).build()
                )
            }
        }
        response
    }

    private suspend fun refreshToken(): String? {
        val creds = settings.credentials.first() ?: return null
        val ts = RustoreAuth.timestamp()
        val signature = try {
            RustoreAuth.buildSignature(creds.keyId, creds.privateKey, ts)
        } catch (e: Exception) {
            return null // некорректный формат ключа
        }
        return try {
            val raw = api.auth(AuthRequest(creds.keyId, ts, signature))
            val jwe = raw.body?.jwe
            if (raw.code == "OK" && !jwe.isNullOrBlank()) {
                token.set(jwe)
                jwe
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    private val http = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .build()

    private val api: RustoreApi = Retrofit.Builder()
        .baseUrl("https://public-api-m.rustore.ru/")
        .client(http)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(RustoreApi::class.java)

    /** Вернёт null при успехе или текст причины сбоя */
    suspend fun checkConnection(): String? = try {
        val resp = api.getApplications()
        if (resp.code == "OK") null
        else resp.message ?: "Неизвестный ответ API: code=${resp.code}"
    } catch (e: HttpException) {
        "HTTP ${e.code()} — ${e.response()?.errorBody()?.string()?.take(200) ?: "деталей нет"}"
    } catch (e: Exception) {
        "Сеть недоступна или ответ не разобран: ${e.message}"
    }

    /** Список приложений: (список, текст ошибки) — ошибка null при успехе */
    suspend fun getApplications(): Pair<List<Application>, String?> = try {
        val resp = api.getApplications()
        if (resp.code == "OK") {
            (resp.body?.content ?: emptyList()) to null
        } else {
            emptyList<Application>() to (resp.message ?: "Неизвестный ответ API: code=${resp.code}")
        }
    } catch (e: HttpException) {
        emptyList<Application>() to "HTTP ${e.code()}"
    } catch (e: Exception) {
        emptyList<Application>() to "Ошибка сети: ${e.message}"
    }

    suspend fun getVersions(packageName: String): Pair<List<Version>, String?> = try {
        val resp = api.getVersions(packageName)
        if (resp.code == "OK") {
            (resp.body?.content ?: emptyList()) to null
        } else {
            emptyList<Version>() to (resp.message ?: "Неизвестный ответ API: code=${resp.code}")
        }
    } catch (e: HttpException) {
        val body = try {
            e.response()?.errorBody()?.string()?.take(300)
        } catch (_: Exception) { null }
        emptyList<Version>() to ("HTTP ${e.code()}" + (body?.let { " — $it" } ?: ""))
    } catch (e: Exception) {
        emptyList<Version>() to "Ошибка сети: ${e.message}"
    }

    fun resetToken() {
        token.set(null)
    }

    suspend fun getReviews(packageName: String): Pair<List<Review>, String?> = try {
        val resp = api.getReviews(packageName)
        if (resp.code == "OK") {
            (resp.body ?: emptyList()) to null
        } else {
            emptyList<Review>() to (resp.message ?: "Неизвестный ответ API: code=${resp.code}")
        }
    } catch (e: HttpException) {
        val body = try {
            e.response()?.errorBody()?.string()?.take(300)
        } catch (_: Exception) { null }
        emptyList<Review>() to ("HTTP ${e.code()}" + (body?.let { " — $it" } ?: ""))
    } catch (e: Exception) {
        emptyList<Review>() to "Ошибка сети: ${e.message}"
    }

    /** Ответ на отзыв: null — успех, иначе текст ошибки */
    suspend fun answerReview(packageName: String, commentId: Long, text: String): String? = try {
        val resp = api.answerReview(packageName, commentId, AnswerRequest(text.trim()))
        if (resp.code == "OK") null
        else (resp.message ?: "Не удалось отправить ответ")
    } catch (e: HttpException) {
        "HTTP ${e.code()}"
    } catch (e: Exception) {
        "Ошибка сети: ${e.message}"
    }

    /** Отправка черновика на модерацию: null — успех, иначе текст ошибки */
    suspend fun submitForModeration(packageName: String, versionId: Long): String? = try {
        val resp = api.commitVersion(packageName, versionId)
        if (resp.code == "OK") null
        else (resp.message ?: "Не удалось отправить на модерацию")
    } catch (e: HttpException) {
        val body = try {
            e.response()?.errorBody()?.string()?.take(300)
        } catch (_: Exception) { null }
        "HTTP ${e.code()}" + (body?.let { " — $it" } ?: "")
    } catch (e: Exception) {
        "Ошибка сети: ${e.message}"
    }

    /** Тип публикации черновика: null — успех, иначе текст ошибки */
    suspend fun setDraftPublishType(packageName: String, versionId: Long, publishType: String): String? = try {
        val resp = api.editDraft(packageName, versionId, PublishSettingsRequest(publishType))
        if (resp.code == "OK") null else (resp.message ?: "Не удалось задать тип публикации")
    } catch (e: HttpException) {
        val body = try { e.response()?.errorBody()?.string()?.take(300) } catch (_: Exception) { null }
        "HTTP ${e.code()}" + (body?.let { " — $it" } ?: "")
    } catch (e: Exception) {
        "Ошибка сети: ${e.message}"
    }

    /** Изменение настроек публикации (для версий, уже ушедших в модерацию) */
    suspend fun setPublishSettings(packageName: String, versionId: Long, publishType: String): String? = try {
        val resp = api.setPublishSettings(packageName, versionId,
            PublishSettingsRequest(publishType)
        )
        if (resp.code == "OK") null else (resp.message ?: "Не удалось изменить тип публикации")
    } catch (e: HttpException) {
        val body = try { e.response()?.errorBody()?.string()?.take(300) } catch (_: Exception) { null }
        "HTTP ${e.code()}" + (body?.let { " — $it" } ?: "")
    } catch (e: Exception) {
        "Ошибка сети: ${e.message}"
    }

    /** Ручная публикация версии, прошедшей модерацию */
    suspend fun publishVersion(packageName: String, versionId: Long): String? = try {
        val resp = api.publishVersion(packageName, versionId)
        if (resp.code == "OK") null else (resp.message ?: "Не удалось опубликовать версию")
    } catch (e: HttpException) {
        val body = try { e.response()?.errorBody()?.string()?.take(300) } catch (_: Exception) { null }
        "HTTP ${e.code()}" + (body?.let { " — $it" } ?: "")
    } catch (e: Exception) {
        "Ошибка сети: ${e.message}"
    }

    /** Удаление черновика */
    suspend fun deleteDraft(packageName: String, versionId: Long): String? = try {
        val resp = api.deleteDraft(packageName, versionId)
        if (resp.code == "OK") null else (resp.message ?: "Не удалось удалить черновик")
    } catch (e: HttpException) {
        val body = try { e.response()?.errorBody()?.string()?.take(300) } catch (_: Exception) { null }
        "HTTP ${e.code()}" + (body?.let { " — $it" } ?: "")
    } catch (e: Exception) {
        "Ошибка сети: ${e.message}"
    }

    /** Создание черновика версии: id или ошибка */
    suspend fun createDraft(pn: String, versionName: String, versionCode: Long): Pair<Long?, String?> = try {
        val resp = api.createDraft(pn, DraftRequest(versionName, versionCode))
        if (resp.code == "OK") (resp.body?.versionId) to null
        else null to (resp.message ?: "Не удалось создать черновик")
    } catch (e: HttpException) {
        val body = try { e.response()?.errorBody()?.string()?.take(300) } catch (_: Exception) { null }
        null to ("HTTP ${e.code()}" + (body?.let { " — $it" } ?: ""))
    } catch (e: Exception) {
        null to "Ошибка сети: ${e.message}"
    }

    /** Загрузка APK/AAB из Uri: определяется по расширению имени файла */
    suspend fun uploadFile(pn: String, versionId: Long, uri: Uri): String? = try {
        val resolver = context.contentResolver
        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: "build.apk"
        val body = object : RequestBody() {
            override fun contentType(): MediaType? = "application/octet-stream".toMediaTypeOrNull()
            override fun contentLength(): Long = -1L
            override fun writeTo(sink: BufferedSink) {
                resolver.openInputStream(uri)?.use { sink.writeAll(it.source()) }
            }
        }
        val part = MultipartBody.Part.createFormData("file", name, body)
        val resp = if (name.endsWith(".aab", ignoreCase = true))
            api.uploadAab(pn, versionId, part)
        else
            api.uploadApk(pn, versionId, isMainApk = true, servicesType = "Unknown", file = part)
        if (resp.code == "OK") null else (resp.message ?: "Не удалось загрузить файл")
    } catch (e: HttpException) {
        val body = try { e.response()?.errorBody()?.string()?.take(300) } catch (_: Exception) { null }
        "HTTP ${e.code()}" + (body?.let { " — $it" } ?: "")
    } catch (e: Exception) {
        "Ошибка сети: ${e.message}"
    }

    suspend fun getVersionDetail(pn: String, versionId: Long): Pair<VersionDetail?, String?> = try {
        val resp = api.getVersionDetail(pn, versionId)
        if (resp.code == "OK") resp.body to null
        else null to (resp.message ?: "Не удалось получить детали версии")
    } catch (e: HttpException) {
        val body = try { e.response()?.errorBody()?.string()?.take(300) } catch (_: Exception) { null }
        null to ("HTTP ${e.code()}" + (body?.let { " — $it" } ?: ""))
    } catch (e: Exception) {
        null to "Ошибка сети: ${e.message}"
    }

    suspend fun getRating(pn: String): Pair<RatingBody?, String?> = try {
        val resp = api.getRating(pn)
        if (resp.code == "OK") resp.body to null
        else null to (resp.message ?: "Не удалось получить рейтинг")
    } catch (e: HttpException) {
        val body = try { e.response()?.errorBody()?.string()?.take(300) } catch (_: Exception) { null }
        null to ("HTTP ${e.code()}" + (body?.let { " — $it" } ?: ""))
    } catch (e: Exception) {
        null to "Ошибка сети: ${e.message}"
    }
}
