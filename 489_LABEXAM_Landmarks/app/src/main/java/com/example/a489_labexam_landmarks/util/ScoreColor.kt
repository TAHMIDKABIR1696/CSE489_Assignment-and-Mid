package com.example.landmarks.util

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable

object ScoreColor {
    fun color(score: Double, min: Double, max: Double): Int {
        val t = if (max > min) ((score - min) / (max - min)).coerceIn(0.0, 1.0) else 0.5
        return Color.HSVToColor(floatArrayOf((t * 120).toFloat(), 0.85f, 0.85f)) // 0=red ... 120=green
    }

    fun markerIcon(ctx: Context, score: Double, min: Double, max: Double): Drawable {
        val d = ctx.resources.displayMetrics.density
        val size = (28 * d).toInt()
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color(score, min, max))
            setStroke((2 * d).toInt(), Color.WHITE)
            setSize(size, size)
        }
    }
}