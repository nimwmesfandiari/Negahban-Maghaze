package ir.negahban.maqaze

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class ShopWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> updateOne(c, m, id) }
    }

    companion object {
        fun updateAll(c: Context) {
            val manager = AppWidgetManager.getInstance(c)
            val ids = manager.getAppWidgetIds(ComponentName(c, ShopWidget::class.java))
            ids.forEach { updateOne(c, manager, it) }
        }

        private fun updateOne(c: Context, manager: AppWidgetManager, id: Int) {
            val views = RemoteViews(c.packageName, R.layout.widget)
            val p = c.getSharedPreferences("shop", 0)
            val done = p.getBoolean("done", false)
            views.setTextViewText(R.id.widget_status, if (done) "امروز تأیید شده است ✓" else "یادآوری روزانه • ساعت ۱۸:۱۵")
            views.setTextViewText(R.id.done, if (done) "تأیید شد" else "کرکره بسته شد ✓")
            views.setOnClickPendingIntent(R.id.done, PendingIntent.getBroadcast(
                c, 5, Intent(c, AlarmReceiver::class.java).setAction("DONE"),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            ))
            manager.updateAppWidget(id, views)
        }
    }
}
