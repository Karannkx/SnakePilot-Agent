package com.karan.snakeagent
import org.junit.Assert.*
import org.junit.Test

class BrainTest {
  @Test fun turnsAwayFromObstacle() {
    val a = Brain.choose(listOf(Pt(30f, 0f)), emptyList(), 0f, 10f, 80f)
    assertTrue(Brain.angleDiff(a, 0f) > .2f)
  }
  @Test fun headsToSafeFood() {
    assertEquals(0f, Brain.choose(emptyList(), listOf(Pt(40f, 0f)), null, 5f, 80f), .01f)
  }
  @Test fun blankFrameIsUncertain() = assertNull(Brain.analyze(IntArray(320 * 144), 320, 144, null, .07f))
  private fun c(r: Int, g: Int, b: Int) = (r shl 16) or (g shl 8) or b
  @Test fun anyColourStandsOut() {
    for (col in listOf(c(170, 170, 240), c(255, 140, 0), c(40, 90, 200), c(130, 130, 130), c(240, 250, 250), c(60, 170, 90))) {
      val px = IntArray(320 * 144) { c(129, 182, 198) }
      for (y in 60..90) for (x in 220..228) px[y * 320 + x] = col
      assertTrue(Brain.objects(px, 320, 144)[70 * 320 + 224])
    }
  }
  @Test fun findsPlayerInSyntheticFrame() {
    val px = IntArray(320 * 144) { c(129, 182, 198) }
    for (y in 68..76) for (x in 156..164) px[y * 320 + x] = c(30, 30, 30)
    assertNotNull(Brain.analyze(px, 320, 144, null, .07f))
  }
  private fun arena(wall: (Int, Int) -> Boolean) = IntArray(320 * 140) {
    val x = it % 320; val y = it / 320
    if (x in 156..164 && y in 66..74) c(30, 30, 30) else if (wall(x, y)) c(45, 25, 38) else c(129, 182, 198)
  }
  @Test fun turnsAwayFromEveryWall() {
    val cases = listOf<Pair<Float, (Int, Int) -> Boolean>>(
      0f to { x, _ -> x > 190 }, 180f to { x, _ -> x < 130 }, 90f to { _, y -> y > 100 }, 270f to { _, y -> y < 40 })
    for ((deg, wall) in cases) {
      val towards = Math.toRadians(deg.toDouble()).toFloat()
      val scene = Brain.analyze(arena(wall), 320, 140, towards, .09f)!!
      assertTrue(Brain.angleDiff(scene.heading, towards) > 1.4f)
    }
  }
  @Test fun escapesCorner() {
    val a = Brain.analyze(arena { x, y -> x > 180 || y > 90 }, 320, 140, .7f, .09f)!!.heading
    assertTrue(kotlin.math.cos(a) < .1f && kotlin.math.sin(a) < .1f)
  }
  @Test fun gatesGestures() {
    assertTrue(Brain.mayAct(true, true, true, 0f))
    assertFalse(Brain.mayAct(false, true, true, 0f))
    assertFalse(Brain.mayAct(true, false, true, 0f))
    assertFalse(Brain.mayAct(true, true, true, null))
  }
}
