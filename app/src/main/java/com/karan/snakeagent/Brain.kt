package com.karan.snakeagent
import kotlin.math.*

/** v is how much a food orb is worth; unused for obstacles. */
data class Pt(val x: Float, val y: Float, val v: Float = 1f)
class Scene(val heading: Float, val danger: List<Pt>, val food: List<Pt>, val boost: Boolean)

/** Distance in pixels from the screen centre to each visible wall; infinite when none is seen. */
data class Walls(val left: Float = Float.POSITIVE_INFINITY, val top: Float = Float.POSITIVE_INFINITY,
  val right: Float = Float.POSITIVE_INFINITY, val bottom: Float = Float.POSITIVE_INFINITY)

object Brain {
  private var lastDanger = emptyList<Pt>()
  private var lastFood = emptyList<Pt>()

  private fun ch(c: Int, s: Int) = c shr s and 255
  private fun dark(c: Int) = maxOf(ch(c, 16), ch(c, 8), ch(c, 0)) < 80
  private fun diff(a: Int, b: Int) = maxOf(abs(ch(a, 16) - ch(b, 16)), abs(ch(a, 8) - ch(b, 8)), abs(ch(a, 0) - ch(b, 0)))
  private fun median(p: List<Int>): Int {
    fun m(s: Int) = p.map { ch(it, s) }.sorted()[p.size / 2]
    return (m(16) shl 16) or (m(8) shl 8) or m(0)
  }

  // Beyond the red border the arena is dim maroon. Black snakes are neutral, so they do not match.
  private fun outside(c: Int) = ch(c, 16) < 110 && ch(c, 0) < 110 && ch(c, 16) > ch(c, 8) + 3

  /** Rays from the centre, which is always inside the arena, so one wall cannot be mistaken for another. */
  fun walls(px: IntArray, w: Int, h: Int): Walls {
    fun side(dx: Int, dy: Int): Float {
      val hits = ArrayList<Int>(); var rays = 0
      for (k in -3..3) {
        var x = w / 2 + abs(dy) * k * w / 20; var y = h / 2 + abs(dx) * k * h / 10
        if (outside(px[y * w + x])) continue // already past the other wall
        rays++; var d = 0; var run = 0
        while (x in 0 until w && y in 0 until h) {
          run = if (outside(px[y * w + x])) run + 1 else 0
          if (run == 4) { hits.add(d - 5); break }
          x += dx; y += dy; d++
        }
      }
      return if (hits.size >= 3 && hits.size * 2 > rays) max(0, hits.sorted()[hits.size / 2]).toFloat() else Float.POSITIVE_INFINITY
    }
    return Walls(side(-1, 0), side(0, -1), side(1, 0), side(0, 1))
  }

  /** Colour independent: true where a pixel stands out from the local background. */
  fun objects(px: IntArray, w: Int, h: Int, inside: (Int) -> Boolean = { true }): BooleanArray {
    val all = median((px.indices step 7).filter(inside).map { px[it] })
    val t = 40; val cols = (w + t - 1) / t
    val bg = IntArray(cols * ((h + t - 1) / t)) { n ->
      val s = ArrayList<Int>()
      for (y in n / cols * t until min(h, n / cols * t + t) step 3)
        for (x in n % cols * t until min(w, n % cols * t + t) step 3) if (inside(y * w + x)) s.add(px[y * w + x])
      val m = if (s.isEmpty()) all else median(s); if (diff(m, all) > 35) all else m
    }
    return BooleanArray(w * h) { i ->
      val x = i % w; val y = i / w
      inside(i) && (diff(px[i], bg[y / t * cols + x / t]) > 30 && diff(px[i], all) > 34 || (x < w - 1 && inside(i + 1) && diff(px[i], px[i + 1]) > 35))
    }
  }

  private fun flood(start: Int, w: Int, seen: BooleanArray, ok: (Int) -> Boolean): List<Int> {
    val q = arrayListOf(start); seen[start] = true; var n = 0
    while (n < q.size) {
      val i = q[n++]; val x = i % w
      for (j in intArrayOf(if (x > 0) i - 1 else -1, if (x < w - 1) i + 1 else -1, i - w, i + w))
        if (j >= 0 && j < seen.size && !seen[j] && ok(j)) { seen[j] = true; q.add(j) }
    }
    return q
  }

  fun angleDiff(a: Float, b: Float) = abs(atan2(sin(a - b), cos(a - b)))

