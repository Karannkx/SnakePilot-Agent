package com.karan.snakeagent
import android.app.*
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.util.DisplayMetrics
import android.view.Display
import kotlin.math.*

class CaptureService : Service() {
  private var projection: MediaProjection? = null
  private var display: VirtualDisplay? = null
  private var reader: ImageReader? = null
  private val handler = Handler(Looper.getMainLooper())
  // Frames are analysed off the main thread so that slow frames do not delay gestures.
  private val thread = HandlerThread("brain").apply { start() }
  private val worker by lazy { Handler(thread.looper) }
  private var spawnAt = 0L
  private var frames = 0

  private var lastSeen = 0L
  private var began = 0L
  private val tick = object : Runnable {
    override fun run() { process(); worker.postDelayed(this, 15) }
  }

  @Suppress("DEPRECATION")
  private fun screen() = DisplayMetrics().also {
    getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY).getRealMetrics(it)
  }

  override fun onBind(i: Intent?): IBinder? = null

  @Suppress("DEPRECATION")
  override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
    val data = i?.getParcelableExtra<Intent>("data")
    if (data == null || projection != null) { if (projection == null) stopSelf(); return START_NOT_STICKY }
    getSystemService(NotificationManager::class.java)
      .createNotificationChannel(NotificationChannel("c", "Capture", NotificationManager.IMPORTANCE_LOW))
    val n = Notification.Builder(this, "c").setContentTitle("SnakePilot Agent capturing")
      .setSmallIcon(android.R.drawable.ic_menu_view).build()
    if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, 32) else startForeground(1, n)
    projection = getSystemService(MediaProjectionManager::class.java).getMediaProjection(Activity.RESULT_OK, data)
    projection!!.registerCallback(object : MediaProjection.Callback() { override fun onStop() { stopSelf() } }, handler)
    reader = newReader()
    display = projection!!.createVirtualDisplay("agent", reader!!.width, reader!!.height, screen().densityDpi,
      DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader!!.surface, null, handler)
    Agent.running = true; Agent.note("Capture started"); Agent.status = "Capturing"
    worker.post(tick)
    return START_NOT_STICKY
  }

  private fun newReader(): ImageReader {
    val m = screen()
    return ImageReader.newInstance(320, 320 * m.heightPixels / m.widthPixels, PixelFormat.RGBA_8888, 2)
  }

  private fun process() {
    val m = screen(); var r = reader ?: return
    if (r.height != 320 * m.heightPixels / m.widthPixels) {
      val fresh = newReader()
      display?.resize(fresh.width, fresh.height, m.densityDpi); display?.surface = fresh.surface
      r.close(); reader = fresh; handler.post { TouchService.instance?.release() }; return
    }
    val img = r.acquireLatestImage() ?: return
    val plane = img.planes[0]; val w = img.width; val h = img.height
    val full = Bitmap.createBitmap(plane.rowStride / plane.pixelStride, h, Bitmap.Config.ARGB_8888)
    full.copyPixelsFromBuffer(plane.buffer); img.close()
    val bmp = Bitmap.createBitmap(full, 0, 0, w, h)
    val px = IntArray(w * h); bmp.getPixels(px, 0, w, 0, 0, w, h)
    val now = SystemClock.elapsedRealtime()
    // Snake.io lets a new snake pass through others for a few seconds.
    val fresh = now - lastSeen > 2000
    val scene = if (w > h) Brain.analyze(px, w, h, Agent.heading, Agent.margin, fresh || now - spawnAt < 3500) else null
    val a = scene?.heading
    if (scene != null && fresh) spawnAt = now
    if (scene != null) { lastSeen = now; if (Agent.armed) { if (began == 0L) began = now; Agent.seconds = (now - began) / 1000 } }
    if (!Agent.armed) began = 0L
    else if (began != 0L && now - lastSeen > 2000) { Agent.armed = false; Agent.note("Game lost or died after ${Agent.seconds}s; bot off") }
    // The preview is only for checking detection, so draw it less often than we steer.
    if (++frames % 5 == 0) {
    val view = bmp.copy(Bitmap.Config.ARGB_8888, true)
    if (scene != null) {
      val c = Canvas(view); val p = Paint()
      p.color = Color.RED; scene.danger.forEach { c.drawPoint(w / 2 + it.x, h / 2 + it.y, p) }
      p.color = Color.GREEN; p.strokeWidth = 3f; scene.food.forEach { c.drawPoint(w / 2 + it.x, h / 2 + it.y, p) }
      p.color = Color.YELLOW; c.drawLine(w / 2f, h / 2f, w / 2 + cos(a!!) * 40, h / 2 + sin(a) * 40, p)
    }
    Agent.frame = view
    }
    Agent.heading = a
    Agent.status = if (a == null) "Detection uncertain" else "Tracking"
    handler.post { act(scene, m) }
  }

  private fun act(scene: Scene?, m: DisplayMetrics) {
    val a = scene?.heading
    val t = TouchService.instance ?: return
    val on = getSystemService(PowerManager::class.java).isInteractive
    val front = t.gameInFront
    t.label(when {
      !Agent.armed -> "BOT: OFF"
      !front -> "BOT: GAME NOT DETECTED"
      a == null -> "BOT: SNAKE NOT FOUND"
      else -> "BOT: ON"
    })
    if (Brain.mayAct(Agent.armed, front, on, a)) {
      val jx = Agent.joyX * m.widthPixels; val jy = Agent.joyY * m.heightPixels; val rad = m.heightPixels * .12f
      val bt = if (Agent.boost && scene!!.boost) m.widthPixels * .885f to m.heightPixels * .72f else null
      t.steer(jx, jy, jx + cos(a!!) * rad, jy + sin(a) * rad, bt)
    } else t.release()
  }

  override fun onDestroy() {
    thread.quit(); thread.join(1000); handler.removeCallbacksAndMessages(null); TouchService.instance?.release()
    display?.release(); reader?.close(); reader = null; projection?.stop()
    Agent.running = false; Agent.armed = false; TouchService.instance?.label("BOT: OFF"); Agent.status = "Stopped"
    super.onDestroy()
  }
}
