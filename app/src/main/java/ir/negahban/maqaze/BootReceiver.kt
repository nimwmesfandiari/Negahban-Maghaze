package ir.negahban.maqaze
import android.content.*
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (context.getSharedPreferences("shop",0).getBoolean("enabled",true)) AlarmReceiver.schedule(context)
    }
}