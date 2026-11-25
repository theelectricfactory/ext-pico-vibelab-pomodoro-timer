package com.pico.theelectricfactory.vibelab.content

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import com.pico.theelectricfactory.vibelab.R

/**
 * The system notification that says a countdown has ended, so it is seen even when the panels are
 * hidden or the user is looking elsewhere. Tapping it brings the app forward.
 *
 * Its texts follow the language picked in the app, not the device's. Android 13 and later only show
 * it once the user has allowed notifications; [requestNotificationPermission] asks for that, and
 * without it the notification is skipped — the alarm sound still plays.
 */
internal fun notifyTimerFinished(context: Context, language: AppLanguage) {
    if (!canNotify(context)) return
    val localized =
        context.createConfigurationContext(
            Configuration(context.resources.configuration).apply { setLocale(language.locale) }
        )
    val manager = context.getSystemService(NotificationManager::class.java) ?: return
    manager.createNotificationChannel(
        NotificationChannel(
            CHANNEL_ID,
            localized.getString(R.string.notification_channel),
            NotificationManager.IMPORTANCE_HIGH,
        )
    )
    val openApp =
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { intent ->
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        }
    val notification =
        Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(localized.getString(R.string.notification_title))
            .setContentText(localized.getString(R.string.notification_text))
            .setCategory(Notification.CATEGORY_ALARM)
            .setAutoCancel(true)
            .apply { openApp?.let { setContentIntent(it) } }
            .build()
    manager.notify(NOTIFICATION_ID, notification)
}

/** Asks for permission to post notifications, once, on Android 13 and later where it is needed. */
internal fun requestNotificationPermission(activity: Activity) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !canNotify(activity)) {
        activity.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), PERMISSION_REQUEST)
    }
}

private fun canNotify(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

private const val CHANNEL_ID = "timer_finished"
private const val NOTIFICATION_ID = 1
private const val PERMISSION_REQUEST = 1
