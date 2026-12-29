package ir.negahban.maqaze

import android.app.*
import android.content.*
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import java.util.*

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            "DONE" -> { acknowledge(context); return }
            "LATER" -> {
                context.getSystemService(NotificationManager::class.java).cancel(15)
                scheduleNext(context, 5 * 60 * 1000L)
                return
            }
        }
        val p = context.getSharedPreferences("shop", 0)
        if (!p.getBoolean("enabled", true) || p.getBoolean("done", false)) return
        val nm = context.getSystemService(NotificationManager::class.java)
        val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel("shop_alarm", "هشدار صوتی کرکره", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "یادآوری زمان بستن کرکره مغازه"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 700, 350, 700, 350, 1000)
                setSound(sound, AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build())
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }
        val doneIntent = PendingIntent.getBroadcast(context, 2, Intent(context, AlarmReceiver::class.java).setAction("DONE"), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val laterIntent = PendingIntent.getBroadcast(context, 3, Intent(context, AlarmReceiver::class.java).setAction("LATER"), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(context, "shop_alarm") else Notification.Builder(context)
        val notification = builder
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("زمان بستن کرکره مغازه")
            .setContentText("لطفاً کرکره را ببندید و سپس تأیید کنید.")
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setAutoCancel(false)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_menu_save, "کرکره بسته شد", doneIntent)
            .addAction(android.R.drawable.ic_menu_recent_history, "۵ دقیقه دیگر", laterIntent)
            .apply {
                if (Build.VERSION.SDK_INT < 26) {
                    setSound(sound)
                    setVibrate(longArrayOf(0, 700, 350, 700, 350, 1000))
                    priority = Notification.PRIORITY_MAX
                }
            }
            .build()
        nm.cancel(15)
        nm.notify(15, notification)
        scheduleNext(context, 5 * 60 * 1000L)
    }

    companion object {
        fun schedule(c: Context) {
            val p = c.getSharedPreferences("shop", 0)
            p.edit().putBoolean("done", false).apply()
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
            c.getSystemService(NotificationManager::class.java).cancel(15)
        }

        fun acknowledge(c: Context) {
            c.getSharedPreferences("shop", 0).edit().putBoolean("done", true).apply()
            c.getSystemService(NotificationManager::class.java).cancel(15)
            schedule(c)
        }
    }
}
