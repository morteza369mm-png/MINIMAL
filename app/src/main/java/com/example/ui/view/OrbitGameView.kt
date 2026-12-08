package com.example.ui.view

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import com.example.game.GamePhase
import com.example.game.OrbitEvent
import com.example.game.OrbitGameEngine
import com.example.game.OrbitGeometry
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class OrbitGameView @JvmOverloads constructor(
  context: Context,
  attrs: AttributeSet? = null,
  defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr), Choreographer.FrameCallback {

  interface Listener {
    fun onShotFired()
    fun onDotAttached(newScore: Int, milestoneShift: Boolean)
    fun onCollision(finalScore: Int)
    fun onGameOver(finalScore: Int)
  }

  private var engine: OrbitGameEngine = OrbitGameEngine()
  private var listener: Listener? = null

  private val density = resources.displayMetrics.density
  private var isLoopRunning = false
  private var isViewAttached = false
  private var lastFrameNanos = 0L

  private val whiteFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.WHITE
    style = Paint.Style.FILL
  }

  private val whiteStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.WHITE
    style = Paint.Style.STROKE
    strokeCap = Paint.Cap.ROUND
    strokeWidth = 2f * density
  }

  private val blackFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.BLACK
    style = Paint.Style.FILL
  }

  private val blackStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.BLACK
    style = Paint.Style.STROKE
    strokeCap = Paint.Cap.ROUND
    strokeWidth = 2.2f * density
  }

  private val guideRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.argb(46, 255, 255, 255)
    style = Paint.Style.STROKE
    strokeWidth = 1.2f * density
  }

  private val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.argb(110, 255, 255, 255)
    style = Paint.Style.STROKE
    strokeCap = Paint.Cap.ROUND
    strokeWidth = 2f * density
  }

  private val pulseRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.WHITE
    style = Paint.Style.STROKE
    strokeWidth = 2f * density
  }

  private val shooterHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.argb(72, 255, 255, 255)
    style = Paint.Style.STROKE
    strokeWidth = 1.2f * density
  }

  fun bindEngine(externalEngine: OrbitGameEngine) {
    engine = externalEngine
    if (width > 0 && height > 0) {
      engine.updateGeometry(OrbitGeometry.fromSize(width.toFloat(), height.toFloat()))
    }
    syncWithEngine()
  }

  fun syncWithEngine() {
    lastFrameNanos = 0L
    startLoopIfReady()
    invalidate()
  }

  fun setListener(listener: Listener?) {
    this.listener = listener
  }

  fun startNewGame() {
    engine.reset()
    lastFrameNanos = 0L
    startLoopIfReady()
    invalidate()
  }

  fun pauseGame() {
    engine.pause()
    stopLoop()
    invalidate()
  }

  fun resumeGame() {
    engine.resume()
    lastFrameNanos = 0L
    startLoopIfReady()
    invalidate()
  }

  fun setActive(active: Boolean) {
    if (active) {
      lastFrameNanos = 0L
      startLoopIfReady()
    } else {
      stopLoop()
    }
  }

  fun currentPhase(): GamePhase = engine.phase

  override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
    super.onSizeChanged(w, h, oldw, oldh)
    engine.updateGeometry(OrbitGeometry.fromSize(w.toFloat(), h.toFloat()))
  }

  override fun onAttachedToWindow() {
    super.onAttachedToWindow()
    isViewAttached = true
    startLoopIfReady()
  }

  override fun onDetachedFromWindow() {
    isViewAttached = false
    stopLoop()
    super.onDetachedFromWindow()
  }

  private fun startLoopIfReady() {
    if (isViewAttached && !isLoopRunning && engine.phase != GamePhase.PAUSED && engine.phase != GamePhase.GAME_OVER) {
      isLoopRunning = true
      lastFrameNanos = 0L
      Choreographer.getInstance().postFrameCallback(this)
    }
  }

  private fun stopLoop() {
    if (isLoopRunning) {
      isLoopRunning = false
      Choreographer.getInstance().removeFrameCallback(this)
    }
  }

  override fun doFrame(frameTimeNanos: Long) {
    if (!isLoopRunning) return

    if (lastFrameNanos == 0L) {
      lastFrameNanos = frameTimeNanos
      Choreographer.getInstance().postFrameCallback(this)
      return
    }

    val dtSec = (frameTimeNanos - lastFrameNanos) / 1_000_000_000f
    lastFrameNanos = frameTimeNanos

    val events = engine.step(dtSec)
    dispatchEvents(events)
    invalidate()

    if (engine.phase == GamePhase.PAUSED || engine.phase == GamePhase.GAME_OVER) {
      stopLoop()
    } else {
      Choreographer.getInstance().postFrameCallback(this)
    }
  }

  @SuppressLint("ClickableViewAccessibility")
  override fun onTouchEvent(event: MotionEvent): Boolean {
    if (event.actionMasked == MotionEvent.ACTION_DOWN) {
      if (engine.phase == GamePhase.PLAYING) {
        val events = engine.shoot()
        dispatchEvents(events)
        performClick()
        invalidate()
        return true
      }
    }
    return super.onTouchEvent(event)
  }

  override fun performClick(): Boolean {
    return super.performClick()
  }

  private fun dispatchEvents(events: List<OrbitEvent>) {
    for (event in events) {
      when (event) {
        is OrbitEvent.ShotFired -> listener?.onShotFired()
        is OrbitEvent.DotAttached -> listener?.onDotAttached(event.newScore, event.milestoneShift)
        is OrbitEvent.Collision -> listener?.onCollision(event.finalScore)
        is OrbitEvent.GameOver -> listener?.onGameOver(event.finalScore)
      }
    }
  }

  override fun onDraw(canvas: Canvas) {
    super.onDraw(canvas)
    canvas.drawColor(Color.BLACK)

    val g = engine.geometry
    if (g.width <= 0f || g.height <= 0f) return

    canvas.save()

    // Subtle micro-shake on collision
    if (engine.phase == GamePhase.COLLISION_FLASH) {
      val p = engine.collisionFlashProgress
      val damping = (1f - p).coerceAtLeast(0f)
      val amplitude = g.dotRadius * 0.55f * damping
      val dx = sin(p * 46f) * amplitude
      val dy = cos(p * 39f) * amplitude * 0.6f
      canvas.translate(dx, dy)
    }

    // 1. Minimalist orbit path guide ring
    canvas.drawCircle(g.centerX, g.centerY, g.orbitRadius, guideRingPaint)

    // 2. Milestone direction-shift expanding pulse ring
    if (engine.milestonePulseProgress < 1f) {
      val mp = engine.milestonePulseProgress
      val radius = g.coreRadius + (g.orbitRadius * 1.32f - g.coreRadius) * mp
      pulseRingPaint.alpha = ((1f - mp) * 200f).toInt().coerceIn(0, 255)
      pulseRingPaint.strokeWidth = (2.2f * (1f - mp * 0.5f)) * density
      canvas.drawCircle(g.centerX, g.centerY, radius, pulseRingPaint)
    }

    // 3. Attached dots + radial tethers
    val collisionId = engine.collisionSnapshot?.collidingAttachedDotId
    for (dot in engine.attachedDots) {
      val worldAngle = engine.circleAngleRad + dot.relativeAngleRad
      val cosA = cos(worldAngle)
      val sinA = sin(worldAngle)

      val startX = g.centerX + g.coreRadius * 0.92f * cosA
      val startY = g.centerY + g.coreRadius * 0.92f * sinA
      val endX = g.centerX + g.orbitRadius * cosA
      val endY = g.centerY + g.orbitRadius * sinA

      whiteStrokePaint.strokeWidth = (1.8f * density)
      canvas.drawLine(startX, startY, endX, endY, whiteStrokePaint)

      val scale = if (dot.attachProgress < 1f) {
        1f + sin(dot.attachProgress * PI).toFloat() * 0.35f
      } else {
        1f
      }
      canvas.drawCircle(endX, endY, g.dotRadius * scale, whiteFillPaint)

      if (dot.id == collisionId &&
        (engine.phase == GamePhase.COLLISION_FLASH || engine.phase == GamePhase.GAME_OVER)
      ) {
        pulseRingPaint.alpha = 230
        pulseRingPaint.strokeWidth = 1.6f * density
        canvas.drawCircle(endX, endY, g.dotRadius * 1.65f, pulseRingPaint)
      }
    }

    // 4. Central rotating large white circle
    val coreScale = if (engine.corePulseProgress < 1f) {
      1f + sin(engine.corePulseProgress * PI).toFloat() * 0.055f
    } else {
      1f
    }
    val scaledCoreRadius = g.coreRadius * coreScale
    canvas.drawCircle(g.centerX, g.centerY, scaledCoreRadius, whiteFillPaint)

    // Minimalist rotating black center geometry so rotation is visible even at score 0
    val innerRingRadius = scaledCoreRadius * 0.54f
    blackStrokePaint.strokeWidth = 1.8f * density
    canvas.drawCircle(g.centerX, g.centerY, innerRingRadius, blackStrokePaint)

    for (i in 0..1) {
      val notchAngle = engine.circleAngleRad + (i * PI.toFloat())
      val nStart = innerRingRadius
      val nEnd = scaledCoreRadius * 0.84f
      canvas.drawLine(
        g.centerX + nStart * cos(notchAngle),
        g.centerY + nStart * sin(notchAngle),
        g.centerX + nEnd * cos(notchAngle),
        g.centerY + nEnd * sin(notchAngle),
        blackStrokePaint,
      )
    }
    canvas.drawCircle(g.centerX, g.centerY, scaledCoreRadius * 0.14f, blackFillPaint)

    // 5. Flying dots in motion
    for (flying in engine.flyingDots) {
      trailPaint.strokeWidth = g.dotRadius * 0.75f
      canvas.drawLine(
        g.centerX,
        flying.y,
        g.centerX,
        (flying.y + g.dotRadius * 2.1f).coerceAtMost(g.shooterY),
        trailPaint,
      )
      canvas.drawCircle(g.centerX, flying.y, g.dotRadius, whiteFillPaint)
    }

    // 6. Bottom shooting dot (ready indicator)
    if (engine.phase == GamePhase.PLAYING || engine.phase == GamePhase.PAUSED) {
      val reloadScale = 0.35f + 0.65f * engine.shooterReloadProgress
      canvas.drawCircle(g.centerX, g.shooterY, g.dotRadius * 1.55f, shooterHaloPaint)
      canvas.drawCircle(g.centerX, g.shooterY, g.dotRadius * reloadScale, whiteFillPaint)
    }

    // 7. Collision impact shockwave
    val snapshot = engine.collisionSnapshot
    if (snapshot != null &&
      (engine.phase == GamePhase.COLLISION_FLASH || engine.phase == GamePhase.GAME_OVER)
    ) {
      val p = engine.collisionFlashProgress
      val waveRadius = g.dotRadius * (1.2f + p * 3.6f)
      pulseRingPaint.alpha = ((1f - p) * 255f).toInt().coerceIn(0, 255)
      pulseRingPaint.strokeWidth = (2.4f * (1f - p * 0.5f)) * density
      canvas.drawCircle(snapshot.impactPoint.x, snapshot.impactPoint.y, waveRadius, pulseRingPaint)
    }

    canvas.restore()
  }
}
