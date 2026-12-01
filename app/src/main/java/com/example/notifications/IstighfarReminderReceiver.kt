package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

class IstighfarReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        showIstighfarNotification(context)
    }

    companion object {
        const val CHANNEL_ID = "istighfar_daily_channel_v1"
        private const val NOTIFICATION_ID = 1001

        private val devotionalReminders = listOf(
            "أستغفر الله ربي وأتوب إليه" to "حان وقت ورد الاستغفار اليومي • املأ يومك بالسكينة والرزق والبركة.",
            "اللهم صلِّ على محمد وآل محمد" to "جدّد روحك بالصلاة على النبي وآله الأطهار وتسابيح السيدة الزهراء (عليها السلام).",
            "أستغفر الله العظيم الذي لا إله إلا هو الحي القيوم" to "دقائق من الذكر والاستغفار تنير القلب وتفتح أبواب الفرج.",
            "السلام عليك يا أبا عبد الله الحسين" to "لا تنسَ وردك اليومي في السبحة وتجديد العهد والولاء."
        )

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (manager.getNotificationChannel(CHANNEL_ID) != null) return

                val soundUri = Uri.parse(
                    "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.sound_istighfar_reminder}"
                )
                val audioAttrs = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .build()

                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_desc)
                    enableVibration(true)
                    setSound(soundUri, audioAttrs)
                }
                manager.createNotificationChannel(channel)
            }
        }

        fun showIstighfarNotification(context: Context) {
            ensureChannel(context)
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val pair = devotionalReminders.random()
            val soundUri = Uri.parse(
                "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.sound_istighfar_reminder}"
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(pair.first)
                .setContentText(pair.second)
                .setStyle(NotificationCompat.BigTextStyle().bigText(pair.second))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setSound(soundUri)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            manager.notify(NOTIFICATION_ID, notification)
        }
    }
}
