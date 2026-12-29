package ir.negahban.maqaze

import android.app.*
import android.content.*
import android.os.Bundle
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("shop", MODE_PRIVATE)
        val layout = LinearLayout(this).apply { orientation = 1; setPadding(32,48,32,32) }
        layout.addView(TextView(this).apply { text = "نگهبان مغازه"; textSize = 26f })
        layout.addView(TextView(this).apply { text = "یادآوری بستن کرکره هر روز ساعت ۱۸:۱۵"; textSize = 18f })
        val enable = Switch(this).apply { text = "یادآوری روزانه فعال باشد"; isChecked = prefs.getBoolean("enabled", true) }
        layout.addView(enable)
        val days = CheckBox(this).apply { text = "روزهای تعطیل هم یادآوری شود"; isChecked = prefs.getBoolean("holidays", true) }
        layout.addView(days)
        val status = TextView(this).apply { text = "هشدار هر ۵ دقیقه تا زمان تأیید تکرار می‌شود." }
        layout.addView(status)
        val save = Button(this).apply { text = "ذخیره تنظیمات" }
        layout.addView(save)
        save.setOnClickListener {
            prefs.edit().putBoolean("enabled", enable.isChecked).putBoolean("holidays", days.isChecked).apply()
            if (enable.isChecked) AlarmReceiver.schedule(this) else AlarmReceiver.cancel(this)
            Toast.makeText(this, "تنظیمات ذخیره شد", Toast.LENGTH_SHORT).show()
        }
        val done = Button(this).apply { text = "کرکره بسته شد" }
        layout.addView(done)
        done.setOnClickListener { AlarmReceiver.acknowledge(this); status.text = "امروز تأیید شد؛ شب بخیر!" }
        setContentView(layout)
        if (prefs.getBoolean("enabled", true)) AlarmReceiver.schedule(this)
    }
}