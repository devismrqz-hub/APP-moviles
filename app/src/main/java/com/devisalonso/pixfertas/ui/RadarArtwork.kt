package com.devisalonso.pixfertas.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.widget.FrameLayout
import com.devisalonso.pixfertas.R

/** Gráfico decorativo integrado en el encabezado de acceso. */
class RadarArtwork(context: Context, attrs: AttributeSet) : FrameLayout(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val lavender = context.getColor(R.color.lavender)
    private val citrus = context.getColor(R.color.citrus)
    private val peach = context.getColor(R.color.peach)

    init {
        setWillNotDraw(false)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val scale = (width / 350f).coerceAtMost(height / 171f)
        canvas.save()
        canvas.translate(width - 28f * scale, height / 2f)
        canvas.scale(scale, scale)

        paint.color = lavender
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.1f
        paint.alpha = 65
        for (radius in 28..108 step 20) {
            canvas.drawCircle(0f, 0f, radius.toFloat(), paint)
        }
        paint.alpha = 135
        canvas.drawLine(0f, 0f, -93f, -55f, paint)

        paint.style = Paint.Style.FILL
        paint.color = citrus
        canvas.drawCircle(-47f, -28f, 4.2f, paint)
        canvas.drawCircle(0f, 0f, 2.2f, paint)
        paint.color = peach
        canvas.drawCircle(-31f, 59f, 3f, paint)
        paint.color = lavender
        canvas.drawCircle(-9f, -48f, 2.3f, paint)
        canvas.restore()
    }
}
