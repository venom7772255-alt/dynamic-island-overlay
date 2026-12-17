package com.example.dynamicisland

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var island: IslandView? = null

    override fun onCreate() {
        super.onCreate()
        startForeground(1, buildNotification())
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        addOverlay()
    }

    private fun buildNotification(): Notification {
        val chId = "island_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(chId, "Dynamic Island", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(ch)
        }

        val openIntent = Intent(this, MainActivity::class.java)
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        else PendingIntent.FLAG_UPDATE_CURRENT
        val pi = PendingIntent.getActivity(this, 0, openIntent, flags)

        val pinIntent = Intent(this, OverlayService::class.java).apply {
            action = ACTION_TOGGLE_PIN
        }
        val pinPi = PendingIntent.getService(this, 1, pinIntent, flags)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            Notification.Builder(this, chId)
        else @Suppress("DEPRECATION") Notification.Builder(this)

        val pinned = Prefs.isPinned(this)
        return builder
            .setContentTitle("Dynamic Island активен")
            .setContentText(if (pinned) "Закреплено" else "Тапни, чтобы развернуть")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pi)
            .addAction(
                Notification.Action.Builder(
                    null,
                    if (pinned) "Открепить" else "Закрепить",
                    pinPi
                ).build()
            )
            .build()
    }

    fun updateNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(1, buildNotification())
    }

    private fun addOverlay() {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

        val density = resources.displayMetrics.density
        val screenW = resources.displayMetrics.widthPixels
        val initialW = (200 * density).toInt()
        val initialH = (40 * density).toInt()

        var x = Prefs.getX(this)
        if (x == Int.MIN_VALUE) {
            x = (screenW - initialW) / 2
        }
        val y = Prefs.getY(this)

        val params = WindowManager.LayoutParams(
            initialW,
            initialH,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            // TOP + START = координаты в пикселях от левого верхнего угла,
            // включая строку состояния (можно тащить хоть на y=0 и выше)
            gravity = Gravity.TOP or Gravity.START
            this.x = x
            this.y = y
        }

        island = IslandView(this)
        windowManager.addView(island, params)
    }

    fun updateLayout(v: View, lp: WindowManager.LayoutParams) {
        runCatching { windowManager.updateViewLayout(v, lp) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_TOGGLE_PIN) {
            val newPinned = !Prefs.isPinned(this)
            Prefs.setPinned(this, newPinned)
            island?.let { runCatching { windowManager.removeView(it) } }
            island = null
            addOverlay()
            updateNotification()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        island?.let { runCatching { windowManager.removeView(it) } }
        island?.cleanup()
        island = null
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_TOGGLE_PIN = "com.example.dynamicisland.TOGGLE_PIN"
    }
}
