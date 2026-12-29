package ir.negahban.maqaze

import android.app.*
import android.content.*
import android.os.Build
import java.util.*

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            "DONE" -> { acknowledge(context); return }
        }
        val p = context.getSharedPreferences("shop", 0)
        if (!p.getBoolean("enabled", true)) return
        // A newly fired daily alarm starts a fresh acknowledgement cycle.
        p.edit().putBoolean("done", false).apply()
        val service = Intent(context, AlarmSoundService::class.java)
        try {
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service) else context.startService(service)
        } catch (_: Exception) {
            val nm = context.getSystemService(NotificationManager::class.java)
            val done = PendingIntent.getBroadcast(context, 2, Intent(context, AlarmReceiver::class.java).setAction("DONE"), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("shop_alarm", "هشدار کرکره", NotificationManager.IMPORTANCE_HIGH))
            val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(context, "shop_alarm") else Notification.Builder(context)
            nm.notify(15, builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("زمان بستن کرکره مغازه")
                .setContentText("لطفاً کرکره را ببندید و سپس تأیید کنید.")
                .setOngoing(true).addAction(android.R.drawable.ic_menu_save, "کرکره بسته شد", done).build())
        }
        ShopWidget.updateAll(context)
        scheduleNext(context, 5 * 60 * 1000L)
    }

    companion object {
        fun schedule(c: Context, resetDone: Boolean = true) {
            val p = c.getSharedPreferences("shop", 0)
            if (resetDone) p.edit().putBoolean("done", false).apply()
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 18); set(Calendar.MINUTE, 15)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
            }
            val pi = PendingIntent.getBroadcast(c, 1, Intent(c, AlarmReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val am = c.getSystemService(AlarmManager::class.java)
            if (Build.VERSION.SDK_INT >= 23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi) else am.setExact(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        }

        fun scheduleNext(c: Context, delay: Long) {
            val pi = PendingIntent.getBroadcast(c, 1, Intent(c, AlarmReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val am = c.getSystemService(AlarmManager::class.java)
            if (Build.VERSION.SDK_INT >= 23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + delay, pi) else am.setExact(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + delay, pi)
        }

        fun cancel(c: Context) {
            c.getSystemService(AlarmManager::class.java).cancel(PendingIntent.getBroadcast(c, 1, Intent(c, AlarmReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            c.stopService(Intent(c, AlarmSoundService::class.java))
            c.getSystemService(NotificationManager::class.java).cancel(15)
            c.getSystemService(NotificationManager::class.java).cancel(16)
        }

        fun acknowledge(c: Context) {
            c.getSharedPreferences("shop", 0).edit().putBoolean("done", true).apply()
            c.stopService(Intent(c, AlarmSoundService::class.java))
            c.getSystemService(NotificationManager::class.java).cancel(15)
            c.getSystemService(NotificationManager::class.java).cancel(16)
            schedule(c, resetDone = false)
            ShopWidget.updateAll(c)
        }
    }
}
