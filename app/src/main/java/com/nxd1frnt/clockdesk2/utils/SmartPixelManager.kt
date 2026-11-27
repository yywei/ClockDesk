package com.nxd1frnt.clockdesk2.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.drawable.PaintDrawable
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import java.util.Calendar

class SmartPixelManager(
    private val context: Context,
    private val overlayView: View,
    private val timeoutMs: Long = 5000L // Время до активации (например, 5 сек)
) {
    private val handler = Handler(Looper.getMainLooper())
    private var isActive = false
    private var isEnabled = true
    private val prefs = context.getSharedPreferences("ClockDeskPrefs", Context.MODE_PRIVATE)
    private var lastInteractionAt = 0L

    // Таймер для активации эффекта
    private val activationRunnable = Runnable {
        if (isWithinSchedule()) enableEffect()
    }

    /**
     * Пока задано расписание, экран может простаивать часами — этот тик
     * включает эффект при входе в окно и выключает при выходе из него.
     */
    private val windowTick = object : Runnable {
        override fun run() {
            if (!isEnabled) return
            if (!isWithinSchedule()) {
                if (isActive) disableEffect()
            } else if (!isActive && System.currentTimeMillis() - lastInteractionAt >= timeoutMs) {
                enableEffect()
            }
            handler.postDelayed(this, WINDOW_TICK_MS)
        }
    }

    private fun isWithinSchedule(): Boolean = isWithinSchedule(prefs)

    var intensity: Int = DEFAULT_INTENSITY
        private set

    init {
        try {
            val prefs = context.getSharedPreferences("ClockDeskPrefs", Context.MODE_PRIVATE)
            intensity = prefs.getInt(PREF_KEY_INTENSITY, DEFAULT_INTENSITY).coerceIn(10, 90)
        } catch (e: Exception) {
            intensity = DEFAULT_INTENSITY
        }
        setupPattern()
    }

    fun setIntensity(newIntensity: Int) {
        val clamped = newIntensity.coerceIn(10, 90)
        if (intensity != clamped) {
            intensity = clamped
            setupPattern()
        }
    }

    private fun setupPattern() {
        val shader = createPatternShader(intensity, blockSize = 2)
        val drawable = PaintDrawable().apply {
            paint.shader = shader
        }
        overlayView.background = drawable

        overlayView.isClickable = false
        overlayView.isFocusable = false
    }

    companion object {
        const val PREF_KEY_INTENSITY = "smart_pixels_intensity"
        const val DEFAULT_INTENSITY = 50

        const val PREF_KEY_SCHEDULE_ENABLED = "smart_pixels_schedule_enabled"
        const val PREF_KEY_SCHEDULE_START = "smart_pixels_schedule_start"
        const val PREF_KEY_SCHEDULE_END = "smart_pixels_schedule_end"
        const val DEFAULT_SCHEDULE_START = 22 * 60      // 22:00
        const val DEFAULT_SCHEDULE_END = 7 * 60         // 07:00

        /** How often the schedule boundary is re-evaluated while idle. */
        private const val WINDOW_TICK_MS = 15_000L

        /** True when smart pixels are allowed right now (no schedule => always). */
        fun isWithinSchedule(prefs: android.content.SharedPreferences, now: Calendar = Calendar.getInstance()): Boolean {
            if (!prefs.getBoolean(PREF_KEY_SCHEDULE_ENABLED, false)) return true
            val start = prefs.getInt(PREF_KEY_SCHEDULE_START, DEFAULT_SCHEDULE_START)
            val end = prefs.getInt(PREF_KEY_SCHEDULE_END, DEFAULT_SCHEDULE_END)
            if (start == end) return true
            val minuteOfDay = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            return if (start < end) {
                minuteOfDay in start until end
            } else {
                minuteOfDay >= start || minuteOfDay < end    // window crosses midnight
            }
        }

        val BAYER_4X4 = intArrayOf(
             0,  8,  2, 10,
            12,  4, 14,  6,
             3, 11,  1,  9,
            15,  7, 13,  5
        )

        fun createPatternBitmap(intensityPercent: Int, blockSize: Int = 2): Bitmap {
            val clamped = intensityPercent.coerceIn(5, 95)
            val blackCells = Math.round((clamped * 16f) / 100f).coerceIn(1, 15)
            val patternDimension = 4 * blockSize

            val bitmap = Bitmap.createBitmap(patternDimension, patternDimension, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val paint = Paint().apply {
                color = Color.BLACK
                alpha = 255
            }

            for (y in 0 until 4) {
                for (x in 0 until 4) {
                    val threshold = BAYER_4X4[y * 4 + x]
                    if (threshold < blackCells) {
                        val left = (x * blockSize).toFloat()
                        val top = (y * blockSize).toFloat()
                        canvas.drawRect(left, top, left + blockSize, top + blockSize, paint)
                    }
                }
            }
            return bitmap
        }

        fun createPatternShader(intensityPercent: Int, blockSize: Int = 2): BitmapShader {
            val bitmap = createPatternBitmap(intensityPercent, blockSize)
            return BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        }
    }

    fun onUserInteraction() {
        if (!isEnabled) return

        lastInteractionAt = System.currentTimeMillis()

        if (isActive) {
            disableEffect()
        }

        handler.removeCallbacks(activationRunnable)
        handler.postDelayed(activationRunnable, timeoutMs)
    }

    fun start() {
        isEnabled = true
        handler.removeCallbacks(windowTick)
        handler.postDelayed(windowTick, WINDOW_TICK_MS)
        onUserInteraction()
    }

    fun stop() {
        isEnabled = false
        handler.removeCallbacks(activationRunnable)
        handler.removeCallbacks(windowTick)
        disableEffect()
    }

    private fun enableEffect() {
        if (isActive) return
        isActive = true

        overlayView.visibility = View.VISIBLE
        overlayView.animate()
            .alpha(1f)
            .setDuration(1000)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    private fun disableEffect() {
        isActive = false
        overlayView.animate()
            .alpha(0f)
            .setDuration(300)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction {
                overlayView.visibility = View.GONE
            }
            .start()
    }
}