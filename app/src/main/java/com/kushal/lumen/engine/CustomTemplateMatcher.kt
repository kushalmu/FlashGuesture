package com.kushal.lumen.engine

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

data class ImuSample(
    val lx: Float,
    val ly: Float,
    val lz: Float,
    val accelMag: Float,
    val gyroMag: Float
)

data class BuiltTemplate(
    val template: FloatArray,      // 64 floats: 32 normalized accelMag + 32 normalized gyroMag
    val pathPreview: FloatArray,   // 64 floats: 32 (x,y) pairs in [-1, 1]
    val minEnergy: Float
)

/**
 * Pure-Kotlin 3-take time-series template builder & normalized Pearson cross-correlation matcher
 * for user-recorded custom motion gestures.
 */
object CustomTemplateMatcher {
    const val FRAMES = 32

    fun buildAveragedTemplate(takes: List<List<ImuSample>>): BuiltTemplate {
        val valid = takes.filter { it.size >= 4 }
        if (valid.isEmpty()) {
            return BuiltTemplate(FloatArray(FRAMES * 2), FloatArray(FRAMES * 2), 1.5f)
        }

        val avgAccel = FloatArray(FRAMES)
        val avgGyro = FloatArray(FRAMES)
        val avgLx = FloatArray(FRAMES)
        val avgLy = FloatArray(FRAMES)
        var energySum = 0f

        valid.forEach { take ->
            val n = take.size
            var takePeak = 0f
            for (f in 0 until FRAMES) {
                val pos = f.toFloat() * (n - 1) / (FRAMES - 1).coerceAtLeast(1)
                val i0 = pos.toInt().coerceIn(0, n - 1)
                val i1 = (i0 + 1).coerceIn(0, n - 1)
                val frac = pos - i0
                val a = take[i0].accelMag * (1f - frac) + take[i1].accelMag * frac
                val g = take[i0].gyroMag * (1f - frac) + take[i1].gyroMag * frac
                val lx = take[i0].lx * (1f - frac) + take[i1].lx * frac
                val ly = take[i0].ly * (1f - frac) + take[i1].ly * frac
                avgAccel[f] += a
                avgGyro[f] += g
                avgLx[f] += lx
                avgLy[f] += ly
                if (a > takePeak) takePeak = a
            }
            energySum += takePeak
        }

        val k = valid.size.toFloat()
        for (f in 0 until FRAMES) {
            avgAccel[f] /= k
            avgGyro[f] /= k
            avgLx[f] /= k
            avgLy[f] /= k
        }

        val normA = zNormalize(avgAccel)
        val normG = zNormalize(avgGyro)
        val tpl = FloatArray(FRAMES * 2)
        normA.copyInto(tpl, 0)
        normG.copyInto(tpl, FRAMES)

        // Build clean 2D trajectory path preview from cumulative (lx, ly) velocity
        val px = FloatArray(FRAMES)
        val py = FloatArray(FRAMES)
        var curX = 0f
        var curY = 0f
        var maxAbs = 0.001f
        for (f in 0 until FRAMES) {
            curX += avgLx[f]
            curY += avgLy[f]
            px[f] = curX
            py[f] = curY
            maxAbs = max(maxAbs, max(abs(curX), abs(curY)))
        }
        val path = FloatArray(FRAMES * 2)
        for (f in 0 until FRAMES) {
            path[f * 2] = (px[f] / maxAbs).coerceIn(-1f, 1f)
            path[f * 2 + 1] = (py[f] / maxAbs).coerceIn(-1f, 1f)
        }

        val avgPeak = energySum / k
        val minEnergy = (avgPeak * 0.42f).coerceIn(1.5f, 14.0f)
        return BuiltTemplate(tpl, path, minEnergy)
    }

    fun matchScore(
        windowAccel: FloatArray,
        windowGyro: FloatArray,
        template: FloatArray,
        minEnergy: Float
    ): Float {
        if (windowAccel.size < FRAMES || windowGyro.size < FRAMES || template.size < FRAMES * 2) return 0f
        var peakA = 0f
        for (i in 0 until FRAMES) {
            if (windowAccel[i] > peakA) peakA = windowAccel[i]
        }
        if (peakA < minEnergy) return 0f

        val normA = zNormalize(windowAccel)
        val normG = zNormalize(windowGyro)
        var dotA = 0f
        var dotG = 0f
        for (i in 0 until FRAMES) {
            dotA += normA[i] * template[i]
            dotG += normG[i] * template[FRAMES + i]
        }
        val corrA = (dotA / FRAMES).coerceIn(0f, 1f)
        val corrG = (dotG / FRAMES).coerceIn(0f, 1f)
        return (corrA * 0.68f + corrG * 0.32f).coerceIn(0f, 1f)
    }

    fun zNormalize(src: FloatArray): FloatArray {
        val n = src.size
        var sum = 0f
        for (v in src) sum += v
        val mean = sum / n
        var sq = 0f
        for (v in src) {
            val d = v - mean
            sq += d * d
        }
        val std = sqrt(sq / n).coerceAtLeast(1e-4f)
        return FloatArray(n) { i -> (src[i] - mean) / std }
    }
}
