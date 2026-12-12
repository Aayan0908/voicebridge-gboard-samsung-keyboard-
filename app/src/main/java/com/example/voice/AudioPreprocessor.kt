package com.example.voice

import kotlin.math.abs
import kotlin.math.exp

/**
 * Audio DSP preprocessor providing AI-assisted Noise Suppression for voice recordings:
 * 1. First-order IIR High-Pass Filter (~100Hz cutoff) to remove DC offset, HVAC hum, and wind rumble.
 * 2. Smooth-envelope Amplitude Noise Gate to attenuate quiet background noise floors while preserving speech transients.
 */
object AudioPreprocessor {

    fun applyNoiseSuppression(
        pcmBytes: ByteArray,
        sampleRate: Int = 16000,
        cutoffHz: Float = 100f,
        noiseGateThreshold: Int = 260
    ): ByteArray {
        if (pcmBytes.size < 4) return pcmBytes

        val numSamples = pcmBytes.size / 2
        val samples = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val low = pcmBytes[i * 2].toInt() and 0xFF
            val high = pcmBytes[i * 2 + 1].toInt()
            samples[i] = ((high shl 8) or low).toShort()
        }

        val filtered = processSamples(samples, sampleRate, cutoffHz, noiseGateThreshold)

        val output = ByteArray(numSamples * 2)
        for (i in 0 until numSamples) {
            val s = filtered[i].toInt()
            output[i * 2] = (s and 0xFF).toByte()
            output[i * 2 + 1] = ((s ushr 8) and 0xFF).toByte()
        }
        return output
    }

    fun processSamples(
        input: ShortArray,
        sampleRate: Int = 16000,
        cutoffHz: Float = 100f,
        noiseGateThreshold: Int = 260
    ): ShortArray {
        if (input.isEmpty()) return input

        // 1. High-pass filter coefficient: alpha = RC / (RC + dt)
        val rc = 1.0 / (2.0 * Math.PI * cutoffHz)
        val dt = 1.0 / sampleRate.coerceAtLeast(4000)
        val alpha = (rc / (rc + dt)).toFloat()

        val output = ShortArray(input.size)
        var prevX = 0f
        var prevY = 0f
        var gateGain = 1f
        val attackCoeff = exp(-1.0 / (0.005 * sampleRate)).toFloat() // ~5ms fast attack
        val releaseCoeff = exp(-1.0 / (0.060 * sampleRate)).toFloat() // ~60ms smooth release

        for (i in input.indices) {
            val x = input[i].toFloat()
            // High-pass filter
            val y = alpha * (prevY + x - prevX)
            prevX = x
            prevY = y

            // Amplitude-based noise gate with soft attenuation (0.08x floor instead of hard zero)
            val level = abs(y)
            val targetGain = if (level >= noiseGateThreshold) 1.0f else 0.08f
            gateGain = if (targetGain > gateGain) {
                attackCoeff * gateGain + (1f - attackCoeff) * targetGain
            } else {
                releaseCoeff * gateGain + (1f - releaseCoeff) * targetGain
            }

            val gated = (y * gateGain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            output[i] = gated.toShort()
        }
        return output
    }
}
