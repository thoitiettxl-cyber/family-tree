package com.familytree.app.notify

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.familytree.app.MainActivity
import com.familytree.app.R
import com.familytree.app.data.AppDatabase
import com.familytree.app.data.toDomain
import com.familytree.app.domain.EventCalculator
import com.familytree.app.domain.EventType
import com.familytree.app.domain.FamilyEvent
import com.familytree.app.domain.FamilyGraph
import java.time.LocalDate

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val db = AppDatabase.getInstance(applicationContext)
            val graph = FamilyGraph.from(
                people = db.personDao().getAll().map { it.toDomain() },
                parentLinks = db.parentLinkDao().getAll().map { it.toDomain() },
                unions = db.unionDao().getAll().map { it.toDomain() },
            )
            val events = EventCalculator.events(graph, LocalDate.now())
                .filter { it.daysUntil == 0L }
            if (events.isEmpty()) return Result.success()

            if (applicationContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return Result.success()
            }

            val notificationManager =
                applicationContext.getSystemService(NotificationManager::class.java)
                    ?: return Result.success()

            val channel = NotificationChannel(
                CHANNEL_ID,
                applicationContext.getString(R.string.notify_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = applicationContext.getString(R.string.notify_channel_description)
            }
            notificationManager.createNotificationChannel(channel)

            for (event in events) {
                notificationManager.notify(
                    notificationId(event),
                    buildNotification(graph, event),
                )
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun buildNotification(graph: FamilyGraph, event: FamilyEvent): Notification {
        val person = graph.person(event.personId)
        val name = person
            ?.takeIf { !it.isPlaceholder }
            ?.rawFullName()
            ?.takeIf { it.isNotBlank() }
            ?: applicationContext.getString(R.string.notify_unknown_person)

        val titleRes = when (event.type) {
            EventType.BIRTHDAY -> R.string.notify_birthday_title
            EventType.MEMORIAL -> R.string.notify_memorial_title
        }
        val bodyRes = when (event.type) {
            EventType.BIRTHDAY -> R.string.notify_birthday_body
            EventType.MEMORIAL -> R.string.notify_memorial_body
        }
        val title = applicationContext.getString(titleRes)
        val body = applicationContext.getString(bodyRes, name)

        val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            notificationId(event),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return Notification.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER)
            .build()
    }

    private fun notificationId(event: FamilyEvent): Int =
        (event.personId + ":" + event.type.name).hashCode() and 0x7FFFFFFF

    companion object {
        const val CHANNEL_ID = "family_reminders"
    }
}
