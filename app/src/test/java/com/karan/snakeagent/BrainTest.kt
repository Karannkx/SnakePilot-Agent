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
  @Test fun gatesGestures() {
    assertTrue(Brain.mayAct(true, true, true, 0f))
    assertFalse(Brain.mayAct(false, true, true, 0f))
    assertFalse(Brain.mayAct(true, false, true, 0f))
    assertFalse(Brain.mayAct(true, true, true, null))
  }
}
