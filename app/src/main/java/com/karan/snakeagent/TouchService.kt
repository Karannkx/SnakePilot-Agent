package com.karan.snakeagent
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.accessibilityservice.GestureDescription.StrokeDescription
import android.graphics.Path
import android.graphics.PixelFormat
import android.view.*
import android.view.accessibility.AccessibilityEvent
import android.widget.Button

class TouchService : AccessibilityService() {
  companion object { var instance: TouchService? = null; const val GAME = "com.amelosinteractive.snake" }
  private var lastApp = ""
  // Ask for the active window each time: popups and system events must not leave this stuck on false.
  val gameInFront: Boolean get() {
    rootInActiveWindow?.packageName?.toString()?.let { if (it != packageName) lastApp = it }
    return lastApp == GAME
  }
  fun label(s: String) { if (button?.text?.toString() != s) button?.text = s }
  private var stroke: StrokeDescription? = null
  private var x = 0f; private var y = 0f
  private var boostStroke: StrokeDescription? = null
  private var boostAt: Pair<Float, Float>? = null; private var flip = 0
  private var busy = false; private var releasing = false
  private var button: Button? = null

  override fun onServiceConnected() {
    instance = this
    button = Button(this).apply {
      text = "BOT: OFF"
      setOnClickListener {
        Agent.armed = Agent.running && !Agent.armed; if (!Agent.armed) release()
        text = if (!Agent.running) "START CAPTURE FIRST" else if (Agent.armed) "BOT: ON" else "BOT: OFF"
      }
    }
    val lp = WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL }
    getSystemService(WindowManager::class.java).addView(button, lp)
  }

  fun steer(cx: Float, cy: Float, tx: Float, ty: Float, boost: Pair<Float, Float>?) {
    if (busy) return
    if (boostStroke == null) boostAt = boost
    releasing = false
    val old = stroke
    val sx = if (old == null) cx else x; val sy = if (old == null) cy else y
    send(old, sx, sy, if (tx == sx) tx + 1 else tx, ty, true, boost != null)
  }

  fun release() {
    releasing = true
    val old = stroke ?: return
    if (!busy) send(old, x, y, x + 1, y, false, false)
  }

  private fun send(old: StrokeDescription?, sx: Float, sy: Float, tx: Float, ty: Float, hold: Boolean, boosting: Boolean) {
    val path = Path().apply { moveTo(sx, sy); lineTo(tx, ty) }
    val next = old?.continueStroke(path, 0, 100, hold) ?: StrokeDescription(path, 0, 100, hold)
    busy = true; x = tx; y = ty; stroke = if (hold) next else null
    val builder = GestureDescription.Builder().addStroke(next)
    val at = boostAt
    val prior = boostStroke
    if (at != null && (boosting || prior != null)) {
      val bp = Path().apply { moveTo(at.first + flip, at.second); flip = 1 - flip; lineTo(at.first + flip, at.second) }
      val b = prior?.continueStroke(bp, 0, 100, boosting) ?: StrokeDescription(bp, 0, 100, true).also { }
      builder.addStroke(b); boostStroke = if (boosting) b else null
    }
    val ok = dispatchGesture(builder.build(), object : GestureResultCallback() {
      override fun onCompleted(g: GestureDescription?) { busy = false; if (releasing) release() }
      override fun onCancelled(g: GestureDescription?) { busy = false; stroke = null; boostStroke = null }
    }, null)
    if (!ok) { busy = false; stroke = null; boostStroke = null }
  }

  override fun onAccessibilityEvent(e: AccessibilityEvent) { if (!gameInFront) release() }
  override fun onInterrupt() = release()
  override fun onDestroy() {
    release(); Agent.armed = false; instance = null
    button?.let { getSystemService(WindowManager::class.java).removeView(it) }
    super.onDestroy()
  }
}
