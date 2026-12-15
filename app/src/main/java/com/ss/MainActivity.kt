package com.ss

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Environment
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File

class MainActivity : Activity() {

    private var isEngineReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(48, 80, 48, 48)
            setBackgroundColor(Color.parseColor("#121212"))
        }

        val tvTitle = TextView(this).apply {
            text = "محمّل الفيديوهات"
            textSize = 24f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 40)
        }

        val etUrl = EditText(this).apply {
            hint = "ألصق رابط الفيديو هنا..."
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1E1E1E"))
            setPadding(32, 32, 32, 32)
        }

        val btnDownload = Button(this).apply {
            text = "تحميل بأعلى جودة (MP4)"
            isEnabled = false
        }

        val progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            visibility = View.GONE
            setPadding(0, 40, 0, 16)
        }

        val tvStatus = TextView(this).apply {
            text = "جاري تجهيز محرك التحميل..."
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 0)
        }

        root.addView(tvTitle)
        root.addView(etUrl)
        root.addView(btnDownload)
        root.addView(progressBar)
        root.addView(tvStatus)
        setContentView(root)

        Thread {
            try {
                YoutubeDL.getInstance().init(application)
                FFmpeg.getInstance().init(application)
                isEngineReady = true
                runOnUiThread {
                    btnDownload.isEnabled = true
                    tvStatus.text = "المحرك جاهز، ألصق الرابط للبدء"
                }
            } catch (e: Exception) {
                runOnUiThread {
                    tvStatus.text = "خطأ في التهيئة: ${e.message}"
                }
            }
        }.start()

        btnDownload.setOnClickListener {
            val url = etUrl.text.toString().trim()
            if (url.isEmpty()) {
                tvStatus.text = "الرجاء لصق رابط أولاً"
                return@setOnClickListener
            }
            if (!isEngineReady) return@setOnClickListener

            btnDownload.isEnabled = false
            progressBar.visibility = View.VISIBLE
            progressBar.progress = 0
            tvStatus.text = "جاري جلب البيانات والتحميل..."

            Thread {
                try {
                    val saveDir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        "MyVideos"
                    )
                    if (!saveDir.exists()) saveDir.mkdirs()

                    val request = YoutubeDLRequest(url).apply {
                        addOption("-f", "bestvideo[ext=mp4]+bestaudio[ext=m4a]/bestvideo+bestaudio/best")
                        addOption("--merge-output-format", "mp4")
                        addOption("--no-playlist")
                        addOption("-o", "${saveDir.absolutePath}/%(title).80s [%(id)s].%(ext)s")
                    }

                    YoutubeDL.getInstance().execute(request, null) { progress, _, line ->
                        runOnUiThread {
                            if (progress >= 0) progressBar.progress = progress.toInt()
                            tvStatus.text = line ?: "جاري التحميل..."
                        }
                    }

                    runOnUiThread {
                        btnDownload.isEnabled = true
                        progressBar.progress = 100
                        tvStatus.text = "تم التحميل! تجده في:\nDownload/MyVideos"
                    }
                } catch (e: Exception) {
                    runOnUiThread {
                        btnDownload.isEnabled = true
                        progressBar.visibility = View.GONE
                        tvStatus.text = "فشل التحميل: ${e.message}"
                    }
                }
            }.start()
        }
    }
}
