package com.kolomoiets.simplecharts

import android.animation.ObjectAnimator
import android.animation.TimeInterpolator
import android.content.Context
import android.content.res.TypedArray
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.LinearInterpolator

/** Ring progress chart */
open class RingProgressChart(context: Context, attrs: AttributeSet): View(context, attrs) {
    private var guideLine = true
    private var guideLineLength = 100f

    var progress: Float = 50f
        set(value) {
            updateOval()
            refreshTheLayout()
            field = value
        }
    private var fgRingColor: Int = Color.RED
    var startupAnimation: Boolean = false

    private var bgRingColor: Int = 0xffe1e1e1.toInt()

    private var strokeWidth: Float = 21f
    private var startAngle: Float
    private var sweepAngle: Float

    private var shader: LinearGradient? = null

    private var oval: RectF? = null
    private var mPaint: Paint = Paint()

    private var animator: ObjectAnimator? = null

    init {
        val a: TypedArray = context.theme.obtainStyledAttributes(
            attrs,
            R.styleable.RingProgressView,
            0, 0
        )

        try {
            guideLine = a.getBoolean(R.styleable.RingProgressView_guideLineEnabled, guideLine)
            guideLineLength = a.getFloat(R.styleable.RingProgressView_guideLineLength, guideLineLength)

            bgRingColor = a.getColor(R.styleable.RingProgressView_backgroundColor, bgRingColor)
            fgRingColor = a.getColor(R.styleable.RingProgressView_foregroundColor, Color.RED)

            progress = a.getFloat(R.styleable.RingProgressView_progress, progress)

            startAngle = a.getFloat(R.styleable.RingProgressView_startAngle, 0f) + 270
            strokeWidth = a.getDimensionPixelSize(R.styleable.RingProgressView_strokeWidth,
                (context.resources.displayMetrics.density * strokeWidth + 0.5f).toInt()).toFloat()
            sweepAngle = a.getFloat(R.styleable.RingProgressView_sweepAngle, 360f)
        } finally {
            a.recycle()
        }

        init()
    }

    private fun init() {
        mPaint.isAntiAlias = true
        mPaint.style = Paint.Style.STROKE
        mPaint.strokeWidth = strokeWidth
        mPaint.strokeCap = Paint.Cap.ROUND
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val defaultWidthSize = (96 * context.resources.displayMetrics.density).toInt()
        val defaultHeightSize = (96 * context.resources.displayMetrics.density).toInt()

        val width = resolveSize(defaultWidthSize, widthMeasureSpec)
        val height = resolveSize(defaultHeightSize, heightMeasureSpec)

        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Рисуем линию ориентир поворота окружности (Ориентир)
        if (guideLine){
            val guidePaint = Paint()
            guidePaint.shader = null
            guidePaint.color = Color.RED
            guidePaint.strokeWidth = 5f
            val (endDirectionX, endDirectionY) = calculateEndPoint(oval!!.centerX(), oval!!.centerY(), guideLineLength, startAngle)

            canvas.drawLine(oval!!.centerX(), oval!!.centerY(),endDirectionX,endDirectionY, guidePaint)

        }

        // Отрисовка фонового кольца
         mPaint.shader = null
         mPaint.color = bgRingColor
         canvas.drawArc(oval!!, startAngle, sweepAngle, false, mPaint)

        mPaint.shader = shader
        canvas.drawArc(oval!!, startAngle, progress * (sweepAngle / 100f), false, mPaint)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)

        updateOval()

        shader = LinearGradient(
            oval!!.left, oval!!.top,
            oval!!.left, oval!!.bottom, fgRingColor, fgRingColor, Shader.TileMode.MIRROR
        )

        startupAnimate()
    }

    // Возвращает толщину кольца
    fun getStrokeWidth(): Float {
        return strokeWidth
    }

    // Устанавливает толщину кольца
    fun setStrokeWidth(mStrokeWidth: Float) {
        strokeWidth = mStrokeWidth
        mPaint.strokeWidth = mStrokeWidth
        updateOval()
        refreshTheLayout()
    }

    private fun updateOval() {
        val xp = paddingLeft + paddingRight
        val yp = paddingBottom + paddingTop
        oval = RectF(
            (paddingLeft + strokeWidth),
            (paddingTop + strokeWidth),
            (paddingLeft + (width - xp) - strokeWidth),
            (paddingTop + (height - yp) - strokeWidth)
        )
    }

    // Обновляет view
    fun refreshTheLayout() {
        invalidate()
        requestLayout()
    }

    // Возвращает начальный угол
    fun getStartAngle(): Float {
        return startAngle
    }

    // Устанавливает начальный угол
    fun setStartAngle(mStartAngle: Float) {
        startAngle = mStartAngle + 270
        refreshTheLayout()
    }

    // Возвращает угол разреза
    fun getSweepAngle(): Float {
        return sweepAngle
    }

    // Устанавливает угол разреза
    fun setSweepAngle(sweepAngle: Float) {
        this.sweepAngle = sweepAngle
        refreshTheLayout()
    }

    // Запускает стартовую анимацию
    private fun startupAnimate() {
        if (startupAnimation) {
            startupAnimate(400, AccelerateDecelerateInterpolator())
        }
    }

    private fun startupAnimate(durationOneCircle: Int, interpolator: TimeInterpolator?) {
        animator = ObjectAnimator.ofFloat(this, "strokeWidth", 0f, strokeWidth)
        if (interpolator != null) animator?.interpolator = interpolator

        animator?.duration = durationOneCircle.toLong()
        animator?.start()
    }

    fun playFillingAnimation(animDuration: Int, interpolator: TimeInterpolator? = null) {
        animator = ObjectAnimator.ofFloat(this, "progress", 0f, progress).apply {
            duration = animDuration.toLong() + 300
            this.interpolator = interpolator ?: LinearInterpolator()
            startupAnimate(animDuration , interpolator)
            start()
        }
    }

    private fun calculateEndPoint(x0: Float, y0: Float, length: Float, angleInDegrees: Float): Pair<Float, Float> {
        val angleInRadians = Math.toRadians(angleInDegrees.toDouble())
        val x1 = x0 + length * Math.cos(angleInRadians).toFloat()
        val y1 = y0 + length * Math.sin(angleInRadians).toFloat()
        return Pair(x1, y1)
    }
}
