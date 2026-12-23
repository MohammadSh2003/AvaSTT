package com.example.domain

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteOrder

/**
 * Decodes Android audio/video files (MP3, WAV, M4A, AAC, OGG/OPUS Telegram voices, FLAC, MP4)
 * into 16kHz mono float PCM (-1f..1f) suitable for sherpa-onnx speech recognition.
 */
object AudioDecoder {

    const val TARGET_SAMPLE_RATE = 16_000

    suspend fun decodeToMono16k(
        context: Context,
        uri: Uri,
        maxDurationSeconds: Int = 1800
    ): Result<FloatArray> = withContext(Dispatchers.IO) {
        runCatching {
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(context, uri, null)
                var audioTrackIndex = -1
                var inputFormat: MediaFormat? = null
                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                    if (mime.startsWith("audio/")) {
                        audioTrackIndex = i
                        inputFormat = format
                        break
                    }
                }
                if (audioTrackIndex < 0 || inputFormat == null) {
                    error("تراک صوتی در این فایل پیدا نشد.")
                }

                extractor.selectTrack(audioTrackIndex)
                val mime = inputFormat.getString(MediaFormat.KEY_MIME)
                    ?: error("فرمت صوتی نامشخص است.")
                var sampleRate = if (inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                    inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                } else {
                    TARGET_SAMPLE_RATE
                }
                var channelCount = if (inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                    inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                } else {
                    1
                }
                var pcmEncoding = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                    inputFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)
                ) {
                    inputFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
                } else {
                    AudioFormat.ENCODING_PCM_16BIT
                }

                val codec = MediaCodec.createDecoderByType(mime)
                val pcmOut = ByteArrayOutputStream(64 * 1024)
                val info = MediaCodec.BufferInfo()
                val maxSamplesRaw = maxDurationSeconds.toLong() * sampleRate * channelCount * 2L
                var sawInputEOS = false
                var sawOutputEOS = false

                try {
                    codec.configure(inputFormat, null, null, 0)
                    codec.start()

                    while (!sawOutputEOS) {
                        if (!sawInputEOS) {
                            val inIdx = codec.dequeueInputBuffer(10_000)
                            if (inIdx >= 0) {
                                val inBuf = codec.getInputBuffer(inIdx) ?: continue
                                val sampleSize = extractor.readSampleData(inBuf, 0)
                                if (sampleSize < 0) {
                                    codec.queueInputBuffer(
                                        inIdx,
                                        0,
                                        0,
                                        0L,
                                        MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                    )
                                    sawInputEOS = true
                                } else {
                                    codec.queueInputBuffer(
                                        inIdx,
                                        0,
                                        sampleSize,
                                        extractor.sampleTime,
                                        0
                                    )
                                    extractor.advance()
                                }
                            }
                        }

                        val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                        when {
                            outIdx >= 0 -> {
                                val outBuf = codec.getOutputBuffer(outIdx)
                                if (outBuf != null && info.size > 0) {
                                    val chunk = ByteArray(info.size)
                                    outBuf.position(info.offset)
                                    outBuf.limit(info.offset + info.size)
                                    outBuf.get(chunk)
                                    pcmOut.write(chunk)
                                }
                                codec.releaseOutputBuffer(outIdx, false)
                                if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                    sawOutputEOS = true
                                }
                                if (pcmOut.size() >= maxSamplesRaw) {
                                    sawOutputEOS = true
                                }
                            }
                            outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                                val newFmt = codec.outputFormat
                                if (newFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                    sampleRate = newFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                                }
                                if (newFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                    channelCount = newFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                                    newFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)
                                ) {
                                    pcmEncoding = newFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                                }
                            }
                        }
                    }
                } finally {
                    try {
                        codec.stop()
                    } catch (_: Exception) {
                    }
                    try {
                        codec.release()
                    } catch (_: Exception) {
                    }
                }

                val rawBytes = pcmOut.toByteArray()
                if (rawBytes.isEmpty()) {
                    error("داده صوتی قابل رمزگشایی در فایل پیدا نشد.")
                }

                val monoSamples = pcmBytesToMonoFloat(rawBytes, channelCount.coerceAtLeast(1), pcmEncoding)
                if (sampleRate == TARGET_SAMPLE_RATE) {
                    monoSamples
                } else {
                    resampleLinear(monoSamples, sampleRate, TARGET_SAMPLE_RATE)
                }
            } finally {
                extractor.release()
            }
        }
    }

    private fun pcmBytesToMonoFloat(
        bytes: ByteArray,
        channels: Int,
        encoding: Int
    ): FloatArray {
        val bb = java.nio.ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        return when (encoding) {
            AudioFormat.ENCODING_PCM_FLOAT -> {
                val floatCount = bytes.size / 4
                val frames = floatCount / channels
                val out = FloatArray(frames)
                for (f in 0 until frames) {
                    var sum = 0f
                    for (c in 0 until channels) {
                        sum += bb.float
                    }
                    out[f] = (sum / channels).coerceIn(-1f, 1f)
                }
                out
            }
            else -> {
                // Default 16-bit signed PCM
                val shortCount = bytes.size / 2
                val frames = shortCount / channels
                val out = FloatArray(frames)
                for (f in 0 until frames) {
                    var sum = 0f
                    for (c in 0 until channels) {
                        sum += bb.short / 32768f
                    }
                    out[f] = (sum / channels).coerceIn(-1f, 1f)
                }
                out
            }
        }
    }

    private fun resampleLinear(input: FloatArray, srcRate: Int, dstRate: Int): FloatArray {
        if (input.isEmpty() || srcRate <= 0 || dstRate <= 0 || srcRate == dstRate) return input
        val ratio = srcRate.toDouble() / dstRate.toDouble()
        val outLen = (input.size / ratio).toInt().coerceAtLeast(1)
        val out = FloatArray(outLen)
        val lastIdx = input.lastIndex
        for (i in 0 until outLen) {
            val pos = i * ratio
            val idx0 = pos.toInt().coerceIn(0, lastIdx)
            val idx1 = (idx0 + 1).coerceIn(0, lastIdx)
            val frac = (pos - idx0).toFloat()
            out[i] = input[idx0] * (1f - frac) + input[idx1] * frac
        }
        return out
    }
}
