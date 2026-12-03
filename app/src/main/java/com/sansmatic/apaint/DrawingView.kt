package com.sansmatic.apaint

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.MotionEvent
import android.view.View

/**
 * A minimal finger-painting surface.
 *
 * One finger draws a smooth stroke; the toolbar changes colour, size and
 * eraser state. Every completed stroke is kept so undo and clear are cheap.
 */
class DrawingView(context: Context) : View(context) {

    class Stroke(val path: Path, val color: Int, val width: Float)

    private val strokes = ArrayList<Stroke>()
    private var active: Stroke? = null
    private var lastX = 0f
    private var lastY = 0f

    var brushColor: Int = Color.BLACK
    var brushSize: Float = 10f
        set(value) {
            field = value.coerceIn(2f, 80f)
        }
    var erasing: Boolean = false

    val paperColor: Int = Color.WHITE

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    init {
        setBackgroundColor(paperColor)
        isClickable = true
        isFocusable = true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(paperColor)
        for (stroke in strokes) drawStroke(canvas, stroke)
        active?.let { drawStroke(canvas, it) }
    }

    private fun drawStroke(canvas: Canvas, stroke: Stroke) {
        paint.color = stroke.color
        paint.strokeWidth = stroke.width
        canvas.drawPath(stroke.path, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                val stroke = Stroke(
                    Path(),
                    if (erasing) paperColor else brushColor,
                    if (erasing) brushSize * 3.2f else brushSize
                )
                stroke.path.moveTo(event.x, event.y)
                // A tiny segment makes a single tap visible with a round cap.
                stroke.path.lineTo(event.x + 0.1f, event.y + 0.1f)
                lastX = event.x
                lastY = event.y
                active = stroke
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val stroke = active ?: return true
                for (i in 0 until event.historySize) {
                    appendSegment(stroke, event.getHistoricalX(i), event.getHistoricalY(i))
                }
                appendSegment(stroke, event.x, event.y)
                invalidate()
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                active?.let { stroke ->
                    stroke.path.lineTo(event.x, event.y)
                    strokes.add(stroke)
                }
                active = null
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    /** Quadratic smoothing through the midpoints of successive touch samples. */
    private fun appendSegment(stroke: Stroke, x: Float, y: Float) {
        val midX = (lastX + x) / 2f
        val midY = (lastY + y) / 2f
        stroke.path.quadTo(lastX, lastY, midX, midY)
        lastX = x
        lastY = y
    }

    fun undo() {
        if (strokes.isNotEmpty()) {
            strokes.removeAt(strokes.size - 1)
            invalidate()
        }
    }

    fun clear() {
        strokes.clear()
        active = null
        invalidate()
    }

    val canUndo: Boolean
        get() = strokes.isNotEmpty()
}
