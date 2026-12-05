package com.slowhate.rustoredevconsole.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.TaskStackBuilder
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.slowhate.rustoredevconsole.R
import com.slowhate.rustoredevconsole.data.api.RustoreClient
import com.slowhate.rustoredevconsole.data.storage.SettingsStore
import com.slowhate.rustoredevconsole.ui.common.statusLabel
import kotlinx.coroutines.flow.first

class ModerationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val settings = SettingsStore(applicationContext)
        if (settings.credentials.first() == null) return Result.success()

        val client = RustoreClient(applicationContext)
        val (apps, err) = client.getApplications()
        if (err != null) return Result.success() // сеть моргнула — попробуем в следующий раз

        val old = settings.loadStatusSnapshot()
        val fresh = mutableMapOf<String, String>()
        val changed = mutableListOf<Pair<String, String>>() // appName to статус

        for (app in apps) {
            val pn = app.packageName ?: continue
            val (versions, _) = client.getVersions(pn)
            versions.forEach { v ->
                val status = v.versionStatus ?: return@forEach
                val key = "$pn:${v.versionId}"
                fresh[key] = status
                val prev = old[key]
                if (prev != null && prev != status) {
                    changed += (app.appName ?: pn) to statusLabel(status)
                }
            }
        }

        changed.forEachIndexed { i, (appName, status) ->
            showNotification(i, appName, status)
        }
        if (fresh.isNotEmpty()) settings.saveStatusSnapshot(fresh)
        return Result.success()
    }

    private fun showNotification(id: Int, appName: String, status: String) {
        val channelId = "moderation_status"
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(
                channelId, "Статусы модерации",
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
        val intent = applicationContext.packageManager
            .getLaunchIntentForPackage(applicationContext.packageName)
        val pending: PendingIntent? = intent?.let {
            TaskStackBuilder.create(applicationContext)
                .addNextIntent(it)
                .getPendingIntent(
                    id,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
        }
        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(appName)
            .setContentText("Статус версии: $status")
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        try {
            NotificationManagerCompat.from(applicationContext).notify(id, notification)
        } catch (_: SecurityException) {
            // пользователь запретил уведомления — молча пропускаем
        }
    }
}

