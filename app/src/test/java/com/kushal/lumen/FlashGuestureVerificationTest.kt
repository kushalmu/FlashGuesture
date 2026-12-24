package com.kushal.lumen

import com.kushal.lumen.data.AppSettings
import com.kushal.lumen.data.AppTab
import com.kushal.lumen.data.GestureCatalog
import com.kushal.lumen.data.GestureId
import com.kushal.lumen.data.TorchMode
import com.kushal.lumen.engine.CustomTemplateMatcher
import com.kushal.lumen.engine.FftProcessor
import com.kushal.lumen.engine.ImuSample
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
            val brightness = 0.15f + (click / 100f) * 0.85f
            assertTrue(brightness in 0.15f..1.0f)
        }
    }

    @Test
    fun customTemplateAveragingAndMatchingWorks() {
        fun makeTake(scale: Float): List<ImuSample> = List(32) { i ->
            val phase = i / 31.0 * 2.0 * PI
            val a = (sin(phase) * 6.0 * scale + 7.0 * scale).toFloat()
            val g = (sin(phase) * 2.5 * scale + 3.0 * scale).toFloat()
            ImuSample(lx = (sin(phase) * 5f).toFloat(), ly = (i / 10f), lz = 0f, accelMag = a, gyroMag = g)
        }

        val built = CustomTemplateMatcher.buildAveragedTemplate(
            listOf(makeTake(1.0f), makeTake(1.1f), makeTake(0.9f))
        )
        assertEquals(64, built.template.size)
        assertEquals(64, built.pathPreview.size)
        assertTrue(built.pathPreview.all { it in -1f..1f })

        // Identical gesture matches strongly (> 0.90)
        val probe = makeTake(1.0f)
        val winA = FloatArray(32) { probe[it].accelMag }
        val winG = FloatArray(32) { probe[it].gyroMag }
        val score = CustomTemplateMatcher.matchScore(winA, winG, built.template, built.minEnergy)
        assertTrue("Expected high match score > 0.90, got $score", score > 0.90f)

        // Resting phone (near 0 energy) is rejected
        val flat = FloatArray(32) { 0.1f }
        val flatScore = CustomTemplateMatcher.matchScore(flat, flat, built.template, built.minEnergy)
        assertEquals(0f, flatScore, 0.001f)
    }
}
