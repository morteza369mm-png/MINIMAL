package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class OrbitSoundEngine {

  @Volatile
  var isSoundEnabled: Boolean = true

  private val sampleRate = 44100
  private val shootSamples: ShortArray by lazy { generateShootTone() }
  private val attachSamples: ShortArray by lazy { generateAttachTone() }
  private val collisionSamples: ShortArray by lazy { generateCollisionTone() }

  private val activeTracks = mutableListOf<AudioTrack>()
  private val lock = Any()

  fun playShoot() {
    if (!isSoundEnabled) return
    playSamples(shootSamples, volume = 0.35f)
  }

  fun playAttach(score: Int) {
    if (!isSoundEnabled) return
    val pitchScale = 1f + (score % 10) * 0.025f
    playSamples(attachSamples, volume = 0.45f, rateMultiplier = pitchScale)
  }

  fun playCollision() {
    if (!isSoundEnabled) return
    playSamples(collisionSamples, volume = 0.70f)
  }

  private fun playSamples(
    samples: ShortArray,
    volume: Float,
    rateMultiplier: Float = 1f,
  ) {
    runCatching {
      val bufferBytes = samples.size * 2
      val track = AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        )
        .setAudioFormat(
          AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate((sampleRate * rateMultiplier).toInt())
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        )
        .setBufferSizeInBytes(bufferBytes)
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()

      track.write(samples, 0, samples.size)
      track.setVolume(volume)
      track.setNotificationMarkerPosition(samples.size)
      track.setPlaybackPositionUpdateListener(
        object : AudioTrack.OnPlaybackPositionUpdateListener {
          override fun onMarkerReached(t: AudioTrack?) {
            synchronized(lock) {
              activeTracks.remove(t)
            }
            runCatching {
              t?.stop()
              t?.release()
            }
          }

          override fun onPeriodicNotification(t: AudioTrack?) = Unit
        }
      )

      synchronized(lock) {
        if (activeTracks.size >= 8) {
          val oldest = activeTracks.removeAt(0)
          runCatching {
            oldest.stop()
            oldest.release()
          }
        }
        activeTracks.add(track)
      }
      track.play()
    }
  }

  fun release() {
    synchronized(lock) {
      activeTracks.forEach { track ->
        runCatching {
          track.stop()
          track.release()
        }
      }
      activeTracks.clear()
    }
  }

  private fun generateShootTone(): ShortArray {
    val durationSec = 0.042f
    val count = (sampleRate * durationSec).toInt()
    return ShortArray(count) { i ->
      val t = i.toFloat() / sampleRate
      val freq = 660f - (t / durationSec) * 260f
      val env = exp(-t * 95f)
      val sample = sin(2.0 * PI * freq * t) * env * 0.65
      (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
  }

  private fun generateAttachTone(): ShortArray {
    val durationSec = 0.065f
    val count = (sampleRate * durationSec).toInt()
    return ShortArray(count) { i ->
      val t = i.toFloat() / sampleRate
      val attack = (t / 0.004f).coerceIn(0f, 1f)
      val env = attack * exp(-t * 58f)
      val fundamental = sin(2.0 * PI * 820.0 * t)
      val harmonic = 0.35 * sin(2.0 * PI * 1230.0 * t)
      val sample = (fundamental + harmonic) * env * 0.55
      (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
  }

  private fun generateCollisionTone(): ShortArray {
    val durationSec = 0.24f
    val count = (sampleRate * durationSec).toInt()
    val rng = Random(42)
    return ShortArray(count) { i ->
      val t = i.toFloat() / sampleRate
      val freq = 155f - (t / durationSec) * 95f
      val bodyEnv = exp(-t * 14f)
      val transientEnv = exp(-t * 65f)
      val thud = sin(2.0 * PI * freq * t) * bodyEnv
      val sub = 0.45 * sin(2.0 * PI * (freq * 0.5f) * t) * bodyEnv
      val clickNoise = (rng.nextFloat() * 2f - 1f) * 0.35f * transientEnv
      val sample = (thud + sub + clickNoise) * 0.72
      (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
  }
}
