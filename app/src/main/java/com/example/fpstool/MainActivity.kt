package com.example.fpstool

import android.animation.ValueAnimator
import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import rikka.shizuku.Shizuku
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread
import kotlin.math.roundToInt
import kotlin.math.sin

class MainActivity : Activity() {
    private val games = linkedMapOf(
        "PUBG Mobile (Global)" to "com.tencent.ig",
        "PUBG Mobile KR" to "com.pubg.krmobile",
        "PUBG Mobile VN" to "com.vng.pubgmobile",
        "PUBG Mobile TW" to "com.rekoo.pubgm",
        "BGMI" to "com.pubg.imobile",
        "CoD Mobile (Global)" to "com.activision.callofduty.shooter",
        "CoD Mobile (Garena)" to "com.garena.game.codm",
        "Free Fire" to "com.dts.freefireth",
        "Free Fire MAX" to "com.dts.freefiremax",
        "Standoff 2" to "com.axlebolt.standoff2",
        "Wild Rift" to "com.riotgames.league.wildrift",
        "Mobile Legends" to "com.mobile.legends"
    )
    private val backupKeys = listOf("peak_refresh_rate", "min_refresh_rate", "screen_brightness_mode")

    private lateinit var log: TextView
    private lateinit var shizukuCard: LinearLayout
    private lateinit var shizukuTitle: TextView
    private lateinit var shizukuValue: TextView
    private lateinit var telemetryText: TextView

