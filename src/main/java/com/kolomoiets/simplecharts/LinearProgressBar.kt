package com.kolomoiets.simplecharts

import android.animation.ObjectAnimator
import android.animation.TimeInterpolator
import android.content.Context
import android.content.res.TypedArray
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator

/** Linear progress bar */
class LinearProgressBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = 0
): View(context, attrs, defStyle) {

    private var progress: Float = 0.5f
    private var minProgress: Float = 0f
    private var maxProgress: Float = 100f

    private var progressStrokeWidth = 20f

    private var foregroundProgressColor: Int = Color.RED
    private var backgroundProgressColor: Int = 0xffe1e1e1.toInt()

    init {
        val a: TypedArray = context.theme.obtainStyledAttributes(
            attrs,
            R.styleable.ProgressBarView,
            0, 0
        )
        try {
            backgroundProgressColor = a.getColor(R.styleable.ProgressBarView_backgroundColor, backgroundProgressColor)
            foregroundProgressColor = a.getColor(R.styleable.ProgressBarView_foregroundColor, foregroundProgressColor)

            progressStrokeWidth = a.getFloat(R.styleable.ProgressBarView_strokeWidth, progressStrokeWidth)
            progress = a.getFloat(R.styleable.ProgressBarView_progress, progress)

            minProgress = a.getFloat(R.styleable.ProgressBarView_progressMin, minProgress)
            maxProgress = a.getFloat(R.styleable.ProgressBarView_progressMax, maxProgress)
        } finally {
            a.recycle()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val defaultWidthSize = (96 * context.resources.displayMetrics.density).toInt()
        val defaultHeightSize = (48 * context.resources.displayMetrics.density).toInt()

        val width = resolveSize(defaultWidthSize, widthMeasureSpec)
        val height = resolveSize(defaultHeightSize, heightMeasureSpec)

        setMeasuredDimension(width, height)
    }

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = backgroundProgressColor
        strokeCap = Paint.Cap.ROUND
        strokeWidth = progressStrokeWidth
    }

    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = foregroundProgressColor
        strokeCap = Paint.Cap.ROUND
        strokeWidth = progressStrokeWidth
    }

    fun setProgress(value: Float) {
        progress = value.coerceIn(minProgress, maxProgress)
        invalidate()
    }

    fun getProgress(): Float = progress

    fun setMinProgress(value: Float) {
        minProgress = value
        if (progress < minProgress) {
            progress = minProgress
        }
        invalidate()
    }

    fun setMaxProgress(value: Float) {
        maxProgress = value
        if (progress > maxProgress) {
            progress = maxProgress
        }
        invalidate()
    }

    private fun playScaleXAnimation(animDuration: Int, interpolator: TimeInterpolator? = null) {
        this.pivotX = 0f

        ObjectAnimator.ofFloat(this, "scaleX", 0.1f, 1f).apply {
            duration = animDuration.toLong()
            this.interpolator = interpolator ?: LinearInterpolator()
            start()
        }
    }

    fun playStartupAnimation(animDuration: Int, interpolator: TimeInterpolator? = null) {
        ObjectAnimator.ofFloat(this, "progress", 0f, progress).apply {
            duration = animDuration.toLong() + 300
            this.interpolator = interpolator ?: LinearInterpolator()
            playScaleXAnimation(animDuration, interpolator)
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val centerY = height / 2f
        val startX = paddingStart.toFloat()
        val endX = width - paddingEnd.toFloat()
        val availableWidth = endX - startX

        // Нарисовать фон
        canvas.drawLine(startX, centerY, endX, centerY, trackPaint)

        // Если прогресс == минимум — ничего не рисуем
        if (progress <= minProgress) return

        // Вычисляем нормализованный прогресс (от 0 до 1)
        val progressRatio = (progress - minProgress) / (maxProgress - minProgress)
        val progressX = startX + availableWidth * progressRatio

        // Нарисовать прогресс
        canvas.drawLine(startX, centerY, progressX, centerY, progressPaint)
    }

}
