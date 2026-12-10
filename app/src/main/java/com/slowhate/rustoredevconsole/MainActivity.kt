package com.slowhate.rustoredevconsole

import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.slowhate.rustoredevconsole.data.DemoData
import com.slowhate.rustoredevconsole.data.api.RustoreClient
import com.slowhate.rustoredevconsole.data.model.Application
import com.slowhate.rustoredevconsole.data.model.Review
import com.slowhate.rustoredevconsole.data.model.Version
import com.slowhate.rustoredevconsole.data.model.VersionDetail
import com.slowhate.rustoredevconsole.data.storage.SettingsStore
import com.slowhate.rustoredevconsole.ui.appsettings.AppSettingsScreen
import com.slowhate.rustoredevconsole.ui.appsettings.ProfileUi
import com.slowhate.rustoredevconsole.ui.apps.AppsScreen
import com.slowhate.rustoredevconsole.ui.reviews.ReviewsScreen
import com.slowhate.rustoredevconsole.ui.settings.SettingsScreen
import com.slowhate.rustoredevconsole.ui.sync.ProfilesSyncScreen
import com.slowhate.rustoredevconsole.ui.versions.VersionsScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.slowhate.rustoredevconsole.work.ModerationWorker

class MainActivity : ComponentActivity() {
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(
                "moderation_status",
                "Статусы модерации",
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
        setContent {
            val settings = remember { SettingsStore(applicationContext) }
            val client = remember { RustoreClient(applicationContext) }
            val scope = rememberCoroutineScope()

            // Тема: читаем из DataStore, применяем через MaterialTheme
            var theme by remember { mutableStateOf("system") }
            LaunchedEffect(Unit) { theme = settings.theme.first() }
            var notifyModeration by remember { mutableStateOf(false) }

            fun scheduleModerationPoll(enabled: Boolean) {
                val wm = androidx.work.WorkManager.getInstance(applicationContext)
                if (enabled) {
                    wm.enqueueUniquePeriodicWork(
                        "moderation_poll",
                        androidx.work.ExistingPeriodicWorkPolicy.KEEP,
                        androidx.work.PeriodicWorkRequestBuilder<ModerationWorker>(
                            15, java.util.concurrent.TimeUnit.MINUTES
                        ).build()
                    )
                } else {
                    wm.cancelUniqueWork("moderation_poll")
                }
            }

            val notifPermission = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    notifyModeration = true
                    scope.launch { settings.saveNotifyModeration(true) }
                    scheduleModerationPoll(true)
                }
                // если отклонил — переключатель остаётся выключенным
            }

