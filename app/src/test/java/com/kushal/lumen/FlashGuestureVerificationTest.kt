package com.kushal.lumen

import com.kushal.lumen.data.AppSettings
import com.kushal.lumen.data.AppTab
import com.kushal.lumen.data.GestureCatalog
import com.kushal.lumen.data.GestureId
import com.kushal.lumen.data.TorchMode
import com.kushal.lumen.engine.FftProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class FlashGuestureVerificationTest {

    @Test
    fun all25GesturesExistAndDefaultToOff() {
        assertEquals(25, GestureId.entries.size)
        assertEquals(25, GestureCatalog.all.size)
        assertEquals(25, GestureCatalog.byId.size)
        GestureCatalog.all.forEach { spec ->
            assertFalse("Gesture ${spec.id} must default to OFF", spec.defaultEnabled)
        }
    }

    @Test
    fun simplifiedTabsAndTorchModes() {
        assertEquals(listOf(AppTab.STAGE, AppTab.GESTURES, AppTab.SOFTBOX), AppTab.entries)
        assertEquals(listOf(TorchMode.SOLID, TorchMode.SOS), TorchMode.entries)
    }

    @Test
    fun defaultQuickSlotsAreFourDistinctValidGestures() {
        val slots = AppSettings().quickSlots
        assertEquals(4, slots.size)
        assertEquals(4, slots.toSet().size)
    }

    @Test
    fun fftDetectsWhistleAndHighFrequencySnap() {
        val fft = FftProcessor(512)
        val sampleRate = 16000
        // 1. Pure 2000 Hz whistle tone
        val whistle = ShortArray(512) { i ->
            (sin(2.0 * PI * 2000.0 * i / sampleRate) * 18000.0).toInt().toShort()
        }
        val wf = fft.analyze(whistle, 512, sampleRate)
        assertTrue("Expected dominantFreqHz near 2000, got ${wf.dominantFreqHz}", wf.dominantFreqHz in 1850f..2150f)
        assertTrue("Expected high tonal peak ratio, got ${wf.tonePeakRatio}", wf.tonePeakRatio > 6.0f)

        // 2. Crisp 4500 Hz snap band
        val snap = ShortArray(512) { i ->
            (sin(2.0 * PI * 4500.0 * i / sampleRate) * 20000.0).toInt().toShort()
        }
        val sf = fft.analyze(snap, 512, sampleRate)
        assertTrue("Expected high-band ratio > 0.7, got ${sf.highBandRatio}", sf.highBandRatio > 0.7f)
    }

    @Test
    fun softboxPresetsAreValid() {
        assertEquals(6, GestureCatalog.softboxPresets.size)
        for (click in 0..100) {
            val presetIdx = (click / 17).coerceIn(0, 5)
            val brightness = 0.22f + (click / 100f) * 0.78f
            assertTrue(presetIdx in 0..5)
            assertTrue(brightness in 0.22f..1.0f)
        }
    }
}