    private val bg = Color.rgb(5, 8, 18)
    private val panel = Color.rgb(13, 21, 39)
    private val cyan = Color.rgb(0, 225, 255)
    private val blue = Color.rgb(38, 105, 255)
    private val purple = Color.rgb(167, 72, 255)
    private val green = Color.rgb(46, 232, 160)
    private val amber = Color.rgb(255, 196, 61)
    private val red = Color.rgb(255, 86, 102)
    private val white = Color.rgb(232, 244, 255)
    private val muted = Color.rgb(117, 163, 198)

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        runOnUiThread { updateShizukuStatus() }
    }
    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        runOnUiThread { updateShizukuStatus() }
    }
    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { _, result ->
        runOnUiThread {
            updateShizukuStatus()
            if (result == PackageManager.PERMISSION_GRANTED) {
                appendLog("Shizuku izni onaylandı. Sistem hazır.")
            } else {
                appendLog("Shizuku izni reddedildi.")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionResultListener)
        buildUi()
        updateShizukuStatus()
        updateTelemetry()
    }

    override fun onResume() {
        super.onResume()
        updateShizukuStatus()
        updateTelemetry()
    }

    override fun onDestroy() {
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(permissionResultListener)
        super.onDestroy()
    }

    private fun buildUi() {
        val installed = games.filterValues { packageManager.getLaunchIntentForPackage(it) != null }
        val backup = getPreferences(MODE_PRIVATE)
        val profiles = getSharedPreferences("profiles", MODE_PRIVATE)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(28))
        }

        // Hero banner
        val hero = FrameLayout(this).apply {
            background = gradient(intArrayOf(Color.rgb(9, 26, 55), Color.rgb(20, 10, 47)), 26)
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }
        hero.addView(LightningView(), FrameLayout.LayoutParams(-1, -1))
        val heroText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        heroText.addView(TextView(this).apply {
            text = "ADL-PeN"
            textSize = 30f
            letterSpacing = 0.12f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        })
        heroText.addView(TextView(this).apply {
            text = "ULTRA  •  GAMING CONTROL CENTER"
            textSize = 10f
            letterSpacing = 0.16f
            setTextColor(cyan)
            setPadding(0, dp(4), 0, dp(10))
        })
        heroText.addView(TextView(this).apply {
            text = "OYUN MODU AKTİFLEŞTİRİCİ  •  v2.0"
            textSize = 11.5f
            setTextColor(white)
        })
        hero.addView(heroText, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_VERTICAL))
        content.addView(hero, LinearLayout.LayoutParams(-1, dp(150)))

        // Stat cards
        val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        stats.addView(stat("⚡", "OYUNLAR", "${installed.size} KURULU", cyan), weight())
        stats.addView(gap(10))

        shizukuTitle = TextView(this).apply {
            text = "◉  SHIZUKU"
            textSize = 9f
            letterSpacing = 0.1f
            setTextColor(purple)
        }
        shizukuValue = TextView(this).apply {
            text = "KONTROL..."
            textSize = 16f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(5), 0, 0)
        }
        shizukuCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(13), dp(10), dp(10), dp(10))
            background = shape(Color.rgb(12, 23, 43), 17, purple, 1)
            addView(shizukuTitle)
            addView(shizukuValue)
            setOnClickListener {
                if (ready()) appendLog("Shizuku bağlantısı aktif ve izinli.")
                updateShizukuStatus()
            }
        }
        stats.addView(shizukuCard, weight())
        content.addView(stats, LinearLayout.LayoutParams(-1, dp(88)).apply { topMargin = dp(14) })

        // Live device telemetry bar (no Shizuku required)
        telemetryText = TextView(this).apply {
            text = "Cihaz verisi alınıyor..."
            textSize = 11f
            letterSpacing = 0.04f
            gravity = Gravity.CENTER
            setTextColor(white)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = shape(Color.rgb(10, 19, 36), 14, Color.rgb(25, 65, 95), 1)
            setOnClickListener {
                updateTelemetry()
                appendLog("Cihaz verileri yenilendi.")
            }
        }
        content.addView(telemetryText, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })

        // Section 01: Game Hub
        section(content, "OYUN MERKEZİ", "01 / GAME HUB")
        val game = spinner(installed.keys.toList().ifEmpty { listOf("Desteklenen oyun bulunamadı") })
        card(content, game)

        // Section 02: Tuning
        section(content, "PERFORMANS MOTORU", "02 / TUNING")
        val preset = spinner(listOf("Özel profil", "Pil tasarrufu", "Dengeli", "Akıcılık"))
        val scale = spinner(listOf("1.0", "0.9", "0.8", "0.7", "0.6"))
        val fps = spinner(listOf("60 FPS", "90 FPS", "120 FPS"))
        card(content, labeled("HAZIR PROFİL", preset))
        card(content, labeled("ÇÖZÜNÜRLÜK ÖLÇEĞİ", scale))
        card(content, labeled("HEDEF FPS", fps))

        // Section 03: Smart Tools
        section(content, "AKILLI OYUN ARAÇLARI", "03 / GAME TOOLS")
        val overlay = check("Canlı FPS • Pil % • Sıcaklık • Boş RAM").apply {
            isChecked = profiles.getBoolean("tool.overlay", true)
            setOnCheckedChangeListener { _, checked -> profiles.edit().putBoolean("tool.overlay", checked).apply() }
        }
        val dnd = check("Oyunda Rahatsız Etmeyin").apply {
            isChecked = profiles.getBoolean("tool.dnd", false)
            setOnCheckedChangeListener { _, checked -> profiles.edit().putBoolean("tool.dnd", checked).apply() }
        }
        val bright = check("Otomatik parlaklığı kapat").apply {
            isChecked = profiles.getBoolean("tool.bright", false)
            setOnCheckedChangeListener { _, checked -> profiles.edit().putBoolean("tool.bright", checked).apply() }
        }
        card(content, overlay)
        card(content, dnd)
        card(content, bright)

        // Guard initial Spinner selection callback so saved profiles aren't overwritten
        var presetInitialized = false
        preset.pick { i ->
            if (!presetInitialized) {
                presetInitialized = true
                return@pick
            }
            listOf(null, 3 to 0, 1 to 0, 2 to 2)[i]?.let {
                scale.setSelection(it.first)
                fps.setSelection(it.second)
            }
        }
        game.pick {
            val pkg = installed[game.selectedItem as? String] ?: return@pick
            scale.setSelection(profiles.getInt("$pkg.s", 0).coerceIn(0, 4))
            fps.setSelection(profiles.getInt("$pkg.f", 0).coerceIn(0, 2))
            preset.setSelection(0)
        }

        // Section 04: Actions
        section(content, "SAVAŞ KONSOLU", "04 / ACTIONS")
        actionButton(content, "⚡  OPTİMİZE ET  &  OYUNU BAŞLAT", intArrayOf(blue, cyan)) {
            val pkg = selected(game, installed) ?: return@actionButton
            val s = scale.selectedItem as String
            val f = (fps.selectedItem as String).substringBefore(" ")
            val show = overlay.isChecked
            val quiet = dnd.isChecked
            val fixed = bright.isChecked
            profiles.edit()
                .putInt("$pkg.s", scale.selectedItemPosition)
                .putInt("$pkg.f", fps.selectedItemPosition)
                .apply()

            exec({
                for (k in backupKeys) {
                    if (!backup.contains(k)) backup.edit().putString(k, sh("settings get system $k")).commit()
                }
                if (quiet && !backup.contains("dnd")) backup.edit().putBoolean("dnd", true).commit()
                listOfNotNull(
                    "am force-stop $pkg",
                    "device_config put game_overlay $pkg mode=2${if (s == "1.0") "" else ",downscaleFactor=$s"},fps=$f",
                    "cmd game mode performance $pkg",
                    "settings put system peak_refresh_rate $f.0",
                    "settings put system min_refresh_rate $f.0",
                    if (fixed) "settings put system screen_brightness_mode 0" else null,
                    if (quiet) "cmd notification set_dnd priority" else null,
                    if (show) "appops set $packageName SYSTEM_ALERT_WINDOW allow" else null
                )
            }) {
                if (show) startService(Intent(this, OverlayService::class.java).putExtra("pkg", pkg)) else stopOverlay()
                packageManager.getLaunchIntentForPackage(pkg)?.let(::startActivity)
            }
        }

        actionButton(content, "↺  VARSAYILAN AYARLARI GERİ YÜKLE", intArrayOf(purple, blue)) {
            val pkg = selected(game, installed) ?: return@actionButton
            stopOverlay()
            exec({
                val restore = backupKeys.mapNotNull { k ->
                    backup.getString(k, null)?.let { old ->
                        if (old == "null") "settings delete system $k" else "settings put system $k $old"
                    }
                }
                val dndOff = if (backup.getBoolean("dnd", false)) listOf("cmd notification set_dnd off") else emptyList()
                listOf(
                    "am force-stop $pkg",
                    "device_config delete game_overlay $pkg",
                    "cmd game mode standard $pkg",
                    "cmd game reset $pkg"
                ) + restore + dndOff
            }) {
                backup.edit().clear().apply()
                appendLog("Varsayılan ayarlar geri yüklendi.")
            }
        }

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(small("FPS GÖSTERGESİNİ KAPAT", purple) {
            stopOverlay()
            appendLog("FPS göstergesi kapatıldı.")
        }, weight())
        row.addView(gap(8))
        row.addView(small("PING TESTİ", cyan) {
            exec({ listOf("ping -c 4 8.8.8.8") })
        }, weight())
        content.addView(row, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(10) })

        val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row2.addView(small("OYUN BOYUTU", blue) {
            selected(game, installed)?.let { p ->
                exec({ listOf("du -sh /sdcard/Android/data/$p /sdcard/Android/obb/$p") })
            }
        }, weight())
        row2.addView(gap(8))
        row2.addView(small("ÖNBELLEK TEMİZLE", purple) {
            selected(game, installed)?.let { p ->
                AlertDialog.Builder(this)
                    .setTitle("Önbellek Temizlensin mi?")
                    .setMessage("Seçili oyunun geçici önbellek dosyaları silinecek ve oyun kapatılacak.")
                    .setPositiveButton("Temizle") { _, _ ->
                        exec({ listOf("am force-stop $p", "rm -rf /sdcard/Android/data/$p/cache/*") })
                    }
                    .setNegativeButton("İptal", null)
                    .show()
            }
        }, weight())
        content.addView(row2, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(8) })

        // Section 05: Live Console
        val consoleHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
        }
        val consoleTitles = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), dp(22), 0, dp(9))
        }
        consoleTitles.addView(TextView(this).apply {
            text = "SİSTEM DURUMU"
            textSize = 13f
            letterSpacing = 0.12f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
        })
        consoleTitles.addView(TextView(this).apply {
            text = "05 / LIVE CONSOLE"
            textSize = 9f
            letterSpacing = 0.18f
            setTextColor(cyan)
            setPadding(0, dp(3), 0, 0)
        })
        consoleHeader.addView(consoleTitles, LinearLayout.LayoutParams(0, -2, 1f))
        consoleHeader.addView(TextView(this).apply {
            text = "TEMİZLE"
            textSize = 9.5f
            letterSpacing = 0.1f
            setTextColor(cyan)
            setPadding(dp(10), dp(6), dp(10), dp(10))
            setOnClickListener { log.text = "[${nowTime()}] Konsol temizlendi." }
        })
        content.addView(consoleHeader)

        log = TextView(this).apply {
            text = if (installed.isEmpty()) {
                "[${nowTime()}] Desteklenen oyun bulunamadı."
            } else {
                "[${nowTime()}] Hazır. ${installed.size} desteklenen oyun bulundu."
            }
            textSize = 11.5f
            setLineSpacing(dp(2).toFloat(), 1f)
            setTextColor(Color.rgb(155, 190, 220))
            typeface = Typeface.MONOSPACE
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = shape(Color.rgb(8, 14, 27), 16, Color.rgb(25, 65, 95), 1)
        }
        content.addView(log, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })

        content.addView(TextView(this).apply {
            text = "ADL-PeN ULTRA  •  PLAY HARD. PLAY SMART."
            textSize = 9f
            letterSpacing = 0.12f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(76, 112, 150))
            setPadding(0, dp(22), 0, dp(8))
        })

        setContentView(ScrollView(this).apply {
            setBackgroundColor(bg)
            isFillViewport = true
            addView(content)
        })
    }

    private fun updateShizukuStatus() {
        if (!::shizukuValue.isInitialized) return
        val running = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val granted = running && runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

        val (label, color) = when {
            !running -> "KAPALI" to red
            !granted -> "İZİN GEREK" to amber
            else -> "AKTİF" to green
        }
        shizukuTitle.setTextColor(color)
        shizukuValue.text = label
        shizukuValue.setTextColor(color)
        shizukuCard.background = shape(Color.rgb(12, 23, 43), 17, color, 1)
    }

    private fun updateTelemetry() {
        if (!::telemetryText.isInitialized) return
        val am = getSystemService(ActivityManager::class.java)
        val mem = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mem)
        val freeRam = "%.1f".format(mem.availMem / 1e9)

        val battery = runCatching { registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }.getOrNull()
        val tempC = (battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 0

        val hz = runCatching { display?.refreshRate?.roundToInt() }.getOrNull() ?: 60
        telemetryText.text = "RAM: ${freeRam} GB Boş   •   Pil: %$pct ($tempC°C)   •   Ekran: ${hz}Hz"
    }

    private fun nowTime(): String = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

    private fun appendLog(msg: String) {
        log.text = "[${nowTime()}] $msg"
    }

    private fun selected(s: Spinner, map: Map<String, String>): String? =
        map[s.selectedItem as? String].also {
            if (it == null) appendLog("Desteklenen bir oyun seç veya cihazına oyun yükle.")
        }

    private fun section(parent: LinearLayout, title: String, sub: String) {
        val v = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), dp(22), 0, dp(9))
        }
        v.addView(TextView(this).apply {
            text = title
            textSize = 13f
            letterSpacing = 0.12f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
        })
        v.addView(TextView(this).apply {
            text = sub
            textSize = 9f
            letterSpacing = 0.18f
            setTextColor(cyan)
            setPadding(0, dp(3), 0, 0)
        })
        parent.addView(v)
    }

    private fun stat(icon: String, title: String, value: String, color: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(13), dp(10), dp(10), dp(10))
        background = shape(Color.rgb(12, 23, 43), 17, color, 1)
        addView(TextView(this@MainActivity).apply {
            text = "$icon  $title"
            textSize = 9f
            letterSpacing = 0.1f
            setTextColor(color)
        })
        addView(TextView(this@MainActivity).apply {
            text = value
            textSize = 16f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(5), 0, 0)
        })
    }

    private fun spinner(items: List<String>) = Spinner(this).apply {
        adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, items).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        background = shape(Color.rgb(8, 17, 33), 12, Color.rgb(30, 91, 130), 1)
        setPadding(dp(10), 0, dp(8), 0)
    }

    private fun labeled(t: String, v: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        addView(TextView(this@MainActivity).apply {
            text = t
            textSize = 9f
            letterSpacing = 0.12f
            setTextColor(muted)
            setPadding(0, 0, 0, dp(7))
        })
        addView(v, LinearLayout.LayoutParams(-1, dp(48)))
    }

    private fun card(parent: LinearLayout, v: View) {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = shape(panel, 17, Color.rgb(24, 57, 86), 1)
        }
        c.addView(v, LinearLayout.LayoutParams(-1, -2))
        parent.addView(c, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) })
    }

    private fun check(t: String) = CheckBox(this).apply {
        text = t
        textSize = 12f
        setTextColor(white)
        buttonTintList = ColorStateList.valueOf(cyan)
        setPadding(dp(4), dp(3), dp(4), dp(3))
    }

    private fun actionButton(parent: LinearLayout, t: String, colors: IntArray, action: () -> Unit) {
        parent.addView(TextView(this).apply {
            text = t
            gravity = Gravity.CENTER
            textSize = 12f
            letterSpacing = 0.07f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = gradient(colors, 16)
            setPadding(dp(12), 0, dp(12), 0)
            elevation = dp(5).toFloat()
            setOnClickListener { action() }
        }, LinearLayout.LayoutParams(-1, dp(56)).apply { topMargin = dp(7) })
    }

    private fun small(t: String, c: Int, action: () -> Unit) = TextView(this).apply {
        text = t
        gravity = Gravity.CENTER
        textSize = 9.5f
        letterSpacing = 0.04f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(white)
        background = shape(Color.rgb(15, 25, 45), 13, c, 1)
        setOnClickListener { action() }
    }

    private fun weight() = LinearLayout.LayoutParams(0, -1, 1f)
    private fun gap(w: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(w), 1) }
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).roundToInt()

    private fun shape(color: Int, r: Int, stroke: Int, width: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(r).toFloat()
        setStroke(dp(width), stroke)
    }

    private fun gradient(colors: IntArray, r: Int) = GradientDrawable(GradientDrawable.Orientation.TL_BR, colors).apply {
        cornerRadius = dp(r).toFloat()
    }

    private fun stopOverlay() {
        stopService(Intent(this, OverlayService::class.java))
    }

    private fun Spinner.pick(action: (Int) -> Unit) {
        onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(a: AdapterView<*>?, v: View?, i: Int, id: Long) = action(i)
            override fun onNothingSelected(a: AdapterView<*>?) {}
        }
    }

    private fun ready(): Boolean {
        if (!runCatching { Shizuku.pingBinder() }.getOrDefault(false)) {
            appendLog("Shizuku çalışmıyor. Shizuku uygulamasından başlat.")
            updateShizukuStatus()
            return false
        }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(1)
            appendLog("Shizuku izni istendi. Onayladıktan sonra tekrar dene.")
            updateShizukuStatus()
            return false
        }
        return true
    }

    private fun exec(commands: () -> List<String>, done: () -> Unit = {}) {
        if (!ready()) return
        appendLog("⚡ Komutlar çalıştırılıyor...")
        thread {
            runCatching {
                commands().joinToString("\n") { "> $it\n${sh(it)}" }
            }.onSuccess { out ->
                runOnUiThread {
                    log.text = "[${nowTime()}]\n$out"
                    updateTelemetry()
                    done()
                }
            }.onFailure { err ->
                runOnUiThread {
                    appendLog("İşlem hatası: ${err.message}")
                }
            }
        }
    }

    private inner class LightningView : View(this@MainActivity) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = dp(1).toFloat()
            strokeCap = Paint.Cap.ROUND
            setShadowLayer(dp(7).toFloat(), 0f, 0f, cyan)
        }
        private var phase = 0f
        private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1800
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            animator.start()
        }

        override fun onDetachedFromWindow() {
            animator.cancel()
            super.onDetachedFromWindow()
        }

        override fun onDraw(c: Canvas) {
            super.onDraw(c)
            val colors = intArrayOf(cyan, purple, Color.MAGENTA, blue)
            for (i in 0..3) {
                val seed = i * 0.23f
                val x = width * (0.60f + i * 0.095f)
                val p = Path().apply {
                    moveTo(x, 0f)
                    lineTo(x - dp(13) * (1 + phase), height * (0.20f + seed))
                    lineTo(x + dp(10), height * (0.34f + seed))
                    lineTo(x - dp(23) * (1 - phase), height * (0.58f + seed))
                    lineTo(x - dp(5), height.toFloat())
                }
                paint.color = colors[i]
                paint.alpha = (85 + 100 * (0.5f + 0.5f * sin((phase + seed) * 6.28f))).toInt()
                c.drawPath(p, paint)
            }
        }
    }
}
