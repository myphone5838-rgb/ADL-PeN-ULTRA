package com.example.fpstool

import android.app.ActivityManager
import android.app.Service
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.BatteryManager
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlin.math.roundToInt

class OverlayService : Service() {
    private var view: TextView? = null
    @Volatile private var targetPkg = ""
    @Volatile private var targetName = ""
    @Volatile private var running = false
    @Volatile private var compact = false

    private val cyan = Color.rgb(0, 225, 255)
    private val green = Color.rgb(46, 232, 160)
    private val amber = Color.rgb(255, 196, 61)
    private val red = Color.rgb(255, 86, 102)
    private val purple = Color.rgb(167, 72, 255)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val pkg = intent?.getStringExtra("pkg") ?: return START_NOT_STICKY
        targetPkg = pkg
        targetName = intent.getStringExtra("name")?.takeIf { it.isNotBlank() } ?: pkg.substringAfterLast('.')
        if (view == null) show()
        return START_NOT_STICKY
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).roundToInt()

    private fun neonPill(accent: Int): LayerDrawable {
        val glow = GradientDrawable().apply {
            setColor(Color.argb(65, Color.red(accent), Color.green(accent), Color.blue(accent)))
            cornerRadius = dp(16).toFloat()
        }
        val body = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.argb(232, 14, 24, 48), Color.argb(238, 5, 9, 22))
        ).apply {
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), accent)
        }
        return LayerDrawable(arrayOf(glow, body)).apply {
            setLayerInset(1, dp(2), dp(2), dp(2), dp(2))
        }
    }

    private fun show() {
        val wm = getSystemService(WindowManager::class.java)
        val tv = TextView(this).apply {
            text = "⚡ FPS --"
            textSize = 11.5f
            letterSpacing = 0.04f
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setTextColor(cyan)
            background = neonPill(cyan)
            setPadding(dp(13), dp(8), dp(13), dp(8))
            elevation = dp(8).toFloat()
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(14)
            y = dp(42)
        }

        var dx = 0f
        var dy = 0f
        var downX = 0f
        var downY = 0f
        var downTime = 0L
        var moved = false

        tv.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    dx = lp.x - e.rawX
                    dy = lp.y - e.rawY
                    downX = e.rawX
                    downY = e.rawY
                    downTime = System.currentTimeMillis()
                    moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    if (abs(e.rawX - downX) > dp(6) || abs(e.rawY - downY) > dp(6)) {
                        moved = true
                        lp.x = (e.rawX + dx).toInt()
                        lp.y = (e.rawY + dy).toInt()
                        runCatching { wm.updateViewLayout(tv, lp) }
                    }
                }
                MotionEvent.ACTION_UP -> {
                    val held = System.currentTimeMillis() - downTime
                    if (!moved) {
                        if (held > 700L) {
                            stopSelf()
                        } else {
                            compact = !compact
                        }
                    }
                }
            }
            true
        }

        if (runCatching { wm.addView(tv, lp) }.isFailure) {
            stopSelf()
            return
        }
        view = tv
        running = true
        thread { runCatching { measure() } }
    }

    private fun detectForegroundPkg(): String? {
        val out = runCatching {
            sh("dumpsys activity activities | grep -E 'topResumedActivity|mResumedActivity|ResumedActivity' | head -n 3")
        }.getOrDefault("")
        val regex = Regex("""([a-zA-Z0-9_]+(?:\.[a-zA-Z0-9_]+)+)/""")
        for (line in out.lineSequence()) {
            val match = regex.find(line)?.groupValues?.getOrNull(1) ?: continue
            if (match != packageName && match != "com.android.systemui") return match
        }
        return null
    }

    private fun parseTimeStats(dump: String, focusPkg: String): Int? {
        var matched = false
        var frames = 0
        var bestFrames = 0
        var bestFps: Int? = null
        var anyBestFrames = 0
        var anyBestFps: Int? = null

        for (raw in dump.lineSequence()) {
            val line = raw.trim()
            val value = line.substringAfter("=", "").trim()
            when {
                line.startsWith("layerName") -> {
                    matched = focusPkg.isNotEmpty() && line.contains(focusPkg, ignoreCase = true) &&
                        !line.contains(packageName, ignoreCase = true)
                    frames = 0
                }
                line.startsWith("totalFrames") -> {
                    frames = value.toIntOrNull() ?: 0
                }
                line.startsWith("averageFPS") -> {
                    val parsed = value.toFloatOrNull()?.roundToInt()
                    if (parsed != null && parsed in 1..240) {
                        if (matched && frames >= bestFrames) {
                            bestFrames = frames
                            bestFps = parsed
                        }
                        if (frames > anyBestFrames) {
                            anyBestFrames = frames
                            anyBestFps = parsed
                        }
                    }
                }
            }
        }
        return bestFps ?: anyBestFps
    }

    private fun measureLatencyFps(focusPkg: String): Int? {
        val listOut = runCatching { sh("dumpsys SurfaceFlinger --list") }.getOrDefault("")
        val layer = listOut.lineSequence()
            .map { it.trim() }
            .filter {
                it.isNotEmpty() &&
                    !it.contains(packageName, ignoreCase = true) &&
                    (focusPkg.isNotEmpty() && it.contains(focusPkg, ignoreCase = true))
            }
            .sortedByDescending { name ->
                when {
                    name.contains("SurfaceView", true) && name.contains("BLAST", true) -> 4
                    name.contains("SurfaceView", true) -> 3
                    name.contains("BLAST", true) -> 2
                    else -> 1
                }
            }
            .firstOrNull() ?: return null

        val escaped = layer.replace("\"", "\\\"")
        val lat = runCatching { sh("dumpsys SurfaceFlinger --latency \"$escaped\"") }.getOrDefault("")
        val times = mutableListOf<Long>()
        for (line in lat.lineSequence().drop(1)) {
            val cols = line.trim().split(Regex("\\s+"))
            if (cols.size >= 3) {
                val present = cols[1].toLongOrNull() ?: 0L
                if (present in 1L until Long.MAX_VALUE) times.add(present)
            }
        }
        if (times.size < 2) return null
        val sorted = times.distinct().sorted()
        if (sorted.size < 2) return null
        val windowNs = sorted.last() - sorted.first()
        if (windowNs <= 0L) return null
        val fps = ((sorted.size - 1) * 1_000_000_000.0 / windowNs).roundToInt()
        return if (fps in 1..240) fps else null
    }

    private fun measure() {
        val stats = "dumpsys SurfaceFlinger --timestats"
        runCatching { sh("$stats -clear -enable") }
        val am = getSystemService(ActivityManager::class.java)
        val mem = ActivityManager.MemoryInfo()
        var lastGoodFps: Int? = null
        var staleTicks = 0
        var tick = 0

        while (running) {
            try {
                Thread.sleep(1000)
            } catch (_: InterruptedException) {
                break
            }
            if (!running) break
            tick++

            val activePkg = if (tick % 3 == 1) detectForegroundPkg() ?: targetPkg else targetPkg
            val focusPkg = if (activePkg.isNotBlank() && activePkg != packageName) activePkg else targetPkg

            // Method 1: SurfaceFlinger timestats
            var fps = runCatching {
                val dump = sh("$stats -dump; $stats -clear")
                parseTimeStats(dump, focusPkg)
            }.getOrNull()

            // Method 2: Fallback to --latency on active game SurfaceView/BLAST layer
            if (fps == null) {
                fps = runCatching { measureLatencyFps(focusPkg) }.getOrNull()
            }

            if (fps != null) {
                lastGoodFps = fps
                staleTicks = 0
            } else {
                staleTicks++
                if (staleTicks <= 2 && lastGoodFps != null) {
                    fps = lastGoodFps
                } else {
                    lastGoodFps = null
                }
            }

            val battery = runCatching {
                registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            }.getOrNull()
            val tempC = (battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10
            val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1

            am.getMemoryInfo(mem)
            val ram = "%.1f".format(mem.availMem / 1e9)
            val hz = runCatching {
                @Suppress("DEPRECATION")
                getSystemService(WindowManager::class.java).defaultDisplay?.refreshRate?.roundToInt()
            }.getOrNull() ?: 60

            val accent = when {
                fps == null -> purple
                fps >= (hz * 0.85f).roundToInt().coerceAtMost(85) || fps >= 55 -> green
                fps >= 35 -> amber
                else -> red
            }

            val label = if (compact) {
                "⚡ ${fps ?: "--"} FPS"
            } else {
                val batPart = if (pct >= 0) " • %$pct" else ""
                val modeTag = if (focusPkg == targetPkg && targetName.isNotBlank()) "[$targetName] " else ""
                "⚡ $modeTag${fps ?: "--"}/${hz}Hz$batPart • ${tempC}°C • ${ram}GB"
            }

            view?.post {
                view?.text = label
                view?.setTextColor(accent)
                view?.background = neonPill(accent)
            }
        }
    }

    override fun onDestroy() {
        running = false
        view?.let { v ->
            runCatching { getSystemService(WindowManager::class.java).removeView(v) }
        }
        view = null
        thread { runCatching { sh("dumpsys SurfaceFlinger --timestats -disable") } }
        super.onDestroy()
    }
}
