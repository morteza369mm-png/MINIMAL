package com.example.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrbitGameEngineTest {

  private fun createReadyEngine(): OrbitGameEngine {
    return OrbitGameEngine().apply {
      updateGeometry(OrbitGeometry.fromSize(1080f, 2400f))
    }
  }

  @Test
  fun `shooting and hitting empty orbit attaches dot and increments score`() {
    val engine = createReadyEngine()
    val shootEvents = engine.shoot()
    assertEquals(listOf(OrbitEvent.ShotFired), shootEvents)
    assertEquals(1, engine.flyingDots.size)

    var attached = false
    for (i in 0 until 20) {
      val events = engine.step(0.016f)
      if (events.any { it is OrbitEvent.DotAttached }) {
        attached = true
        break
      }
    }

    assertTrue("Expected dot to attach cleanly", attached)
    assertEquals(1, engine.score)
    assertEquals(1, engine.attachedDots.size)
    assertEquals(0, engine.flyingDots.size)
    assertEquals(GamePhase.PLAYING, engine.phase)
  }

  @Test
  fun `shooting immediately into existing bottom dot triggers collision and game over`() {
    val engine = createReadyEngine()

    // Attach first dot
    engine.shoot()
    for (i in 0 until 20) {
      engine.step(0.016f)
      if (engine.score == 1) break
    }
    assertEquals(1, engine.score)

    // Step until that dot rotates right back to the bottom target zone (near 2*PI)
    val initialRelAngle = engine.attachedDots.first().relativeAngleRad
    // Advance until worldAngle approaches BOTTOM_ANGLE_RAD again
    while (true) {
      engine.step(0.016f)
      val worldAngle = OrbitGameEngine.normalizeAngle(engine.circleAngleRad + initialRelAngle)
      val diff = kotlin.math.abs(worldAngle - OrbitGameEngine.BOTTOM_ANGLE_RAD)
      if (diff < 0.25f) break
    }

    // Wait slightly less than flight duration (0.145s) before firing? Actually shoot when approaching
    // Let's reset and test exact stationary/slow overlap:
    engine.reset()
    engine.shoot()
    for (i in 0 until 20) {
      engine.step(0.016f)
      if (engine.score == 1) break
    }
    // Pause rotation effect by firing immediately while dot is still near bottom (takes ~0.145s = ~0.18 rad)
    // Wait: in 0.145s at 1.27 rad/s it moves ~0.184 rad; let's check collision threshold:
    // minCollisionDist = 2 * 0.062 * R * 0.93 = 0.115 * R -> angular half-width ~0.115 rad.
    // So if we step until the dot is ~0.18 rad BEFORE bottom, then shoot, it arrives right on top of bottom!
    var steps = 0
    while (steps < 600) {
      engine.step(0.016f)
      val worldAngle = OrbitGameEngine.normalizeAngle(engine.circleAngleRad + engine.attachedDots.first().relativeAngleRad)
      val deltaBeforeBottom = OrbitGameEngine.BOTTOM_ANGLE_RAD - worldAngle
      if (deltaBeforeBottom in 0.14f..0.22f) {
        break
      }
      steps++
    }

    engine.shoot()
    var collided = false
    var gameOver = false
    for (i in 0 until 60) {
      val events = engine.step(0.016f)
      if (events.any { it is OrbitEvent.Collision }) collided = true
      if (events.any { it is OrbitEvent.GameOver }) gameOver = true
    }

    assertTrue("Expected collision when launched dot meets attached dot", collided)
    assertTrue("Expected game over after collision flash", gameOver)
    assertEquals(GamePhase.GAME_OVER, engine.phase)
    assertEquals(1, engine.score)
  }

  @Test
  fun `rotation speed increases as score increases`() {
    val speed0 = OrbitGameEngine.baseAngularSpeedForScore(0)
    val speed10 = OrbitGameEngine.baseAngularSpeedForScore(10)
    val speed25 = OrbitGameEngine.baseAngularSpeedForScore(25)

    assertTrue(speed10 > speed0)
    assertTrue(speed25 > speed10)
  }
}
