package com.example.fpstool

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.BatteryManager
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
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
    private val defaultGames = linkedMapOf(
        "PUBG Mobile (Global)" to "com.tencent.ig",
        "PUBG Mobile KR" to "com.pubg.krmobile",
        "PUBG Mobile VN" to "com.vng.pubgmobile",
        "PUBG Mobile TW" to "com.rekoo.pubgm",
        "BGMI" to "com.pubg.imobile",
        "CoD Mobile (Global)" to "com.activision.callofduty.shooter",
        "CoD Mobile (Garena)" to "com.garena.game.codm",
        "CoD Warzone Mobile" to "com.activision.callofduty.warzone",
        "Free Fire" to "com.dts.freefireth",
        "Free Fire MAX" to "com.dts.freefiremax",
        "Standoff 2" to "com.axlebolt.standoff2",
        "Wild Rift" to "com.riotgames.league.wildrift",
        "Mobile Legends" to "com.mobile.legends",
        "Brawl Stars" to "com.supercell.brawlstars",
        "Genshin Impact" to "com.miHoYo.GenshinImpact",
        "Roblox" to "com.roblox.client",
        "Minecraft" to "com.mojang.minecraftpe",
        "Honor of Kings" to "com.levelinfinite.sgameGlobal"
    )

    // Recommended (scaleIndex, fpsIndex): scale = [1.0, 0.9, 0.8, 0.7, 0.6, 0.55], fps = [60, 90, 120, 144]
    private val recommendedProfiles = mapOf(
        "com.tencent.ig" to (2 to 2),
        "com.pubg.krmobile" to (2 to 2),
        "com.vng.pubgmobile" to (2 to 2),
        "com.rekoo.pubgm" to (2 to 2),
        "com.pubg.imobile" to (2 to 2),
        "com.activision.callofduty.shooter" to (1 to 2),
        "com.garena.game.codm" to (1 to 2),
        "com.activision.callofduty.warzone" to (3 to 1),
        "com.dts.freefireth" to (1 to 1),
        "com.dts.freefiremax" to (2 to 1),
        "com.axlebolt.standoff2" to (1 to 2),
        "com.riotgames.league.wildrift" to (1 to 2),
        "com.mobile.legends" to (1 to 2),
        "com.supercell.brawlstars" to (0 to 2),
        "com.miHoYo.GenshinImpact" to (3 to 0),
        "com.roblox.client" to (1 to 1),
        "com.mojang.minecraftpe" to (1 to 1),
        "com.levelinfinite.sgameGlobal" to (1 to 2)
    )

    private val systemBackupKeys = listOf(
        "peak_refresh_rate",
        "min_refresh_rate",
        "screen_brightness_mode",
        "screen_off_timeout",
        "pointer_speed"
    )
    private val globalBackupKeys = listOf(
        "window_animation_scale",
        "transition_animation_scale",
        "animator_duration_scale",
        "cached_apps_freezer"
    )

    private val scaleOptions = listOf("1.0", "0.9", "0.8", "0.7", "0.6", "0.55")
    private val fpsOptions = listOf("60 FPS", "90 FPS", "120 FPS", "144 FPS")

    private lateinit var log: TextView
    private lateinit var shizukuCard: LinearLayout
    private lateinit var shizukuTitle: TextView
    private lateinit var shizukuValue: TextView
    private lateinit var telemetryText: TextView

    // VIP 3D Obsidian + Neon Palette
    private val bg = Color.rgb(4, 6, 15)
    private val panel = Color.rgb(11, 18, 36)
    private val panelTop = Color.rgb(17, 29, 54)
    private val cyan = Color.rgb(0, 229, 255)
    private val blue = Color.rgb(38, 105, 255)
    private val purple = Color.rgb(175, 76, 255)
    private val pink = Color.rgb(255, 58, 168)
    private val green = Color.rgb(40, 240, 165)
    private val amber = Color.rgb(255, 198, 61)
    private val red = Color.rgb(255, 78, 106)
    private val white = Color.rgb(238, 246, 255)
    private val muted = Color.rgb(122, 162, 198)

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
                appendLog("Shizuku izni onaylandı. VIP motor hazır.")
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

    private fun loadAllGames(): LinkedHashMap<String, String> {
        val merged = LinkedHashMap<String, String>(defaultGames)
        val custom = getSharedPreferences("custom_games", MODE_PRIVATE).all
        for ((k, v) in custom) {
            val pkg = v as? String
            if (!pkg.isNullOrBlank()) merged[k] = pkg
        }
        return merged
    }

    private fun buildUi() {
        val allGames = loadAllGames()
        val installed = allGames.filterValues { packageManager.getLaunchIntentForPackage(it) != null }
        val backup = getPreferences(MODE_PRIVATE)
        val profiles = getSharedPreferences("profiles", MODE_PRIVATE)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(32))
        }

        // VIP 3D HERO BANNER WITH CUSTOM LOGO
        val hero = FrameLayout(this).apply {
            background = neonCard3D(
                topColor = Color.rgb(12, 31, 66),
                bottomColor = Color.rgb(22, 9, 48),
                strokeColor = cyan,
                radius = 24
            )
            elevation = dp(10).toFloat()
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        hero.addView(LightningView(), FrameLayout.LayoutParams(-1, -1))

        val heroRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        // Custom user logo inside neon glowing ring
        val logoFrame = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(8, 14, 30))
                setStroke(dp(2), cyan)
            }
            elevation = dp(8).toFloat()
            setPadding(dp(3), dp(3), dp(3), dp(3))
        }
        logoFrame.addView(ImageView(this).apply {
            setImageResource(R.drawable.app_logo)
            scaleType = ImageView.ScaleType.CENTER_CROP
        }, FrameLayout.LayoutParams(-1, -1))
        heroRow.addView(logoFrame, LinearLayout.LayoutParams(dp(78), dp(78)))

        val heroText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, 0, 0)
        }
        heroText.addView(TextView(this).apply {
            text = "VIP EDITION  •  v3.0"
            textSize = 9f
            letterSpacing = 0.2f
            setTextColor(amber)
            typeface = Typeface.DEFAULT_BOLD
        })
        heroText.addView(TextView(this).apply {
            text = "ADL-PeN ULTRA"
            textSize = 23f
            letterSpacing = 0.08f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setShadowLayer(dp(8).toFloat(), 0f, 0f, cyan)
        })
        heroText.addView(TextView(this).apply {
            text = "3D NEON GAME BOOSTER  •  SHIZUKU PRO"
            textSize = 9.5f
            letterSpacing = 0.1f
            setTextColor(cyan)
            setPadding(0, dp(3), 0, 0)
        })
        heroRow.addView(heroText, LinearLayout.LayoutParams(0, -2, 1f))
        hero.addView(heroRow, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_VERTICAL))
        content.addView(hero, LinearLayout.LayoutParams(-1, dp(128)))

        // 3D STAT CARDS
        val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        stats.addView(stat("⚡", "KURULU OYUN", "${installed.size} ADET", cyan), weight())
        stats.addView(gap(10))

        shizukuTitle = TextView(this).apply {
            text = "◉  SHIZUKU"
            textSize = 9f
            letterSpacing = 0.1f
            setTextColor(purple)
            typeface = Typeface.DEFAULT_BOLD
        }
        shizukuValue = TextView(this).apply {
            text = "KONTROL..."
            textSize = 15.5f
            setTextColor(white)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setPadding(0, dp(4), 0, 0)
        }
        shizukuCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(12), dp(12))
            background = neonCard3D(panelTop, panel, purple, 18)
            elevation = dp(6).toFloat()
            addView(shizukuTitle)
            addView(shizukuValue)
            attachPress3D(this)
            setOnClickListener {
                if (ready()) appendLog("Shizuku bağlantısı aktif ve izinli.")
                updateShizukuStatus()
            }
        }
        stats.addView(shizukuCard, weight())
        content.addView(stats, LinearLayout.LayoutParams(-1, dp(82)).apply { topMargin = dp(12) })

        // TELEMETRY STRIP
        telemetryText = TextView(this).apply {
            text = "Cihaz telemetrisi okunuyor..."
            textSize = 11f
            letterSpacing = 0.03f
            gravity = Gravity.CENTER
            setTextColor(white)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(dp(12), dp(11), dp(12), dp(13))
            background = neonCard3D(Color.rgb(12, 22, 44), Color.rgb(7, 13, 28), Color.rgb(32, 96, 148), 15)
            elevation = dp(4).toFloat()
            attachPress3D(this)
            setOnClickListener {
                updateTelemetry()
                appendLog("Cihaz telemetrisi güncellendi.")
            }
        }
        content.addView(telemetryText, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })

        // 01 / GAME HUB
        section(content, "OYUN MERKEZİ", "01 / GAME HUB • OYUN ODAKLI")
        val game = spinner(installed.keys.toList().ifEmpty { listOf("Desteklenen oyun bulunamadı") })
        card3D(content, game, cyan)

        val gameToolsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val autoProfileBtn = neonMiniButton("⚡ ÖNERİLEN PROFİL", cyan) { }
        val addCustomBtn = neonMiniButton("+ ÖZEL OYUN EKLE", purple) {
            showAddCustomGameDialog()
        }
        gameToolsRow.addView(autoProfileBtn, weight())
        gameToolsRow.addView(gap(8))
        gameToolsRow.addView(addCustomBtn, weight())
        content.addView(gameToolsRow, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(8) })

        // 02 / TUNING ENGINE
        section(content, "PERFORMANS MOTORU", "02 / 3D TUNING ENGINE")
        val preset = spinner(listOf("Özel profil", "Pil tasarrufu", "Dengeli", "Ultra Akıcılık (120Hz)", "E-Spor Max (144Hz)"))
        val scale = spinner(scaleOptions)
        val fps = spinner(fpsOptions)
        card3D(content, labeled("HAZIR PROFİL", preset), blue)
        val tuneRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val scaleWrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(12))
            background = neonCard3D(panelTop, panel, Color.rgb(36, 86, 140), 16)
            elevation = dp(4).toFloat()
            addView(labeled("ÇÖZÜNÜRLÜK", scale))
        }
        val fpsWrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(12))
            background = neonCard3D(panelTop, panel, Color.rgb(36, 86, 140), 16)
            elevation = dp(4).toFloat()
            addView(labeled("HEDEF FPS / Hz", fps))
        }
        tuneRow.addView(scaleWrap, weight())
        tuneRow.addView(gap(8))
        tuneRow.addView(fpsWrap, weight())
        content.addView(tuneRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })

        autoProfileBtn.setOnClickListener {
            val pkg = selected(game, installed) ?: return@setOnClickListener
            val rec = recommendedProfiles[pkg] ?: (1 to 1)
            scale.setSelection(rec.first.coerceIn(0, scaleOptions.lastIndex))
            fps.setSelection(rec.second.coerceIn(0, fpsOptions.lastIndex))
            preset.setSelection(0)
            appendLog("Önerilen profil uygulandı: ${game.selectedItem} (${scaleOptions[rec.first]} / ${fpsOptions[rec.second]})")
        }

        var presetInitialized = false
        preset.pick { i ->
            if (!presetInitialized) {
                presetInitialized = true
                return@pick
            }
            listOf(null, 3 to 0, 1 to 0, 2 to 2, 4 to 3)[i]?.let {
                scale.setSelection(it.first)
                fps.setSelection(it.second)
            }
        }
        game.pick {
            val pkg = installed[game.selectedItem as? String] ?: return@pick
            scale.setSelection(profiles.getInt("$pkg.s", 0).coerceIn(0, scaleOptions.lastIndex))
            fps.setSelection(profiles.getInt("$pkg.f", 0).coerceIn(0, fpsOptions.lastIndex))
            preset.setSelection(0)
        }

        // 03 / ON-OFF NEON SWITCHES
        section(content, "AKILLI ON / OFF MODÜLLERİ", "03 / NEON BOOST SWITCHES")
        val tOverlay = addNeonToggle(
            content, "t.overlay", "Canlı FPS Sayacı (Oyun Odaklı)",
            "Çift motor: timestats + latency • Sürükle & dokun", cyan, true
        )
        val tAnim = addNeonToggle(
            content, "t.anim", "Animasyonları Sıfırla (Ultra Akıcılık)",
            "Pencere ve geçiş animasyonlarını 0x yapar", green, false
        )
        val tPerfMode = addNeonToggle(
            content, "t.perf", "Sabit Performans Modu",
            "Desteklenen cihazlarda GPU/CPU frekans kilidi", purple, false
        )
        val tFreezer = addNeonToggle(
            content, "t.freezer", "Arka Plan Uygulama Dondurucu",
            "Boş RAM'i koruyup takılmaları azaltır", blue, false
        )
        val tTouch = addNeonToggle(
            content, "t.touch", "Dokunmatik Tepki Artır (Pro)",
            "İşaretçi/dokunmatik hızını maksimuma çeker", pink, false
        )
        val tDnd = addNeonToggle(
            content, "t.dnd", "Oyunda Rahatsız Etmeyin (DND)",
            "Bildirim ve aramaları sessize alır", amber, false
        )
        val tBright = addNeonToggle(
            content, "t.bright", "Otomatik Parlaklığı Kapat",
            "Oyun sırasında ani kararmayı önler", cyan, false
        )
        val tStayAwake = addNeonToggle(
            content, "t.awake", "Ekranı Açık Tut (30 dk)",
            "Bekleme süresini oyun için uzatır", green, false
        )

        // 04 / 3D NEON ACTION CONSOLE
        section(content, "SAVAŞ KONSOLU", "04 / 3D NEON ACTIONS")
        actionButton3D(content, "⚡  OPTİMİZE ET  &  OYUNU BAŞLAT", intArrayOf(blue, cyan), cyan) {
            val name = game.selectedItem as? String ?: ""
            val pkg = selected(game, installed) ?: return@actionButton3D
            val s = scale.selectedItem as String
            val f = (fps.selectedItem as String).substringBefore(" ")

            val show = tOverlay.isOn()
            val animOff = tAnim.isOn()
            val fixedPerf = tPerfMode.isOn()
            val freezer = tFreezer.isOn()
            val touchBoost = tTouch.isOn()
            val quiet = tDnd.isOn()
            val fixedBright = tBright.isOn()
            val stayAwake = tStayAwake.isOn()

            profiles.edit()
                .putInt("$pkg.s", scale.selectedItemPosition)
                .putInt("$pkg.f", fps.selectedItemPosition)
                .apply()

            exec({
                for (k in systemBackupKeys) {
                    if (!backup.contains("sys.$k")) {
                        backup.edit().putString("sys.$k", sh("settings get system $k")).commit()
                    }
                }
                for (k in globalBackupKeys) {
                    if (!backup.contains("glb.$k")) {
                        backup.edit().putString("glb.$k", sh("settings get global $k")).commit()
                    }
                }
                if (quiet && !backup.contains("dnd")) backup.edit().putBoolean("dnd", true).commit()
                if (fixedPerf && !backup.contains("perf")) backup.edit().putBoolean("perf", true).commit()

                buildList {
                    add("am force-stop $pkg")
                    add("device_config put game_overlay $pkg mode=2${if (s == "1.0") "" else ",downscaleFactor=$s"},fps=$f")
                    add("cmd game mode performance $pkg")
                    add("settings put system peak_refresh_rate $f.0")
                    add("settings put system min_refresh_rate $f.0")
                    if (fixedBright) add("settings put system screen_brightness_mode 0")
                    if (stayAwake) add("settings put system screen_off_timeout 1800000")
                    if (touchBoost) add("settings put system pointer_speed 7")
                    if (animOff) {
                        add("settings put global window_animation_scale 0")
                        add("settings put global transition_animation_scale 0")
                        add("settings put global animator_duration_scale 0")
                    }
                    if (freezer) add("settings put global cached_apps_freezer enabled")
                    if (fixedPerf) add("cmd power set-fixed-performance-mode-enabled true")
                    if (quiet) add("cmd notification set_dnd priority")
                    if (show) add("appops set $packageName SYSTEM_ALERT_WINDOW allow")
                }
            }) {
                if (show) {
                    startService(Intent(this, OverlayService::class.java).putExtra("pkg", pkg).putExtra("name", name))
                } else {
                    stopOverlay()
                }
                packageManager.getLaunchIntentForPackage(pkg)?.let(::startActivity)
            }
        }

        actionButton3D(content, "↺  VARSAYILAN AYARLARI GERİ YÜKLE", intArrayOf(purple, Color.rgb(66, 36, 140)), purple) {
            val pkg = selected(game, installed) ?: return@actionButton3D
            stopOverlay()
            exec({
                val cmds = mutableListOf(
                    "am force-stop $pkg",
                    "device_config delete game_overlay $pkg",
                    "cmd game mode standard $pkg",
                    "cmd game reset $pkg"
                )
                for (k in systemBackupKeys) {
                    backup.getString("sys.$k", null)?.let { old ->
                        cmds.add(if (old == "null") "settings delete system $k" else "settings put system $k $old")
                    }
                }
                for (k in globalBackupKeys) {
                    backup.getString("glb.$k", null)?.let { old ->
                        cmds.add(if (old == "null") "settings delete global $k" else "settings put global $k $old")
                    }
                }
                if (backup.getBoolean("dnd", false)) cmds.add("cmd notification set_dnd off")
                if (backup.getBoolean("perf", false)) cmds.add("cmd power set-fixed-performance-mode-enabled false")
                cmds
            }) {
                backup.edit().clear().apply()
                appendLog("Tüm sistem ve oyun ayarları güvenle geri yüklendi.")
            }
        }

        // Extra Shizuku Power Tool Row 1
        val tools1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        tools1.addView(neonMiniButton("🚀 HIZLI DERLE (DEXOPT)", green) {
            selected(game, installed)?.let { p ->
                exec({ listOf("cmd package compile -m speed-profile -f $p") })
            }
        }, weight())
        tools1.addView(gap(8))
        tools1.addView(neonMiniButton("🧠 BELLEK RAHATLAT", cyan) {
            exec({ listOf("cmd activity idle-maintenance") })
        }, weight())
        content.addView(tools1, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(10) })

        // Extra Tool Row 2
        val tools2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        tools2.addView(neonMiniButton("👁 FPS SAYACI KAPAT", pink) {
            stopOverlay()
            appendLog("Canlı FPS sayacı kapatıldı.")
        }, weight())
        tools2.addView(gap(8))
        tools2.addView(neonMiniButton("📶 PING TESTİ", amber) {
            exec({ listOf("ping -c 4 8.8.8.8") })
        }, weight())
        content.addView(tools2, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(8) })

        // Extra Tool Row 3
        val tools3 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        tools3.addView(neonMiniButton("💾 OYUN BOYUTU", blue) {
            selected(game, installed)?.let { p ->
                exec({ listOf("du -sh /sdcard/Android/data/$p /sdcard/Android/obb/$p") })
            }
        }, weight())
        tools3.addView(gap(8))
        tools3.addView(neonMiniButton("🧹 ÖNBELLEK TEMİZLE", purple) {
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
        content.addView(tools3, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(8) })

        // 05 / LIVE CONSOLE
        val consoleHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
        }
        val consoleTitles = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), dp(22), 0, dp(8))
        }
        consoleTitles.addView(TextView(this).apply {
            text = "SİSTEM DURUMU"
            textSize = 13f
            letterSpacing = 0.12f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
        })
        consoleTitles.addView(TextView(this).apply {
            text = "05 / VIP LIVE CONSOLE"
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
                "[${nowTime()}] Desteklenen oyun bulunamadı. '+ ÖZEL OYUN EKLE' ile oyun ekleyebilirsin."
            } else {
                "[${nowTime()}] VIP v3.0 hazır. ${installed.size} oyun algılandı."
            }
            textSize = 11f
            setLineSpacing(dp(2).toFloat(), 1f)
            setTextColor(Color.rgb(168, 206, 238))
            typeface = Typeface.MONOSPACE
            setPadding(dp(14), dp(14), dp(14), dp(16))
            background = neonCard3D(Color.rgb(9, 16, 32), Color.rgb(5, 9, 20), Color.rgb(26, 72, 110), 16)
        }
        content.addView(log, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })

        content.addView(TextView(this).apply {
            text = "ADL-PeN ULTRA VIP  •  PLAY HARD. PLAY SMART."
            textSize = 9f
            letterSpacing = 0.14f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(88, 126, 166))
            setPadding(0, dp(22), 0, dp(8))
        })

        setContentView(ScrollView(this).apply {
            setBackgroundColor(bg)
            isFillViewport = true
            addView(content)
        })
    }

    private fun showAddCustomGameDialog() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(4))
        }
        val nameInput = EditText(this).apply { hint = "Oyun adı (ör. Clash Royale)" }
        val pkgInput = EditText(this).apply { hint = "Paket adı (ör. com.supercell.clashroyale)" }
        box.addView(nameInput)
        box.addView(pkgInput)

        AlertDialog.Builder(this)
            .setTitle("Özel Oyun Ekle")
            .setView(box)
            .setPositiveButton("Kaydet") { _, _ ->
                val n = nameInput.text.toString().trim()
                val p = pkgInput.text.toString().trim()
                if (n.isNotEmpty() && p.contains(".")) {
                    getSharedPreferences("custom_games", MODE_PRIVATE).edit().putString(n, p).apply()
                    recreate()
                } else {
                    appendLog("Geçerli bir oyun adı ve paket adı gir (örn. com.oyun.paket).")
                }
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun addNeonToggle(
        parent: LinearLayout,
        prefKey: String,
        title: String,
        subtitle: String,
        accent: Int,
        defaultOn: Boolean
    ): NeonToggleRow {
        val prefs = getSharedPreferences("profiles", MODE_PRIVATE)
        val initial = prefs.getBoolean(prefKey, defaultOn)
        val row = NeonToggleRow(title, subtitle, accent, initial) { on ->
            prefs.edit().putBoolean(prefKey, on).apply()
        }
        parent.addView(row.root, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        return row
    }

    private inner class NeonToggleRow(
        title: String,
        subtitle: String,
        private val accent: Int,
        private var checked: Boolean,
        private val onChange: (Boolean) -> Unit
    ) {
        val root = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(14))
            elevation = dp(5).toFloat()
        }
        private val titleView = TextView(this@MainActivity).apply {
            text = title
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
        }
        private val subView = TextView(this@MainActivity).apply {
            text = subtitle
            textSize = 9.5f
            setTextColor(muted)
            setPadding(0, dp(2), 0, 0)
        }
        private val stateBadge = TextView(this@MainActivity).apply {
            textSize = 9f
            letterSpacing = 0.08f
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        private val switchTrack = FrameLayout(this@MainActivity)
        private val switchThumb = View(this@MainActivity)

        init {
            val textCol = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
            textCol.addView(titleView)
            textCol.addView(subView)
            root.addView(textCol, LinearLayout.LayoutParams(0, -2, 1f))
            root.addView(stateBadge, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(8) })

            switchTrack.addView(switchThumb, FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER_VERTICAL))
            root.addView(switchTrack, LinearLayout.LayoutParams(dp(48), dp(26)))

            applyVisual(animate = false)
            attachPress3D(root)
            root.setOnClickListener {
                checked = !checked
                applyVisual(animate = true)
                onChange(checked)
            }
        }

        fun isOn(): Boolean = checked

        private fun applyVisual(animate: Boolean) {
            val border = if (checked) accent else Color.rgb(36, 52, 78)
            val top = if (checked) Color.rgb(18, 32, 58) else Color.rgb(13, 19, 34)
            val bot = if (checked) Color.rgb(10, 18, 36) else Color.rgb(7, 11, 22)
            root.background = neonCard3D(top, bot, border, 16)

            stateBadge.text = if (checked) "ON" else "OFF"
            stateBadge.setTextColor(if (checked) Color.rgb(6, 12, 24) else muted)
            stateBadge.background = GradientDrawable().apply {
                setColor(if (checked) accent else Color.rgb(22, 32, 52))
                cornerRadius = dp(8).toFloat()
            }

            switchTrack.background = GradientDrawable().apply {
                setColor(if (checked) Color.argb(95, Color.red(accent), Color.green(accent), Color.blue(accent)) else Color.rgb(19, 27, 45))
                cornerRadius = dp(13).toFloat()
                setStroke(dp(1), if (checked) accent else Color.rgb(55, 74, 102))
            }

            switchThumb.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (checked) accent else Color.rgb(130, 148, 175))
            }

            val targetX = if (checked) dp(24).toFloat() else dp(3).toFloat()
            if (animate) {
                switchThumb.animate().translationX(targetX).setDuration(150).setInterpolator(DecelerateInterpolator()).start()
            } else {
                switchThumb.translationX = targetX
            }
        }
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
        shizukuCard.background = neonCard3D(panelTop, panel, color, 18)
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
            if (it == null) appendLog("Desteklenen bir oyun seç veya '+ ÖZEL OYUN EKLE' kullan.")
        }

    private fun section(parent: LinearLayout, title: String, sub: String) {
        val v = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), dp(20), 0, dp(8))
        }
        v.addView(TextView(this).apply {
            text = title
            textSize = 13f
            letterSpacing = 0.12f
            setTextColor(white)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        })
        v.addView(TextView(this).apply {
            text = sub
            textSize = 9f
            letterSpacing = 0.18f
            setTextColor(cyan)
            setPadding(0, dp(2), 0, 0)
        })
        parent.addView(v)
    }

    private fun stat(icon: String, title: String, value: String, color: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(10), dp(12), dp(12))
        background = neonCard3D(panelTop, panel, color, 18)
        elevation = dp(6).toFloat()
        addView(TextView(this@MainActivity).apply {
            text = "$icon  $title"
            textSize = 9f
            letterSpacing = 0.1f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(color)
        })
        addView(TextView(this@MainActivity).apply {
            text = value
            textSize = 15.5f
            setTextColor(white)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setPadding(0, dp(4), 0, 0)
        })
    }

    private fun spinner(items: List<String>) = Spinner(this).apply {
        adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, items).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        background = GradientDrawable().apply {
            setColor(Color.rgb(8, 16, 32))
            cornerRadius = dp(12).toFloat()
            setStroke(dp(1), Color.rgb(34, 102, 148))
        }
        setPadding(dp(10), 0, dp(8), 0)
    }

    private fun labeled(t: String, v: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        addView(TextView(this@MainActivity).apply {
            text = t
            textSize = 9f
            letterSpacing = 0.12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(muted)
            setPadding(0, 0, 0, dp(6))
        })
        addView(v, LinearLayout.LayoutParams(-1, dp(46)))
    }

    private fun card3D(parent: LinearLayout, v: View, stroke: Int) {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(14))
            background = neonCard3D(panelTop, panel, stroke, 17)
            elevation = dp(5).toFloat()
        }
        c.addView(v, LinearLayout.LayoutParams(-1, -2))
        parent.addView(c, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) })
    }

    private fun actionButton3D(
        parent: LinearLayout,
        t: String,
        colors: IntArray,
        glowColor: Int,
        action: () -> Unit
    ) {
        val btn = TextView(this).apply {
            text = t
            gravity = Gravity.CENTER
            textSize = 12.5f
            letterSpacing = 0.08f
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setTextColor(Color.WHITE)
            setShadowLayer(dp(6).toFloat(), 0f, dp(1).toFloat(), Color.argb(170, 0, 0, 0))
            background = neonButton3D(colors, glowColor, 18)
            setPadding(dp(12), 0, dp(12), dp(3))
            elevation = dp(9).toFloat()
            attachPress3D(this)
            setOnClickListener { action() }
        }
        parent.addView(btn, LinearLayout.LayoutParams(-1, dp(60)).apply { topMargin = dp(8) })
    }

    private fun neonMiniButton(t: String, glowColor: Int, action: () -> Unit) = TextView(this).apply {
        text = t
        gravity = Gravity.CENTER
        textSize = 9.5f
        letterSpacing = 0.04f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(white)
        background = neonCard3D(Color.rgb(18, 29, 54), Color.rgb(9, 15, 30), glowColor, 14)
        setPadding(dp(6), 0, dp(6), dp(2))
        elevation = dp(5).toFloat()
        attachPress3D(this)
        setOnClickListener { action() }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachPress3D(view: View) {
        view.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> v.animate().scaleX(0.965f).scaleY(0.965f).translationY(dp(2).toFloat()).setDuration(80).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.animate().scaleX(1f).scaleY(1f).translationY(0f).setDuration(120).start()
            }
            false
        }
    }

    private fun neonCard3D(topColor: Int, bottomColor: Int, strokeColor: Int, radius: Int): LayerDrawable {
        val lip = GradientDrawable().apply {
            setColor(Color.argb(150, Color.red(strokeColor), Color.green(strokeColor), Color.blue(strokeColor)))
            cornerRadius = dp(radius).toFloat()
        }
        val face = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(topColor, bottomColor)).apply {
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), strokeColor)
        }
        return LayerDrawable(arrayOf(lip, face)).apply {
            setLayerInset(1, 0, 0, 0, dp(3))
        }
    }

    private fun neonButton3D(colors: IntArray, glowColor: Int, radius: Int): LayerDrawable {
        val halo = GradientDrawable().apply {
            setColor(Color.argb(120, Color.red(glowColor), Color.green(glowColor), Color.blue(glowColor)))
            cornerRadius = dp(radius + 2).toFloat()
        }
        val lip = GradientDrawable().apply {
            setColor(Color.rgb(
                (Color.red(colors.first()) * 0.45f).toInt(),
                (Color.green(colors.first()) * 0.45f).toInt(),
                (Color.blue(colors.first()) * 0.45f).toInt()
            ))
            cornerRadius = dp(radius).toFloat()
        }
        val face = GradientDrawable(GradientDrawable.Orientation.TL_BR, colors).apply {
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), Color.argb(220, 220, 245, 255))
        }
        return LayerDrawable(arrayOf(halo, lip, face)).apply {
            setLayerInset(1, dp(1), dp(2), dp(1), 0)
            setLayerInset(2, dp(1), dp(1), dp(1), dp(4))
        }
    }

    private fun weight() = LinearLayout.LayoutParams(0, -1, 1f)
    private fun gap(w: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(w), 1) }
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).roundToInt()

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
        appendLog("⚡ VIP komutları uygulanıyor...")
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
            duration = 1700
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
            val colors = intArrayOf(cyan, purple, pink, blue)
            for (i in 0..3) {
                val seed = i * 0.23f
                val x = width * (0.62f + i * 0.09f)
                val p = Path().apply {
                    moveTo(x, 0f)
                    lineTo(x - dp(12) * (1 + phase), height * (0.22f + seed))
                    lineTo(x + dp(9), height * (0.36f + seed))
                    lineTo(x - dp(20) * (1 - phase), height * (0.60f + seed))
                    lineTo(x - dp(4), height.toFloat())
                }
                paint.color = colors[i]
                paint.alpha = (80 + 115 * (0.5f + 0.5f * sin((phase + seed) * 6.28f))).toInt()
                c.drawPath(p, paint)
            }
        }
    }
}
