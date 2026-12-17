package com.example.dynamicisland

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat

class MainActivity : AppCompatActivity() {

    private lateinit var statusView: TextView
    private lateinit var widthLabel: TextView
    private lateinit var heightLabel: TextView
    private lateinit var pinSwitch: SwitchCompat

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(60, 200, 60, 60)
        }

        val title = TextView(this).apply {
            text = "Dynamic Island"
            textSize = 22f
        }

        statusView = TextView(this).apply {
            textSize = 14f
            setPadding(0, 30, 0, 30)
        }

        val btnPerm = Button(this).apply {
            text = "1. Разрешить поверх окон"
            setOnClickListener {
                startActivity(Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                ))
            }
        }

        val btnStart = Button(this).apply {
            text = "2. Запустить"
            setOnClickListener {
                val i = Intent(this@MainActivity, OverlayService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    startForegroundService(i) else startService(i)
            }
        }

        val btnStop = Button(this).apply {
            text = "3. Остановить"
            setOnClickListener {
                stopService(Intent(this@MainActivity, OverlayService::class.java))
            }
        }

        pinSwitch = SwitchCompat(this).apply {
            text = "Закрепить позицию"
            isChecked = Prefs.isPinned(this@MainActivity)
            setOnCheckedChangeListener { _, isChecked ->
                Prefs.setPinned(this@MainActivity, isChecked)
                restartService()
            }
        }

        widthLabel = TextView(this).apply {
            text = "Ширина: ${Prefs.getCollapsedW(this@MainActivity)} dp"
            setPadding(0, 40, 0, 0)
        }

        val widthSeek = SeekBar(this).apply {
            max = 350
            progress = Prefs.getCollapsedW(this@MainActivity)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    widthLabel.text = "Ширина: $p dp"
                    Prefs.setCollapsedW(this@MainActivity, p)
                    Prefs.setExpandedW(this@MainActivity, p + 100)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    restartService()
                }
            })
        }

        heightLabel = TextView(this).apply {
            text = "Высота: ${Prefs.getCollapsedH(this@MainActivity)} dp"
            setPadding(0, 20, 0, 0)
        }

        val heightSeek = SeekBar(this).apply {
            max = 120
            progress = Prefs.getCollapsedH(this@MainActivity)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    heightLabel.text = "Высота: $p dp"
                    Prefs.setCollapsedH(this@MainActivity, p)
                    Prefs.setExpandedH(this@MainActivity, p + 40)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    restartService()
                }
            })
        }

        val help = TextView(this).apply {
            text = "Жесты: тап — развернуть/свернуть; свайп вниз/вверх — раскрыть/свернуть; перетаскивание — двигать (в любое место, включая строку состояния); долгий тап — закрепить/открепить; в раскрытом состоянии — тяни белый уголок в правом нижнем углу, чтобы менять размер."
            textSize = 12f
            setPadding(0, 40, 0, 0)
        }

        layout.addView(title)
        layout.addView(statusView)
        layout.addView(btnPerm)
        layout.addView(btnStart)
        layout.addView(btnStop)
        layout.addView(pinSwitch)
        layout.addView(widthLabel)
        layout.addView(widthSeek)
        layout.addView(heightLabel)
        layout.addView(heightSeek)
        layout.addView(help)

        setContentView(layout)
    }

    private fun restartService() {
        stopService(Intent(this, OverlayService::class.java))
        val i = Intent(this, OverlayService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            startForegroundService(i) else startService(i)
    }

    override fun onResume() {
        super.onResume()
        statusView.text = if (Settings.canDrawOverlays(this))
            "Разрешение выдано"
        else "Разрешение не выдано — нажми кнопку 1"
        pinSwitch.isChecked = Prefs.isPinned(this)
    }
}
