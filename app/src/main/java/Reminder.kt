package com.bybakiw.ustek

import android.app.*
import android.content.*
import android.os.Build
import java.time.ZonedDateTime

class Reminder : BroadcastReceiver() {
    companion object {
        const val OPEN = "com.bybakiw.ustek.TODAY"
        private const val FIRE = "com.bybakiw.ustek.REMIND"
        private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

        fun exact(c: Context) =
            Build.VERSION.SDK_INT < 31 ||
                c.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

        fun configure(c: Context, on: Boolean) {
            c.getSharedPreferences("alarm", 0).edit().putBoolean("on", on).apply()
            schedule(c)
        }

        fun schedule(c: Context) {
            val alarm = c.getSystemService(AlarmManager::class.java)
            val intent =
                PendingIntent.getBroadcast(
                    c,
                    1,
                    Intent(c, Reminder::class.java).setAction(FIRE),
                    FLAGS,
                )
            if (!c.getSharedPreferences("alarm", 0).getBoolean("on", false)) {
                alarm.cancel(intent)
                return
            }
            val now = ZonedDateTime.now()
            val today = now.withHour(22).withMinute(0).withSecond(0).withNano(0)
            val time = (if (today > now) today else today.plusDays(1)).toInstant().toEpochMilli()
            if (exact(c))
                try {
                    alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, intent)
                    return
                } catch (_: SecurityException) {
                    /* İzin zamanlama sırasında kaldırıldı. */
                }
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, intent)
        }
    }

    override fun onReceive(c: Context, intent: Intent) {
        schedule(c)
        if (intent.action != FIRE || !c.getSharedPreferences("alarm", 0).getBoolean("on", false))
            return
        val manager = c.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                "daily",
                "Günlük hatırlatma",
                NotificationManager.IMPORTANCE_DEFAULT,
            )
        )
        if (!manager.areNotificationsEnabled()) return
        val open =
            PendingIntent.getActivity(
                c,
                0,
                Intent(c, MainActivity::class.java)
                    .setAction(OPEN)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
                FLAGS,
            )
        val message =
            Notification.Builder(c, "daily")
                .setSmallIcon(R.drawable.clock)
                .setContentTitle("Üstek Mesai")
                .setContentText("Bugünkü mesai saatlerini girdin mi?")
                .setAutoCancel(true)
                .setContentIntent(open)
                .build()
        try {
            manager.notify(1, message)
        } catch (_: SecurityException) {
            return
        }
    }
}
