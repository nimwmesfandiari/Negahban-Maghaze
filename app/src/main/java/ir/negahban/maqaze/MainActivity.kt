package ir.negahban.maqaze

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.Settings
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {
    private val navy = Color.rgb(9, 25, 48)
    private val teal = Color.rgb(0, 164, 170)
    private val pale = Color.rgb(239, 247, 250)
    private val prefs by lazy { getSharedPreferences("shop", MODE_PRIVATE) }
    private lateinit var soundName: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = navy
        window.navigationBarColor = navy
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 41)
        }
        render()
    }

    private fun render() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(pale) }
        val scroll = ScrollView(this)
        val page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(24), dp(20), dp(28)) }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = rounded(navy, 24); setPadding(dp(18), dp(18), dp(18), dp(18))
        }
        val logo = ImageView(this).apply { setImageResource(R.drawable.launcher_logo); scaleType = ImageView.ScaleType.FIT_CENTER }
        header.addView(logo, LinearLayout.LayoutParams(dp(72), dp(72)))
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), 0, 0, 0) }
        titles.addView(label("نگهبان مغازه", 23f, Color.WHITE, true))
        titles.addView(label("یادآور هوشمند بستن کرکره", 13f, Color.rgb(190, 220, 232), false))
        header.addView(titles, LinearLayout.LayoutParams(0, -2, 1f))
        page.addView(header)

        val status = card()
        status.addView(label("زمان یادآوری روزانه", 17f, navy, true))
        status.addView(label("۱۸:۱۵", 40f, teal, true))
        status.addView(label("هشدار صوتی تا زمان تأیید شما ادامه دارد.", 14f, Color.DKGRAY, false))
        page.addView(status, marginTop(16))

        val settings = card()
        settings.addView(label("تنظیمات یادآوری", 18f, navy, true))
        val enabled = Switch(this).apply { text = "یادآوری روزانه فعال باشد"; textSize = 15f; isChecked = prefs.getBoolean("enabled", true) }
        settings.addView(enabled, marginTop(10))
        val holidays = CheckBox(this).apply { text = "روزهای تعطیل هم یادآوری شود"; textSize = 14f; isChecked = prefs.getBoolean("holidays", true) }
        settings.addView(holidays)
        val exact = Button(this).apply { text = "فعال‌سازی مجوز هشدار دقیق"; isAllCaps = false }
        exact.setOnClickListener {
            if (Build.VERSION.SDK_INT >= 31) {
                val manager = getSystemService(AlarmManager::class.java)
                if (!manager.canScheduleExactAlarms()) {
                    try { startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)) }
                    catch (_: Exception) { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) }
                } else Toast.makeText(this, "مجوز هشدار دقیق فعال است", Toast.LENGTH_SHORT).show()
            } else Toast.makeText(this, "در این نسخه اندروید نیازی به مجوز جداگانه نیست", Toast.LENGTH_SHORT).show()
        }
        settings.addView(exact, marginTop(6))
        val save = Button(this).apply { text = "ذخیره تنظیمات"; isAllCaps = false; setTextColor(Color.WHITE); background = rounded(teal, 16) }
        settings.addView(save, marginTop(10))
        save.setOnClickListener {
            prefs.edit().putBoolean("enabled", enabled.isChecked).putBoolean("holidays", holidays.isChecked).apply()
            if (enabled.isChecked) {
                try { AlarmReceiver.schedule(this) }
                catch (_: SecurityException) {
                    Toast.makeText(this, "ابتدا مجوز هشدار دقیق را فعال کنید.", Toast.LENGTH_LONG).show()
                }
            } else AlarmReceiver.cancel(this)
            ShopWidget.updateAll(this)
            Toast.makeText(this, "تنظیمات ذخیره شد", Toast.LENGTH_SHORT).show()
        }
        page.addView(settings, marginTop(14))

        val audio = card()
        audio.addView(label("صدای هشدار", 18f, navy, true))
        soundName = label(currentSoundName(), 13f, Color.DKGRAY, false)
        audio.addView(soundName, marginTop(6))
        val choose = Button(this).apply { text = "انتخاب موسیقی از گوشی"; isAllCaps = false }
        choose.setOnClickListener {
            val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "audio/*"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            }
            startActivityForResult(picker, 72)
        }
        audio.addView(choose, marginTop(8))
        val defaultSound = Button(this).apply { text = "استفاده از صدای پیش‌فرض"; isAllCaps = false }
        defaultSound.setOnClickListener {
            prefs.edit().remove("alarm_sound_uri").apply()
            soundName.text = "صدای پیش‌فرض هشدار گوشی"
            Toast.makeText(this, "صدای پیش‌فرض انتخاب شد", Toast.LENGTH_SHORT).show()
        }
        audio.addView(defaultSound)
        val test = Button(this).apply { text = "آزمایش صدای انتخاب‌شده"; isAllCaps = false }
        test.setOnClickListener { playTestSound() }
        audio.addView(test)
        page.addView(audio, marginTop(14))

        val actions = card()
        actions.addView(label("تأیید بستن کرکره", 18f, navy, true))
        val done = Button(this).apply { text = "کرکره بسته شد ✓"; isAllCaps = false; setTextColor(Color.WHITE); background = rounded(navy, 16) }
        done.setOnClickListener {
            AlarmReceiver.acknowledge(this)
            Toast.makeText(this, "هشدار قطع شد؛ یادآوری بعدی فردا ساعت ۱۸:۱۵", Toast.LENGTH_LONG).show()
        }
        actions.addView(done, marginTop(8))
        page.addView(actions, marginTop(14))

        val note = label("نکته: این برنامه وضعیت واقعی کرکره را تشخیص نمی‌دهد. برای اجرای مطمئن هشدار، مجوز اعلان و هشدار دقیق و اجازه فعالیت پس‌زمینه را در گوشی فعال کنید.", 12f, Color.GRAY, false)
        note.setPadding(dp(4), dp(16), dp(4), 0)
        page.addView(note)
        scroll.addView(page); root.addView(scroll); setContentView(root)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 72 && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                prefs.edit().putString("alarm_sound_uri", uri.toString()).apply()
                soundName.text = displayName(uri)
                Toast.makeText(this, "موسیقی برای هشدار ذخیره شد", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(this, "دسترسی به فایل موسیقی ذخیره نشد؛ فایل دیگری انتخاب کنید.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun displayName(uri: Uri): String {
        var name = "فایل صوتی انتخاب‌شده"
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) name = it.getString(0) ?: name
        }
        return name
    }

    private fun currentSoundName(): String {
        val uri = prefs.getString("alarm_sound_uri", null) ?: return "صدای پیش‌فرض هشدار گوشی"
        return try { displayName(Uri.parse(uri)) } catch (_: Exception) { "موسیقی انتخاب‌شده" }
    }

    private fun playTestSound() {
        try {
            val uri = prefs.getString("alarm_sound_uri", null)?.let { Uri.parse(it) }
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            RingtoneManager.getRingtone(this, uri)?.play()
        } catch (_: Exception) {
            Toast.makeText(this, "پخش فایل انتخابی ممکن نیست؛ یک فایل صوتی دیگر انتخاب کنید.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(18), dp(18), dp(18))
        background = rounded(Color.WHITE, 22); elevation = dp(3).toFloat()
    }
    private fun label(text: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        this.text = text; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }
    private fun marginTop(value: Int) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(value) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