  private fun wallDistance(walls: Walls, dx: Float, dy: Float, margin: Float): Float {
    var d = Float.POSITIVE_INFINITY
    for ((dist, towards) in listOf(walls.left to -dx, walls.right to dx, walls.top to -dy, walls.bottom to dy))
      if (towards > .05f) d = min(d, max(0f, dist - margin * 1.5f) / towards)
    return d
  }

  /** Picks the heading with the longest clear path; food only counts on the clear part of it. */
  fun choose(danger: List<Pt>, food: List<Pt>, prev: Float?, margin: Float, look: Float, walls: Walls = Walls(), shield: Boolean = false): Float {
    val angles = (0 until 36).map { (it * 2 * PI / 36).toFloat() }
    val free = FloatArray(36) { look }; val blocked = IntArray(36); val side = FloatArray(36)
    for ((n, a) in angles.withIndex()) {
      val dx = cos(a); val dy = sin(a)
      for (p in danger) {
        val along = p.x * dx + p.y * dy
        if (along <= 0 || along >= look) continue
        val off = abs(p.x * dy - p.y * dx)
        if (off < margin) { blocked[n]++; free[n] = min(free[n], along) }
        else if (off < margin * 2.2f) side[n] += (1 - along / look) * .03f
      }
      free[n] = min(free[n], wallDistance(walls, dx, dy, margin))
    }
    // Blocked right away in every direction means we are inside a snake (spawn shield): cross as little of it as possible.
    val trapped = free.all { it < margin * 1.5f } || (shield && danger.any { hypot(it.x, it.y) < margin * 1.5f })
    return angles[(0 until 36).minBy { n ->
      val a = angles[n]; val dx = cos(a); val dy = sin(a)
      val turn = prev?.let { angleDiff(a, it) } ?: 0f
      if (trapped) blocked[n] + turn * 2 + (if (wallDistance(walls, dx, dy, margin) < look / 2) 10000f else 0f)
      else {
        var gain = 0f
        for (p in food) {
          val along = p.x * dx + p.y * dy
          if (along > 0 && along < free[n] && abs(p.x * dy - p.y * dx) < margin) gain += p.v / (1 + along / look)
        }
        val short = 1 - free[n] / look
        short * short * 8 + min(side[n], 1f) - min(gain, 16f) * .15f + turn * .2f
      }
    }]
  }

  /** Big orbs are worth more, but not when snakes are around them fighting for them. */
  fun appraise(food: List<Pt>, danger: List<Pt>, margin: Float): List<Pt> = food.map { f ->
    if (danger.any { hypot(it.x - f.x, it.y - f.y) < margin * 2.5f }) f.copy(v = .3f) else f
  }

  private var spin = 0f
  private var straight = 0

  /** After more than one circle in the same direction, ignore food for a while and travel. */
  fun wander(last: Float?, next: Float): Boolean {
    if (last != null) spin = spin * .985f + atan2(sin(next - last), cos(next - last))
    if (abs(spin) > 6f) { straight = 60; spin = 0f }
    return straight > 0
  }

