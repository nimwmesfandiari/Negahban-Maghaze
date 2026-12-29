package ir.negahban.maqaze

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val navy = Color.rgb(9, 25, 48)
    private val teal = Color.rgb(0, 164, 170)
    private val pale = Color.rgb(239, 247, 250)
    private val prefs by lazy { getSharedPreferences("shop", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = navy
        window.navigationBarColor = navy
        if (Build.VERSION.SDK_INT >= 23) window.decorView.systemUiVisibility = 0
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 41)
        }
        render()
    }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(pale)
        }
        val scroll = ScrollView(this)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(28))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(navy, 24)
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ic_launcher)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        header.addView(logo, LinearLayout.LayoutParams(dp(72), dp(72)))
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), 0, 0, 0) }
        titles.addView(label("نگهبان مغازه", 23f, Color.WHITE, true))
        titles.addView(label("یادآور هوشمند بستن کرکره", 13f, Color.rgb(190, 220, 232), false))
        header.addView(titles, LinearLayout.LayoutParams(0, -2, 1f))
        page.addView(header)

        val statusCard = card()
        statusCard.addView(label("برنامه یادآوری روزانه", 17f, navy, true))
        statusCard.addView(label("۱۸:۱۵", 38f, teal, true))
        statusCard.addView(label("هر ۵ دقیقه تکرار می‌شود تا بستن کرکره را تأیید کنید.", 14f, Color.DKGRAY, false))
        page.addView(statusCard, marginTop(16))

        val settings = card()
        settings.addView(label("تنظیمات", 18f, navy, true))
        val enabled = Switch(this).apply {
            text = "یادآوری روزانه فعال باشد"
            textSize = 15f
            isChecked = prefs.getBoolean("enabled", true)
        }
        settings.addView(enabled, marginTop(10))
        val holidays = CheckBox(this).apply {
            text = "روزهای تعطیل هم یادآوری شود"
            textSize = 14f
            isChecked = prefs.getBoolean("holidays", true)
        }
        settings.addView(holidays)
        val save = Button(this).apply {
            text = "ذخیره تنظیمات"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(teal, 16)
        }
        settings.addView(save, marginTop(12))
        save.setOnClickListener {
            prefs.edit().putBoolean("enabled", enabled.isChecked).putBoolean("holidays", holidays.isChecked).apply()
            if (enabled.isChecked) AlarmReceiver.schedule(this) else AlarmReceiver.cancel(this)
            Toast.makeText(this, "تنظیمات ذخیره شد", Toast.LENGTH_SHORT).show()
        }
        page.addView(settings, marginTop(14))

        val actions = card()
        actions.addView(label("عملیات سریع", 18f, navy, true))
        val test = Button(this).apply {
            text = "پخش صدای آزمایشی"
            isAllCaps = false
        }
        test.setOnClickListener { playTestSound() }
        actions.addView(test, marginTop(8))
        val done = Button(this).apply {
            text = "کرکره بسته شد ✓"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(navy, 16)
        }
        done.setOnClickListener {
            AlarmReceiver.acknowledge(this)
            Toast.makeText(this, "تأیید شد؛ یادآوری بعدی فردا ساعت ۱۸:۱۵", Toast.LENGTH_LONG).show()
        }
        actions.addView(done, marginTop(8))
        page.addView(actions, marginTop(14))

        val note = label("این برنامه وضعیت واقعی کرکره را تشخیص نمی‌دهد؛ پس از بستن کرکره، دکمه تأیید را بزنید. برای پخش صدا در زمان مقرر، اعلان‌ها و صدای اعلان برنامه باید در تنظیمات گوشی مجاز باشد.", 12f, Color.GRAY, false)
        note.setPadding(dp(4), dp(16), dp(4), 0)
        page.addView(note)

        scroll.addView(page)
        root.addView(scroll)
        setContentView(root)
    }

    private fun playTestSound() {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(this, uri)?.play()
        } catch (_: Exception) {
            Toast.makeText(this, "صدای پیش‌فرض هشدار در گوشی در دسترس نیست.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(18), dp(18), dp(18))
        background = rounded(Color.WHITE, 22)
        elevation = dp(3).toFloat()
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun marginTop(value: Int) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(value) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
