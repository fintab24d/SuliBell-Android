package com.sulibell.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sulibell.app.MainActivity
import com.sulibell.app.R
import com.sulibell.app.data.AlertMode

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_SOUND = "sulibell_prebell_sound"
        const val CHANNEL_VIBRATE = "sulibell_prebell_vibrate"
        const val CHANNEL_SILENT = "sulibell_prebell_silent"
        private const val NOTIF_ID_PREBELL = 4101
        private const val NOTIF_ID_TEST = 4102
    }

    fun ensureChannels() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val soundChannel = NotificationChannel(
            CHANNEL_SOUND,
            context.getString(R.string.channel_prebell_sound),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 180, 100, 180)
            setSound(soundUri, audioAttrs)
        }

        val vibrateChannel = NotificationChannel(
            CHANNEL_VIBRATE,
            context.getString(R.string.channel_prebell_vibrate),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 220, 120, 220)
            setSound(null, null)
        }

        val silentChannel = NotificationChannel(
            CHANNEL_SILENT,
            context.getString(R.string.channel_prebell_silent),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            enableVibration(false)
            setSound(null, null)
        }

        manager.createNotificationChannel(soundChannel)
        manager.createNotificationChannel(vibrateChannel)
        manager.createNotificationChannel(silentChannel)
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showPreBellNotification(
        title: String,
        body: String,
        alertMode: AlertMode,
        isTest: Boolean = false
    ) {
        if (!hasNotificationPermission()) return
        ensureChannels()

        val channelId = when (alertMode) {
            AlertMode.SOUND_AND_VIBRATION -> CHANNEL_SOUND
            AlertMode.VIBRATION_ONLY -> CHANNEL_VIBRATE
            AlertMode.SILENT -> CHANNEL_SILENT
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPending = PendingIntent.getActivity(
            context,
            100,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_bell)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(tapPending)
            .setAutoCancel(true)
            .setPriority(
                if (alertMode == AlertMode.SILENT) NotificationCompat.PRIORITY_DEFAULT
                else NotificationCompat.PRIORITY_HIGH
            )

        if (alertMode == AlertMode.SILENT) {
            builder.setSilent(true)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(
                if (isTest) NOTIF_ID_TEST else NOTIF_ID_PREBELL,
                builder.build()
            )
        }
    }
}
