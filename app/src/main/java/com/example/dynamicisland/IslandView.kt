package com.example.dynamicisland

import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class IslandView(context: Context) : LinearLayout(context) {

    private val density = resources.displayMetrics.density
    private val collapsedW = (120 * density).toInt()
    private val collapsedH = (34 * density).toInt()
    private val expandedW  = (300 * density).toInt()
    private val expandedH  = (76 * density).toInt()

    private var expanded = false
    private var dragging = false

    private val timeView = TextView(context).apply {
        textSize = 14f
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        includeFontPadding = false
    }
    private val dateView = TextView(context).apply {
        textSize = 11f
        setTextColor(0xFFAAAAAA.toInt())
        gravity = Gravity.CENTER
        includeFontPadding = false
    }
    private val batteryView = TextView(context).apply {
        textSize = 11f
        setTextColor(0xFF4CD964.toInt())
        gravity = Gravity.CENTER
        includeFontPadding = false
    }

    private val handler = Handler(Looper.getMainLooper())
    private val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dateFmt = SimpleDateFormat("EEE, d MMM", Locale.getDefault())

    private val ticker = object : Runnable {
        override fun run() {
            updateInfo()
            handler.postDelayed(this, 15_000)
        }
    }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        setPadding((16 * density).toInt(), 0, (16 * density).toInt(), 0)
        background = makeBg()

        // Внутри: слева время, по центру пусто, справа батарея
        val left = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            addView(timeView)
            addView(dateView)
        }
        val spacer = View(context).apply {
            layoutParams = LayoutParams(0, 1, 1f)
        }
        val right = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            addView(batteryView)
        }
        addView(left)
        addView(spacer)
        addView(right)

        dateView.visibility = GONE

        layoutParams = LayoutParams(collapsedW, collapsedH)

        setOnTouchListener(TouchHandler())

        updateInfo()
        handler.post(ticker)
    }

    private fun makeBg() = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = 100f
        setColor(0xFF000000.toInt())
    }

    private fun updateInfo() {
        val now = Date()
        timeView.text = timeFmt.format(now)
        dateView.text = dateFmt.format(now)

        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0) level * 100 / scale else 0
        val charging = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            ?.let { it == BatteryManager.BATTERY_STATUS_CHARGING || it == BatteryManager.BATTERY_STATUS_FULL } ?: false
        batteryView.text = if (charging) "⚡ $pct%" else "$pct%"
        batteryView.setTextColor(
            when {
                charging -> 0xFF4CD964.toInt()
                pct <= 20 -> 0xFFFF3B30.toInt()
                else -> 0xFFFFFFFF.toInt()
            }
        )
    }

    private fun toggle() {
        expanded = !expanded
        animateTo(expanded)
    }

    private fun animateTo(expand: Boolean) {
        val fromW = width.takeIf { it > 0 } ?: (if (expand) collapsedW else expandedW)
        val fromH = height.takeIf { it > 0 } ?: (if (expand) collapsedH else expandedH)
        val toW = if (expand) expandedW else collapsedW
        val toH = if (expand) expandedH else collapsedH

        dateView.visibility = if (expand) VISIBLE else GONE

        val anim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 220
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                val f = it.animatedValue as Float
                val lp = layoutParams
                lp.width = (fromW + (toW - fromW) * f).toInt()
                lp.height = (fromH + (toH - fromH) * f).toInt()
                layoutParams = lp
            }
        }
        anim.start()
    }

    private inner class TouchHandler : OnTouchListener {
        private var startX = 0f
        private var startY = 0f
        private var startRawX = 0f
        private var startRawY = 0f
        private var moved = false

        override fun onTouch(v: View, event: MotionEvent): Boolean {
            val parent = v.parent as? android.view.ViewGroup ?: return false
            val lp = v.layoutParams as android.view.WindowManager.LayoutParams

            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = lp.x.toFloat()
                    startY = lp.y.toFloat()
                    startRawX = event.rawX
                    startRawY = event.rawY
                    moved = false
                    dragging = true
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - startRawX
                    val dy = event.rawY - startRawY
                    if (abs(dx) > 10 || abs(dy) > 10) moved = true
                    if (moved) {
                        lp.x = (startX + dx).toInt()
                        lp.y = (startY + dy).toInt()
                        (context as? OverlayService)?.updateLayout(v, lp)
                        Prefs.setPosX(context, lp.x)
                        Prefs.setPosY(context, lp.y)
                    }
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    dragging = false
                    if (!moved) toggle()
                    return true
                }
            }
            return false
        }
    }

    fun cleanup() {
        handler.removeCallbacks(ticker)
    }
}
