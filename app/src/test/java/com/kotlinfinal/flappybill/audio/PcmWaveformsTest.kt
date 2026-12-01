package com.kotlinfinal.flappybill.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// [導覽 6] 合成音訊測試：驗證 9 種 PCM 波形皆有聲音輸出且未超出 16-bit 範圍
class PcmWaveformsTest {

    @Test
    fun allSoundEffectsGenerateNonEmptyAudibleBoundedPcmSamples() {
        val clips = PcmWaveforms.generateAll()
        assertEquals(SoundEffect.entries.size, clips.size)

        for ((effect, samples) in clips) {
            assertTrue("$effect should generate non-empty PCM samples", samples.isNotEmpty())
            val peak = samples.maxOf { kotlin.math.abs(it.toInt()) }
            assertTrue("$effect should have audible peak > 200, was $peak", peak > 200)
            assertTrue("$effect should not overflow 16-bit PCM", peak <= Short.MAX_VALUE.toInt())
        }
    }
}