            fun onNotifyToggle(on: Boolean) {
                if (on) {
                    val grantedNow = ContextCompat.checkSelfPermission(
                        applicationContext,
                        android.Manifest.permission.POST_NOTIFICATIONS
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                    if (grantedNow) {
                        notifyModeration = true
                        scope.launch { settings.saveNotifyModeration(true) }
                        scheduleModerationPoll(true)
                    } else {
                        notifPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                } else {
                    notifyModeration = false
                    scope.launch { settings.saveNotifyModeration(false) }
                    scheduleModerationPoll(false)
                }
            }

            LaunchedEffect(Unit) {
                notifyModeration = settings.notifyModeration.first()
                if (notifyModeration) scheduleModerationPoll(true)
            }

            val darkTheme = when (theme) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            MaterialTheme(
                colorScheme = if (darkTheme) darkColorScheme() else lightColorScheme()
            ) {
                var screen by remember { mutableStateOf("loading") }
                var demo by remember { mutableStateOf(false) }
                var checking by remember { mutableStateOf(false) }
                var result by remember { mutableStateOf<String?>(null) }
                var errorReason by remember { mutableStateOf<String?>(null) }

                LaunchedEffect(Unit) {
                    val creds = settings.credentials.first()
                    if (creds == null) {
                        screen = "settings"
                    } else {
                        checking = true
                        val err = client.checkConnection()
                        checking = false
                        if (err == null) screen = "main"
                        else {
                            errorReason = err
                            screen = "error"
                        }
                    }
                }

                Surface(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        when (screen) {
                            "loading" -> Box(
                                Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) { CircularProgressIndicator() }

                            "settings" -> Box(Modifier.fillMaxSize()) {
                                var showProfilesSync by remember { mutableStateOf(false) }

                                BackHandler(enabled = showProfilesSync) { showProfilesSync = false }

                                // После закрытия переноса: если профили появились — проверяем ключ и уходим в приложение
                                fun onSyncClosed() {
                                    scope.launch {
                                        val creds = settings.credentials.first()
                                        if (creds == null) return@launch   // перенос не удался — остаёмся на входе
                                        checking = true
                                        client.resetToken()
                                        val err = client.checkConnection()
                                        checking = false
                                        if (err == null) {
                                            demo = false
                                            screen = "main"
                                        }
                                        // если ключ не проходит — остаёмся на экране входа,
                                        // пользователь увидит проблему при обычном входе
                                    }
                                }

                                SettingsScreen(
                                    onCheck = { name, keyId, pk ->
                                        checking = true
                                        result = null
                                        scope.launch {
                                            settings.save(name, keyId, pk)
                                            client.resetToken()
                                            val err = client.checkConnection()
                                            checking = false
                                            if (err == null) {
                                                demo = false
                                                screen = "main"
                                            } else result = "✗ $err"
                                        }
                                    },
                                    isChecking = checking,
                                    result = result,
                                    onProfilesSync = { showProfilesSync = true }
                                )

                                OutlinedButton(
                                    onClick = { showProfilesSync = true },
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                        .padding(bottom = 72.dp)
                                ) { Text("Перенести с другого устройства") }
                                TextButton(
                                    onClick = {
                                        demo = true
                                        screen = "main"
                                    },
                                    modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp)
                                ) { Text("Демо-режим без ключа") }

                                // Секция переноса наезжает поверх входа — как «sync» в календарях
                                AnimatedVisibility(
                                    visible = showProfilesSync,
                                    enter = slideInHorizontally(initialOffsetX = { it }),
                                    exit = slideOutHorizontally(targetOffsetX = { it })
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .background(MaterialTheme.colorScheme.surface)
                                    ) {
                                        ProfilesSyncScreen(
                                            store = settings,
                                            onBack = {
                                                showProfilesSync = false
                                                onSyncClosed()
                                            }
                                        )
                                    }
                                }
                            }

                            "error" -> Column(
                                Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "Ключ сохранён, но авторизация не проходит.",
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(errorReason ?: "", style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(16.dp))
                                Button(onClick = {
                                    scope.launch {
                                        settings.clear()
                                        screen = "settings"
                                    }
                                }) { Text("Исправить ключ") }
                            }

                            "main" -> {
                                var showSettings by remember { mutableStateOf(false) }
                                var settingsSection by remember { mutableStateOf<String?>(null) }
                                var showProfilesSync by remember { mutableStateOf(false) }
                                var selectedApp by remember { mutableStateOf<Application?>(null) }
                                var showReviews by remember { mutableStateOf(false) }
                                var dataVersion by remember { mutableStateOf(0) }

                                // Хвост для анимации выхода: пока окошко уезжает, содержимое живо
                                var lastApp by remember { mutableStateOf<Application?>(null) }
                                selectedApp?.let { lastApp = it }
                                val shownApp = selectedApp ?: lastApp

                                // «Назад»: сверху вниз по слоям
                                BackHandler(enabled = showProfilesSync) { showProfilesSync = false }
                                BackHandler(enabled = !showProfilesSync && settingsSection != null) {
                                    settingsSection = null
                                }
                                BackHandler(enabled = !showProfilesSync && settingsSection == null && showSettings) {
                                    showSettings = false
                                }
                                BackHandler(enabled = !showSettings && showReviews) { showReviews = false }
                                BackHandler(enabled = !showSettings && !showReviews && selectedApp != null) {
                                    selectedApp = null
                                }

                                var appsLoading by remember { mutableStateOf(true) }
                                var appsError by remember { mutableStateOf<String?>(null) }
                                var appsList by remember {
                                    mutableStateOf<List<Application>>(emptyList())
                                }

                                // Загрузка с кэшем: при ошибке сети показываем сохранённый список
                                LaunchedEffect(dataVersion) {
                                    if (demo) {
                                        appsList = DemoData.apps
                                        appsError = null
                                        appsLoading = false
                                        return@LaunchedEffect
                                    }
                                    val (list, err) = client.getApplications()
                                    if (err == null) {
                                        appsList = list
                                        appsError = null
                                        settings.saveAppsCache(list)
                                    } else {
                                        val cached = settings.loadAppsCache()
                                        if (cached.isNotEmpty()) {
                                            appsList = cached
                                            appsError = "Нет сети — показан сохранённый список. $err"
                                        } else {
                                            appsError = err
                                        }
                                    }
                                    appsLoading = false
                                }

                                // Базовый слой — список приложений, всё остальное наезжает поверх
                                AppsScreen(
                                    loading = appsLoading,
                                    error = appsError,
                                    apps = appsList,
                                    onRetry = {
                                        scope.launch {
                                            if (demo) {
                                                appsList = DemoData.apps
                                                appsError = null
                                                appsLoading = false
                                                return@launch
                                            }
                                            appsLoading = true
                                            appsError = null
                                            val (list, err) = client.getApplications()
                                            if (err == null) {
                                                appsList = list
                                                settings.saveAppsCache(list)
                                            } else {
                                                val cached = settings.loadAppsCache()
                                                if (cached.isNotEmpty()) {
                                                    appsList = cached
                                                    appsError = "Нет сети — показан сохранённый список. $err"
                                                } else {
                                                    appsError = err
                                                }
                                            }
                                            appsLoading = false
                                        }
                                    },
                                    onOpenSettings = { showSettings = true },
                                    onAppClick = { app -> selectedApp = app }
                                )

                                // Настройки наезжают поверх списка
                                AnimatedVisibility(
                                    visible = showSettings,
                                    enter = slideInHorizontally(initialOffsetX = { it }),
                                    exit = slideOutHorizontally(targetOffsetX = { it })
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .background(MaterialTheme.colorScheme.surface)
                                    ) {
                                        val profiles by settings.profiles.collectAsState(initial = emptyList())
                                        val activeId by settings.activeProfileId.collectAsState(initial = null)
                                        var busy by remember { mutableStateOf(false) }
                                        var status by remember { mutableStateOf<String?>(null) }

                                        fun applyAndCheck(action: suspend () -> Unit, okText: String) {
                                            scope.launch {
                                                busy = true
                                                status = null
                                                action()
                                                client.resetToken()
                                                val err = client.checkConnection()
                                                busy = false
                                                status = if (err == null) "✓ $okText" else "✗ $err"
                                                if (err == null) {
                                                    demo = false
                                                    appsLoading = true
                                                    dataVersion++
                                                }
                                            }
                                        }

                                        AppSettingsScreen(
                                            theme = theme,
                                            onThemeChange = { newTheme ->
                                                theme = newTheme
                                                scope.launch { settings.saveTheme(newTheme) }
                                            },
                                            profiles = profiles.map {
                                                ProfileUi(it.id, it.name, it.id == activeId)
                                            },
                                            busy = busy,
                                            status = status,
                                            onAddProfile = { name, keyId, pk ->
                                                applyAndCheck(
                                                    { settings.addProfile(name, keyId, pk) },
                                                    "Профиль добавлен и проверен"
                                                )
                                            },
                                            onUpdateProfile = { id, name, keyId, pk ->
                                                applyAndCheck(
                                                    { settings.updateProfile(id, name, keyId, pk) },
                                                    "Профиль обновлён и проверен"
                                                )
                                            },
                                            onDeleteProfile = { id ->
                                                scope.launch {
                                                    settings.deleteProfile(id)
                                                    client.resetToken()
                                                    val remaining = settings.profiles.first()
                                                    if (remaining.isEmpty()) {
                                                        demo = false
                                                        showSettings = false
                                                        screen = "settings"
                                                    } else {
                                                        demo = false
                                                        appsLoading = true
                                                        status = "Профиль удалён"
                                                        dataVersion++
                                                    }
                                                }
                                            },
                                            onSelectProfile = { id ->
                                                applyAndCheck(
                                                    { settings.setActiveProfile(id) },
                                                    "Подключение работает"
                                                )
                                            },
                                            section = settingsSection,
                                            onSectionChange = { settingsSection = it },
                                            onBack = { showSettings = false },
                                            notifyModeration = notifyModeration,
                                            onNotifyModerationChange = { onNotifyToggle(it) },
                                            onProfilesSync = { showProfilesSync = true }
                                        )
                                    }
                                }

                                // Окошко приложения наезжает поверх списка; версии — его базовый слой
                                AnimatedVisibility(
                                    visible = selectedApp != null,
                                    enter = slideInHorizontally(initialOffsetX = { it }),
                                    exit = slideOutHorizontally(targetOffsetX = { it })
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .background(MaterialTheme.colorScheme.surface)
                                    ) {
                                        shownApp?.let { app ->
                                            var versionsLoading by remember { mutableStateOf(true) }
                                            var versionsError by remember { mutableStateOf<String?>(null) }
                                            var versionsList by remember {
                                                mutableStateOf<List<Version>>(emptyList())
                                            }
                                            var busy by remember { mutableStateOf(false) }
                                            var actionError by remember { mutableStateOf<String?>(null) }

                                            var ratingValue by remember { mutableStateOf<Double?>(null) }
                                            var ratingCount by remember { mutableStateOf<Int?>(null) }

                                            var detail by remember { mutableStateOf<VersionDetail?>(null) }
                                            var detailLoading by remember { mutableStateOf(false) }
                                            var detailError by remember { mutableStateOf<String?>(null) }

                                            var showUploadDialog by remember { mutableStateOf(false) }
                                            var manualUpload by remember { mutableStateOf(false) }
                                            var pendingUri by remember { mutableStateOf<android.net.Uri?>(null) }
                                            var uploadName by remember { mutableStateOf("") }
                                            var uploadCode by remember { mutableStateOf("") }
                                            var uploading by remember { mutableStateOf(false) }
                                            var uploadStatus by remember { mutableStateOf<String?>(null) }

                                            val moderationStatuses = setOf(
                                                "TAKEN_FOR_MODERATION", "MODERATION", "AUTO_CHECK"
                                            )
                                            var refreshIn by remember { mutableStateOf(60) }
                                            val timerActive = versionsList.any { it.versionStatus in moderationStatuses }

                                            suspend fun reloadVersions(pn: String) {
                                                if (demo) return
                                                val (list, err) = client.getVersions(pn)
                                                versionsList = list
                                                versionsError = err
                                            }
                                            suspend fun uploadBuild(pn: String, name: String, code: Long, uri: android.net.Uri) {
                                                uploading = true
                                                uploadStatus = null
                                                val (draftId, draftErr) = client.createDraft(pn, name, code)
                                                if (draftId == null) {
                                                    uploading = false
                                                    uploadStatus = draftErr
                                                } else {
                                                    val err = client.uploadFile(pn, draftId, uri)
                                                    uploading = false
                                                    uploadStatus = err ?: "Сборка $name (code $code) загружена в черновик."
                                                    if (err == null) reloadVersions(pn)
                                                }
                                            }

                                            LaunchedEffect(app.appId) {
                                                if (demo) {
                                                    versionsList = DemoData.versions
                                                    versionsError = null
                                                    versionsLoading = false
                                                    return@LaunchedEffect
                                                }
                                                if (!app.packageName.isNullOrBlank()) {
                                                    reloadVersions(app.packageName)
                                                } else {
                                                    versionsError =
                                                        "У черновика без загруженных версий нет packageName — добавьте первую сборку в веб-консоли."
                                                }
                                                versionsLoading = false
                                            }

                                            LaunchedEffect(app.packageName) {
                                                if (demo) {
                                                    ratingValue = DemoData.ratingValue
                                                    ratingCount = DemoData.ratingCount
                                                    return@LaunchedEffect
                                                }
                                                val pn = app.packageName ?: return@LaunchedEffect
                                                val (rb, _) = client.getRating(pn)
                                                ratingValue = rb?.averageUserRating
                                                ratingCount = rb?.totalRatings
                                            }

                                            LaunchedEffect(app.packageName, timerActive) {
                                                val pn = app.packageName ?: return@LaunchedEffect
                                                while (timerActive) {
                                                    for (i in 60 downTo 1) {
                                                        refreshIn = i
                                                        delay(1000)
                                                    }
                                                    reloadVersions(pn)
                                                }
                                            }

                                            val apkPicker = rememberLauncherForActivityResult(
                                                ActivityResultContracts.OpenDocument()
                                            ) { uri ->
                                                if (uri == null) return@rememberLauncherForActivityResult
                                                if (demo) {
                                                    uploadStatus = "В демо-режиме загрузка недоступна"
                                                    return@rememberLauncherForActivityResult
                                                }
                                                val pn = app.packageName
                                                if (pn == null) {
                                                    uploadStatus = "У приложения нет packageName — загрузка невозможна."
                                                    return@rememberLauncherForActivityResult
                                                }
                                                scope.launch {
                                                    uploading = true
                                                    uploadStatus = null
                                                    val tmp = java.io.File(applicationContext.cacheDir, "upload_tmp.apk")
                                                    val copied = try {
                                                        applicationContext.contentResolver.openInputStream(uri)?.use { input ->
                                                            tmp.outputStream().use { input.copyTo(it) }
                                                        }
                                                        true
                                                    } catch (e: Exception) {
                                                        false
                                                    }
                                                    if (!copied) {
                                                        uploading = false
                                                        uploadStatus = "Не удалось прочитать выбранный файл"
                                                        return@launch
                                                    }
                                                    val info = applicationContext.packageManager
                                                        .getPackageArchiveInfo(tmp.absolutePath, 0)
                                                    tmp.delete()
                                                    when {
                                                        info == null -> {
                                                            uploading = false
                                                            pendingUri = uri
                                                            manualUpload = true
                                                            uploadName = ""
                                                            uploadCode = ""
                                                            showUploadDialog = true
                                                        }
                                                        info.packageName != pn -> {
                                                            uploading = false
                                                            uploadStatus =
                                                                "Это сборка другого приложения: ${info.packageName}. Ожидался $pn"
                                                        }
                                                        else -> {
                                                            uploading = false
                                                            val name = info.versionName ?: ""
                                                            uploadBuild(pn, name, info.longVersionCode, uri)
                                                        }
                                                    }
                                                }
                                            }

                                            VersionsScreen(
                                                appName = app.appName ?: "",
                                                packageName = app.packageName ?: "—",
                                                loading = versionsLoading,
                                                error = versionsError,
                                                versions = versionsList,
                                                onRetry = {
                                                    scope.launch {
                                                        versionsLoading = true
                                                        versionsError = null
                                                        app.packageName?.let { reloadVersions(it) }
                                                        versionsLoading = false
                                                    }
                                                },
                                                onOpenReviews = { showReviews = true },
                                                onSubmitForModeration = { v, ptype ->
                                                    val id = v.versionId ?: return@VersionsScreen
                                                    val pn = app.packageName
                                                    if (pn.isNullOrBlank()) return@VersionsScreen
                                                    scope.launch {
                                                        if (demo) {
                                                            actionError = "В демо-режиме действия недоступны"
                                                            return@launch
                                                        }
                                                        busy = true
                                                        actionError = null
                                                        var err = client.setDraftPublishType(pn, id, ptype)
                                                        if (err != null) {
                                                            err = client.setPublishSettings(pn, id, ptype)
                                                        }
                                                        if (err == null) {
                                                            err = client.submitForModeration(pn, id)
                                                        }
                                                        actionError = err
                                                        if (err == null) reloadVersions(pn)
                                                        busy = false
                                                    }
                                                },
                                                onPublish = { v ->
                                                    val id = v.versionId ?: return@VersionsScreen
                                                    val pn = app.packageName
                                                    if (pn.isNullOrBlank()) return@VersionsScreen
                                                    scope.launch {
                                                        if (demo) {
                                                            actionError = "В демо-режиме действия недоступны"
                                                            return@launch
                                                        }
                                                        busy = true
                                                        actionError = null
                                                        val err = client.publishVersion(pn, id)
                                                        actionError = err
                                                        if (err == null) reloadVersions(pn)
                                                        busy = false
                                                    }
                                                },
                                                onDeleteDraft = { v ->
                                                    val id = v.versionId ?: return@VersionsScreen
                                                    val pn = app.packageName
                                                    if (pn.isNullOrBlank()) return@VersionsScreen
                                                    scope.launch {
                                                        if (demo) {
                                                            actionError = "В демо-режиме действия недоступны"
                                                            return@launch
                                                        }
                                                        busy = true
                                                        actionError = null
                                                        val err = client.deleteDraft(pn, id)
                                                        actionError = err
                                                        if (err == null) reloadVersions(pn)
                                                        busy = false
                                                    }
                                                },
                                                busy = busy,
                                                actionError = actionError,
                                                ratingValue = ratingValue,
                                                ratingCount = ratingCount,
                                                onStartUpload = {
                                                    if (demo) {
                                                        uploadStatus = "В демо-режиме загрузка недоступна"
                                                        return@VersionsScreen
                                                    }
                                                    uploadName = ""
                                                    uploadCode = ""
                                                    uploadStatus = null
                                                    apkPicker.launch(arrayOf("*/*"))
                                                },
                                                uploading = uploading,
                                                uploadStatus = uploadStatus,
                                                onOpenDetail = { id ->
                                                    if (demo) {
                                                        detail = DemoData.detail
                                                        detailLoading = false
                                                        detailError = null
                                                        return@VersionsScreen
                                                    }
                                                    val pn = app.packageName ?: return@VersionsScreen
                                                    scope.launch {
                                                        detailLoading = true
                                                        detailError = null
                                                        detail = null
                                                        val (d, err) = client.getVersionDetail(pn, id)
                                                        detail = d
                                                        detailError = err
                                                        detailLoading = false
                                                    }
                                                },
                                                onCloseDetail = {
                                                    detail = null
                                                    detailError = null
                                                },
                                                detail = detail,
                                                detailLoading = detailLoading,
                                                detailError = detailError,
                                                refreshIn = refreshIn,
                                                timerActive = timerActive,
                                                onBack = { selectedApp = null }
                                            )

                                            if (showUploadDialog) {
                                                AlertDialog(
                                                    onDismissRequest = {
                                                        if (!uploading) {
                                                            showUploadDialog = false
                                                            manualUpload = false
                                                            pendingUri = null
                                                        }
                                                    },
                                                    title = { Text("Данные сборки") },
                                                    text = {
                                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                            Text(
                                                                "Имя и код версии не удалось прочитать из файла " +
                                                                        "(так бывает у AAB-сборок). Введите их вручную — " +
                                                                        "они должны совпадать с данными сборки.",
                                                                style = MaterialTheme.typography.bodySmall
                                                            )
                                                            OutlinedTextField(
                                                                value = uploadName,
                                                                onValueChange = { uploadName = it },
                                                                label = { Text("versionName (напр. 2.261205)") },
                                                                singleLine = true,
                                                                modifier = Modifier.fillMaxWidth()
                                                            )
                                                            OutlinedTextField(
                                                                value = uploadCode,
                                                                onValueChange = { uploadCode = it },
                                                                label = { Text("versionCode (напр. 261205)") },
                                                                singleLine = true,
                                                                keyboardOptions = KeyboardOptions(
                                                                    keyboardType = KeyboardType.Number
                                                                ),
                                                                modifier = Modifier.fillMaxWidth()
                                                            )
                                                        }
                                                    },
                                                    confirmButton = {
                                                        TextButton(
                                                            onClick = {
                                                                showUploadDialog = false
                                                                manualUpload = false
                                                                val u = pendingUri
                                                                pendingUri = null
                                                                val pn = app.packageName
                                                                if (u != null && pn != null) {
                                                                    scope.launch {
                                                                        uploadBuild(pn, uploadName, uploadCode.toLong(), u)
                                                                    }
                                                                }
                                                            },
                                                            enabled = !uploading &&
                                                                    uploadName.isNotBlank() &&
                                                                    uploadCode.toLongOrNull() != null
                                                        ) { Text("Загрузить") }
                                                    },
                                                    dismissButton = {
                                                        TextButton(onClick = {
                                                            showUploadDialog = false
                                                            pendingUri = null
                                                        }) { Text("Отмена") }
                                                    }
                                                )
                                            }

                                            // Отзывы наезжают поверх версий — тем же слайдом
                                            AnimatedVisibility(
                                                visible = showReviews,
                                                enter = slideInHorizontally(initialOffsetX = { it }),
                                                exit = slideOutHorizontally(targetOffsetX = { it })
                                            ) {
                                                Box(
                                                    Modifier
                                                        .fillMaxSize()
                                                        .background(MaterialTheme.colorScheme.surface)
                                                ) {
                                                    var reviewsLoading by remember { mutableStateOf(true) }
                                                    var reviewsError by remember { mutableStateOf<String?>(null) }
                                                    var reviewsList by remember {
                                                        mutableStateOf<List<Review>>(emptyList())
                                                    }
                                                    var answering by remember { mutableStateOf(false) }
                                                    var answerError by remember { mutableStateOf<String?>(null) }

                                                    suspend fun loadReviews() {
                                                        val pn = app.packageName ?: return
                                                        val (list, err) = client.getReviews(pn)
                                                        reviewsList = list
                                                        reviewsError = err
                                                    }

                                                    LaunchedEffect(app.packageName) {
                                                        if (demo) {
                                                            reviewsList = DemoData.reviews
                                                            reviewsLoading = false
                                                            return@LaunchedEffect
                                                        }
                                                        if (app.packageName.isNullOrBlank()) {
                                                            reviewsError = "У этого приложения нет packageName — отзывы доступны только для опубликованных версий."
                                                        } else {
                                                            loadReviews()
                                                        }
                                                        reviewsLoading = false
                                                    }

                                                    ReviewsScreen(
                                                        appName = app.appName ?: "",
                                                        loading = reviewsLoading,
                                                        error = reviewsError,
                                                        reviews = reviewsList,
                                                        onRetry = {
                                                            scope.launch {
                                                                reviewsLoading = true
                                                                reviewsError = null
                                                                loadReviews()
                                                                reviewsLoading = false
                                                            }
                                                        },
                                                        onBack = { showReviews = false },
                                                        onAnswer = { commentId, text ->
                                                            scope.launch {
                                                                if (demo) {
                                                                    answerError = "В демо-режиме ответы недоступны"
                                                                    return@launch
                                                                }
                                                                answering = true
                                                                answerError = null
                                                                val pn = app.packageName
                                                                if (pn.isNullOrBlank()) {
                                                                    answering = false
                                                                    answerError = "packageName недоступен — ответить нельзя."
                                                                } else {
                                                                    val err = client.answerReview(pn, commentId, text)
                                                                    answering = false
                                                                    if (err == null) {
                                                                        reviewsLoading = true
                                                                        loadReviews()
                                                                        reviewsLoading = false
                                                                    } else {
                                                                        answerError = err
                                                                    }
                                                                }
                                                            }
                                                        },
                                                        answering = answering,
                                                        answerError = answerError
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Перенос профилей наезжает поверх настроек
                                AnimatedVisibility(
                                    visible = showProfilesSync,
                                    enter = slideInHorizontally(initialOffsetX = { it }),
                                    exit = slideOutHorizontally(targetOffsetX = { it })
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .background(MaterialTheme.colorScheme.surface)
                                    ) {
                                        ProfilesSyncScreen(
                                            store = settings,
                                            onBack = {
                                                showProfilesSync = false
                                                appsLoading = true
                                                dataVersion++
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}