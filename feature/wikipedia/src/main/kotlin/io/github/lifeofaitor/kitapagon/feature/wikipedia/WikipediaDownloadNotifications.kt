package io.github.lifeofaitor.kitapagon.feature.wikipedia

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import java.util.UUID

/**
 * The notification of the download of a package while it runs as a foreground service, with its progress and a way
 * to cancel it.
 */
internal class WikipediaDownloadNotifications(
    private val context: Context,
) {
    fun foregroundInfo(
        packageTitle: String,
        workId: UUID,
        percent: Int?,
    ): ForegroundInfo {
        createChannel()
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_wikipedia_download)
                .setContentTitle(context.getString(R.string.wikipedia_download_notification_title, packageTitle))
                .setProgress(FULL_PERCENT, percent ?: 0, percent == null)
                .setOngoing(true)
                .setSilent(true)
                .addAction(
                    0,
                    context.getString(R.string.wikipedia_download_notification_cancel),
                    WorkManager.getInstance(context).createCancelPendingIntent(workId),
                ).build()
        // The type of the service exists from Android 10; before it, the service has no type.
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    private fun createChannel() {
        NotificationManagerCompat.from(context).createNotificationChannel(
            NotificationChannelCompat
                .Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(context.getString(R.string.wikipedia_download_notification_channel))
                .build(),
        )
    }

    private companion object {
        const val CHANNEL_ID = "wikipedia-downloads"
        const val NOTIFICATION_ID = 22
        const val FULL_PERCENT = 100
    }
}
