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
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class IslandView(context: Context) : FrameLayout(context) {

    private val density = resources.displayMetrics.density

    // текущие размеры (dp из Prefs)
    private var collapsedW = Prefs.getCollapsedW(context)
    private var collapsedH = Prefs.getCollapsedH(context)
    private var expandedW  = Prefs.getExpandedW(context)
    private var expandedH  = Prefs.getExpandedH(context)

    private var expanded = false
    private var pinned = Prefs.isPinned(context)

    private val timeView = TextView(context).apply {
        textSize = 16f
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        includeFontPadding = false
    }
    private val dateView = TextView(context).apply {
        textSize = 12f
        setTextColor(0xFFAAAAAA.toInt())
        gravity = Gravity.CENTER
        includeFontPadding = false
    }
    private val batteryView = TextView(context).apply {
        textSize = 13f
        setTextColor(0xFF4CD964.toInt())
        gravity = Gravity.CENTER
        includeFontPadding = false
    }

    private val content: LinearLayout
    private val resizeHandle: View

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
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 100f
            setColor(0xFF000000.toInt())
        }

        content = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding((20 * density).toInt(), 0, (20 * density).toInt(), 0)
        }

        val left = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            addView(timeView)
            addView(dateView)
        }
        val spacer = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        }
        val right = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            addView(batteryView)
        }

        content.addView(left)
        content.addView(spacer)
        content.addView(right)

        addView(content, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        // Ручка изменения размера (правый нижний угол), видна в раскрытом состоянии
        resizeHandle = View(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xFFFFFFFF.toInt())
            }
            visibility = GONE
            layoutParams = LayoutParams((14 * density).toInt(), (14 * density).toInt(), Gravity.BOTTOM or Gravity.END).apply {
                setMargins(0, 0, (8 * density).toInt(), (8 * density).toInt())
            }
        }
        addView(resizeHandle)

        dateView.visibility = GONE
        layoutParams = LayoutParams((collapsedW * density).toInt(), (collapsedH * density).toInt())
        content.setOnTouchListener(TouchHandler())
        resizeHandle.setOnTouchListener(ResizeHandler())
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
        val fromW = width.takeIf { it > 0 } ?: ((if (expand) collapsedW else expandedW) * density).toInt()
        val fromH = height.takeIf { it > 0 } ?: ((if (expand) collapsedH else expandedH) * density).toInt()
        val toW = ((if (expand) expandedW else collapsedW) * density).toInt()
        val toH = ((if (expand) expandedH else collapsedH) * density).toInt()

        dateView.visibility = if (expand) VISIBLE else GONE
        resizeHandle.visibility = if (expand) VISIBLE else GONE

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

    private inner class TouchHandler : View.OnTouchListener {
        private var startX = 0f
        private var startY = 0f
        private var startRawX = 0f
        private var startRawY = 0f
        private var moved = false
        private var longPressSent = false

        private val longPressTask = Runnable {
            if (!moved && !longPressSent) {
                longPressSent = true
                pinned = !pinned
                Prefs.setPinned(context, pinned)
                (context as? OverlayService)?.updateNotification()
            }
        }

        override fun onTouch(v: View, event: MotionEvent): Boolean {
            val lp = layoutParams as android.view.WindowManager.LayoutParams

            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = lp.x.toFloat()
                    startY = lp.y.toFloat()
                    startRawX = event.rawX
                    startRawY = event.rawY
                    moved = false
                    longPressSent = false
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
                        lp.x = (startX + dx).toInt()
                        lp.y = (startY + dy).toInt()
                        (context as? OverlayService)?.updateLayout(this@IslandView, lp)
                    }
                    return true
                }

                MotionEvent.ACTION_UP -> {
                    handler.removeCallbacks(longPressTask)
                    val totalDy = event.rawY - startRawY
                    val totalDx = event.rawX - startRawX

                    if (!moved && !longPressSent) {
                        toggle()
                    } else if (!longPressSent && moved && !pinned) {
                        if (abs(totalDy) > 30 * density && abs(totalDy) > abs(totalDx)) {
                            if (totalDy > 0 && !expanded) toggle()
                            else if (totalDy < 0 && expanded) toggle()
                        }
                        Prefs.setX(context, lp.x)
                        Prefs.setY(context, lp.y)
                    }
                    return true
                }

                MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(longPressTask)
                    return true
                }
            }
            return false
        }
    }

    private inner class ResizeHandler : View.OnTouchListener {
        private var startW = 0
        private var startH = 0
        private var startRawX = 0f
        private var startRawY = 0f

        override fun onTouch(v: View, event: MotionEvent): Boolean {
            val lp = layoutParams
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startW = lp.width
                    startH = lp.height
                    startRawX = event.rawX
                    startRawY = event.rawY
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - startRawX
                    val dy = event.rawY - startRawY
                    val minW = (100 * density).toInt()
                    val minH = (34 * density).toInt()
                    lp.width = max(minW, startW + dx.toInt())
                    lp.height = max(minH, startH + dy.toInt())
                    (context as? OverlayService)?.updateLayout(this@IslandView, lp)
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    // сохраняем размеры в dp
                    val newWdp = (lp.width / density).toInt()
                    val newHdp = (lp.height / density).toInt()
                    if (expanded) {
                        expandedW = newWdp
                        expandedH = newHdp
                        Prefs.setExpandedW(context, newWdp)
                        Prefs.setExpandedH(context, newHdp)
                    } else {
                        collapsedW = newWdp
                        collapsedH = newHdp
                        Prefs.setCollapsedW(context, newWdp)
                        Prefs.setCollapsedH(context, newHdp)
                    }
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
