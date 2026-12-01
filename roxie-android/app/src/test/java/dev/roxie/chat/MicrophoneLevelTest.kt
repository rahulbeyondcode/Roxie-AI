package dev.roxie.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MicrophoneLevelTest {
    @Test
    fun `two quiet windows clear the recent pulse but one does not`() {
        val waveform = MicrophoneWaveform()
        waveform.add(0.25f)
        waveform.add(0.8f)
        waveform.add(0.4f)
        val burst = waveform.snapshot()

        assertEquals(listOf(0.25f, 0.8f, 0.4f), burst.takeLast(3))
        waveform.add(0f)
        assertEquals(listOf(0.25f, 0.8f, 0.4f, 0f), waveform.snapshot().takeLast(4))
        waveform.add(0f)
        assertEquals(MicrophoneWaveform.silence, waveform.snapshot())
        assertEquals(listOf(0.25f, 0.8f, 0.4f), burst.takeLast(3))
    }

    @Test
    fun `sound between quiet windows keeps the pulse active`() {
        val waveform = MicrophoneWaveform()
        waveform.add(0.4f)
        waveform.add(0f)
        waveform.add(0.6f)
        waveform.add(0f)

        assertEquals(listOf(0.4f, 0f, 0.6f, 0f), waveform.snapshot().takeLast(4))
    }

    @Test
    fun `silence and low microphone noise do not pulse`() {
        assertEquals(0f, microphoneLevel(ShortArray(512), 0, 512), 0f)
        assertEquals(0f, microphoneLevel(ShortArray(512) { 32 }, 0, 512), 0f)
    }

    @Test
    fun `louder audio in the measured window gives a stronger pulse`() {
        val samples = shortArrayOf(Short.MIN_VALUE, -200, 200, -2_000, 2_000, Short.MIN_VALUE)
        val quiet = microphoneLevel(samples, 1, 2)
        val loud = microphoneLevel(samples, 3, 2)

        assertTrue(quiet > 0f && loud > quiet && loud < 1f)
        assertEquals(1f, microphoneLevel(ShortArray(512) { Short.MIN_VALUE }, 0, 512), 0f)
    }
}
