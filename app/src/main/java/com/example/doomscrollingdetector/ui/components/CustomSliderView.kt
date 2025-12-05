package com.example.doomscrollingdetector.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class CustomSliderView @JvmOverloads constructor(
  context: Context,
  attrs: AttributeSet? = null
) : View(context, attrs) {

  var min = 1
  var max = 60
  var value = 10
  var onValueChange: ((Int) -> Unit)? = null

  private val barPaint = Paint().apply {
    color = Color.LTGRAY
    strokeWidth = 20f
    isAntiAlias = true
  }

  private val thumbPaint = Paint().apply {
    color = Color.DKGRAY
    isAntiAlias = true
  }

  override fun onDraw(canvas: Canvas) {
    super.onDraw(canvas)

    val barY = height / 2f
    val startX = paddingLeft.toFloat()
    val endX = width - paddingRight.toFloat()

    // draw bar
    canvas.drawLine(startX, barY, endX, barY, barPaint)

    // compute thumb position
    val ratio = (value - min).toFloat() / (max - min)
    val thumbX = startX + ratio * (endX - startX)

    // draw thumb
    canvas.drawCircle(thumbX, barY, 28f, thumbPaint)
  }

  override fun onTouchEvent(event: MotionEvent): Boolean {
    val startX = paddingLeft.toFloat()
    val endX = width - paddingRight.toFloat()

    when (event.action) {
      MotionEvent.ACTION_DOWN,
      MotionEvent.ACTION_MOVE -> {
        val clamped = event.x.coerceIn(startX, endX)

        val ratio = (clamped - startX) / (endX - startX)
        value = (min + ratio * (max - min)).toInt()

        onValueChange?.invoke(value)
        invalidate()
      }
    }

    return true
  }
}
