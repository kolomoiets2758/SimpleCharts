package com.kolomoiets.simplecharts

import android.content.Context
import android.content.res.TypedArray
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.core.graphics.toColorInt
import kotlin.math.cos
import kotlin.math.sin

/** Simple radar chart */
class SimpleRadarChart @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
): View(context, attrs, defStyleAttr) {

    /** Data wrapper for view items */
    data class ViewData(
        val label: String,
        val percent: Float
    )

    private var fillAlpha = 200
    var fillColor = "#4CAF50".toColorInt()
    var strokeColor = Color.GRAY
    var strokeWidth = 0f

    /* Lines (Web) */
    private val paintWeb = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = strokeColor
        strokeWidth = this@SimpleRadarChart.strokeWidth
        style = Paint.Style.STROKE
    }

    /* Fill */
    private val paintFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
        alpha = fillAlpha
    }

    /* Fill stroke */
    private val paintFillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.STROKE
        strokeWidth = 1f
    }

    /* Text */
    private val paintText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 24f
        textAlign = Paint.Align.CENTER
    }

    /* Marker */
    private val paintMarker = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }

    var dataList: List<ViewData> = SAMPLE_VIEW_ITEMS_DATASET
        set(value) {
            field = normalizeAndScaleDataChart(value)
            if (dataXArray.size != value.size) {
                dataXArray = FloatArray(value.size)
                dataYArray = FloatArray(value.size)
            }
            invalidate()
        }

    /** Number of intermediate lines of web */
    var gridCount = 5
        set(value) {
            field = value
            invalidate()
        }

    private var dataXArray = FloatArray(dataList.size)
    private var dataYArray = FloatArray(dataList.size)

    init {
        val a: TypedArray = context.theme.obtainStyledAttributes(
            attrs,
            R.styleable.SimpleRadarView,
            0, 0
        )

        try {
            paintWeb.apply {
                color = a.getColor(R.styleable.SimpleRadarView_android_strokeColor, color)
                strokeWidth = a.getDimensionPixelSize(R.styleable.SimpleRadarView_android_strokeWidth,(context.resources.displayMetrics.density * this.strokeWidth + 0.5f).toInt()).toFloat()
            }

            paintFill.apply {
                color = a.getColor(R.styleable.SimpleRadarView_android_fillColor, paintFill.color)
                alpha = fillAlpha
            }

            paintFillStroke.color = a.getColor(R.styleable.SimpleRadarView_fillStrokeColor, paintFill.color)
            paintMarker.color = a.getColor(R.styleable.SimpleRadarView_vertexColor, paintFill.color)

            paintText.apply {
                color = a.getColor(R.styleable.SimpleRadarView_android_textColor, color)
                textSize = a.getDimensionPixelSize(
                    R.styleable.SimpleRadarView_android_textSize,
                    paintText.textSize.toInt()
                ).toFloat()
            }
        } finally {
            a.recycle()
        }
    }

    private val webPath = Path()
    private val dataPath = Path()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val count = dataList.size
        if (count == 0) return

        val centerX = width / 2f
        val centerY = height / 2f
        val maxRadius = centerX.coerceAtMost(centerY) * 0.8f
        val angleStep = (2 * Math.PI / count)

        /* Drawing axis from center */
        for (i in 0 until count) {
            val angle = i * angleStep
            val outerX = (centerX + maxRadius * cos(angle)).toFloat()
            val outerY = (centerY + maxRadius * sin(angle)).toFloat()
            canvas.drawLine(centerX, centerY, outerX, outerY, paintWeb)
        }

        /* Drawing web */
        for (level in 1..gridCount) {
            webPath.reset()
            val radius = maxRadius * (level.toFloat() / gridCount)
            for (i in 0 until count) {
                val angle = i * angleStep
                val x = (centerX + radius * cos(angle)).toFloat()
                val y = (centerY + radius * sin(angle)).toFloat()
                if (i == 0) webPath.moveTo(x, y) else webPath.lineTo(x, y)
            }
            webPath.close()
            canvas.drawPath(webPath, paintWeb)
        }

        dataPath.reset()

        /* Filling a chart */
        for (i in 0 until count) {
            val angle = i * angleStep
            val dataRadius = maxRadius * dataList[i].percent

            val x = (centerX + dataRadius * cos(angle)).toFloat()
            val y = (centerY + dataRadius * sin(angle)).toFloat()

            dataXArray[i] = x
            dataYArray[i] = y

            if (i == 0) dataPath.moveTo(x, y) else dataPath.lineTo(x, y)
        }
        dataPath.close()

        /* Drawing filling and stroke of fill */
        canvas.drawPath(dataPath, paintFill)
        canvas.drawPath(dataPath, paintFillStroke)

        /* Drawing vertex */
        val markerRadius = 8f
        for (i in 0 until count) {
            canvas.drawCircle(dataXArray[i], dataYArray[i], markerRadius, paintMarker)
        }

        /* Drawing text with computed margins */
        val textRadius = maxRadius * 1.08f
        val extraPadding = 16f

        for (i in 0 until count) {
            val angle = i * angleStep
            val cosVal = cos(angle)
            val sinVal = sin(angle)

            var textX = (centerX + textRadius * cosVal).toFloat()
            var textY = (centerY + textRadius * sinVal).toFloat()

            when {
                cosVal > 0.1 -> {
                    paintText.textAlign = Paint.Align.LEFT
                    textX += extraPadding
                }

                cosVal < -0.1 -> {
                    paintText.textAlign = Paint.Align.RIGHT
                    textX -= extraPadding
                }

                else -> paintText.textAlign = Paint.Align.CENTER
            }

            val textHeightOffset = when {
                sinVal < -0.1 -> -paintText.descent()
                sinVal > 0.1 -> -paintText.ascent()

                else -> -((paintText.descent() + paintText.ascent()) / 2)
            }

            textY += textHeightOffset
            canvas.drawText(dataList[i].label, textX, textY, paintText)
        }
    }

    /** Scales data percentages for UI/UX */
    fun normalizeAndScaleDataChart(
        dataList: List<ViewData>,
        minRadius: Float = 0.4f
    ): List<ViewData> {
        if (dataList.isEmpty()) return emptyList()

        val maxVal = dataList.maxOf { it.percent }
        val minVal = dataList.minOf { it.percent }

        if (maxVal == minVal) {
            return dataList.map { it.copy(percent = 0.8f) }
        }

        return dataList.map { item ->
            val fraction = (item.percent - minVal) / (maxVal - minVal)
            val scaled = minRadius + (1.0f - minRadius) * fraction
            item.copy(percent = scaled.coerceIn(0.0f, 1.0f))
        }
    }

    companion object {
        val SAMPLE_VIEW_ITEMS_DATASET = listOf(
            ViewData("Item1", 0.1f),
            ViewData("Item2", 0.8f),
            ViewData("Item3", 0.3f),
            ViewData("Item4", 0.7f),
            ViewData("Item5", 0.5f),
            ViewData("Item6", 0.6f),
            ViewData("Item7", 0.2f),
            ViewData("Item8", 0.4f)
        )
    }
}