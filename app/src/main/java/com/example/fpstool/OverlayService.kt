package com.example.fpstool

import android.app.ActivityManager
import android.app.Service
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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
    @Volatile private var pkg = ""
    @Volatile private var running = false
    @Volatile private var compact = false

    private val cyan = Color.rgb(0, 225, 255)
    private val green = Color.rgb(46, 232, 160)
    private val amber = Color.rgb(255, 196, 61)
    private val red = Color.rgb(255, 86, 102)
    private val panelBg = Color.argb(215, 7, 13, 28)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        pkg = intent?.getStringExtra("pkg") ?: return START_NOT_STICKY
        if (view == null) show()
        return START_NOT_STICKY
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).roundToInt()

    private fun pillBackground(strokeColor: Int) = GradientDrawable().apply {
        setColor(panelBg)
        cornerRadius = dp(14).toFloat()
        setStroke(dp(1), strokeColor)
    }

    private fun show() {
        val wm = getSystemService(WindowManager::class.java)
        val tv = TextView(this).apply {
            text = "⚡ FPS --"
            textSize = 11.5f
            letterSpacing = 0.04f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(cyan)
            background = pillBackground(cyan)
            setPadding(dp(11), dp(6), dp(11), dp(6))
            elevation = dp(6).toFloat()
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
        var moved = false

        tv.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    dx = lp.x - e.rawX
                    dy = lp.y - e.rawY
                    downX = e.rawX
                    downY = e.rawY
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
                    if (!moved) {
                        compact = !compact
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

    private fun measure() {
        val stats = "dumpsys SurfaceFlinger --timestats"
        runCatching { sh("$stats -clear -enable") }
        val am = getSystemService(ActivityManager::class.java)
        val mem = ActivityManager.MemoryInfo()

        while (running) {
            try {
                Thread.sleep(1000)
            } catch (_: InterruptedException) {
                break
            }
            if (!running) break

            val fps = runCatching { parse(sh("$stats -dump; $stats -clear")) }.getOrNull()
            val battery = runCatching { registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }.getOrNull()
            val tempC = (battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10
            val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1

            am.getMemoryInfo(mem)
            val ram = "%.1f".format(mem.availMem / 1e9)

            val accent = when {
                fps == null -> cyan
                fps >= 55 -> green
                fps >= 35 -> amber
                else -> red
            }

            val label = if (compact) {
                "⚡ ${fps ?: "--"} FPS"
            } else {
                val batPart = if (pct >= 0) " • %$pct" else ""
                "⚡ ${fps ?: "--"} FPS$batPart • ${tempC}°C • ${ram}GB"
            }

            view?.post {
                view?.text = label
                view?.setTextColor(accent)
                view?.background = pillBackground(accent)
            }
        }
    }

    private fun parse(dump: String): Int? {
        var match = false
        var frames = 0
        var best = 0
        var fps: Int? = null
        for (line in dump.lineSequence().map { it.trim() }) {
            val value = line.substringAfter("= ", "")
            when {
                line.startsWith("layerName =") -> {
                    match = pkg.isNotEmpty() && pkg in value
                    frames = 0
                }
                match && line.startsWith("totalFrames =") -> frames = value.toIntOrNull() ?: 0
                match && line.startsWith("averageFPS =") && frames > best -> {
                    best = frames
                    fps = value.toFloatOrNull()?.roundToInt()
                }
            }
        }
        return fps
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
