package com.karan.snakeagent
import android.content.Intent
import android.net.Uri
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
  override fun onCreate(s: Bundle?) { super.onCreate(s)
    getPreferences(0).run { Agent.margin = getFloat("m", Agent.margin); Agent.joyX = getFloat("x", Agent.joyX); Agent.joyY = getFloat("y", Agent.joyY); Agent.boost = getBoolean("boost2", true) }
    setContent { MaterialTheme { Surface { Dashboard() } } } }

  override fun onStop() {
    getPreferences(0).edit().putFloat("m", Agent.margin).putFloat("x", Agent.joyX).putFloat("y", Agent.joyY).putBoolean("boost2", Agent.boost).apply()
    super.onStop()
  }

  @Composable
  private fun Dashboard() {
    val ask = rememberLauncherForActivityResult(StartActivityForResult()) {
      if (it.resultCode == RESULT_OK)
        startForegroundService(Intent(this, CaptureService::class.java).putExtra("data", it.data))
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp)) {
      Text("Status: ${Agent.status}" + (Agent.heading?.let { " · ${(it * 57.3f).roundToInt()}°" } ?: ""))
      Text("Capture alone is test mode. Gestures start only after you tap BOT in the overlay. Automation may get your account banned.")
      Text("Accessibility says \"Restricted setting\"? Open App info, then ⋮ > Allow restricted settings.")
      Button({ startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))) }) { Text("Open App info") }
      Button({ startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) { Text("1. Enable accessibility") }
      Button({ ask.launch(getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent()) },
        enabled = !Agent.running) { Text("2. Start capture") }
      Button({ Agent.armed = false; TouchService.instance?.release(); stopService(Intent(this@MainActivity, CaptureService::class.java)) }) { Text("Stop") }
      Button({ Agent.armed = false; TouchService.instance?.release() }, enabled = Agent.armed) { Text("Pause bot") }
      Text("Survival: ${Agent.seconds}s")
      Row { Switch(Agent.boost, { Agent.boost = it }); Text("  Auto boost: escape and food piles (uses length)") }
      Agent.frame?.let { Image(it.asImageBitmap(), "Preview", Modifier.fillMaxWidth()) }
      Setting("Safety margin", Agent.margin, .03f..(.15f)) { Agent.margin = it }
      Setting("Joystick X", Agent.joyX, .05f..(.4f)) { Agent.joyX = it }
      Setting("Joystick Y", Agent.joyY, .5f..(.95f)) { Agent.joyY = it }
      Agent.log.forEach { Text(it) }
    }
  }

  @Composable
  private fun Setting(name: String, v: Float, range: ClosedFloatingPointRange<Float>, set: (Float) -> Unit) {
    Text("$name: ${"%.2f".format(v)}"); Slider(v, set, valueRange = range)
  }
}
