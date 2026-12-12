package com.example.voice

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.log10
import kotlin.math.sqrt

class AudioRecorderHelper(private val context: Context) {

    private var activeSampleRate = 16000
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT

    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null
    private val pcmOutputStream = ByteArrayOutputStream()

    private val _amplitudeFlow = MutableStateFlow(0f)
    val amplitudeFlow: StateFlow<Float> = _amplitudeFlow.asStateFlow()

    private val _dbLevelFlow = MutableStateFlow(-60f)
    val dbLevelFlow: StateFlow<Float> = _dbLevelFlow.asStateFlow()

    private val _isRecordingFlow = MutableStateFlow(false)
    val isRecordingFlow: StateFlow<Boolean> = _isRecordingFlow.asStateFlow()

    private val _isMutedFlow = MutableStateFlow(false)
    val isMutedFlow: StateFlow<Boolean> = _isMutedFlow.asStateFlow()

    fun hasRecordPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun setMuted(muted: Boolean) {
        _isMutedFlow.value = muted
        if (muted) {
            _amplitudeFlow.value = 0f
            _dbLevelFlow.value = -60f
        }
    }

    fun toggleMute(): Boolean {
        val next = !_isMutedFlow.value
        setMuted(next)
        return next
    }

    @SuppressLint("MissingPermission")
    fun startRecording(
        scope: CoroutineScope,
        lowPowerMode: Boolean = false
    ): Boolean {
        if (!hasRecordPermission()) return false
        if (_isRecordingFlow.value) return true

        activeSampleRate = if (lowPowerMode) 8000 else 16000
        _isMutedFlow.value = false

        val minBuf = AudioRecord.getMinBufferSize(activeSampleRate, channelConfig, audioFormat)
        val bufferSize = (if (minBuf > 0) minBuf else activeSampleRate).coerceAtLeast(activeSampleRate * 2)

        return try {
            val record = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                activeSampleRate,
                channelConfig,
                audioFormat,
                bufferSize
            )

            if (record.state != AudioRecord.STATE_INITIALIZED) {
                record.release()
                return false
            }

            synchronized(pcmOutputStream) {
                pcmOutputStream.reset()
            }
            record.startRecording()
            audioRecord = record
            _isRecordingFlow.value = true

            recordingJob = scope.launch(Dispatchers.IO) {
                val buffer = ShortArray(bufferSize / 2)
                val byteBuffer = ByteBuffer.allocate(bufferSize).order(ByteOrder.LITTLE_ENDIAN)

                while (isActive && _isRecordingFlow.value) {
                    val read = record.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        if (_isMutedFlow.value) {
                            // Muted: keep stream alive without capturing microphone audio
                            _amplitudeFlow.value = 0f
                            _dbLevelFlow.value = -60f
                            continue
                        }

                        byteBuffer.clear()
                        var sumSquares = 0.0
                        for (i in 0 until read) {
                            val sample = buffer[i]
                            byteBuffer.putShort(sample)
                            sumSquares += sample * sample
                        }
                        synchronized(pcmOutputStream) {
                            pcmOutputStream.write(byteBuffer.array(), 0, read * 2)
                        }

                        // Calculate RMS amplitude normalized to 0f..1f
                        val rms = sqrt(sumSquares / read)
                        val db = if (rms > 1.0) 20.0 * log10(rms / 32767.0) else -60.0
                        _dbLevelFlow.value = db.toFloat().coerceIn(-60f, 0f)
                        val normalized = ((db + 60.0) / 60.0).coerceIn(0.0, 1.0).toFloat()
                        _amplitudeFlow.value = normalized
                    }
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            stopRecording(applyNoiseSuppression = false)
            false
        }
    }

    /**
     * Stops recording and returns encoded WAV bytes.
     * Applies AI Noise Suppression (high-pass + amplitude gate) when enabled.
     */
    fun stopRecording(applyNoiseSuppression: Boolean = false): ByteArray {
        _isRecordingFlow.value = false
        _isMutedFlow.value = false
        recordingJob?.cancel()
        recordingJob = null

        try {
            audioRecord?.apply {
                if (recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    stop()
                }
                release()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        audioRecord = null
        _amplitudeFlow.value = 0f
        _dbLevelFlow.value = -60f

        val rawPcm = synchronized(pcmOutputStream) {
            pcmOutputStream.toByteArray()
        }
        if (rawPcm.isEmpty()) return ByteArray(0)

        val processedPcm = if (applyNoiseSuppression) {
            AudioPreprocessor.applyNoiseSuppression(rawPcm, sampleRate = activeSampleRate)
        } else {
            rawPcm
        }
        return createWavBytes(processedPcm, activeSampleRate, 1, 16)
    }

    /**
     * Extracts up to the first `seconds` of WAV audio for fast language auto-detection.
     */
    fun extractPrefixWav(fullWavBytes: ByteArray, seconds: Float = 3.0f): ByteArray {
        if (fullWavBytes.size <= 44) return fullWavBytes
        val pcmData = fullWavBytes.copyOfRange(44, fullWavBytes.size)
        val maxBytes = (activeSampleRate * 2 * seconds).toInt().coerceAtMost(pcmData.size)
        val prefixPcm = pcmData.copyOfRange(0, maxBytes - (maxBytes % 2))
        return createWavBytes(prefixPcm, activeSampleRate, 1, 16)
    }

    fun saveWavToFile(wavBytes: ByteArray, cacheDir: File, fileName: String = "recorded_voice.wav"): File {
        val file = File(cacheDir, fileName)
        FileOutputStream(file).use { it.write(wavBytes) }
        return file
    }

    private fun createWavBytes(pcmData: ByteArray, sampleRate: Int, channels: Int, bitsPerSample: Int): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val subChunk2Size = pcmData.size
        val chunkSize = 36 + subChunk2Size

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put('R'.code.toByte())
        header.put('I'.code.toByte())
        header.put('F'.code.toByte())
        header.put('F'.code.toByte())
        header.putInt(chunkSize)
        header.put('W'.code.toByte())
        header.put('A'.code.toByte())
        header.put('V'.code.toByte())
        header.put('E'.code.toByte())

        // Subchunk 1 "fmt "
        header.put('f'.code.toByte())
        header.put('m'.code.toByte())
        header.put('t'.code.toByte())
        header.put(' '.code.toByte())
        header.putInt(16) // Subchunk1Size for PCM
        header.putShort(1.toShort()) // AudioFormat 1 = PCM
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort(blockAlign.toShort())
        header.putShort(bitsPerSample.toShort())

        // Subchunk 2 "data"
        header.put('d'.code.toByte())
        header.put('a'.code.toByte())
        header.put('t'.code.toByte())
        header.put('a'.code.toByte())
        header.putInt(subChunk2Size)

        val out = ByteArrayOutputStream(44 + pcmData.size)
        out.write(header.array())
        out.write(pcmData)
        return out.toByteArray()
    }
}
