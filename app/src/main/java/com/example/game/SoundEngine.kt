package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundEngine {
  @Volatile var enabled: Boolean = true
    set(value) {
      field = value
      if (!value) {
        stopRadioLoop()
      } else if (currentStation != RadioStation.OFF) {
        startRadioLoop(currentStation)
      }
    }

  @Volatile private var currentStation: RadioStation = RadioStation.OFF
  @Volatile private var radioLoopGen: Int = 0
  private var radioThread: Thread? = null

  fun setRadioStation(station: RadioStation) {
    currentStation = station
    if (!enabled || station == RadioStation.OFF) {
      stopRadioLoop()
    } else {
      startRadioLoop(station)
    }
  }

  fun release() {
    currentStation = RadioStation.OFF
    stopRadioLoop()
  }

  private fun stopRadioLoop() {
    radioLoopGen++
  }

  private fun startRadioLoop(station: RadioStation) {
    val gen = ++radioLoopGen
    radioThread = thread(isDaemon = true, name = "DhakaFmRadioThread") {
      val sampleRate = 22050
      val beatSec = when (station) {
        RadioStation.DHAKA_BEATS -> 0.24
        RadioStation.FOLK_FUSION -> 0.28
        RadioStation.ACTION_SYNTH -> 0.19
        RadioStation.OFF -> return@thread
      }
      val notes = when (station) {
        RadioStation.DHAKA_BEATS -> doubleArrayOf(220.0, 261.63, 293.66, 329.63, 293.66, 261.63, 392.0, 329.63)
        RadioStation.FOLK_FUSION -> doubleArrayOf(261.63, 293.66, 329.63, 392.0, 440.0, 392.0, 329.63, 293.66)
        RadioStation.ACTION_SYNTH -> doubleArrayOf(164.81, 196.0, 220.0, 246.94, 220.0, 196.0, 164.81, 329.63)
        RadioStation.OFF -> return@thread
      }
      val bassNotes = when (station) {
        RadioStation.DHAKA_BEATS -> doubleArrayOf(110.0, 110.0, 130.81, 146.83)
        RadioStation.FOLK_FUSION -> doubleArrayOf(130.81, 130.81, 98.0, 110.0)
        RadioStation.ACTION_SYNTH -> doubleArrayOf(82.41, 82.41, 98.0, 110.0)
        RadioStation.OFF -> return@thread
      }

      val samplesPerStep = (sampleRate * beatSec).toInt().coerceAtLeast(1024)
      val buffer = ShortArray(samplesPerStep)
      val minBufBytes = AudioTrack.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_OUT_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
      ).coerceAtLeast(samplesPerStep * 4)

      val track = runCatching {
        AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
              .build()
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(sampleRate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build()
          )
          .setBufferSizeInBytes(minBufBytes)
          .setTransferMode(AudioTrack.MODE_STREAM)
          .build()
      }.getOrNull() ?: return@thread

      runCatching {
        track.play()
        var step = 0
        var phaseLead = 0.0
        var phaseBass = 0.0
        while (radioLoopGen == gen && enabled && currentStation == station) {
          val fLead = notes[step % notes.size]
          val fBass = bassNotes[(step / 2) % bassNotes.size]
          val hasKick = (step % 2 == 0)
          val hasHat = (step % 2 == 1)

          for (i in 0 until samplesPerStep) {
            val t = i.toDouble() / sampleRate
            val envLead = exp(-t * 6.5)
            val envBass = exp(-t * 4.2)
            phaseLead += 2.0 * PI * fLead / sampleRate
            phaseBass += 2.0 * PI * fBass / sampleRate
            if (phaseLead > 2.0 * PI) phaseLead -= 2.0 * PI
            if (phaseBass > 2.0 * PI) phaseBass -= 2.0 * PI

            val leadWave = (sin(phaseLead) + 0.32 * sin(phaseLead * 2.0)) * 0.14 * envLead
            val bassWave = sin(phaseBass) * 0.18 * envBass
            val kickWave = if (hasKick && t < 0.07) {
              val kf = 120.0 * exp(-t * 28.0) + 42.0
              sin(2.0 * PI * kf * t) * 0.24 * exp(-t * 24.0)
            } else {
              0.0
            }
            val hatWave = if (hasHat && t < 0.03) {
              (Random.nextDouble() * 2.0 - 1.0) * 0.06 * exp(-t * 75.0)
            } else {
              0.0
            }
            val mix = ((leadWave + bassWave + kickWave + hatWave) * Short.MAX_VALUE).toInt()
            buffer[i] = mix.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
          }
          track.write(buffer, 0, buffer.size)
          step++
        }
        track.stop()
        track.release()
      }.onFailure {
        runCatching { track.release() }
      }
    }
  }

  fun playRickshawBell() {
    if (!enabled) return
    playSequence(listOf(1850.0 to 85, 2240.0 to 135))
  }

  fun playHorn() {
    if (!enabled) return
    playSequence(listOf(340.0 to 150, 420.0 to 150))
  }

  fun playCoinOrMissionComplete() {
    if (!enabled) return
    playSequence(listOf(523.25 to 85, 659.25 to 85, 783.99 to 150, 1046.5 to 210))
  }

  fun playStuntFanfare() {
    if (!enabled) return
    playSequence(listOf(587.33 to 75, 739.99 to 75, 880.0 to 90, 1174.66 to 190))
  }

  fun playPhoneRing() {
    if (!enabled) return
    playSequence(listOf(784.0 to 70, 987.77 to 70, 1174.66 to 110, 784.0 to 70, 987.77 to 120))
  }

  fun playTeaSip() {
    if (!enabled) return
    playSequence(listOf(440.0 to 70, 587.33 to 120))
  }

  fun playGunshot(isHeavy: Boolean = false) {
    if (!enabled) return
    playNoiseBurst(
      durationMs = if (isHeavy) 190 else 95,
      baseFreq = if (isHeavy) 115.0 else 360.0,
      noiseMix = if (isHeavy) 0.55 else 0.42,
      decayRate = if (isHeavy) 16.0 else 28.0,
    )
  }

  fun playExplosion() {
    if (!enabled) return
    playNoiseBurst(
      durationMs = 360,
      baseFreq = 68.0,
      noiseMix = 0.65,
      decayRate = 7.5,
    )
  }

  fun playPoliceSiren() {
    if (!enabled) return
    playSequence(listOf(720.0 to 130, 540.0 to 140, 740.0 to 130))
  }

  fun playWasted() {
    if (!enabled) return
    playSequence(listOf(392.0 to 160, 349.23 to 160, 293.66 to 220, 220.0 to 340))
  }

  fun playHitMarker() {
    if (!enabled) return
    playSequence(listOf(1480.0 to 26, 1960.0 to 32))
  }

  fun playReload() {
    if (!enabled) return
    playSequence(listOf(310.0 to 45, 520.0 to 55))
  }

  fun playRepair() {
    if (!enabled) return
    playSequence(listOf(420.0 to 70, 560.0 to 70, 740.0 to 110))
  }

  fun playCashGrab() {
    if (!enabled) return
    playSequence(listOf(660.0 to 70, 880.0 to 70, 1100.0 to 90, 1320.0 to 140))
  }

  private fun playNoiseBurst(
    durationMs: Int,
    baseFreq: Double,
    noiseMix: Double,
    decayRate: Double,
  ) {
    thread(isDaemon = true) {
      val sampleRate = 22050
      val count = (sampleRate * durationMs) / 1000
      val buffer = ShortArray(count)
      var lpNoise = 0.0
      for (i in 0 until count) {
        val t = i.toDouble() / sampleRate
        val env = exp(-t * decayRate)
        val rawNoise = Random.nextDouble() * 2.0 - 1.0
        lpNoise = lpNoise * 0.65 + rawNoise * 0.35
        val punchFreq = baseFreq * exp(-t * 8.0) + 42.0
        val tone = sin(2.0 * PI * punchFreq * t)
        val mixed = (lpNoise * noiseMix + tone * (1.0 - noiseMix)) * env * 0.48
        buffer[i] = (mixed * Short.MAX_VALUE).toInt()
          .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
          .toShort()
      }
      playStaticBuffer(sampleRate, buffer)
    }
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
      playStaticBuffer(sampleRate, buffer)
    }
  }

  private fun playStaticBuffer(sampleRate: Int, buffer: ShortArray) {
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
      Thread.sleep((buffer.size * 1000L / sampleRate) + 40L)
      track.stop()
      track.release()
    }
  }
}
