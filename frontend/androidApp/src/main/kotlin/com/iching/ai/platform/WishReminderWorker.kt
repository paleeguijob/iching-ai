package com.iching.ai.platform

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.iching.ai.MainActivity
import com.iching.ai.R
import com.iching.ai.ui.strings.ThWishStrings
import java.util.concurrent.TimeUnit
import kotlin.time.Clock

/** The local channel for wish reminders, apart from the daily push so either can be muted alone. */
const val WISH_CHANNEL_ID = "wish"

/**
 * Posts one wish's reminder when its month comes round. Scheduled as unique work "wish-{readingId}", so setting
 * it again replaces it and cancelling it is one call. WorkManager keeps it across reboots.
 */
class WishReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    @SuppressLint("MissingPermission") // checked just before
    override suspend fun doWork(): Result {
        val manager = NotificationManagerCompat.from(applicationContext)
        if (!manager.areNotificationsEnabled()) return Result.success()
        createChannel(applicationContext)
        val readingId = inputData.getString(KEY_READING) ?: return Result.success()
        val journalId = inputData.getLong(KEY_JOURNAL, 0)
        val open = Intent(applicationContext, MainActivity::class.java)
            .putExtra("type", "wish")
            .putExtra("journalId", journalId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val tap = PendingIntent.getActivity(
            applicationContext,
            readingId.hashCode(),
            open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(applicationContext, WISH_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(inputData.getString(KEY_TITLE))
            .setContentText(inputData.getString(KEY_BODY))
            .setStyle(NotificationCompat.BigTextStyle().bigText(inputData.getString(KEY_BODY)))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        manager.notify(workName(readingId), 0, notification)
        return Result.success()
    }

    companion object {
        private const val KEY_READING = "readingId"
        private const val KEY_JOURNAL = "journalId"
        private const val KEY_TITLE = "title"
        private const val KEY_BODY = "body"

        fun workName(readingId: String) = "wish-$readingId"

        fun createChannel(context: Context) {
            val channel = NotificationChannel(WISH_CHANNEL_ID, ThWishStrings.remindersSetting, NotificationManager.IMPORTANCE_DEFAULT)
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        fun schedule(context: Context, readingId: String, journalId: Long, atMillis: Long, title: String, body: String) {
            val delay = (atMillis - Clock.System.now().toEpochMilliseconds()).coerceAtLeast(0)
            val request = OneTimeWorkRequestBuilder<WishReminderWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(
                    Data.Builder()
                        .putString(KEY_READING, readingId)
                        .putLong(KEY_JOURNAL, journalId)
                        .putString(KEY_TITLE, title)
                        .putString(KEY_BODY, body)
                        .build(),
                )
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(workName(readingId), ExistingWorkPolicy.REPLACE, request)
        }

        /** Drops a reminder still to come, and takes away the one already shown. */
        fun cancel(context: Context, readingId: String) {
            WorkManager.getInstance(context).cancelUniqueWork(workName(readingId))
            NotificationManagerCompat.from(context).cancel(workName(readingId), 0)
        }
    }
}
