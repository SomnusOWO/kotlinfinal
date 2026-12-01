package com.kotlinfinal.flappybill.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.kotlinfinal.flappybill.game.GameEvent
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.concurrent.thread

/**
 * Polyphonic, low-latency synthesized audio player backed by a single streaming AudioTrack.
 * Avoids Android's simultaneous AudioTrack instance limit while supporting overlapping effects.
 */
class SoundSynthesizer(initialMuted: Boolean = false) {

    private class Voice(
        val samples: ShortArray,
        var cursor: Int = 0
    )

    private val clips: Map<SoundEffect, ShortArray> = PcmWaveforms.generateAll()
    private val activeVoices = ConcurrentLinkedQueue<Voice>()

    @Volatile
    private var isMuted: Boolean = initialMuted

    @Volatile
    private var isRunning: Boolean = true

    @Volatile
    private var isPaused: Boolean = false

    private val track: AudioTrack? = createAudioTrack()
    private val workerThread: Thread?

    init {
        workerThread = if (track != null) {
            thread(isDaemon = true, name = "FlappyBillAudioMixer") {
                runMixerLoop(track)
            }
        } else {
            null
        }
    }

    fun play(effect: SoundEffect) {
        if (isMuted || isPaused || track == null) return
        val samples = clips[effect] ?: return
        activeVoices.add(Voice(samples))
    }

    fun playForEvents(events: List<GameEvent>) {
        if (events.isEmpty() || isMuted || isPaused) return
        for (event in events) {
            when (event) {
                GameEvent.Flap -> play(SoundEffect.FLAP)
                GameEvent.Score -> play(SoundEffect.SCORE)
                is GameEvent.PerfectScore -> play(SoundEffect.PERFECT_COMBO)
                is GameEvent.PowerUpCollected -> play(SoundEffect.POWERUP)
                GameEvent.ShieldBroken -> play(SoundEffect.SHIELD_BREAK)
                GameEvent.DashActivated -> play(SoundEffect.DASH)
                GameEvent.Crash -> play(SoundEffect.CRASH)
                GameEvent.Land -> play(SoundEffect.LAND)
                is GameEvent.PhaseChanged -> Unit
            }
        }
    }

    fun setMuted(muted: Boolean) {
        isMuted = muted
        if (muted) {
            activeVoices.clear()
        }
    }

    fun onPause() {
        isPaused = true
        activeVoices.clear()
        try {
            track?.pause()
            track?.flush()
        } catch (_: IllegalStateException) {
        }
    }

    fun onResume() {
        isPaused = false
        try {
            track?.play()
        } catch (_: IllegalStateException) {
        }
    }

    fun release() {
        isRunning = false
        activeVoices.clear()
        workerThread?.interrupt()
        try {
            track?.pause()
            track?.flush()
            track?.release()
        } catch (_: IllegalStateException) {
        }
    }

    private fun createAudioTrack(): AudioTrack? {
        return try {
            val minBufBytes = AudioTrack.getMinBufferSize(
                PcmWaveforms.SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBufBytes <= 0) return null
            val bufferSize = maxOf(minBufBytes, 2048)
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(PcmWaveforms.SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
                .apply { play() }
        } catch (_: Throwable) {
            null
        }
    }

    // [導覽 5] 單一串流 AudioTrack 背景多聲道混音迴圈：支援多音效重疊且避免超過 Android AudioTrack 上限
    private fun runMixerLoop(audioTrack: AudioTrack) {
        val chunkSize = 512
        val mixBuffer = ShortArray(chunkSize)
        val scratch = IntArray(chunkSize)

        while (isRunning) {
            if (isPaused || isMuted) {
                try {
                    Thread.sleep(24)
                } catch (_: InterruptedException) {
                    if (!isRunning) break
                }
                continue
            }

            if (activeVoices.isEmpty()) {
                mixBuffer.fill(0)
            } else {
                scratch.fill(0)
                val iterator = activeVoices.iterator()
                while (iterator.hasNext()) {
                    val voice = iterator.next()
                    val remaining = voice.samples.size - voice.cursor
                    if (remaining <= 0) {
                        iterator.remove()
                        continue
                    }
                    val count = minOf(chunkSize, remaining)
                    for (i in 0 until count) {
                        scratch[i] += voice.samples[voice.cursor + i].toInt()
                    }
                    voice.cursor += count
                    if (voice.cursor >= voice.samples.size) {
                        iterator.remove()
                    }
                }
                for (i in 0 until chunkSize) {
                    mixBuffer[i] = scratch[i]
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
            }

            try {
                audioTrack.write(mixBuffer, 0, chunkSize)
            } catch (_: Throwable) {
                if (!isRunning) break
            }
        }
    }
}
