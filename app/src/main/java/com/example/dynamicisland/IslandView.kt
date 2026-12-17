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
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

class IslandView(context: Context) : LinearLayout(context) {

    private val density = resources.displayMetrics.density
    private val collapsedW = (120 * density).toInt()
    private val collapsedH = (34 * density).toInt()
    private val expandedW  = (300 * density).toInt()
    private val expandedH  = (76 * density).toInt()

    private var expanded = false
    private var pinned = Prefs.isPinned(context)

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

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        setPadding((16 * density).toInt(), 0, (16 * density).toInt(), 0)
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 100f
            setColor(0xFF000000.toInt())
        }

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
            duration = 200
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

    private fun togglePin() {
        pinned = !pinned
        Prefs.setPinned(context, pinned)
        animatePin()
    }

    private fun animatePin() {
        // лёгкая вибрация не требуется; просто обновим уведомление
        (context as? OverlayService)?.updateNotification()
    }

    private inner class TouchHandler : OnTouchListener {
        private var startX = 0f
        private var startY = 0f
        private var startRawX = 0f
        private var startRawY = 0f
        private var lastRawX = 0f
        private var lastRawY = 0f
        private var moved = false
        private var dragging = false
        private var downTime = 0L
        private var longPressSent = false

        private val longPressTask = Runnable {
            if (!moved && !longPressSent) {
                longPressSent = true
                togglePin()
            }
        }

        override fun onTouch(v: View, event: MotionEvent): Boolean {
            val lp = v.layoutParams as android.view.WindowManager.LayoutParams

            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = lp.x.toFloat()
                    startY = lp.y.toFloat()
                    startRawX = event.rawX
                    startRawY = event.rawY
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    moved = false
                    dragging = false
                    longPressSent = false
                    downTime = System.currentTimeMillis()
                    handler.postDelayed(longPressTask, 600L)
                    return true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - startRawX
                    val dy = event.rawY - startRawY
                    if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
                        moved = true
                        handler.removeCallbacks(longPressTask)
                    }
                    if (moved && !pinned) {
                        dragging = true
                        lp.x = (startX + dx).toInt()
                        lp.y = (startY + dy).toInt()
                        (context as? OverlayService)?.updateLayout(v, lp)
                    }
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    return true
                }

                MotionEvent.ACTION_UP -> {
                    handler.removeCallbacks(longPressTask)

                    val totalDy = event.rawY - startRawY
                    val totalDx = event.rawX - startRawX
                    val duration = System.currentTimeMillis() - downTime

                    if (!moved && !longPressSent) {
                        // одиночный тап
                        toggle()
                    } else if (!longPressSent && moved && !pinned) {
                        // проверяем свайп вверх / вниз
                        if (abs(totalDy) > 30 * density && abs(totalDy) > abs(totalDx)) {
                            if (totalDy > 0 && !expanded) toggle()
                            else if (totalDy < 0 && expanded) toggle()
                        }
                        // прилипание к левому/правому краю
                        snapToEdge(v, lp)
                    }
                    dragging = false
                    return true
                }

                MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(longPressTask)
                    dragging = false
                    return true
                }
            }
            return false
        }

        private fun snapToEdge(v: View, lp: android.view.WindowManager.LayoutParams) {
            val screenW = resources.displayMetrics.widthPixels
            val margin = (12 * density).toInt()
            val center = lp.x + v.width / 2

            if (center < screenW / 2) {
                lp.x = margin
            } else {
                lp.x = screenW - v.width - margin
            }
            // ограничим по Y
            lp.y = max(margin, lp.y)
            (context as? OverlayService)?.updateLayout(v, lp)
            Prefs.setX(context, lp.x)
            Prefs.setY(context, lp.y)
        }
    }

    fun cleanup() {
        handler.removeCallbacks(ticker)
    }

    fun isPinned() = pinned
}
