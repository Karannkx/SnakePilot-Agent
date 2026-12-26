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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private val Canvas = Color(0xFF0A0A0A)
private val CardFill = Color(0xFF191919)
private val Line = Color(0xFF212327)
private val Mute = Color(0xFF9A9EA4)

class MainActivity : ComponentActivity() {
  override fun onCreate(s: Bundle?) { super.onCreate(s)
    getPreferences(0).run { Agent.margin = getFloat("m", Agent.margin); Agent.joyX = getFloat("x", Agent.joyX); Agent.joyY = getFloat("y", Agent.joyY); Agent.boost = getBoolean("boost2", true) }
    setContent {
      MaterialTheme(colorScheme = darkColorScheme(primary = Color.White, onPrimary = Canvas, background = Canvas,
        onBackground = Color.White, surface = Canvas, onSurface = Color.White, outline = Color(0x40FFFFFF))) {
        Surface(Modifier.fillMaxSize()) { Dashboard() }
      }
    }
  }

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
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Image(painterResource(R.drawable.logo), null, Modifier.size(64.dp))
        Column {
          Text("SnakePilot Agent", fontSize = 24.sp)
          Text("by karannkx", color = Mute, fontSize = 14.sp)
        }
      }
      Section("Status") {
        Text(Agent.status, fontSize = 32.sp)
        Text("Survival ${Agent.seconds}s" + (Agent.heading?.let { " · heading ${(it * 57.3f).roundToInt()}°" } ?: ""), color = Mute)
        if (Agent.running) Pill("Stop capture") {
          Agent.armed = false; TouchService.instance?.release(); stopService(Intent(this@MainActivity, CaptureService::class.java))
        }
        if (Agent.armed) Pill("Pause bot") { Agent.armed = false; TouchService.instance?.release() }
      }
      Section("Setup") {
        Pill("1. Enable accessibility") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        Pill(if (Agent.running) "2. Capture is running" else "2. Start capture", primary = !Agent.running, enabled = !Agent.running) {
          ask.launch(getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent())
        }
        Text("3. Open Snake.io, start a match and tap BOT.")
        Text("Restricted setting? Open App info, then ⋮ > Allow restricted settings.", color = Mute, fontSize = 14.sp)
        Pill("Open App info") {
          startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
        }
      }
      Agent.frame?.let { frame -> Section("Preview") { Image(frame.asImageBitmap(), "Preview", Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth) } }
      Section("Tuning") {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text("Auto boost (uses length)", Modifier.weight(1f))
          Switch(Agent.boost, { Agent.boost = it })
        }
        Setting("Safety margin", Agent.margin, .03f..(.15f)) { Agent.margin = it }
        Setting("Joystick X", Agent.joyX, .05f..(.4f)) { Agent.joyX = it }
        Setting("Joystick Y", Agent.joyY, .5f..(.95f)) { Agent.joyY = it }
      }
      if (Agent.log.isNotEmpty()) Section("Log") { Agent.log.forEach { Text(it, color = Mute, fontSize = 12.sp, fontFamily = FontFamily.Monospace) } }
      Text("Unofficial and experimental. Automation may get your account banned.", color = Mute, fontSize = 12.sp)
    }
  }

  @Composable
  private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(CardFill, RoundedCornerShape(8.dp))
      .border(1.dp, Line, RoundedCornerShape(8.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(title.uppercase(), fontSize = 12.sp, letterSpacing = 1.4.sp, fontFamily = FontFamily.Monospace)
      content()
    }
  }

  @Composable
  private fun Pill(label: String, primary: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val size = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    if (primary) Button(onClick, size, enabled = enabled) { Text(label) }
    else OutlinedButton(onClick, size, enabled = enabled) { Text(label) }
  }

  @Composable
  private fun Setting(name: String, v: Float, range: ClosedFloatingPointRange<Float>, set: (Float) -> Unit) {
    Column {
      Text("$name ${"%.2f".format(v)}", fontSize = 14.sp); Slider(v, set, valueRange = range)
    }
  }
}
