package com.example.ui.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class OrbitMenuOrbView @JvmOverloads constructor(
  context: Context,
  attrs: AttributeSet? = null,
  defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

  private val density = resources.displayMetrics.density
  private var angleRad = 0f
  private var lastFrameMs = 0L
  private var isAnimating = true
  private var isAttached = false

  private val whiteFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.WHITE
    style = Paint.Style.FILL
  }

  private val whiteStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.WHITE
    style = Paint.Style.STROKE
    strokeWidth = 1.6f * density
    strokeCap = Paint.Cap.ROUND
  }

  private val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.argb(54, 255, 255, 255)
    style = Paint.Style.STROKE
    strokeWidth = 1.1f * density
  }

  private val blackStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.BLACK
    style = Paint.Style.STROKE
    strokeWidth = 1.6f * density
    strokeCap = Paint.Cap.ROUND
  }

  private val blackFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.BLACK
    style = Paint.Style.FILL
  }

  override fun onAttachedToWindow() {
    super.onAttachedToWindow()
    isAttached = true
    lastFrameMs = 0L
    if (isAnimating) {
      postInvalidateOnAnimation()
    }
  }

  override fun onDetachedFromWindow() {
    isAttached = false
    super.onDetachedFromWindow()
  }

  fun setAnimating(animating: Boolean) {
    isAnimating = animating
    lastFrameMs = 0L
    if (animating && isAttached) {
      postInvalidateOnAnimation()
    }
  }

  override fun onDraw(canvas: Canvas) {
    super.onDraw(canvas)
    val w = width.toFloat()
    val h = height.toFloat()
    if (w <= 0f || h <= 0f) return

    val nowMs = SystemClock.uptimeMillis()
    if (isAnimating && lastFrameMs != 0L) {
      val dtSec = ((nowMs - lastFrameMs) / 1000f).coerceIn(0f, 0.05f)
      angleRad = (angleRad + 0.58f * dtSec) % (2f * PI.toFloat())
    }
    lastFrameMs = nowMs

    val cx = w * 0.5f
    val cy = h * 0.5f
    val minDim = min(w, h)
    val orbitRadius = minDim * 0.36f
    val coreRadius = orbitRadius * 0.45f
    val dotRadius = orbitRadius * 0.075f

    canvas.drawCircle(cx, cy, orbitRadius, guidePaint)

    val dotCount = 6
    val step = (2.0 * PI / dotCount).toFloat()
    for (i in 0 until dotCount) {
      val a = angleRad + i * step
      val cosA = cos(a)
      val sinA = sin(a)
      val sx = cx + coreRadius * 0.92f * cosA
      val sy = cy + coreRadius * 0.92f * sinA
      val ex = cx + orbitRadius * cosA
      val ey = cy + orbitRadius * sinA
      canvas.drawLine(sx, sy, ex, ey, whiteStrokePaint)
      canvas.drawCircle(ex, ey, dotRadius, whiteFillPaint)
    }

    canvas.drawCircle(cx, cy, coreRadius, whiteFillPaint)
    val innerRing = coreRadius * 0.52f
    canvas.drawCircle(cx, cy, innerRing, blackStrokePaint)
    for (i in 0..1) {
      val a = angleRad + i * PI.toFloat()
      canvas.drawLine(
        cx + innerRing * cos(a),
        cy + innerRing * sin(a),
        cx + coreRadius * 0.84f * cos(a),
        cy + coreRadius * 0.84f * sin(a),
        blackStrokePaint,
      )
    }
    canvas.drawCircle(cx, cy, coreRadius * 0.14f, blackFillPaint)

    if (isAnimating && isAttached) {
      postInvalidateOnAnimation()
    }
  }
}
