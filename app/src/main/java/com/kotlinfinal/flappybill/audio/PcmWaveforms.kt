package com.kotlinfinal.flappybill.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** Procedural sound effect identifiers synthesized in pure Kotlin. */
enum class SoundEffect {
    FLAP,
    SCORE,
    PERFECT_COMBO,
    POWERUP,
    SHIELD_BREAK,
    DASH,
    CRASH,
    LAND,
    BUTTON
}

// [導覽 5] 100% 程式合成音效（零外部音檔版權問題）：以正弦波、三角波、鋸齒波與雜訊即時產生 9 種 16-bit PCM 音效
/**
 * Pure-Kotlin 16-bit mono PCM waveform synthesizer (22,050 Hz).
 * Generates zero-copyright retro arcade sound effects without external audio assets.
 */
object PcmWaveforms {
    const val SAMPLE_RATE = 22050
    private const val TWO_PI = 2.0 * PI

    fun generateAll(): Map<SoundEffect, ShortArray> =
        SoundEffect.entries.associateWith { generate(it) }

    fun generate(effect: SoundEffect): ShortArray = when (effect) {
        SoundEffect.FLAP -> synthesizeFlap()
        SoundEffect.SCORE -> synthesizeScore()
        SoundEffect.PERFECT_COMBO -> synthesizePerfectCombo()
        SoundEffect.POWERUP -> synthesizePowerUp()
        SoundEffect.SHIELD_BREAK -> synthesizeShieldBreak()
        SoundEffect.DASH -> synthesizeDash()
        SoundEffect.CRASH -> synthesizeCrash()
        SoundEffect.LAND -> synthesizeLand()
        SoundEffect.BUTTON -> synthesizeButton()
    }

    private fun synthesizeFlap(): ShortArray {
        val sweep = renderSweep(
            durationSec = 0.085f,
            startFreq = 310f,
            endFreq = 185f,
            gain = 0.34f,
            wave = WaveType.SINE
        )
        val puff = renderNoise(durationSec = 0.055f, gain = 0.14f, seed = 101)
        return mix(sweep, puff)
    }

    // [導覽 5] 致敬原版 Flappy Bill 的 880Hz -> 1320Hz 雙音得分提示
    private fun synthesizeScore(): ShortArray {
        // Faithful two-note chime inspired by Flappy Bill (880Hz -> 1320Hz)
        val first = renderSweep(0.075f, 880f, 880f, 0.34f, WaveType.TRIANGLE)
        val second = renderSweep(0.11f, 1320f, 1320f, 0.36f, WaveType.TRIANGLE)
        return placeAt(first, second, offsetSamples = (0.055f * SAMPLE_RATE).toInt())
    }

    private fun synthesizePerfectCombo(): ShortArray {
        val note1 = renderSweep(0.07f, 880f, 880f, 0.32f, WaveType.TRIANGLE)
        val note2 = renderSweep(0.07f, 1174.66f, 1174.66f, 0.34f, WaveType.TRIANGLE)
        val note3 = renderSweep(0.14f, 1567.98f, 1567.98f, 0.38f, WaveType.TRIANGLE)
        val step1 = placeAt(note1, note2, (0.05f * SAMPLE_RATE).toInt())
        return placeAt(step1, note3, (0.105f * SAMPLE_RATE).toInt())
    }

    private fun synthesizePowerUp(): ShortArray {
        val freqs = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f)
        var acc = ShortArray(0)
        freqs.forEachIndexed { index, freq ->
            val tone = renderSweep(0.08f, freq, freq * 1.02f, 0.32f, WaveType.TRIANGLE)
            acc = placeAt(acc, tone, (index * 0.048f * SAMPLE_RATE).toInt())
        }
        return acc
    }

    private fun synthesizeShieldBreak(): ShortArray {
        val drop = renderSweep(0.20f, 620f, 190f, 0.38f, WaveType.SAWTOOTH)
        val burst = renderNoise(0.14f, 0.28f, seed = 202)
        return mix(drop, burst)
    }

    private fun synthesizeDash(): ShortArray {
        val whoosh = renderSweep(0.19f, 340f, 1280f, 0.34f, WaveType.TRIANGLE)
        val air = renderNoise(0.18f, 0.22f, seed = 303)
        return mix(whoosh, air)
    }

    private fun synthesizeCrash(): ShortArray {
        val drop = renderSweep(0.22f, 230f, 78f, 0.44f, WaveType.SAWTOOTH)
        val crunch = renderNoise(0.16f, 0.36f, seed = 404)
        return mix(drop, crunch)
    }

    private fun synthesizeLand(): ShortArray {
        val thud = renderSweep(0.17f, 130f, 52f, 0.45f, WaveType.SINE)
        val dust = renderNoise(0.08f, 0.22f, seed = 505)
        return mix(thud, dust)
    }

    private fun synthesizeButton(): ShortArray {
        return renderSweep(0.05f, 720f, 940f, 0.26f, WaveType.SINE)
    }

    private enum class WaveType {
        SINE,
        TRIANGLE,
        SAWTOOTH
    }

    // [導覽 5] 數學波形振盪器（支援頻率滑音、淡入與指數衰減包絡）
    private fun renderSweep(
        durationSec: Float,
        startFreq: Float,
        endFreq: Float,
        gain: Float,
        wave: WaveType
    ): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count.toFloat()
            val freq = startFreq + (endFreq - startFreq) * t
            phase += freq.toDouble() / SAMPLE_RATE.toDouble()
            val frac = phase - phase.toLong()
            val raw = when (wave) {
                WaveType.SINE -> sin(TWO_PI * frac)
                WaveType.TRIANGLE -> 1.0 - 4.0 * kotlin.math.abs(frac - 0.5)
                WaveType.SAWTOOTH -> 2.0 * frac - 1.0
            }
            val attack = minOf(1.0, i / (SAMPLE_RATE * 0.008))
            val decay = exp(-3.6 * t)
            val sample = (raw * gain * attack * decay * Short.MAX_VALUE).toInt()
            out[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun renderNoise(durationSec: Float, gain: Float, seed: Int): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        val rng = Random(seed)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count.toFloat()
            val white = rng.nextDouble(-1.0, 1.0)
            lp = lp * 0.65 + white * 0.35
            val decay = exp(-5.0 * t)
            val sample = (lp * gain * decay * Short.MAX_VALUE).toInt()
            out[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun mix(a: ShortArray, b: ShortArray): ShortArray {
        val len = maxOf(a.size, b.size)
        val out = ShortArray(len)
        for (i in 0 until len) {
            val va = if (i < a.size) a[i].toInt() else 0
            val vb = if (i < b.size) b[i].toInt() else 0
            out[i] = (va + vb).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun placeAt(base: ShortArray, overlay: ShortArray, offsetSamples: Int): ShortArray {
        val len = maxOf(base.size, offsetSamples + overlay.size)
        val out = ShortArray(len)
        for (i in base.indices) {
            out[i] = base[i]
        }
        for (i in overlay.indices) {
            val target = offsetSamples + i
            val sum = out[target].toInt() + overlay[i].toInt()
            out[target] = sum.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }
}
