package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEngine {
  @Volatile var enabled: Boolean = true

  fun playRickshawBell() {
    if (!enabled) return
    playSequence(listOf(1850.0 to 90, 2240.0 to 140))
  }

  fun playHorn() {
    if (!enabled) return
    playSequence(listOf(340.0 to 160, 420.0 to 160))
  }

  fun playCoinOrMissionComplete() {
    if (!enabled) return
    playSequence(listOf(523.25 to 90, 659.25 to 90, 783.99 to 160, 1046.5 to 220))
  }

  fun playTeaSip() {
    if (!enabled) return
    playSequence(listOf(440.0 to 70, 587.33 to 120))
  }

  private fun playSequence(notes: List<Pair<Double, Int>>) {
    thread(isDaemon = true) {
      val sampleRate = 22050
      val totalSamples = notes.sumOf { (sampleRate * it.second) / 1000 }
      val buffer = ShortArray(totalSamples)
      var offset = 0
      for ((freq, durationMs) in notes) {
        val count = (sampleRate * durationMs) / 1000
        for (i in 0 until count) {
          val t = i.toDouble() / sampleRate
          val env = exp(-t * 8.0)
          val sample = (sin(2.0 * PI * freq * t) * 0.35 * env * Short.MAX_VALUE).toInt()
          if (offset + i < buffer.size) {
            buffer[offset + i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
          }
        }
        offset += count
      }

      runCatching {
        val track =
          AudioTrack.Builder()
            .setAudioAttributes(
              AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            )
            .setAudioFormat(
              AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            )
            .setBufferSizeInBytes(buffer.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(buffer, 0, buffer.size)
        track.play()
        Thread.sleep((totalSamples * 1000L / sampleRate) + 40L)
        track.stop()
        track.release()
      }
    }
  }
}
