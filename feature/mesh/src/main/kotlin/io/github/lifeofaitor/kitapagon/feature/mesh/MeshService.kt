package io.github.lifeofaitor.kitapagon.feature.mesh

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.lifeofaitor.kitapagon.core.ui.language.inTheLanguageOfTheApp

/**
 * Keeps the mesh alive with the screen off, as Android requires for a radio that keeps working: a foreground
 * service of type "connected device" with a notification that says it is on and turns it off (decision 0020).
 * It only runs while the mesh is on, and the system never restarts it on its own.
 */
class MeshService : Service() {
    private val session: MeshSession get() = (application as MeshSessionProvider).meshSession
    private var radio: RadioSupervisor? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        radio?.stop()
        radio = null
        super.onDestroy()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        if (intent?.action == ACTION_TURN_OFF || session.status.value is MeshStatus.Off) {
            radio?.stop()
            radio = null
            session.turnOff()
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        } else {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification(),
                connectedDeviceType(),
            )
            if (radio == null) radio = RadioSupervisor(this, session).also { it.start() }
        }
        return START_NOT_STICKY
    }

    private fun notification(): Notification {
        val texts = inTheLanguageOfTheApp()
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                texts.getString(R.string.mesh_notification_channel),
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
        val turnOff = Intent(this, MeshService::class.java).setAction(ACTION_TURN_OFF)
        return NotificationCompat
            .Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.mesh_notification)
            .setContentTitle(texts.getString(R.string.mesh_notification_title))
            .setContentText(texts.getString(R.string.mesh_notification_text))
            .setOngoing(true)
            .setContentIntent(openApp())
            .addAction(
                0,
                texts.getString(R.string.mesh_turn_off),
                PendingIntent.getService(this, 0, turnOff, IMMUTABLE),
            ).build()
    }

    // Service types exist from Android 10; before, Android needs none.
    private fun connectedDeviceType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE else 0

    private fun openApp(): PendingIntent? =
        packageManager
            .getLaunchIntentForPackage(packageName)
            ?.let { PendingIntent.getActivity(this, 0, it, IMMUTABLE) }

    companion object {
        private const val CHANNEL_ID = "mesh"
        private const val NOTIFICATION_ID = 1
        private const val ACTION_TURN_OFF = "io.github.lifeofaitor.kitapagon.mesh.TURN_OFF"
        private const val IMMUTABLE = PendingIntent.FLAG_IMMUTABLE

        /** Starts the service once the session is on and the required permissions are granted. */
        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, MeshService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, MeshService::class.java))
        }
    }
}