  /** null when the player cannot be found (menu, death, revive screen). */
  fun analyze(px: IntArray, w: Int, h: Int, prev: Float?, marginScale: Float, shield: Boolean = false): Scene? {
    val cx = w / 2; val cy = h / 2; val core = h / 12
    val centre = ArrayList<Int>()
    for (y in cy - core..cy + core) for (x in cx - core..cx + core) if (dark(px[y * w + x])) centre.add(y * w + x)
    val walls = walls(px, w, h)
    fun inside(i: Int): Boolean {
      val x = i % w - cx; val y = i / w - cy
      return x >= -walls.left && x <= walls.right && y >= -walls.top && y <= walls.bottom
    }
    val sample = (px.indices step 5).filter(::inside)
    val pale = sample.count { ch(px[it], 8) > 140 && ch(px[it], 0) > 150 }
    if (centre.size < 8 || pale < sample.size * .2f) { lastDanger = emptyList(); lastFood = emptyList(); spin = 0f; straight = 0; return null }
    val own = BooleanArray(w * h); val visited = BooleanArray(w * h)
    for (s in centre) if (!visited[s]) for (i in flood(s, w, visited) { dark(px[it]) })
      for (dy in -4..4) for (dx in -4..4) { val j = i + dy * w + dx; if (j >= 0 && j < own.size) own[j] = true }
    fun hud(i: Int): Boolean {
      val x = i % w; val y = i / w
      fun near(fx: Float, fy: Float) = hypot(x - w * fx, y - h * fy) < h * .18f
      val score = y < h * .24f && abs(x - cx) < w * .12f
      val goal = y > h * .04f && y < h * .1f && x > w * .08f && x < w * .3f
      return goal || score || (x > w * .755f && y < h * .45f) || near(.128f, .72f) || near(.885f, .72f)
    }
    val obj = objects(px, w, h, ::inside)
    fun free(i: Int) = obj[i] && !own[i] && !hud(i)
    val seen = BooleanArray(w * h); val danger = ArrayList<Pt>(); val food = ArrayList<Pt>()
    fun pt(i: Int) = Pt((i % w - cx).toFloat(), (i / w - cy).toFloat())
    for (s in px.indices) if (!seen[s] && free(s)) {
      val blob = flood(s, w, seen, ::free)
      // The name label floats above our head; a snake passing through that box extends beyond it.
      if (blob.all { abs(it % w - cx) < w * .1f && it / w > cy - h * .23f && it / w < cy - h * .05f }) continue
      val bw = blob.maxOf { it % w } - blob.minOf { it % w }; val bh = blob.maxOf { it / w } - blob.minOf { it / w }
      // Orbs are round and filled. Anything long or hollow is a piece of a snake.
      val round = blob.size <= 8 || (max(bw, bh) + 1 <= (min(bw, bh) + 1) * 2.5f && blob.size >= (bw + 1) * (bh + 1) * .4f)
      if (blob.size > w * h / 500 || max(bw, bh) > h / 11 || !round) for (i in blob.indices step 3) danger.add(pt(blob[i]))
      else if (blob.size > 3) food.add(pt(blob[blob.size / 2]).copy(v = if (blob.size >= w * h / 1500) 4f else 1f))
    }
    // Food is static, so its shift between frames is our own movement.
    val moves = food.mapNotNull { f -> lastFood.map { Pt(f.x - it.x, f.y - it.y) }.minByOrNull { hypot(it.x, it.y) }?.takeIf { hypot(it.x, it.y) < 12 } }
    val predicted = ArrayList<Pt>()
    // Food stays put. A small thing that moved differently from the background is part of a snake.
    if (moves.size >= 3) {
      val sx = moves.map { it.x }.sorted()[moves.size / 2]; val sy = moves.map { it.y }.sorted()[moves.size / 2]
      val moving = food.filter { f ->
        val d = lastFood.minOfOrNull { hypot(it.x + sx - f.x, it.y + sy - f.y) }
        d != null && d > 2.5f && d < 8f
      }
      danger.addAll(moving)
    }
    if (moves.size >= 3 && lastDanger.isNotEmpty()) {
      val sx = moves.map { it.x }.sorted()[moves.size / 2]; val sy = moves.map { it.y }.sorted()[moves.size / 2]
      // Newly occupied places are advancing enemy heads: widen the danger there.
      for (p in danger) if (lastDanger.none { abs(it.x + sx - p.x) < 5 && abs(it.y + sy - p.y) < 5 })
        for (k in 0 until 8) predicted.add(Pt(p.x + 8 * cos(k * .785f), p.y + 8 * sin(k * .785f)))
    }
    lastDanger = ArrayList(danger); lastFood = ArrayList(food)
    if (straight > 0) straight--
    danger.addAll(predicted)
    val m = h * marginScale
    val worth = appraise(food, danger, m)
    var a = choose(danger, if (straight > 0) emptyList() else worth, prev, m, h * .7f, walls, shield)
    if (wander(prev, a)) a = choose(danger, emptyList(), prev, m, h * .7f, walls)
    val close = danger.any { hypot(it.x, it.y) < m * 2.5f }
    val clear = danger.none { val along = it.x * cos(a) + it.y * sin(a); along > 0 && along < h * .45f && abs(it.x * sin(a) - it.y * cos(a)) < m }
    val wallNear = minOf(walls.left, walls.top, walls.right, walls.bottom) < h * .4f
    // Speed up to escape, or to reach a pile of food (such as a dead snake) before others do.
    val pile = worth.filter { it.x * cos(a) + it.y * sin(a) > m && abs(it.x * sin(a) - it.y * cos(a)) < m * 1.5f }.sumOf { it.v.toDouble() } >= 10
    return Scene(a, danger, food, clear && !wallNear && !shield && (close || pile))
  }

  fun mayAct(armed: Boolean, gameInFront: Boolean, screenOn: Boolean, heading: Float?) =
    armed && gameInFront && screenOn && heading != null
}
