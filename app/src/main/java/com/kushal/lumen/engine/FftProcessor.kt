package com.kushal.lumen.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin radix-2 Cooley-Tukey FFT used for real-time Acoustic DSP gestures
 * (Finger Snap band-energy ratio, Whistle narrowband peak detection, and the 32-band
 * X-Ray Lab spectrum visualizer).
 */
class FftProcessor(val size: Int = 512) {
    private val real = DoubleArray(size)
    private val imag = DoubleArray(size)
    private val window = DoubleArray(size) { i ->
        0.5 * (1.0 - cos(2.0 * PI * i / (size - 1)))
    }
    private val half = size / 2
    val magnitudes = FloatArray(half)

    data class AcousticFeatures(
        val dominantFreqHz: Float,
        val highBandRatio: Float,     // 2.2 kHz .. 6.5 kHz / total (Finger Snap)
        val tonePeakRatio: Float,     // max(1.1..3.2k) / mean(0.3..4.5k) (Whistle)
        val bands32: FloatArray
    )

    fun analyze(samples: ShortArray, count: Int, sampleRate: Int): AcousticFeatures {
        val n = minOf(size, count)
        for (i in 0 until size) {
            real[i] = if (i < n) (samples[i] / 32768.0) * window[i] else 0.0
            imag[i] = 0.0
        }
        fft(real, imag)

        val binHz = sampleRate.toDouble() / size
        var totalEnergy = 1e-9
        var highBandEnergy = 0.0
        var domBin = 1
        var domMag = 0.0
        var whistlePeak = 0.0
        var whistleSum = 1e-9
        var whistleCount = 0

        for (i in 1 until half) {
            val mag = sqrt(real[i] * real[i] + imag[i] * imag[i])
            magnitudes[i] = mag.toFloat()
            val freq = i * binHz
            val energy = mag * mag

            if (freq in 120.0..7500.0) {
                totalEnergy += energy
            }
            if (freq in 2200.0..6500.0) {
                highBandEnergy += energy
            }
            if (freq in 300.0..4800.0) {
                whistleSum += mag
                whistleCount++
                if (mag > domMag) {
                    domMag = mag
                    domBin = i
                }
            }
            if (freq in 1050.0..3300.0 && mag > whistlePeak) {
                whistlePeak = mag
            }
        }

        val meanMag = if (whistleCount > 0) whistleSum / whistleCount else 1e-6
        val highRatio = (highBandEnergy / totalEnergy).coerceIn(0.0, 1.0).toFloat()
        val toneRatio = (whistlePeak / meanMag).coerceIn(0.0, 40.0).toFloat()

        // Logarithmic 32-band mapping for visually balanced spectrum bars
        val bands = FloatArray(32)
        val minLog = ln(2.0)
        val maxLog = ln((half - 1).toDouble())
        for (b in 0 until 32) {
            val startIdx = kotlin.math.exp(minLog + (maxLog - minLog) * b / 32.0).toInt().coerceIn(1, half - 2)
            val endIdx = kotlin.math.exp(minLog + (maxLog - minLog) * (b + 1) / 32.0).toInt().coerceIn(startIdx + 1, half)
            var peak = 0f
            for (k in startIdx until endIdx) {
                if (magnitudes[k] > peak) peak = magnitudes[k]
            }
            // Gentle perceptual compression so quiet details stay alive in the UI
            bands[b] = (kotlin.math.sqrt(peak.toDouble() * 0.42)).toFloat().coerceIn(0f, 1f)
        }

        return AcousticFeatures(
            dominantFreqHz = (domBin * binHz).toFloat(),
            highBandRatio = highRatio,
            tonePeakRatio = toneRatio,
            bands32 = bands
        )
    }

    private fun fft(re: DoubleArray, im: DoubleArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val ang = -2.0 * PI / len
            val wLenRe = cos(ang)
            val wLenIm = sin(ang)
            var i = 0
            while (i < n) {
                var wRe = 1.0
                var wIm = 0.0
                val halfLen = len shr 1
                for (k in 0 until halfLen) {
                    val uRe = re[i + k]
                    val uIm = im[i + k]
                    val vRe = re[i + k + halfLen] * wRe - im[i + k + halfLen] * wIm
                    val vIm = re[i + k + halfLen] * wIm + im[i + k + halfLen] * wRe
                    re[i + k] = uRe + vRe
                    im[i + k] = uIm + vIm
                    re[i + k + halfLen] = uRe - vRe
                    im[i + k + halfLen] = uIm - vIm
                    val nextRe = wRe * wLenRe - wIm * wLenIm
                    wIm = wRe * wLenIm + wIm * wLenRe
                    wRe = nextRe
                }
                i += len
            }
            len = len shl 1
        }
    }
}
