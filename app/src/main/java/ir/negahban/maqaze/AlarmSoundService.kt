package ir.negahban.maqaze

import android.app.*
import android.content.*
import android.media.*
import android.net.Uri
import android.os.Build
import android.os.IBinder

class AlarmSoundService : Service() {
    private var player: MediaPlayer? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        startForeground(16, buildNotification())
        if (player?.isPlaying != true) startLoopingSound()
        return START_STICKY
    }

    private fun startLoopingSound() {
        try {
            val prefs = getSharedPreferences("shop", 0)
            val chosen = prefs.getString("alarm_sound_uri", null)?.let { Uri.parse(it) }
            val fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val uri = chosen ?: fallback
            player = MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build())
                setDataSource(this@AlarmSoundService, uri)
                isLooping = true
                setOnErrorListener { mp, _, _ -> mp.reset(); true }
                prepare()
                start()
            }
        } catch (_: Exception) {
            try {
                val tone = RingtoneManager.getRingtone(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
                tone?.play()
            } catch (_: Exception) { }
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel("alarm_service", "هشدار فعال کرکره", NotificationManager.IMPORTANCE_LOW).apply {
                setSound(null, null)
                setShowBadge(false)
                description = "اعلان پایدار هنگام پخش هشدار"
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val done = PendingIntent.getBroadcast(
            this, 2, Intent(this, AlarmReceiver::class.java).setAction("DONE"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= 26)
            Notification.Builder(this, "alarm_service") else Notification.Builder(this)
        return builder
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("هشدار بستن کرکره فعال است")
            .setContentText("برای قطع صدا، پس از بستن کرکره دکمه زیر را بزنید.")
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_menu_save, "کرکره بسته شد", done)
            .build()
    }

    override fun onDestroy() {
        try { player?.stop() } catch (_: Exception) { }
        player?.release()
        player = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
