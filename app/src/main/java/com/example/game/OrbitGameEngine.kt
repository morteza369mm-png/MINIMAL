package com.example.game

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

data class Vec2(val x: Float, val y: Float)

data class OrbitGeometry(
  val width: Float,
  val height: Float,
  val centerX: Float,
  val centerY: Float,
  val coreRadius: Float,
  val orbitRadius: Float,
  val dotRadius: Float,
  val shooterY: Float,
  val launchSpeedPxPerSec: Float,
) {
  val attachTargetY: Float
    get() = centerY + orbitRadius

  companion object {
    fun fromSize(width: Float, height: Float): OrbitGeometry {
      if (width <= 0f || height <= 0f) {
        return OrbitGeometry(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
      }
      val minDim = min(width, height)
      val centerX = width * 0.5f
      val centerY = height * 0.41f
      val orbitRadius = min(minDim * 0.28f, height * 0.24f)
      val coreRadius = orbitRadius * 0.47f
      val dotRadius = orbitRadius * 0.062f
      val shooterY = (height * 0.84f).coerceIn(
        minimumValue = centerY + orbitRadius + dotRadius * 4.5f,
        maximumValue = (height - dotRadius * 3.5f).coerceAtLeast(centerY + orbitRadius + dotRadius * 2f),
      )
      val travelDistance = (shooterY - (centerY + orbitRadius)).coerceAtLeast(1f)
      val launchSpeed = travelDistance / 0.145f
      return OrbitGeometry(
        width = width,
        height = height,
        centerX = centerX,
        centerY = centerY,
        coreRadius = coreRadius,
        orbitRadius = orbitRadius,
        dotRadius = dotRadius,
        shooterY = shooterY,
        launchSpeedPxPerSec = launchSpeed,
      )
    }
  }
}

data class AttachedDot(
  val id: Int,
  val relativeAngleRad: Float,
  val attachProgress: Float = 1f,
)

data class FlyingDot(
  val id: Int,
  val y: Float,
)

enum class GamePhase {
  PLAYING,
  PAUSED,
  COLLISION_FLASH,
  GAME_OVER,
}

sealed interface OrbitEvent {
  data object ShotFired : OrbitEvent
  data class DotAttached(val newScore: Int, val milestoneShift: Boolean) : OrbitEvent
  data class Collision(val finalScore: Int) : OrbitEvent
  data class GameOver(val finalScore: Int) : OrbitEvent
}

data class CollisionSnapshot(
  val impactPoint: Vec2,
  val collidingAttachedDotId: Int,
)

class OrbitGameEngine {

  companion object {
    const val BOTTOM_ANGLE_RAD: Float = (PI / 2.0).toFloat()
    private const val TWO_PI: Float = (PI * 2.0).toFloat()
    private const val COLLISION_FLASH_DURATION_SEC: Float = 0.42f
    private const val ATTACH_ANIM_DURATION_SEC: Float = 0.16f
    private const val CORE_PULSE_DURATION_SEC: Float = 0.14f
    private const val MILESTONE_PULSE_DURATION_SEC: Float = 0.36f
    private const val HITBOX_FORGIVENESS: Float = 0.93f

    fun normalizeAngle(angleRad: Float): Float {
      var a = angleRad % TWO_PI
      if (a < 0f) a += TWO_PI
      return a
    }

    fun baseAngularSpeedForScore(score: Int): Float {
      return 1.22f + min(score * 0.054f, 2.28f)
    }
  }

  var geometry: OrbitGeometry = OrbitGeometry.fromSize(0f, 0f)
    private set

  var phase: GamePhase = GamePhase.PLAYING
    private set

  var score: Int = 0
    private set

  var circleAngleRad: Float = 0f
    private set

  var targetDirection: Float = 1f
    private set

  var currentAngularVelocity: Float = baseAngularSpeedForScore(0)
    private set

  var corePulseProgress: Float = 1f
    private set

  var milestonePulseProgress: Float = 1f
    private set

  var shooterReloadProgress: Float = 1f
    private set

  var collisionFlashProgress: Float = 0f
    private set

  var collisionSnapshot: CollisionSnapshot? = null
    private set

  private val _attachedDots = mutableListOf<AttachedDot>()
  val attachedDots: List<AttachedDot>
    get() = _attachedDots

  private val _flyingDots = mutableListOf<FlyingDot>()
  val flyingDots: List<FlyingDot>
    get() = _flyingDots

  private var nextDotId: Int = 1
  private var elapsedPlaySec: Float = 0f
  private var collisionFlashElapsed: Float = 0f

  fun updateGeometry(newGeometry: OrbitGeometry) {
    val prev = geometry
    geometry = newGeometry
    if (prev.height > 0f && prev.attachTargetY < prev.shooterY && newGeometry.height > 0f) {
      val prevSpan = (prev.shooterY - prev.attachTargetY).coerceAtLeast(1f)
      val newSpan = (newGeometry.shooterY - newGeometry.attachTargetY).coerceAtLeast(1f)
      for (i in _flyingDots.indices) {
        val t = ((_flyingDots[i].y - prev.attachTargetY) / prevSpan).coerceIn(0f, 1f)
        _flyingDots[i] = _flyingDots[i].copy(y = newGeometry.attachTargetY + t * newSpan)
      }
    }
  }

  fun reset() {
    phase = GamePhase.PLAYING
    score = 0
    circleAngleRad = 0f
    targetDirection = 1f
    currentAngularVelocity = baseAngularSpeedForScore(0)
    corePulseProgress = 1f
    milestonePulseProgress = 1f
    shooterReloadProgress = 1f
    collisionFlashProgress = 0f
    collisionFlashElapsed = 0f
    elapsedPlaySec = 0f
    collisionSnapshot = null
    _attachedDots.clear()
    _flyingDots.clear()
    nextDotId = 1
  }

  fun pause() {
    if (phase == GamePhase.PLAYING) {
      phase = GamePhase.PAUSED
    }
  }

  fun resume() {
    if (phase == GamePhase.PAUSED) {
      phase = GamePhase.PLAYING
    }
  }

  fun shoot(): List<OrbitEvent> {
    if (phase != GamePhase.PLAYING || geometry.width <= 0f || geometry.height <= 0f) {
      return emptyList()
    }
    val minSpawnSpacing = geometry.dotRadius * 2.5f
    val blockedAtSpawn = _flyingDots.any { (geometry.shooterY - it.y) < minSpawnSpacing }
    if (blockedAtSpawn) {
      return emptyList()
    }
    _flyingDots.add(FlyingDot(id = nextDotId++, y = geometry.shooterY))
    shooterReloadProgress = 0f
    return listOf(OrbitEvent.ShotFired)
  }

  fun step(dtSecRaw: Float): List<OrbitEvent> {
    val dtSec = dtSecRaw.coerceIn(0f, 0.05f)
    if (dtSec <= 0f || geometry.width <= 0f) return emptyList()

    val events = mutableListOf<OrbitEvent>()

    if (phase == GamePhase.COLLISION_FLASH) {
      collisionFlashElapsed += dtSec
      collisionFlashProgress = (collisionFlashElapsed / COLLISION_FLASH_DURATION_SEC).coerceIn(0f, 1f)
      if (collisionFlashElapsed >= COLLISION_FLASH_DURATION_SEC) {
        phase = GamePhase.GAME_OVER
        events.add(OrbitEvent.GameOver(score))
      }
      return events
    }

    if (phase != GamePhase.PLAYING) {
      return emptyList()
    }

    elapsedPlaySec += dtSec

    // Smooth angular velocity with gentle breathing modulation at higher scores
    val baseSpeed = baseAngularSpeedForScore(score)
    val modulation =
      if (score >= 10) {
        1f + 0.16f * sin(elapsedPlaySec * 1.65f)
      } else {
        1f
      }
    val desiredVelocity = targetDirection * baseSpeed * modulation
    val lerpFactor = (dtSec * 8.5f).coerceIn(0f, 1f)
    currentAngularVelocity += (desiredVelocity - currentAngularVelocity) * lerpFactor

    circleAngleRad = normalizeAngle(circleAngleRad + currentAngularVelocity * dtSec)

    // Update subtle animations
    if (corePulseProgress < 1f) {
      corePulseProgress = (corePulseProgress + dtSec / CORE_PULSE_DURATION_SEC).coerceAtMost(1f)
    }
    if (milestonePulseProgress < 1f) {
      milestonePulseProgress = (milestonePulseProgress + dtSec / MILESTONE_PULSE_DURATION_SEC).coerceAtMost(1f)
    }
    if (shooterReloadProgress < 1f) {
      shooterReloadProgress = (shooterReloadProgress + dtSec / 0.09f).coerceAtMost(1f)
    }
    for (i in _attachedDots.indices) {
      val d = _attachedDots[i]
      if (d.attachProgress < 1f) {
        _attachedDots[i] = d.copy(
          attachProgress = (d.attachProgress + dtSec / ATTACH_ANIM_DURATION_SEC).coerceAtMost(1f)
        )
      }
    }

    // Advance flying dots and check collisions
    val minCollisionDist = geometry.dotRadius * 2f * HITBOX_FORGIVENESS
    val attachTargetY = geometry.attachTargetY

    var index = 0
    while (index < _flyingDots.size) {
      val flying = _flyingDots[index]
      val nextY = flying.y - geometry.launchSpeedPxPerSec * dtSec
      val checkY = if (nextY <= attachTargetY) attachTargetY else nextY

      val collidingDot = findCollidingAttachedDot(checkY, minCollisionDist)
      if (collidingDot != null) {
        _flyingDots[index] = flying.copy(y = checkY)
        phase = GamePhase.COLLISION_FLASH
        collisionFlashElapsed = 0f
        collisionFlashProgress = 0f
        collisionSnapshot = CollisionSnapshot(
          impactPoint = Vec2(geometry.centerX, checkY),
          collidingAttachedDotId = collidingDot.id,
        )
        events.add(OrbitEvent.Collision(score))
        return events
      }

      if (nextY <= attachTargetY) {
        val relativeAngle = normalizeAngle(BOTTOM_ANGLE_RAD - circleAngleRad)
        _attachedDots.add(
          AttachedDot(
            id = flying.id,
            relativeAngleRad = relativeAngle,
            attachProgress = 0f,
          )
        )
        _flyingDots.removeAt(index)
        score += 1
        corePulseProgress = 0f

        var milestoneShift = false
        if (score >= 10 && score % 10 == 0) {
          targetDirection = -targetDirection
          milestonePulseProgress = 0f
          milestoneShift = true
        }
        events.add(OrbitEvent.DotAttached(newScore = score, milestoneShift = milestoneShift))
      } else {
        _flyingDots[index] = flying.copy(y = nextY)
        index++
      }
    }

    return events
  }

  private fun findCollidingAttachedDot(flyingY: Float, minDistance: Float): AttachedDot? {
    for (attached in _attachedDots) {
      val worldAngle = circleAngleRad + attached.relativeAngleRad
      val ax = geometry.centerX + geometry.orbitRadius * cos(worldAngle)
      val ay = geometry.centerY + geometry.orbitRadius * sin(worldAngle)
      val dist = hypot(geometry.centerX - ax, flyingY - ay)
      if (dist <= minDistance) {
        return attached
      }
    }
    return null
  }

  fun worldPositionOf(dot: AttachedDot): Vec2 {
    val worldAngle = circleAngleRad + dot.relativeAngleRad
    return Vec2(
      x = geometry.centerX + geometry.orbitRadius * cos(worldAngle),
      y = geometry.centerY + geometry.orbitRadius * sin(worldAngle),
    )
  }
}
