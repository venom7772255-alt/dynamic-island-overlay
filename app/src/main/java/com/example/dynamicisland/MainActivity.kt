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

class MainActivity : AppCompatActivity() {

    private lateinit var statusView: TextView
    private lateinit var sizeLabel: TextView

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

        sizeLabel = TextView(this).apply {
            text = "Ширина пилюли: ${Prefs.getSize(this@MainActivity)} dp"
            setPadding(0, 40, 0, 0)
        }

        val seek = SeekBar(this).apply {
            max = 100
            progress = Prefs.getSize(this@MainActivity)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    sizeLabel.text = "Ширина пилюли: $p dp"
                    Prefs.setSize(this@MainActivity, p)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    stopService(Intent(this@MainActivity, OverlayService::class.java))
                    val i = Intent(this@MainActivity, OverlayService::class.java)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                        startForegroundService(i) else startService(i)
                }
            })
        }

        layout.addView(title)
        layout.addView(statusView)
        layout.addView(btnPerm)
        layout.addView(btnStart)
        layout.addView(btnStop)
        layout.addView(sizeLabel)
        layout.addView(seek)

        setContentView(layout)
    }

    override fun onResume() {
        super.onResume()
        statusView.text = if (Settings.canDrawOverlays(this))
            "✅ Разрешение выдано"
        else "⚠️ Разрешение не выдано — нажми кнопку 1"
    }
}
