package com.karan.snakeagent
import android.graphics.Bitmap
import androidx.compose.runtime.*

object Agent {
  var running by mutableStateOf(false)
  var armed by mutableStateOf(false)
  var status by mutableStateOf("Stopped")
  var frame by mutableStateOf<Bitmap?>(null)
  var heading by mutableStateOf<Float?>(null)
  var margin by mutableFloatStateOf(.09f)
  var joyX by mutableFloatStateOf(.13f)
  var joyY by mutableFloatStateOf(.72f)
  var boost by mutableStateOf(false)
  var seconds by mutableLongStateOf(0L)
  val log = mutableStateListOf<String>()
  fun note(s: String) { log.add(0, "${java.time.LocalTime.now().withNano(0)} $s"); if (log.size > 30) log.removeAt(log.lastIndex) }
}
